package com.example.recipie

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Everything that talks to Gemini lives here. It calls the public Gemini REST API directly with an
 * AI Studio key (no Firebase / App Check). Built for the FREE tier:
 *  - ONE request returns every recipe of a batch (the free tier counts requests, not recipes).
 *  - Failures are classified, so the UI can say something useful instead of showing raw API text.
 *  - Per-minute limits are waited out once; per-day limits are never retried (it would only waste quota).
 *
 * The key comes from BuildConfig.GEMINI_API_KEY (set in local.properties). It is embedded in the APK,
 * so this is for personal / sideloaded use only.
 */
object RecipeAi {
    /** The one model used for every request. */
    private const val MODEL = "gemini-3.1-flash-lite"

    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val MAX_ATTEMPTS = 2
    private const val MAX_AUTO_WAIT_MS = 30_000L

    enum class Kind { DAILY_QUOTA, RATE_LIMITED, API_KEY, NETWORK, OVERLOADED, BAD_RESPONSE, OTHER }

    class AiException(
        val kind: Kind,
        message: String,
        /** RATE_LIMITED: how long to wait. DAILY_QUOTA: how long until it resets. */
        val retryAfterMs: Long = 0
    ) : Exception(message)

    /** Raw HTTP failure, turned into an [AiException] by [classify]. */
    private class HttpFailure(val code: Int, message: String) : Exception(message)

    /** One request -> up to [angles].size recipes. Throws [AiException]. */
    suspend fun generate(
        ingredients: List<String>,
        cuisine: String,
        angles: List<String>,
        avoidTitles: List<String>,
        maxIngredients: Int = 6,
        tastes: List<String> = emptyList(),
        difficulty: String = "Any",
        restrictions: List<String> = emptyList()
    ): List<Recipe> {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            throw AiException(Kind.API_KEY, "Missing API key")
        }
        val prompt = buildPrompt(ingredients, cuisine, angles, avoidTitles, maxIngredients, tastes, difficulty, restrictions)
        val recipes = generateWithRetry(MODEL, prompt, angles.size, cuisine)
        if (restrictions.isEmpty()) return recipes
        return recipes.filterNot { r ->
            r.ingredients.any { ing ->
                restrictions.any { restr -> ing.contains(restr, ignoreCase = true) }
            }
        }
    }

    private suspend fun generateWithRetry(model: String, prompt: String, count: Int, cuisine: String): List<Recipe> {
        var attempt = 0
        while (true) {
            attempt++
            try {
                val text = withContext(Dispatchers.IO) { post(model, prompt, count) }
                return parse(text, cuisine)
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

    /** Blocking HTTPS call. Returns the model's text. Run on Dispatchers.IO. */
    private fun post(model: String, prompt: String, count: Int): String {
        val generationConfig = JSONObject()
            .put("responseMimeType", "application/json")
            // ~300 tokens per short recipe, plus headroom. Hard cap keeps usage predictable.
            .put("maxOutputTokens", 350 * count + 150)
            .put("temperature", 0.9)
        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
            )
            .put("generationConfig", generationConfig)

        val conn = URL("$ENDPOINT/$model:generateContent").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code !in 200..299) {
                val raw = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val msg = runCatching { JSONObject(raw).getJSONObject("error").getString("message") }
                    .getOrDefault(raw.take(300))
                throw HttpFailure(code, msg)
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val parts = JSONObject(raw)
                .optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")
                ?: throw AiException(Kind.BAD_RESPONSE, "Empty response")
            return (0 until parts.length()).joinToString("") { parts.optJSONObject(it)?.optString("text").orEmpty() }
        } finally {
            conn.disconnect()
        }
    }

    private fun buildPrompt(
        ingredients: List<String>,
        cuisine: String,
        angles: List<String>,
        avoidTitles: List<String>,
        maxIngredients: Int = 6,
        tastes: List<String> = emptyList(),
        difficulty: String = "Any",
        restrictions: List<String> = emptyList()
    ): String {
        val cuisineLine = if (cuisine == "Any") "" else "All recipes must be authentic $cuisine cuisine.\n"
        val difficultyLine = if (difficulty == "Any") "" else "Difficulty Level: All recipes must be $difficulty difficulty.\n"
        val restrictionLine = if (restrictions.isEmpty()) "" else "STRICT DIETARY RESTRICTIONS: Do NOT use or include any of these forbidden ingredients/items in any recipe: ${restrictions.joinToString(", ")}. Completely avoid all forms of these forbidden items.\n"
        val tasteFormatted = when {
            tastes.isEmpty() -> ""
            tastes.size == 1 -> tastes[0]
            tastes.size == 2 -> "${tastes[0]} & ${tastes[1]}"
            else -> tastes.dropLast(1).joinToString(", ") + " & " + tastes.last()
        }
        val tasteLine = if (tasteFormatted.isEmpty()) "" else "Taste Preference: All recipes must feature a $tasteFormatted flavor profile.\n"
        val avoidLine = if (avoidTitles.isEmpty()) "" else "Do NOT repeat: ${avoidTitles.joinToString("; ")}.\n"
        val styles = angles.mapIndexed { i, a -> "${i + 1}) $a" }.joinToString(", ")
        return """
            ${angles.size} different recipes from: ${ingredients.joinToString(", ")} (salt, oil, water allowed).
            Styles, one each: $styles.
            MaxIngredients: Each recipe must use at most $maxIngredients total ingredients.
            ${cuisineLine}${difficultyLine}${restrictionLine}${tasteLine}${avoidLine}Do as many steps as needed but limit to maximum of two sentences per step.
            Put a time on steps so the user know how long exactly it will take, make the time consistent so it sums up to the total amount of time.
            Don't put number on steps, it's already automated.
            If possible put a heat setting or level. example: low, medium, high heat/ degrees if oven.
            Try to not always have a missing ingredients. 
            Max Ingredients doesn't mean you need that many, it means you can go that many but its not a must to be that exact amount.
            Remember to not include recipes that needed professional handling such as recipes that might be poisonous when handled wrongly.
            You may find recipes for rare ingredients but you must not add rare missing ingredients.
            JSON only: {"recipes":[{"title":"string","time":"string","difficulty":"Easy|Medium|Hard","ingredients":["string"],"steps":["string"]}]}
        """.trimIndent()
    }

    private fun parse(text: String, cuisine: String): List<Recipe> {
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
            .map { Recipe.fromJson(it).copy(cuisine = cuisine) }
            .filter { it.title.isNotBlank() && it.ingredients.isNotEmpty() }
        if (recipes.isEmpty()) throw AiException(Kind.BAD_RESPONSE, "No usable recipes")
        return recipes
    }

    /** Sorts an HTTP/network exception into a [Kind]. */
    private fun classify(e: Exception): AiException {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase(Locale.ROOT)
        val code = (e as? HttpFailure)?.code ?: 0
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
            code == 401 || code == 403 || "api key" in lower || "api_key" in lower ->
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
        Kind.API_KEY -> "API key missing or rejected. Check GEMINI_API_KEY in local.properties."
        Kind.OVERLOADED -> "Google's AI is busy right now. Wait a minute and try again."
        Kind.NETWORK -> "Couldn't reach the AI (${e.message?.take(140)}). Try again."
        Kind.BAD_RESPONSE -> "The AI gave an unreadable answer. Try again."
        Kind.OTHER -> e.message?.take(120) ?: "Could not generate recipes."
    }

    fun clock(millis: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
}