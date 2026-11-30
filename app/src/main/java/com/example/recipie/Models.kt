package com.example.recipie

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

val BASE_CUISINES = listOf(
    "Any", "Chinese", "Japanese", "Italian", "Korean", "Thai",
    "Indian", "Mexican", "French", "Mediterranean", "American"
)
/** Real cuisines the AI may assign to a specific dish when none of the user's own cuisines fits. */
val KNOWN_CUISINES = listOf(
    "Chinese", "Japanese", "Korean", "Thai", "Vietnamese", "Filipino", "Indonesian", "Malaysian", "Singaporean",
    "Indian", "Pakistani", "Bangladeshi", "Sri Lankan", "Nepalese", "Burmese", "Cambodian", "Taiwanese",
    "Italian", "French", "Spanish", "Portuguese", "Greek", "German", "British", "Irish", "Polish", "Russian",
    "Hungarian", "Swedish", "Dutch", "Belgian", "Swiss", "Turkish", "Lebanese", "Persian", "Israeli", "Moroccan",
    "Egyptian", "Ethiopian", "Nigerian", "South African", "Mexican", "Peruvian", "Brazilian", "Argentinian",
    "Colombian", "Cuban", "Caribbean", "Jamaican", "American", "Cajun", "Tex-Mex", "Canadian", "Australian",
    "Mediterranean", "Middle Eastern", "Georgian", "Uzbek", "Mongolian", "Hawaiian"
)

/** Recipes returned by ONE API request. The free tier counts requests, so bigger batches = more recipes per day. */
const val RECIPES_PER_REQUEST = 2

/** Each prompt gets a different angle, so results differ without needing to see each other. */
val RECIPE_ANGLES = listOf(
    "a quick weeknight meal",
    "a comforting classic",
    "something light and healthy",
    "a one-pan or one-pot dish",
    "a creative twist most people wouldn't expect",
    "a hearty, filling main",
    "a cozy soup, stew or bowl",
    "a fresh, vibrant dish",
    "a family-friendly crowd pleaser",
    "a bold, flavour-packed dish"
)

/** An ingredient in the permanent pantry. [on] = currently switched on for recipe generation. */
data class PantryItem(val name: String, val on: Boolean = true)

/** A user-created cookbook (playlist of recipes). */
data class Cookbook(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val recipeKeys: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    /** Saved from somebody else's community cookbook: can't be shared again. */
    val fromCommunity: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("fromCommunity", fromCommunity)
        put("id", id)
        put("name", name)
        put("description", description)
        put("recipeKeys", JSONArray(recipeKeys))
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject): Cookbook {
            val arr = o.optJSONArray("recipeKeys") ?: JSONArray()
            return Cookbook(
                id = o.optString("id", UUID.randomUUID().toString()),
                name = o.optString("name", "Untitled Cookbook"),
                description = o.optString("description", ""),
                recipeKeys = (0 until arr.length()).map { arr.getString(it) },
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                fromCommunity = o.optBoolean("fromCommunity", false)
            )
        }
    }
}

/** A cookbook shared to the community feed. */
data class SharedCookbook(
    val id: String,
    val name: String,
    val description: String,
    val recipes: List<Recipe>,
    val authorId: String,
    val authorName: String,
    val createdAt: Long,
    val saves: Long
)

data class Recipe(
    val title: String,
    val time: String,
    val difficulty: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val cuisine: String = "Any"
) {
    /** Two recipes count as the same saved recipe if title + cuisine match. */
    val key: String get() = "${title.trim().lowercase(Locale.ROOT)}|${cuisine.lowercase(Locale.ROOT)}"

    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("time", time)
        put("difficulty", difficulty)
        put("cuisine", cuisine)
        put("ingredients", JSONArray(ingredients))
        put("steps", JSONArray(steps))
    }

    companion object {
        fun fromJson(item: JSONObject, cuisine: String = "Any"): Recipe {
            val ingredientArray = item.optJSONArray("ingredients") ?: JSONArray()
            val stepArray = item.optJSONArray("steps") ?: JSONArray()
            return Recipe(
                title = item.optString("title", "Untitled recipe"),
                time = item.optString("time", "Time not specified"),
                difficulty = item.optString("difficulty", "Easy"),
                ingredients = (0 until ingredientArray.length()).map { ingredientArray.optString(it) },
                steps = (0 until stepArray.length()).map { stepArray.optString(it) },
                cuisine = item.optString("cuisine", cuisine)
            )
        }
    }
}

val TASTE_OPTIONS = listOf(
    "Sweet",
    "Salty",
    "Sour",
    "Bitter",
    "Umami",
    "Spicy"
)

val DIFFICULTY_OPTIONS = listOf("Any", "Easy", "Medium", "Hard")

/** A dietary restriction / allergen. [on] = currently active (forbidden from recipe generation). */
data class DietaryItem(val name: String, val on: Boolean = true)

/** An item in the Shopping Cart / Shopping List. */
data class CartItem(val name: String, val bought: Boolean = false, val recipeTitle: String = "")

fun cleanIngredientName(raw: String): String {
    var text = raw.trim()
    if (text.isBlank()) return raw

    text = text.replace(Regex("\\(.*\\)"), "").trim()

    val unitRegex = Regex(
        "^(?i)[0-9½¼¾⅓⅔\\s/.-]+\\s*" +
        "(?:tbsp|tablespoons|tablespoon|tsp|teaspoons|teaspoon|grams|gram|kg|g|mg|lbs|lb|pounds|pound|oz|ounces|ounce|ml|l|liters|liter|cups|cup|pinches|pinch|dashes|dash|cloves|clove|cans|can|handfuls|handful|pieces|piece|slices|slice|stalks|stalk|heads|head|bunches|bunch|sprigs|sprig)?\\s*" +
        "(?:of)?\\s*",
        RegexOption.IGNORE_CASE
    )

    text = text.replace(unitRegex, "").trim()
    if (text.isBlank()) return raw.trim()

    return text.replaceFirstChar { it.lowercase(Locale.ROOT) }
}

private val CART_FILLER_WORDS = setOf(
    "a", "an", "some", "few", "large", "medium", "small", "big", "fresh", "freshly", "ripe", "whole",
    "boneless", "skinless", "finely", "roughly", "thinly", "coarsely", "chopped", "diced", "minced",
    "sliced", "grated", "crushed", "peeled", "cooked", "raw", "extra", "good", "quality", "of"
)

/** Short shopping-list name: "2 tbsp finely chopped fresh ginger, peeled (optional)" -> "Ginger". */
fun simpleCartName(raw: String): String {
    var text = raw.trim()
    text = text.replace(Regex("\\(.*?\\)"), " ")
    text = text.split(',', ';', ':').first()
    text = text.split(Regex("\\s+(?:-|–|—|for|to taste|or|plus|divided|optional)\\b", RegexOption.IGNORE_CASE)).first()
    text = cleanIngredientName(text)
    val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }.toMutableList()
    while (words.size > 1 && words.first().lowercase(Locale.ROOT) in CART_FILLER_WORDS) words.removeAt(0)
    val cleaned = words.filter { it.lowercase(Locale.ROOT) !in CART_FILLER_WORDS }
        .ifEmpty { words }
        .joinToString(" ").trim()
    val result = cleaned.ifBlank { raw.trim() }
    return result.replaceFirstChar { it.uppercase(Locale.ROOT) }
}

fun isIngredientAvailable(ingredientName: String, userIngredients: List<String>): Boolean {
    val clean = ingredientName.trim().lowercase(Locale.ROOT)
    if (clean.contains("water") || clean == "water") return true
    if (userIngredients.isEmpty()) return false
    return userIngredients.any { userItem ->
        userItem.isNotBlank() && (
            clean.contains(userItem.lowercase(Locale.ROOT)) ||
            userItem.lowercase(Locale.ROOT).contains(clean)
        )
    }
}

internal fun isRestricted(ingredientName: String, activeRestrictions: List<String>): Boolean {
    if (activeRestrictions.isEmpty()) return false
    return activeRestrictions.any { restr ->
        restr.isNotBlank() && (
            ingredientName.contains(restr, ignoreCase = true) ||
            restr.contains(ingredientName, ignoreCase = true)
        )
    }
}
