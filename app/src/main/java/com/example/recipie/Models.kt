package com.example.recipie

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

val BASE_CUISINES = listOf(
    "Any", "Chinese", "Japanese", "Italian", "Korean", "Thai",
    "Indian", "Mexican", "French", "Mediterranean", "American"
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
