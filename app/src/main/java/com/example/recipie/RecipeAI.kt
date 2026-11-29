package com.example.recipie

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Everything that talks to Gemini lives here. It goes through Firebase AI Logic (Gemini Developer API
 * backend), so there is NO API key in the app: the key lives in your Firebase project and the app is
 * authenticated with google-services.json + Firebase App Check.
 *  - ONE request returns every recipe of a batch (the free tier counts requests, not recipes).
 *  - Failures are classified, so the UI can say something useful instead of showing raw API text.
 *  - Per-minute limits are waited out once; per-day limits are never retried (it would only waste quota).
 */
object RecipeAi {
    /** The one model used for every request. */
    private const val MODEL = "gemini-3.1-flash-lite"

    private const val MAX_ATTEMPTS = 2
    private const val MAX_AUTO_WAIT_MS = 30_000L

    enum class Kind { DAILY_QUOTA, RATE_LIMITED, API_KEY, NETWORK, OVERLOADED, BAD_RESPONSE, OTHER }

    class AiException(
        val kind: Kind,
        message: String,
        /** RATE_LIMITED: how long to wait. DAILY_QUOTA: how long until it resets. */
        val retryAfterMs: Long = 0
    ) : Exception(message)

    /** One request -> up to [angles].size recipes. Throws [AiException]. */
    suspend fun generate(
        ingredients: List<String>,
        cuisine: String,
        angles: List<String>,
        avoidTitles: List<String>,
        maxIngredients: Int = 6,
        tastes: List<String> = emptyList(),
        difficulty: String = "Any",
        restrictions: List<String> = emptyList(),
        maxMinutes: Int? = null
    ): List<Recipe> {
        val prompt = buildPrompt(ingredients, cuisine, angles, avoidTitles, maxIngredients, tastes, difficulty, restrictions, maxMinutes)
        return generateWithRetry(MODEL, prompt, angles.size, cuisine, restrictions)
    }

    /**
     * One recipe for a specific dish the user named. Ignores the pantry entirely and may use any
     * ingredient the dish really needs. Dietary restrictions still apply. Throws [AiException].
     */
    suspend fun generateDish(
        dish: String,
        avoidTitles: List<String>,
        restrictions: List<String>,
        cuisines: List<String> = emptyList()
    ): List<Recipe> {
        val cuisineLine = "Also set \"cuisine\": pick the single best match from this list: ${cuisines.joinToString(", ")}. " +
            "If none of them fits, give the real, commonly recognised cuisine the dish originates from (e.g. \"Filipino\"). " +
            "Use \"Any\" only if the dish truly belongs to no particular cuisine. Never invent a cuisine.\n"
        val avoidLine = if (avoidTitles.isEmpty()) "" else
            "Give a noticeably different version from these: ${avoidTitles.joinToString("; ")}.\n"
        val restrictionLine = if (restrictions.isEmpty()) "" else
            "STRICT dietary restrictions. NEVER use these or anything made from them: ${restrictions.joinToString(", ")}. " +
                "If the dish normally contains one, adapt it with a suitable substitute.\n"
        val prompt = """
            One recipe for this dish: "${dish.trim().take(80)}".
            Make a real, authentic version of the dish. You are NOT limited to any particular ingredients: list every ingredient the dish genuinely needs, including staples and seasonings.
            Don't use rare or hard-to-find ingredients when a common one works.
            Ingredient lines must be short: quantity + plain ingredient name only (e.g. "2 tbsp soy sauce", "1 onion"). No prep notes, adjectives or alternatives in the ingredient line; put chopping/prep in the steps.
            ${cuisineLine}${avoidLine}${restrictionLine}Do as many steps as needed but limit to maximum of two sentences per step.
            Put a time on steps so the user knows how long it will take, consistent so it sums up to the total time.
            Don't put numbers on steps, it's already automated.
            If possible put a heat setting or level, e.g. low, medium, high heat / degrees if oven.
            Don't include recipes that need professional handling, such as ones that might be poisonous when handled wrongly.
            If the input is not a real food or dish, return {"recipes":[]}.
            JSON only: {"recipes":[{"title":"string","time":"string","difficulty":"Easy|Medium|Hard","cuisine":"string","ingredients":["string"],"steps":["string"]}]}
        """.trimIndent()
        // A full dish with every ingredient needs more room than a short pantry recipe.
        return generateWithRetry(MODEL, prompt, 1, "Any", restrictions, tokenUnits = 3, dishCuisines = cuisines)
    }

    private suspend fun generateWithRetry(
        model: String,
        prompt: String,
        count: Int,
        cuisine: String,
        restrictions: List<String>,
        tokenUnits: Int = count,
        dishCuisines: List<String>? = null
    ): List<Recipe> {
        var attempt = 0
        while (true) {
            attempt++
            try {
                val text = post(model, prompt, tokenUnits)
                // Safety net: drop any recipe that still lists a restricted ingredient.
                val safe = parse(text, cuisine, dishCuisines).filterNot { r -> r.ingredients.any { isRestricted(it, restrictions) } }
                if (safe.isEmpty()) throw AiException(Kind.BAD_RESPONSE, "Recipes contained restricted ingredients")
                return safe
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = e as? AiException ?: classify(e)
                val canRetry = attempt < MAX_ATTEMPTS && when (failure.kind) {
                    Kind.RATE_LIMITED -> failure.retryAfterMs <= MAX_AUTO_WAIT_MS
                    Kind.NETWORK, Kind.BAD_RESPONSE, Kind.OVERLOADED -> true
                    else -> false // daily quota, bad key, other: retrying cannot help
                }
                if (!canRetry) throw failure
                delay(if (failure.kind == Kind.RATE_LIMITED) failure.retryAfterMs + 500 else 1_500)
            }
        }
    }

    /** Calls Gemini through Firebase AI Logic. Returns the model's text. */
    private suspend fun post(model: String, prompt: String, count: Int): String {
        val generativeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = model,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                // ~300 tokens per short recipe, plus headroom. Hard cap keeps usage predictable.
                maxOutputTokens = 350 * count + 150
                temperature = 0.9f
            }
        )
        val text = generativeModel.generateContent(prompt).text
        if (text.isNullOrBlank()) throw AiException(Kind.BAD_RESPONSE, "Empty response")
        return text
    }

    private fun buildPrompt(
        ingredients: List<String>,
        cuisine: String,
        angles: List<String>,
        avoidTitles: List<String>,
        maxIngredients: Int = 6,
        tastes: List<String> = emptyList(),
        difficulty: String = "Any",
        restrictions: List<String> = emptyList(),
        maxMinutes: Int? = null
    ): String {
        val timeLine = if (maxMinutes == null) "" else
            "Every recipe must take $maxMinutes minutes or less in total, prep and cooking included (set the time field to match).\n"
        val cuisineLine = if (cuisine == "Any") "" else "All recipes must be authentic $cuisine cuisine.\n"
        val avoidLine = if (avoidTitles.isEmpty()) "" else "Do NOT repeat: ${avoidTitles.joinToString("; ")}.\n"
        val difficultyLine = if (difficulty == "Any") "" else
            "Every recipe must be $difficulty difficulty (set the difficulty field to \"$difficulty\").\n"
        val tasteLine = if (tastes.isEmpty()) "" else
            "Flavor profile: every recipe should taste mainly ${tastes.joinToString(" and ")}.\n"
        val restrictionLine = if (restrictions.isEmpty()) "" else
            "STRICT dietary restrictions. NEVER use these or anything made from them, not even as garnish or optional: ${restrictions.joinToString(", ")}.\n"
        val styles = angles.mapIndexed { i, a -> "${i + 1}) $a" }.joinToString(", ")
        return """
            ${angles.size} different recipes from: ${ingredients.joinToString(", ")} (salt, oil, water allowed).
            Styles, one each: $styles.
            MaxIngredients: Each recipe must use at most $maxIngredients total ingredients.
            ${cuisineLine}${avoidLine}${difficultyLine}${timeLine}${tasteLine}${restrictionLine}Do as many steps as needed but limit to maximum of two sentences per step.
            Put a time on steps so the user know how long exactly it will take, make the time consistent so it sums up to the total amount of time.
            Don't put number on steps, it's already automated.
            If possible put a heat setting or level. example: low, medium, high heat/ degrees if oven.
            Try to not always have a missing ingredients. 
            Ingredient lines must be short: quantity + plain ingredient name only (e.g. "2 tbsp soy sauce", "1 onion"). No prep notes, adjectives or alternatives in the ingredient line; put chopping/prep in the steps.
            Max Ingredients doesn't mean you need that many, it means you can go that many but its not a must to be that exact amount.
            Remember to not include recipes that needed professional handling such as recipes that might be poisonous when handled wrongly.
            You may find recipes for rare ingredients but you must not add rare missing ingredients.
            JSON only: {"recipes":[{"title":"string","time":"string","difficulty":"Easy|Medium|Hard","ingredients":["string"],"steps":["string"]}]}
        """.trimIndent()
    }

    /**
 * Maps the AI's cuisine to one that really exists: the user's own cuisines first, then a built-in list of
 * real cuisines. Anything else (invented or misspelled) becomes "Any", so the filters stay clean.
 */
internal fun resolveCuisine(raw: String, available: List<String>): String {
    val name = raw.trim().removeSuffix(" cuisine").removeSuffix(" Cuisine").trim()
    if (name.isEmpty() || name.equals("any", true)) return "Any"
    return (available + KNOWN_CUISINES).firstOrNull { it.equals(name, ignoreCase = true) } ?: "Any"
}

private fun parse(text: String, cuisine: String, dishCuisines: List<String>? = null): List<Recipe> {
        val array: JSONArray = try {
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            val fromObject = if (start >= 0 && end > start) {
                JSONObject(text.substring(start, end + 1)).optJSONArray("recipes")
            } else {
                null
            }
            fromObject ?: JSONArray(text.substring(text.indexOf('['), text.lastIndexOf(']') + 1))
        } catch (e: Exception) {
            throw AiException(Kind.BAD_RESPONSE, "Unreadable response")
        }
        val recipes = (0 until array.length())
            .mapNotNull { array.optJSONObject(it) }
            .map { item ->
                val base = Recipe.fromJson(item)
                if (dishCuisines != null) base.copy(cuisine = resolveCuisine(item.optString("cuisine", ""), dishCuisines))
                else base.copy(cuisine = cuisine)
            }
            .filter { it.title.isNotBlank() && it.ingredients.isNotEmpty() }
        if (recipes.isEmpty()) throw AiException(Kind.BAD_RESPONSE, "No usable recipes")
        return recipes
    }

    /** Sorts an HTTP/network exception into a [Kind]. */
    private fun classify(e: Exception): AiException {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase(Locale.ROOT)
        // The Firebase SDK reports HTTP status in the message, e.g. "Server error: 429" / "403".
        val code = Regex("\\b(4\\d\\d|5\\d\\d)\\b").find(msg)?.value?.toIntOrNull() ?: 0
        val retryMs = parseRetryDelayMs(msg)
        return when {
            code == 429 || "quota" in lower || "resource_exhausted" in lower -> {
                val daily = "per day" in lower || "perday" in lower || retryMs > 5 * 60_000L
                if (daily) {
                    // Google reports the exact wait; fall back to 1 hour if it's missing.
                    AiException(Kind.DAILY_QUOTA, msg, if (retryMs > 0) retryMs else 3_600_000L)
                } else {
                    AiException(Kind.RATE_LIMITED, msg, if (retryMs > 0) retryMs else 15_000L)
                }
            }
            code == 401 || code == 403 || "api key" in lower || "api_key" in lower ||
                "app check" in lower || "permission" in lower ->
                AiException(Kind.API_KEY, msg)
            e is IOException -> AiException(Kind.NETWORK, "${e.javaClass.simpleName}: $msg")
            code in 500..599 -> AiException(Kind.OVERLOADED, "Google server error $code: $msg")
            else -> AiException(Kind.OTHER, msg)
        }
    }

    /** Reads "Please retry in 8h40m32.73s" style hints. Returns 0 if none. */
    private fun parseRetryDelayMs(msg: String): Long {
        val m = Regex("retry in ((?:\\d+(?:\\.\\d+)?[hms])+)", RegexOption.IGNORE_CASE).find(msg) ?: return 0
        var total = 0.0
        Regex("(\\d+(?:\\.\\d+)?)([hms])").findAll(m.groupValues[1]).forEach {
            val v = it.groupValues[1].toDouble()
            total += when (it.groupValues[2].lowercase(Locale.ROOT)) {
                "h" -> v * 3_600_000
                "m" -> v * 60_000
                else -> v * 1_000
            }
        }
        return total.toLong()
    }

    /** Short, human message for the UI. */
    fun userMessage(e: AiException): String = when (e.kind) {
        Kind.DAILY_QUOTA ->
            "Free daily AI limit reached. It resets around ${clock(System.currentTimeMillis() + e.retryAfterMs)}. " +
                    "Saved recipes and web search still work."
        Kind.RATE_LIMITED -> "Too many requests too fast. Wait ${(e.retryAfterMs / 1000).coerceAtLeast(5)}s and try again."
        Kind.API_KEY -> "Firebase rejected the request. Check google-services.json, that Firebase AI Logic is enabled, and App Check (add the debug token in debug builds)."
        Kind.OVERLOADED -> "Google's AI is busy right now. Wait a minute and try again."
        Kind.NETWORK -> "Couldn't reach the AI (${e.message?.take(140)}). Try again."
        Kind.BAD_RESPONSE -> "The AI gave an unreadable answer. Try again."
        Kind.OTHER -> e.message?.take(120) ?: "Could not generate recipes."
    }

    fun clock(millis: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
}