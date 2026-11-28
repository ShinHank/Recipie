package com.example.recipie

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.offset
import com.example.recipie.ui.theme.RecipieTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

private val RpTomato = Color(0xFFD93A1C)
private val RpMustard = Color(0xFFFFC83D)
private val RpMint = Color(0xFFBFE3CB)
private val RpPeach = Color(0xFFFFC2B0)
private val RpCream = Color(0xFFFFF3E6)
private val RpInk = Color(0xFF1E1A17)
private val RpMuted = Color(0xFF6B625A)
private val RpOff = Color(0xFFEAE5DF)
private val RpOffBorder = Color(0xFFD5CEC6)
private val RpOffText = Color(0xFF9A928A)

val TASTE_OPTIONS = listOf(
    "Sweet",
    "Salty",
    "Sour",
    "Bitter",
    "Umami",
    "Spicy"
)

val BASE_CUISINES = listOf(
    "Any", "Chinese", "Japanese", "Italian", "Korean", "Thai",
    "Indian", "Mexican", "French", "Mediterranean", "American"
)

val DIFFICULTY_OPTIONS = listOf("Any", "Easy", "Medium", "Hard")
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

private fun isRestricted(ingredientName: String, activeRestrictions: List<String>): Boolean {
    if (activeRestrictions.isEmpty()) return false
    return activeRestrictions.any { restr ->
        restr.isNotBlank() && (
            ingredientName.contains(restr, ignoreCase = true) ||
            restr.contains(ingredientName, ignoreCase = true)
        )
    }
}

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

/** On-device persistence (SharedPreferences + JSON). No extra dependencies needed. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("recipie_store", Context.MODE_PRIVATE)

    fun loadPantry(): List<PantryItem> = runCatching {
        val arr = JSONArray(prefs.getString("pantry", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            PantryItem(o.getString("name"), o.optBoolean("on", true))
        }
    }.getOrDefault(emptyList())

    fun savePantry(list: List<PantryItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("on", it.on)) }
        prefs.edit().putString("pantry", arr.toString()).apply()
    }

    fun loadCustomCuisines(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("custom_cuisines", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveCustomCuisines(list: List<String>) {
        prefs.edit().putString("custom_cuisines", JSONArray(list).toString()).apply()
    }

    fun loadSavedRecipes(): List<Recipe> = runCatching {
        val arr = JSONArray(prefs.getString("saved_recipes", "[]"))
        (0 until arr.length()).map { Recipe.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    /** Epoch millis until which the AI is known to be rate limited (daily free quota). 0 = not blocked. */
    fun loadBlockedUntil(keyId: Int): Long =
        if (prefs.getInt("ai_blocked_key", 0) == keyId) prefs.getLong("ai_blocked_until", 0L) else 0L

    /** The block is remembered per API key, so switching keys starts fresh. */
    fun saveBlockedUntil(millis: Long, keyId: Int) {
        prefs.edit().putLong("ai_blocked_until", millis).putInt("ai_blocked_key", keyId).apply()
    }

    /** The last generated batch plus the inputs it was made from, so reopening the app costs no requests. */
    fun loadLastBatch(): Pair<String, List<Recipe>> = runCatching {
        val o = JSONObject(prefs.getString("last_batch", "{}") ?: "{}")
        val arr = o.optJSONArray("recipes") ?: JSONArray()
        o.optString("sig", "") to (0 until arr.length()).map { Recipe.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault("" to emptyList())

    fun saveLastBatch(sig: String, list: List<Recipe>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("last_batch", JSONObject().put("sig", sig).put("recipes", arr).toString()).apply()
    }

    fun saveSavedRecipes(list: List<Recipe>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("saved_recipes", arr.toString()).apply()
    }

    fun loadMaxIngredients(): Int = prefs.getInt("max_ingredients", 6)

    fun saveMaxIngredients(max: Int) {
        prefs.edit().putInt("max_ingredients", max).apply()
    }

    fun loadTastes(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("selected_tastes", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveTastes(list: List<String>) {
        prefs.edit().putString("selected_tastes", JSONArray(list).toString()).apply()
    }

    fun loadDifficulty(): String = prefs.getString("selected_difficulty", "Any") ?: "Any"

    fun saveDifficulty(diff: String) {
        prefs.edit().putString("selected_difficulty", diff).apply()
    }

    fun loadRestrictions(): List<DietaryItem> = runCatching {
        val arr = JSONArray(prefs.getString("dietary_restrictions", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            DietaryItem(o.getString("name"), o.optBoolean("on", true))
        }
    }.getOrDefault(listOf(
        DietaryItem("Pork", false),
        DietaryItem("Peanuts", false),
        DietaryItem("Dairy", false),
        DietaryItem("Gluten", false),
        DietaryItem("Shellfish", false)
    ))

    fun saveRestrictions(list: List<DietaryItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("on", it.on)) }
        prefs.edit().putString("dietary_restrictions", arr.toString()).apply()
    }

    fun loadCart(): List<CartItem> = runCatching {
        val arr = JSONArray(prefs.getString("cart_items", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            CartItem(o.getString("name"), o.optBoolean("bought", false), o.optString("recipeTitle", ""))
        }
    }.getOrDefault(emptyList())

    fun saveCart(list: List<CartItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("bought", it.bought).put("recipeTitle", it.recipeTitle))
        }
        prefs.edit().putString("cart_items", arr.toString()).apply()
    }
}

private enum class Screen { Home, Results, Saved, Cart }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            RecipieTheme(dynamicColor = false) {
                RecipeApp()
            }
        }
    }
}

@Composable
fun RecipeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    var input by remember { mutableStateOf("") }
    var pantry by remember { mutableStateOf(store.loadPantry()) }
    val lastBatch = remember { store.loadLastBatch() }
    var recipes by remember { mutableStateOf(lastBatch.second) }
    var lastSig by remember { mutableStateOf(lastBatch.first) }
    var blockedUntil by remember { mutableStateOf(store.loadBlockedUntil(BuildConfig.GEMINI_API_KEY.hashCode())) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var screenStack by remember { mutableStateOf(listOf(Screen.Home)) }
    val currentScreen = screenStack.last()

    fun navigateTo(newScreen: Screen) {
        if (currentScreen != newScreen) {
            screenStack = screenStack + newScreen
        }
    }

    fun popBack() {
        if (screenStack.size > 1) {
            screenStack = screenStack.dropLast(1)
        } else {
            job?.cancel()
            isLoading = false
        }
    }
    var cuisine by remember { mutableStateOf("Any") }
    var customCuisines by remember { mutableStateOf(store.loadCustomCuisines()) }
    var maxIngredients by remember { mutableStateOf(store.loadMaxIngredients()) }
    var selectedTastes by remember { mutableStateOf(store.loadTastes()) }
    var difficulty by remember { mutableStateOf(store.loadDifficulty()) }
    var dietaryRestrictions by remember { mutableStateOf(store.loadRestrictions()) }
    var cart by remember { mutableStateOf(store.loadCart()) }
    var saved by remember { mutableStateOf(store.loadSavedRecipes()) }

    val active = pantry.filter { it.on }.map { it.name }
    val activeRestrictions = dietaryRestrictions.filter { it.on }.map { it.name }

    fun updatePantry(list: List<PantryItem>) {
        pantry = list
        store.savePantry(list)
    }

    fun addIngredients(raw: String) {
        val parts = raw.split(',', '\n')
            .map { cleanIngredientName(it) }
            .filter { it.isNotEmpty() }
        var list = pantry
        var restrictedWarned = false
        parts.forEach { name ->
            val restricted = isRestricted(name, activeRestrictions)
            if (restricted) restrictedWarned = true
            val idx = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
            list = if (idx >= 0) {
                list.mapIndexed { i, item -> if (i == idx) item.copy(on = !restricted) else item }
            } else {
                list + PantryItem(name, on = !restricted)
            }
        }
        if (parts.isNotEmpty()) updatePantry(list)
        input = ""
        error = if (restrictedWarned) "Restricted ingredients were added, but kept OFF due to active Dietary Restrictions." else null
    }

    fun toggleIngredient(name: String) {
        val target = pantry.firstOrNull { it.name == name } ?: return
        if (!target.on && isRestricted(name, activeRestrictions)) {
            error = "\"$name\" cannot be turned ON because it is restricted under Dietary Restrictions."
            return
        }
        error = null
        updatePantry(pantry.map { if (it.name == name) it.copy(on = !it.on) else it })
    }

    fun removeIngredient(name: String) = updatePantry(pantry.filterNot { it.name == name })

    fun removeIngredients(names: Set<String>) = updatePantry(pantry.filterNot { it.name in names })

    fun setAllIngredients(on: Boolean) {
        if (on) {
            updatePantry(pantry.map { item ->
                val restricted = isRestricted(item.name, activeRestrictions)
                item.copy(on = !restricted)
            })
        } else {
            updatePantry(pantry.map { it.copy(on = false) })
        }
    }

    fun updateCart(list: List<CartItem>) {
        cart = list
        store.saveCart(list)
    }

    fun addToCart(recipe: Recipe) {
        val missing = recipe.ingredients.filterNot { isIngredientAvailable(it, active) }
        if (missing.isEmpty()) {
            error = "All ingredients for \"${recipe.title}\" are already available!"
            return
        }
        var newCart = cart
        var addedCount = 0
        missing.forEach { item ->
            val existingIdx = newCart.indexOfFirst { it.name.equals(item, ignoreCase = true) }
            if (existingIdx < 0) {
                newCart = newCart + CartItem(name = item, bought = false, recipeTitle = recipe.title)
                addedCount++
            }
        }
        updateCart(newCart)
        error = "Added $addedCount missing ${if (addedCount == 1) "ingredient" else "ingredients"} to Cart!"
    }

    fun toggleCartItemBought(item: CartItem) {
        val nowBought = !item.bought
        val updatedCart = cart.map { if (it.name == item.name && it.recipeTitle == item.recipeTitle) it.copy(bought = nowBought) else it }
        updateCart(updatedCart)

        if (nowBought) {
            addIngredients(item.name)
        }
    }

    fun removeCartItem(item: CartItem) {
        updateCart(cart.filterNot { it.name == item.name && it.recipeTitle == item.recipeTitle })
    }

    fun clearBoughtCartItems() {
        updateCart(cart.filterNot { it.bought })
    }

    fun updateRestrictions(list: List<DietaryItem>) {
        dietaryRestrictions = list
        store.saveRestrictions(list)
        val activeRestr = list.filter { it.on }.map { it.name }
        val updatedPantry = pantry.map { item ->
            if (item.on && isRestricted(item.name, activeRestr)) {
                item.copy(on = false)
            } else {
                item
            }
        }
        if (updatedPantry != pantry) {
            updatePantry(updatedPantry)
        }
    }

    fun addRestriction(raw: String) {
        val parts = raw.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        var list = dietaryRestrictions
        parts.forEach { name ->
            val idx = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
            list = if (idx >= 0) {
                list.mapIndexed { i, item -> if (i == idx) item.copy(on = true) else item }
            } else {
                list + DietaryItem(name, on = true)
            }
        }
        if (parts.isNotEmpty()) updateRestrictions(list)
    }

    fun toggleRestriction(name: String) =
        updateRestrictions(dietaryRestrictions.map { if (it.name == name) it.copy(on = !it.on) else it })

    fun removeRestriction(name: String) = updateRestrictions(dietaryRestrictions.filterNot { it.name == name })

    fun removeRestrictions(names: Set<String>) = updateRestrictions(dietaryRestrictions.filterNot { it.name in names })

    fun setAllRestrictions(on: Boolean) = updateRestrictions(dietaryRestrictions.map { it.copy(on = on) })

    fun setMaxIngredients(value: Int) {
        val clamped = value.coerceIn(1, 30)
        maxIngredients = clamped
        store.saveMaxIngredients(clamped)
    }

    fun setDifficulty(diff: String) {
        difficulty = diff
        store.saveDifficulty(diff)
    }

    fun toggleTaste(name: String) {
        val list = if (selectedTastes.contains(name)) {
            selectedTastes - name
        } else {
            selectedTastes + name
        }
        selectedTastes = list
        store.saveTastes(list)
    }

    fun addCustomCuisine(raw: String) {
        val name = raw.trim().replaceFirstChar { it.uppercase() }
        if (name.isEmpty()) return
        val existing = (BASE_CUISINES + customCuisines).firstOrNull { it.equals(name, ignoreCase = true) }
        if (existing != null) {
            cuisine = existing
        } else {
            customCuisines = customCuisines + name
            store.saveCustomCuisines(customCuisines)
            cuisine = name
        }
    }

    fun removeCustomCuisine(name: String) {
        customCuisines = customCuisines.filterNot { it == name }
        store.saveCustomCuisines(customCuisines)
        if (cuisine == name) cuisine = "Any"
    }

    fun toggleSave(recipe: Recipe) {
        saved = if (saved.any { it.key == recipe.key }) {
            saved.filterNot { it.key == recipe.key }
        } else {
            listOf(recipe) + saved
        }
        store.saveSavedRecipes(saved)
    }

    fun generate(more: Boolean = false) {
        if (!more && input.isNotBlank()) addIngredients(input)
        val chosenIngredients = pantry.filter { it.on }.map { it.name }
        if (chosenIngredients.isEmpty()) {
            error = if (pantry.isEmpty()) "Add at least one ingredient."
            else "Switch on at least one ingredient."
            return
        }
        val chosenCuisine = cuisine
        val tastesSig = selectedTastes.sorted().joinToString("&")
        val restrSig = activeRestrictions.sorted().joinToString(",")
        val sig = (chosenIngredients.sortedBy { it.lowercase(Locale.ROOT) }.joinToString(",") + "|" + chosenCuisine + "|" + maxIngredients + "|" + difficulty + "|" + tastesSig + "|" + restrSig)
            .lowercase(Locale.ROOT)

        // Same ingredients + cuisine as the batch we already have: show it, spend no request.
        if (!more && recipes.isNotEmpty() && sig == lastSig) {
            error = null
            navigateTo(Screen.Results)
            return
        }
        // Known to be over the daily limit: don't send requests that are certain to fail.
        if (blockedUntil > System.currentTimeMillis()) {
            error = "Free daily AI limit reached. It resets around ${RecipeAi.clock(blockedUntil)}. " +
                    "Saved recipes and web search still work."
            return
        }

        job?.cancel()
        isLoading = true
        error = null
        if (!more) recipes = emptyList()
        screenStack = listOf(Screen.Home, Screen.Results)
        val startAt = if (more) recipes.size else 0
        val angles = (0 until RECIPES_PER_REQUEST).map { RECIPE_ANGLES[(startAt + it) % RECIPE_ANGLES.size] }
        val avoidTitles = recipes.map { it.title }
        job = scope.launch {
            try {
                val batch = RecipeAi.generate(chosenIngredients, chosenCuisine, angles, avoidTitles, maxIngredients, selectedTastes, difficulty, activeRestrictions)
                recipes = recipes + batch.filter { r -> recipes.none { it.key == r.key } }
                lastSig = sig
                store.saveLastBatch(sig, recipes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecipeAi.AiException) {
                if (e.kind == RecipeAi.Kind.DAILY_QUOTA) {
                    blockedUntil = System.currentTimeMillis() + e.retryAfterMs
                    store.saveBlockedUntil(blockedUntil, BuildConfig.GEMINI_API_KEY.hashCode())
                }
                error = RecipeAi.userMessage(e)
            } catch (e: Exception) {
                error = e.message?.take(120) ?: "Could not generate recipes."
            } finally {
                isLoading = false
            }
        }
    }

    fun searchWeb() {
        if (input.isNotBlank()) addIngredients(input)
        val names = pantry.filter { it.on }.map { it.name }
        if (names.isEmpty()) {
            error = "Switch on ingredients before searching."
            return
        }
        val cuisinePart = if (cuisine == "Any") "" else "$cuisine "
        val query = Uri.encode("${cuisinePart}recipes with ${names.joinToString(" ")}")
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query"))
                    .addCategory(Intent.CATEGORY_BROWSABLE)
            )
        } catch (e: Exception) {
            error = "Couldn't open a browser."
        }
    }

    fun goHome() {
        job?.cancel()
        isLoading = false
        screenStack = listOf(Screen.Home)
    }

    BackHandler(enabled = screenStack.size > 1) {
        popBack()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(RpCream)
            .imePadding()
    ) {
        when (currentScreen) {
            Screen.Cart -> CartScreen(
                cart = cart,
                onToggleBought = { toggleCartItemBought(it) },
                onRemoveItem = { removeCartItem(it) },
                onClearBought = { clearBoughtCartItems() },
                onAddItem = { name -> updateCart(cart + CartItem(name = name, bought = false, recipeTitle = "Custom")) },
                onBack = { popBack() }
            )
            Screen.Results -> ResultsScreen(
                recipes = recipes,
                ingredients = active,
                saved = saved,
                cartCount = cart.count { !it.bought },
                isLoading = isLoading,
                error = error,
                onMore = { generate(more = true) },
                onToggleSave = { toggleSave(it) },
                onAddToCart = { addToCart(it) },
                onOpenSaved = { navigateTo(Screen.Saved) },
                onOpenCart = { navigateTo(Screen.Cart) },
                onBack = { popBack() }
            )
            Screen.Saved -> SavedScreen(
                saved = saved,
                activeKitchen = active,
                onDelete = { toggleSave(it) },
                onAddToCart = { addToCart(it) },
                onBack = { popBack() }
            )
            Screen.Home -> HomeScreen(
                input = input,
                onInputChange = { input = it },
                pantry = pantry,
                onAdd = { addIngredients(it) },
                onToggle = { toggleIngredient(it) },
                onRemove = { removeIngredient(it) },
                onRemoveMany = { removeIngredients(it) },
                onSetAll = { setAllIngredients(it) },
                cuisine = cuisine,
                onCuisine = { cuisine = it },
                customCuisines = customCuisines,
                onAddCuisine = { addCustomCuisine(it) },
                onRemoveCuisine = { removeCustomCuisine(it) },
                maxIngredients = maxIngredients,
                onMaxIngredientsChange = { setMaxIngredients(it) },
                selectedTastes = selectedTastes,
                onToggleTaste = { toggleTaste(it) },
                difficulty = difficulty,
                onDifficulty = { setDifficulty(it) },
                dietaryRestrictions = dietaryRestrictions,
                activeRestrictions = activeRestrictions,
                onAddRestriction = { addRestriction(it) },
                onToggleRestriction = { toggleRestriction(it) },
                onRemoveRestriction = { removeRestriction(it) },
                onRemoveManyRestrictions = { removeRestrictions(it) },
                onSetAllRestrictions = { setAllRestrictions(it) },
                saved = saved,
                cart = cart,
                onOpenSaved = { navigateTo(Screen.Saved) },
                onOpenCart = { navigateTo(Screen.Cart) },
                isLoading = isLoading,
                error = error,
                onFind = { generate() },
                onWeb = { searchWeb() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeScreen(
    input: String,
    onInputChange: (String) -> Unit,
    pantry: List<PantryItem>,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRemoveMany: (Set<String>) -> Unit,
    onSetAll: (Boolean) -> Unit,
    cuisine: String,
    onCuisine: (String) -> Unit,
    customCuisines: List<String>,
    onAddCuisine: (String) -> Unit,
    onRemoveCuisine: (String) -> Unit,
    maxIngredients: Int,
    onMaxIngredientsChange: (Int) -> Unit,
    selectedTastes: List<String>,
    onToggleTaste: (String) -> Unit,
    difficulty: String,
    onDifficulty: (String) -> Unit,
    dietaryRestrictions: List<DietaryItem>,
    activeRestrictions: List<String>,
    onAddRestriction: (String) -> Unit,
    onToggleRestriction: (String) -> Unit,
    onRemoveRestriction: (String) -> Unit,
    onRemoveManyRestrictions: (Set<String>) -> Unit,
    onSetAllRestrictions: (Boolean) -> Unit,
    saved: List<Recipe>,
    cart: List<CartItem>,
    onOpenSaved: () -> Unit,
    onOpenCart: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onFind: () -> Unit,
    onWeb: () -> Unit
) {
    var pantryQuery by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf(false) }
    var selectedForDelete by remember { mutableStateOf(setOf<String>()) }
    var showSearch by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    var restrictionInput by remember { mutableStateOf("") }
    var restrictionQuery by remember { mutableStateOf("") }
    var editModeRestriction by remember { mutableStateOf(false) }
    var selectedRestrictionsForDelete by remember { mutableStateOf(setOf<String>()) }
    var showSearchRestriction by remember { mutableStateOf(false) }
    var showMenuRestriction by remember { mutableStateOf(false) }

    var showCustom by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }
    val chipColors = listOf(RpMustard, RpMint, RpPeach)

    var bottomBarHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomBarHeightDp + 16.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(RpTomato, RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 44.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.wordmark_on_tomato),
                        contentDescription = "recipie",
                        modifier = Modifier
                            .height(34.dp),
                        contentScale = ContentScale.Fit
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val unboughtCount = cart.count { !it.bought }
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.5.dp, RpInk, CircleShape)
                                    .clickable { onOpenCart() }
                                    .semantics {
                                        contentDescription = "Shopping cart"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Cart, RpInk, 18.dp)
                            }
                            if (unboughtCount > 0) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(RpMustard)
                                        .border(1.5.dp, RpInk, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$unboughtCount",
                                        color = RpInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.5.dp, RpInk, CircleShape)
                                    .clickable { onOpenSaved() }
                                    .semantics {
                                        contentDescription = "Saved recipes"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Bookmark, RpInk, 19.dp)
                            }
                            if (saved.isNotEmpty()) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(RpMustard)
                                        .border(1.5.dp, RpInk, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${saved.size}",
                                        color = RpInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    "What's in your fridge?",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // The input bar overlaps the bottom edge of the hero block.
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val pull = 26.dp.roundToPx()
                        layout(placeable.width, placeable.height - pull) {
                            placeable.place(0, -pull)
                        }
                    }
            ) {
                val barShape = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(barShape)
                        .background(Color.White)
                        .border(2.dp, RpInk, barShape)
                        .padding(start = 18.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        if (input.isEmpty()) {
                            Text(
                                "Try chicken, rice, tomatoes",
                                color = RpMuted,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = onInputChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = RpInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(RpInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onAdd(input) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RpMustard)
                            .clickable { onAdd(input) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                // ---- IN YOUR KITCHEN: permanent pantry with on/off toggles
                val activeCount = pantry.count { item -> item.on }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "IN YOUR KITCHEN · $activeCount",
                        color = RpMuted,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!editMode) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (showSearch) RpInk.copy(alpha = 0.1f) else Color.Transparent)
                                    .clickable {
                                        showSearch = !showSearch
                                        if (!showSearch) pantryQuery = ""
                                    }
                                    .semantics {
                                        contentDescription = "Search ingredients"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Search, RpInk, 20.dp)
                            }
                            var showMenu by remember { mutableStateOf(false) }
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showMenu = true }
                                    .semantics {
                                        contentDescription = "Select all or clear"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Tune, RpInk, 20.dp)
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Select all") },
                                        onClick = {
                                            onSetAll(true)
                                            showMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear all") },
                                        onClick = {
                                            onSetAll(false)
                                            showMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (editMode) RpInk else Color.Transparent)
                                .border(1.5.dp, RpInk, RoundedCornerShape(20.dp))
                                .clickable {
                                    editMode = !editMode
                                    if (!editMode) selectedForDelete = emptySet()
                                }
                                .semantics {
                                    contentDescription = "Edit ingredients"
                                    role = Role.Button
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (editMode) "Done" else "Edit",
                                color = if (editMode) Color.White else RpInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (pantry.isEmpty()) {
                    Text(
                        "Nothing yet. Add a few ingredients — they stay here until you remove them.",
                        color = RpMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    if (showSearch) {
                        SearchField(pantryQuery, { pantryQuery = it }, "Search your ingredients")
                        Spacer(Modifier.height(12.dp))
                    }
                    val q = pantryQuery.trim()
                    val visible = pantry.withIndex().filter { q.isEmpty() || it.value.name.contains(q, ignoreCase = true) }
                    if (visible.isEmpty()) {
                        Text("Nothing matches \"$q\".", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visible.forEach { (index, item) ->
                                val shape = RoundedCornerShape(22.dp)
                                val isSelectedForDelete = selectedForDelete.contains(item.name)
                                val restricted = isRestricted(item.name, activeRestrictions)
                                val bg = when {
                                    editMode && isSelectedForDelete -> RpTomato
                                    editMode -> RpMint
                                    item.on -> chipColors[index % chipColors.size]
                                    else -> RpOff
                                }
                                val borderColor = when {
                                    editMode && isSelectedForDelete -> RpTomato
                                    editMode -> RpInk
                                    restricted -> Color(0xFFE57373)
                                    item.on -> RpInk
                                    else -> RpOffBorder
                                }
                                val textColor = when {
                                    editMode && isSelectedForDelete -> Color.White
                                    item.on || editMode -> RpInk
                                    else -> RpOffText
                                }
                                val showCheck = item.on && !editMode
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .clickable {
                                            if (editMode) {
                                                selectedForDelete = if (isSelectedForDelete) {
                                                    selectedForDelete - item.name
                                                } else {
                                                    selectedForDelete + item.name
                                                }
                                            } else {
                                                onToggle(item.name)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (showCheck) {
                                            RpIcon(RpIconKind.Check, RpInk, 15.dp)
                                        } else if (restricted && !editMode) {
                                            Text("🚫", fontSize = 12.sp)
                                        }
                                        Text(
                                            item.name,
                                            color = textColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                        if (editMode && selectedForDelete.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(RpTomato)
                                    .clickable {
                                        onRemoveMany(selectedForDelete)
                                        selectedForDelete = emptySet()
                                        editMode = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Delete Selected (${selectedForDelete.size})",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // ---- DIETARY RESTRICTIONS
                Spacer(Modifier.height(26.dp))
                SectionLabel("DIETARY RESTRICTIONS")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Switch ON any food items or allergens to strictly exclude them from your recipes",
                    color = RpMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, RpOffBorder, RoundedCornerShape(20.dp))
                        .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        if (restrictionInput.isEmpty()) {
                            Text(
                                "Add restriction (e.g. Pork, Peanuts, Beef)",
                                color = RpMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BasicTextField(
                            value = restrictionInput,
                            onValueChange = { restrictionInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = RpInk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(RpInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (restrictionInput.isNotBlank()) {
                                    onAddRestriction(restrictionInput)
                                    restrictionInput = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RpInk)
                            .clickable {
                                if (restrictionInput.isNotBlank()) {
                                    onAddRestriction(restrictionInput)
                                    restrictionInput = ""
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (dietaryRestrictions.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (showSearchRestriction) RpMustard else Color.White)
                                .border(1.5.dp, RpInk, CircleShape)
                                .clickable {
                                    showSearchRestriction = !showSearchRestriction
                                    if (!showSearchRestriction) restrictionQuery = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            RpIcon(RpIconKind.Search, RpInk, 18.dp)
                        }
                        Spacer(Modifier.width(6.dp))
                        if (!editModeRestriction) {
                            Box {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, RpInk, CircleShape)
                                        .clickable { showMenuRestriction = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    RpIcon(RpIconKind.Tune, RpInk, 20.dp)
                                    DropdownMenu(
                                        expanded = showMenuRestriction,
                                        onDismissRequest = { showMenuRestriction = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Select all") },
                                            onClick = {
                                                onSetAllRestrictions(true)
                                                showMenuRestriction = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Clear all") },
                                            onClick = {
                                                onSetAllRestrictions(false)
                                                showMenuRestriction = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (editModeRestriction) RpInk else Color.Transparent)
                                .border(1.5.dp, RpInk, RoundedCornerShape(20.dp))
                                .clickable {
                                    editModeRestriction = !editModeRestriction
                                    if (!editModeRestriction) selectedRestrictionsForDelete = emptySet()
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (editModeRestriction) "Done" else "Edit",
                                color = if (editModeRestriction) Color.White else RpInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (dietaryRestrictions.isEmpty()) {
                    Text(
                        "No restrictions added yet. Add items above to strictly exclude them.",
                        color = RpMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    if (showSearchRestriction) {
                        SearchField(restrictionQuery, { restrictionQuery = it }, "Search restrictions")
                        Spacer(Modifier.height(12.dp))
                    }
                    val rq = restrictionQuery.trim()
                    val visibleRestrictions = dietaryRestrictions.withIndex().filter { rq.isEmpty() || it.value.name.contains(rq, ignoreCase = true) }
                    if (visibleRestrictions.isEmpty()) {
                        Text("Nothing matches \"$rq\".", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleRestrictions.forEach { (index, item) ->
                                val shape = RoundedCornerShape(22.dp)
                                val isSelectedForDelete = selectedRestrictionsForDelete.contains(item.name)
                                val bg = when {
                                    editModeRestriction && isSelectedForDelete -> RpTomato
                                    editModeRestriction -> RpMint
                                    item.on -> RpTomato
                                    else -> RpOff
                                }
                                val borderColor = when {
                                    editModeRestriction && isSelectedForDelete -> RpTomato
                                    editModeRestriction -> RpInk
                                    item.on -> RpTomato
                                    else -> RpOffBorder
                                }
                                val textColor = when {
                                    editModeRestriction && isSelectedForDelete -> Color.White
                                    item.on -> Color.White
                                    else -> RpOffText
                                }
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .clickable {
                                            if (editModeRestriction) {
                                                selectedRestrictionsForDelete = if (isSelectedForDelete) {
                                                    selectedRestrictionsForDelete - item.name
                                                } else {
                                                    selectedRestrictionsForDelete + item.name
                                                }
                                            } else {
                                                onToggleRestriction(item.name)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.on && !editModeRestriction) {
                                            Text("🚫", fontSize = 12.sp)
                                        }
                                        Text(
                                            item.name,
                                            color = textColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                        if (editModeRestriction && selectedRestrictionsForDelete.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(RpTomato)
                                    .clickable {
                                        onRemoveManyRestrictions(selectedRestrictionsForDelete)
                                        selectedRestrictionsForDelete = emptySet()
                                        editModeRestriction = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Delete Selected (${selectedRestrictionsForDelete.size})",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // ---- CUISINE (3-column grid)
                Spacer(Modifier.height(26.dp))
                SectionLabel("CUISINE")
                Spacer(Modifier.height(12.dp))
                val cuisineList = BASE_CUISINES + customCuisines + "+ Your own"
                var cuisineFontSp by remember { mutableStateOf(13f) }
                LaunchedEffect(customCuisines) {
                    cuisineFontSp = 13f
                }
                cuisineList.chunked(3).forEach { chunk ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chunk.forEach { item ->
                            val isOwn = item == "+ Your own"
                            val isCustom = customCuisines.contains(item)
                            val selected = item == cuisine
                            val bg = if (isOwn && showCustom) RpMustard else if (selected) RpInk else Color.Transparent
                            val borderCol = if (selected) RpInk else RpMuted
                            val textCol = if (selected) Color.White else RpInk

                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(bg)
                                    .border(1.5.dp, borderCol, RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (isOwn) {
                                            showCustom = !showCustom
                                        } else {
                                            onCuisine(item)
                                        }
                                    }
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    item,
                                    color = textCol,
                                    fontSize = cuisineFontSp.sp,
                                    fontWeight = if (isOwn || selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    onTextLayout = { textLayoutResult ->
                                        if (textLayoutResult.hasVisualOverflow && cuisineFontSp > 11f) {
                                            cuisineFontSp -= 0.5f
                                        }
                                    }
                                )
                                if (isCustom) {
                                    Box(
                                        Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(36.dp)
                                            .clickable { onRemoveCuisine(item) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        RpIcon(RpIconKind.Close, if (selected) Color.White else RpMuted, 12.dp)
                                    }
                                }
                            }
                        }
                        repeat(3 - chunk.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (showCustom) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SearchField(customInput, { customInput = it }, "e.g. Filipino, Peruvian, Ethiopian")
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RpInk)
                                .clickable {
                                    onAddCuisine(customInput)
                                    customInput = ""
                                    showCustom = false
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // ---- COOKING DIFFICULTY
                Spacer(Modifier.height(26.dp))
                SectionLabel("COOKING DIFFICULTY")
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DIFFICULTY_OPTIONS.forEach { option ->
                        val selected = option == difficulty
                        val bg = if (selected) RpInk else Color.Transparent
                        val borderCol = if (selected) RpInk else RpMuted
                        val textCol = if (selected) Color.White else RpInk

                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(bg)
                                .border(1.5.dp, borderCol, RoundedCornerShape(22.dp))
                                .clickable { onDifficulty(option) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                option,
                                color = textCol,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                // ---- TASTE PREFERENCE (Sweet, Salty, Sour, Bitter, Umami, Spicy)
                Spacer(Modifier.height(26.dp))
                SectionLabel("TASTE PREFERENCE")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pick any combination (e.g. Sweet + Sour for Sweet & Sour)",
                    color = RpMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TASTE_OPTIONS.forEach { taste ->
                        val selected = selectedTastes.contains(taste)
                        val shape = RoundedCornerShape(22.dp)
                        val bg = if (selected) RpMustard else Color.White
                        val borderColor = if (selected) RpInk else RpOffBorder
                        val textColor = RpInk
                        Box(
                            Modifier
                                .clip(shape)
                                .background(bg)
                                .border(1.5.dp, borderColor, shape)
                                .clickable { onToggleTaste(taste) }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selected) {
                                    RpIcon(RpIconKind.Check, RpInk, 14.dp)
                                }
                                Text(
                                    taste,
                                    color = textColor,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ---- MAX INGREDIENTS
                Spacer(Modifier.height(26.dp))
                SectionLabel("MAX INGREDIENTS")
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(2.dp, RpInk, RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            "Up to",
                            color = RpMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                "$maxIngredients",
                                color = RpInk,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                " ingredients",
                                color = RpMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = maxIngredients.toFloat(),
                        onValueChange = { onMaxIngredientsChange(it.roundToInt().coerceIn(2, 20)) },
                        valueRange = 2f..20f,
                        steps = 17,
                        colors = SliderDefaults.colors(
                            thumbColor = RpTomato,
                            activeTrackColor = RpTomato,
                            inactiveTrackColor = RpOffBorder
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("2", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("20", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomBarHeightPx = it.height }
                .background(RpCream)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
        ) {
            error?.let {
                Text(
                    it,
                    color = RpTomato,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(RpInk)
                    .clickable(enabled = !isLoading) { onFind() }
                    .padding(start = 24.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val activeCount = pantry.count { it.on }
                val diffPart = if (difficulty == "Any") "" else " · $difficulty"
                val tastePart = when {
                    selectedTastes.isEmpty() -> ""
                    selectedTastes.size == 1 -> " · ${selectedTastes[0]}"
                    selectedTastes.size == 2 -> " · ${selectedTastes[0]} & ${selectedTastes[1]}"
                    else -> " · ${selectedTastes.joinToString("+")}"
                }
                val subtitleText = when {
                    isLoading -> "Please wait..."
                    activeCount == 0 -> "Add an ingredient to start"
                    else -> "${if (activeCount == 1) "1 ingredient" else "$activeCount ingredients"} · ${if (cuisine == "Any") "Any cuisine" else cuisine}$diffPart$tastePart"
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isLoading) "Cooking..." else "Find recipes",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitleText,
                        color = Color(0xFFD5CEC6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(RpMustard),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = RpInk
                        )
                    } else {
                        RpIcon(RpIconKind.ArrowRight, RpInk, 22.dp)
                    }
                }
            }
            Text(
                "Search the web instead",
                color = RpInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onWeb() }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = RpMuted,
        fontSize = 13.sp,
        letterSpacing = 1.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun CuisineChip(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) RpInk else Color.Transparent)
            .border(1.5.dp, if (selected) RpInk else RpMuted, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = if (selected) Color.White else RpInk,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            modifier = Modifier
                .clickable { onSelect() }
                .padding(
                    start = 14.dp,
                    end = if (onRemove != null) 6.dp else 14.dp,
                    top = 8.dp,
                    bottom = 8.dp
                )
        )
        if (onRemove != null) {
            Box(
                Modifier
                    .clickable { onRemove() }
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                RpIcon(RpIconKind.Close, if (selected) Color.White else RpMuted, 14.dp)
            }
        }
    }
}

@Composable
private fun ScreenHeader(
    onBack: () -> Unit,
    savedCount: Int? = null,
    onOpenSaved: () -> Unit = {},
    cartCount: Int? = null,
    onOpenCart: () -> Unit = {}
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(2.dp, RpInk, CircleShape)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Text("←", color = RpInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(10.dp))
        Image(
            painter = painterResource(id = R.drawable.wordmark_on_cream),
            contentDescription = "recipie",
            modifier = Modifier.height(34.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cartCount != null) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(RpMustard)
                        .border(2.dp, RpInk, shape)
                        .clickable { onOpenCart() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Cart ($cartCount)", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (savedCount != null) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(RpMint)
                        .border(2.dp, RpInk, shape)
                        .clickable { onOpenSaved() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Saved ($savedCount)", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RpInk, shape)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(vertical = 13.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(RpInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier
                    .clickable { onChange("") }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                RpIcon(RpIconKind.Close, RpMuted, 16.dp)
            }
        }
    }
}

@Composable
private fun ResultsScreen(
    recipes: List<Recipe>,
    ingredients: List<String>,
    saved: List<Recipe>,
    cartCount: Int,
    isLoading: Boolean,
    error: String?,
    onMore: () -> Unit,
    onToggleSave: (Recipe) -> Unit,
    onAddToCart: (Recipe) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenCart: () -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var loadingStep by remember { mutableStateOf(0) }
    val loadingMessages = listOf(
        "Checking your fridge...",
        "Gathering ingredients...",
        "Consulting the AI chef...",
        "Cooking up a storm...",
        "Almost ready..."
    )
    LaunchedEffect(isLoading) {
        if (isLoading) {
            while (true) {
                kotlinx.coroutines.delay(1500)
                loadingStep = (loadingStep + 1) % loadingMessages.size
            }
        } else {
            loadingStep = 0
        }
    }
    val currentLoadingText = loadingMessages[loadingStep]

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack, savedCount = saved.size, onOpenSaved = onOpenSaved, cartCount = cartCount, onOpenCart = onOpenCart)
        Spacer(Modifier.height(22.dp))
        Text(
            if (isLoading) currentLoadingText else if (recipes.isEmpty()) "No recipes found" else "Ideas for tonight",
            color = RpInk,
            fontSize = 32.sp,
            lineHeight = 34.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(
            ingredients.joinToString(", "),
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        recipes.forEachIndexed { index, recipe ->
            val isSaved = saved.any { it.key == recipe.key }
            RecipeCard(
                recipe = recipe,
                userIngredients = ingredients,
                matched = matchCount(recipe, ingredients),
                total = ingredients.size,
                featured = index == 0,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = if (isSaved) "Saved" else "Save",
                actionFilled = isSaved,
                onAction = { onToggleSave(recipe) },
                onAddToCart = { onAddToCart(recipe) }
            )
        }
        error?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (isLoading) RpMuted else RpInk)
                .clickable(enabled = !isLoading) { onMore() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                when {
                    isLoading -> currentLoadingText
                    recipes.isEmpty() -> "Try again"
                    else -> "Generate more"
                },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedScreen(
    saved: List<Recipe>,
    activeKitchen: List<String>,
    onDelete: (Recipe) -> Unit,
    onAddToCart: (Recipe) -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var query by remember { mutableStateOf("") }
    var cuisineFilter by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Recipe?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete recipe?") },
            text = { Text("\"${target.title}\" will be removed from your saved recipes.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    pendingDelete = null
                }) { Text("Delete", color = RpTomato) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    val cuisinesPresent = saved.map { it.cuisine }.filter { it != "Any" }.distinct()
    // If the filtered cuisine's last recipe was deleted, fall back to showing everything.
    val activeFilter = cuisineFilter?.takeIf { it in cuisinesPresent }
    val q = query.trim()
    val filtered = saved.filter { r ->
        (activeFilter == null || r.cuisine == activeFilter) &&
                (q.isEmpty() ||
                        r.title.contains(q, ignoreCase = true) ||
                        r.cuisine.contains(q, ignoreCase = true) ||
                        r.ingredients.any { it.contains(q, ignoreCase = true) })
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack)
        Spacer(Modifier.height(22.dp))
        Text(
            "Saved recipes",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${saved.size} ${if (saved.size == 1) "recipe" else "recipes"} in your cookbook",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))
        SearchField(query, { query = it }, "Search title, cuisine or ingredient")
        if (cuisinesPresent.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuisineChip("All", activeFilter == null, { cuisineFilter = null })
                cuisinesPresent.forEach { c ->
                    CuisineChip(c, activeFilter == c, { cuisineFilter = c })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                if (saved.isEmpty()) "Nothing saved yet. Tap Save on a recipe to keep it here."
                else "No saved recipes match.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        filtered.forEachIndexed { index, recipe ->
            RecipeCard(
                recipe = recipe,
                userIngredients = activeKitchen,
                matched = matchCount(recipe, activeKitchen),
                total = recipe.ingredients.size,
                featured = false,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = "Delete",
                actionFilled = false,
                onAction = { pendingDelete = recipe },
                onAddToCart = { onAddToCart(recipe) }
            )
        }
    }
}

@Composable
private fun CartScreen(
    cart: List<CartItem>,
    onToggleBought: (CartItem) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onClearBought: () -> Unit,
    onAddItem: (String) -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val unboughtCount = cart.count { !it.bought }
    val boughtCount = cart.count { it.bought }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack)
        Spacer(Modifier.height(22.dp))
        Text(
            "Shopping Cart",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (unboughtCount == 0 && boughtCount == 0) "Your shopping list is empty"
            else "$unboughtCount item${if (unboughtCount == 1) "" else "s"} left to buy · $boughtCount bought",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(2.dp, RpInk, RoundedCornerShape(20.dp))
                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        "Add item to cart...",
                        color = RpMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(RpInk),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (input.isNotBlank()) {
                            onAddItem(input)
                            input = ""
                        }
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RpMustard)
                    .clickable {
                        if (input.isNotBlank()) {
                            onAddItem(input)
                            input = ""
                        }
                    }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Spacer(Modifier.height(20.dp))

        if (cart.isEmpty()) {
            Text(
                "No items in your cart. Tap \"Add missing to Cart\" on any recipe or type items above.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        } else {
            cart.forEach { item ->
                val shape = RoundedCornerShape(18.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(shape)
                        .background(if (item.bought) RpMint else Color.White)
                        .border(1.5.dp, if (item.bought) RpInk else RpOffBorder, shape)
                        .clickable { onToggleBought(item) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (item.bought) RpInk else Color.Transparent)
                            .border(2.dp, RpInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.bought) {
                            RpIcon(RpIconKind.Check, Color.White, 14.dp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name,
                            color = RpInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = if (item.bought) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (item.recipeTitle.isNotBlank()) {
                            Text(
                                "For: ${item.recipeTitle}",
                                color = RpMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    if (item.bought) {
                        Text(
                            "In Kitchen ✓",
                            color = RpInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Box(
                        Modifier
                            .size(32.dp)
                            .clickable { onRemoveItem(item) },
                        contentAlignment = Alignment.Center
                    ) {
                        RpIcon(RpIconKind.Close, RpMuted, 14.dp)
                    }
                }
            }

            if (boughtCount > 0) {
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(RpOff)
                        .border(1.5.dp, RpOffBorder, RoundedCornerShape(24.dp))
                        .clickable { onClearBought() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Clear $boughtCount bought item${if (boughtCount == 1) "" else "s"}",
                        color = RpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: Recipe,
    userIngredients: List<String> = emptyList(),
    matched: Int,
    total: Int,
    featured: Boolean,
    tileColor: Color,
    actionLabel: String,
    actionFilled: Boolean,
    onAction: () -> Unit,
    onAddToCart: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val minutes = minutesOf(recipe.time)
    val fg = if (featured) Color.White else RpInk
    val sub = if (featured) Color.White else RpMuted
    val shape = RoundedCornerShape(if (featured) 28.dp else 24.dp)
    val cuisineLabel = if (recipe.cuisine == "Any") "" else "${recipe.cuisine} · "

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(shape)
            .background(if (featured) RpTomato else Color.White)
            .then(if (featured) Modifier else Modifier.border(2.dp, RpInk, shape))
            .clickable { expanded = !expanded }
            .padding(if (featured) 22.dp else 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!featured) {
                Column(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tileColor),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        minutes?.toString() ?: "–",
                        color = RpInk,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("min", color = RpInk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                if (featured) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(RpMustard)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text("Top pick", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    recipe.title,
                    color = fg,
                    fontSize = if (featured) 27.sp else 18.sp,
                    lineHeight = if (featured) 28.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (featured) "${cuisineLabel}Uses $matched of your $total ingredients · ${recipe.difficulty}"
                    else "$cuisineLabel${recipe.difficulty} · ${recipe.ingredients.size} ingredients",
                    color = sub,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (featured) {
                Spacer(Modifier.width(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        minutes?.toString() ?: "–",
                        color = Color.White,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("min", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        if (expanded) {
            Spacer(Modifier.height(14.dp))
            Text("Ingredients", color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            val (availableColor, missingColor) = if (featured) {
                Color(0xFFA7F3D0) to Color(0xFFFFB4AB)
            } else {
                Color(0xFF2E7D32) to Color(0xFFD32F2F)
            }
            val (availableList, missingList) = recipe.ingredients.partition { item ->
                isIngredientAvailable(item, userIngredients)
            }
            availableList.forEach {
                Text("• $it", color = availableColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            missingList.forEach {
                Text("• $it", color = missingColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (onAddToCart != null && missingList.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (featured) Color.White else RpMustard)
                        .border(1.5.dp, RpInk, RoundedCornerShape(16.dp))
                        .clickable { onAddToCart() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RpIcon(RpIconKind.Cart, RpInk, 14.dp)
                        Text(
                            "Add ${missingList.size} missing to Cart",
                            color = RpInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            if (recipe.steps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Directions", color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                recipe.steps.forEachIndexed { i, step ->
                    Text("${i + 1}. $step", color = fg, fontSize = 13.sp, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (expanded) "Tap to collapse" else "Tap for ingredients and steps",
                color = sub,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            val pillShape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .clip(pillShape)
                    .background(if (actionFilled) RpMustard else Color.Transparent)
                    .border(1.5.dp, if (featured) Color.White else RpInk, pillShape)
                    .clickable { onAction() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    actionLabel,
                    color = if (actionFilled) RpInk else fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private fun matchCount(recipe: Recipe, mine: List<String>): Int =
    mine.count { m -> recipe.ingredients.any { it.contains(m, ignoreCase = true) } }

private fun minutesOf(time: String): Int? {
    val hours = Regex("(\\d+)\\s*(?:hours|hour|hrs|hr|h)\\b", RegexOption.IGNORE_CASE)
        .find(time)?.groupValues?.get(1)?.toIntOrNull()
    val mins = Regex("(\\d+)\\s*(?:minutes|minute|mins|min|m)\\b", RegexOption.IGNORE_CASE)
        .find(time)?.groupValues?.get(1)?.toIntOrNull()
    if (hours != null || mins != null) return (hours ?: 0) * 60 + (mins ?: 0)
    return Regex("\\d+").find(time)?.value?.toIntOrNull()
}

private enum class RpIconKind { Search, Tune, Edit, Bookmark, Check, ArrowRight, Close, Cart }

@Composable
private fun RpIcon(kind: RpIconKind, color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val strokeWidthPx = with(LocalDensity.current) { 2.dp.toPx() }
    Canvas(modifier = modifier.size(size)) {
        val scale = size.toPx() / 24f
        drawContext.transform.scale(scale, scale, pivot = Offset.Zero)
        val stroke = Stroke(width = strokeWidthPx / scale, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (kind) {
            RpIconKind.Search -> {
                drawCircle(color = color, radius = 6.5f, center = Offset(10.5f, 10.5f), style = stroke)
                drawLine(color = color, start = Offset(15.5f, 15.5f), end = Offset(20f, 20f), strokeWidth = stroke.width, cap = stroke.cap)
            }
            RpIconKind.Tune -> {
                listOf(6f to 15f, 12f to 9f, 18f to 16f).forEach { (y, knobX) ->
                    drawLine(color = color, start = Offset(4f, y), end = Offset(20f, y), strokeWidth = stroke.width, cap = stroke.cap)
                    drawCircle(color = RpCream, radius = 2.6f, center = Offset(knobX, y))
                    drawCircle(color = color, radius = 2.6f, center = Offset(knobX, y), style = stroke)
                }
            }
            RpIconKind.Edit -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(4f, 20f)
                    lineTo(4f, 16f)
                    lineTo(15f, 5f)
                    lineTo(19f, 9f)
                    lineTo(8f, 20f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
                drawLine(color = color, start = Offset(12.5f, 7.5f), end = Offset(16.5f, 11.5f), strokeWidth = stroke.width, cap = stroke.cap)
            }
            RpIconKind.Bookmark -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(7f, 4f)
                    lineTo(17f, 4f)
                    lineTo(17f, 20f)
                    lineTo(12f, 16f)
                    lineTo(7f, 20f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.Check -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(5f, 12.5f)
                    lineTo(10f, 17.5f)
                    lineTo(19f, 7f)
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.ArrowRight -> {
                drawLine(color = color, start = Offset(4f, 12f), end = Offset(20f, 12f), strokeWidth = stroke.width, cap = stroke.cap)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(14f, 6f)
                    lineTo(20f, 12f)
                    lineTo(14f, 18f)
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.Close -> {
                drawLine(color = color, start = Offset(6f, 6f), end = Offset(18f, 18f), strokeWidth = stroke.width, cap = stroke.cap)
                drawLine(color = color, start = Offset(18f, 6f), end = Offset(6f, 18f), strokeWidth = stroke.width, cap = stroke.cap)
            }
            RpIconKind.Cart -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(3f, 4f)
                    lineTo(6f, 4f)
                    lineTo(8.5f, 14f)
                    lineTo(18.5f, 14f)
                    lineTo(21f, 7f)
                    lineTo(7f, 7f)
                }
                drawPath(path = path, color = color, style = stroke)
                drawCircle(color = color, radius = 1.8f, center = Offset(9.5f, 18f))
                drawCircle(color = color, radius = 1.8f, center = Offset(17.5f, 18f))
            }
        }
    }
}