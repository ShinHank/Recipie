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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.sp
import com.example.recipie.ui.theme.RecipieTheme
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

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

val BASE_CUISINES = listOf(
    "Any", "Chinese", "Japanese", "Italian", "Korean", "Thai",
    "Indian", "Mexican", "French", "Mediterranean", "American"
)
const val RECIPES_PER_BATCH = 2

/**
 * How many recipe prompts may be in flight at once. 1 = strictly one at a time (slowest).
 * 3 finishes the batch roughly 3x faster while still keeping every request small.
 */
const val PARALLEL_REQUESTS = 2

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

    fun saveSavedRecipes(list: List<Recipe>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("saved_recipes", arr.toString()).apply()
    }
}

private enum class Screen { Home, Results, Saved }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) {
                DebugAppCheckProviderFactory.getInstance()
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            }
        )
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
    var recipes by remember { mutableStateOf(listOf<Recipe>()) }
    var screen by remember { mutableStateOf(Screen.Home) }
    var savedReturn by remember { mutableStateOf(Screen.Home) }
    var isLoading by remember { mutableStateOf(false) }
    var batchCount by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var cuisine by remember { mutableStateOf("Any") }
    var customCuisines by remember { mutableStateOf(store.loadCustomCuisines()) }
    var saved by remember { mutableStateOf(store.loadSavedRecipes()) }

    val active = pantry.filter { it.on }.map { it.name }

    fun updatePantry(list: List<PantryItem>) {
        pantry = list
        store.savePantry(list)
    }

    fun addIngredients(raw: String) {
        val parts = raw.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        var list = pantry
        parts.forEach { name ->
            val idx = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
            list = if (idx >= 0) {
                list.mapIndexed { i, item -> if (i == idx) item.copy(on = true) else item }
            } else {
                list + PantryItem(name, on = true)
            }
        }
        if (parts.isNotEmpty()) updatePantry(list)
        input = ""
        error = null
    }

    fun toggleIngredient(name: String) =
        updatePantry(pantry.map { if (it.name == name) it.copy(on = !it.on) else it })

    fun removeIngredient(name: String) = updatePantry(pantry.filterNot { it.name == name })

    fun setAllIngredients(on: Boolean) = updatePantry(pantry.map { it.copy(on = on) })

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
        job?.cancel()
        isLoading = true
        error = null
        if (!more) {
            recipes = emptyList()
            batchCount = 0
        }
        // Go straight to the results screen so progress and any errors are visible.
        screen = Screen.Results
        val chosenCuisine = cuisine
        val startAt = batchCount * RECIPES_PER_BATCH
        batchCount++
        val angles = (0 until RECIPES_PER_BATCH).map { RECIPE_ANGLES[(startAt + it) % RECIPE_ANGLES.size] }
        val avoidTitles = recipes.map { it.title }
        job = scope.launch {
            try {
                val model = createModel()
                val gate = Semaphore(PARALLEL_REQUESTS)
                var failures = 0
                var firstError: String? = null
                // Small prompts. Each recipe appears the moment it's ready.
                coroutineScope {
                    angles.forEach { angle ->
                        launch {
                            gate.withPermit {
                                try {
                                    val recipe = fetchRecipe(model, chosenIngredients, chosenCuisine, angle, avoidTitles)
                                    if (recipes.none { it.key == recipe.key }) recipes = recipes + recipe
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    failures++
                                    if (firstError == null) firstError = e.message?.take(160)
                                }
                            }
                        }
                    }
                }
                if (failures > 0) {
                    error = if (recipes.isEmpty()) {
                        firstError ?: "Could not generate recipes."
                    } else {
                        "$failures of $RECIPES_PER_BATCH couldn't be generated. ${firstError ?: ""}".trim()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message?.take(180) ?: "Could not generate recipes."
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
        screen = Screen.Home
    }

    BackHandler(enabled = screen != Screen.Home) {
        if (screen == Screen.Saved) screen = savedReturn else goHome()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(RpCream)
            .imePadding()
    ) {
        when (screen) {
            Screen.Results -> ResultsScreen(
                recipes = recipes,
                ingredients = active,
                saved = saved,
                isLoading = isLoading,
                error = error,
                onMore = { generate(more = true) },
                onToggleSave = { toggleSave(it) },
                onOpenSaved = { savedReturn = Screen.Results; screen = Screen.Saved },
                onBack = { goHome() }
            )
            Screen.Saved -> SavedScreen(
                saved = saved,
                onDelete = { toggleSave(it) },
                onBack = { screen = savedReturn }
            )
            Screen.Home -> HomeScreen(
                input = input,
                onInputChange = { input = it },
                pantry = pantry,
                onAdd = { addIngredients(it) },
                onToggle = { toggleIngredient(it) },
                onRemove = { removeIngredient(it) },
                onSetAll = { setAllIngredients(it) },
                cuisine = cuisine,
                onCuisine = { cuisine = it },
                customCuisines = customCuisines,
                onAddCuisine = { addCustomCuisine(it) },
                onRemoveCuisine = { removeCustomCuisine(it) },
                saved = saved,
                onOpenSaved = { savedReturn = Screen.Home; screen = Screen.Saved },
                isLoading = isLoading,
                error = error,
                onFind = { generate() },
                onWeb = { searchWeb() }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeScreen(
    input: String,
    onInputChange: (String) -> Unit,
    pantry: List<PantryItem>,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    onSetAll: (Boolean) -> Unit,
    cuisine: String,
    onCuisine: (String) -> Unit,
    customCuisines: List<String>,
    onAddCuisine: (String) -> Unit,
    onRemoveCuisine: (String) -> Unit,
    saved: List<Recipe>,
    onOpenSaved: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onFind: () -> Unit,
    onWeb: () -> Unit
) {
    var pantryQuery by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }
    val chipColors = listOf(RpMustard, RpMint, RpPeach)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 200.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(RpTomato, RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 56.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("recipie", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .clickable { onOpenSaved() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Saved (${saved.size})", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(RpMustard)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("AI chef", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    "What's in your fridge?",
                    color = Color.White,
                    fontSize = 46.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.5).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Add what you have and let the AI chef cook up tonight's dinner.",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // The input bar overlaps the bottom edge of the hero block.
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val pull = 34.dp.roundToPx()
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
                                fontWeight = FontWeight.Medium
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
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                SavedCard(saved, onOpenSaved)
                Spacer(Modifier.height(26.dp))

                // ---- IN YOUR KITCHEN: permanent pantry with on/off toggles
                SectionLabel("IN YOUR KITCHEN")
                if (pantry.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SmallPill("Search", filled = showSearch) {
                            showSearch = !showSearch
                            if (!showSearch) pantryQuery = ""
                        }
                        Spacer(Modifier.width(6.dp))
                        if (!editMode) {
                            SmallPill("All") { onSetAll(true) }
                            Spacer(Modifier.width(6.dp))
                            SmallPill("None") { onSetAll(false) }
                            Spacer(Modifier.width(6.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        SmallPill(if (editMode) "Done" else "Edit", filled = editMode) { editMode = !editMode }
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
                                val bg = when {
                                    editMode -> Color.White
                                    item.on -> chipColors[index % chipColors.size]
                                    else -> RpOff
                                }
                                val borderColor = when {
                                    editMode -> RpTomato
                                    item.on -> RpInk
                                    else -> RpOffBorder
                                }
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .clickable { if (editMode) onRemove(item.name) else onToggle(item.name) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        when {
                                            editMode -> "${item.name}  🗑"
                                            item.on -> "✓ ${item.name}"
                                            else -> item.name
                                        },
                                        color = if (item.on || editMode) RpInk else RpOffText,
                                        fontSize = 14.sp,
                                        fontWeight = if (item.on || editMode) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // ---- CUISINE (built-in + your own)
                Spacer(Modifier.height(26.dp))
                SectionLabel("CUISINE")
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BASE_CUISINES.forEach { c -> CuisineChip(c, c == cuisine, { onCuisine(c) }) }
                    customCuisines.forEach { c ->
                        CuisineChip(c, c == cuisine, { onCuisine(c) }, onRemove = { onRemoveCuisine(c) })
                    }
                    val addShape = RoundedCornerShape(22.dp)
                    Box(
                        Modifier
                            .clip(addShape)
                            .background(if (showCustom) RpMustard else Color.Transparent)
                            .border(1.5.dp, RpInk, addShape)
                            .clickable { showCustom = !showCustom }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("+ Your own", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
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
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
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
                    .height(64.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(RpInk)
                    .clickable(enabled = !isLoading) { onFind() }
                    .padding(start = 28.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (isLoading) "Cooking..." else "Find recipes",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
                        Text("→", color = RpInk, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Text(
                "or search the web instead",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onWeb() }
                    .padding(top = 12.dp, bottom = 4.dp)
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
private fun SmallPill(label: String, filled: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (filled) RpInk else Color.Transparent)
            .border(1.5.dp, RpInk, shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            color = if (filled) Color.White else RpInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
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
            Text(
                "×",
                color = if (selected) Color.White else RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clickable { onRemove() }
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            )
        }
    }
}

/** Prominent entry point to saved recipes, shown at the top of the home screen. */
@Composable
private fun SavedCard(saved: List<Recipe>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RpMint)
            .border(2.dp, RpInk, shape)
            .clickable { onClick() }
            .padding(start = 18.dp, top = 14.dp, bottom = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Saved recipes", color = RpInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(2.dp))
            Text(
                if (saved.isEmpty()) "Save recipes you love and they'll live here."
                else "${saved.size} saved · latest: ${saved.first().title}",
                color = RpInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(RpInk),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (saved.isEmpty()) "→" else "${saved.size}",
                color = Color.White,
                fontSize = if (saved.isEmpty()) 22.sp else 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun ScreenHeader(onBack: () -> Unit, savedCount: Int? = null, onOpenSaved: () -> Unit = {}) {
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
        Text(
            "recipie",
            color = RpInk,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
        )
        if (savedCount != null) {
            val shape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .clip(shape)
                    .background(RpMint)
                    .border(2.dp, RpInk, shape)
                    .clickable { onOpenSaved() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Saved ($savedCount)", color = RpInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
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
            Text(
                "×",
                color = RpMuted,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clickable { onChange("") }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ResultsScreen(
    recipes: List<Recipe>,
    ingredients: List<String>,
    saved: List<Recipe>,
    isLoading: Boolean,
    error: String?,
    onMore: () -> Unit,
    onToggleSave: (Recipe) -> Unit,
    onOpenSaved: () -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack, savedCount = saved.size, onOpenSaved = onOpenSaved)
        Spacer(Modifier.height(22.dp))
        Text(
            if (recipes.isEmpty()) "Cooking..." else "Ideas for tonight",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            ingredients.joinToString(", "),
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        recipes.forEachIndexed { index, recipe ->
            val isSaved = saved.any { it.key == recipe.key }
            RecipeCard(
                recipe = recipe,
                matched = matchCount(recipe, ingredients),
                total = ingredients.size,
                featured = index == 0,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = if (isSaved) "Saved ✓" else "Save",
                actionFilled = isSaved,
                onAction = { onToggleSave(recipe) }
            )
        }
        if (isLoading) {
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = RpInk)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Cooking...",
                    color = RpMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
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
                if (isLoading) "Cooking..." else "Generate more",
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
    onDelete: (Recipe) -> Unit,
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
                matched = 0,
                total = 0,
                featured = false,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = "Delete",
                actionFilled = false,
                onAction = { pendingDelete = recipe }
            )
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: Recipe,
    matched: Int,
    total: Int,
    featured: Boolean,
    tileColor: Color,
    actionLabel: String,
    actionFilled: Boolean,
    onAction: () -> Unit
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
            recipe.ingredients.forEach { Text("• $it", color = fg, fontSize = 13.sp) }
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

private fun createModel() = Firebase.ai(
    backend = GenerativeBackend.googleAI()
).generativeModel("gemini-3.8-flash")

/**
 * Asks for ONE short recipe per call so each response is small and fast.
 * [angle] gives each of the 6 prompts a different flavour so they don't need to see each other.
 */
private suspend fun fetchRecipe(
    model: com.google.firebase.ai.GenerativeModel,
    ingredients: List<String>,
    cuisine: String,
    angle: String,
    avoidTitles: List<String> = emptyList()
): Recipe {
    val cuisineLine = if (cuisine == "Any") "" else "The recipe must be authentic $cuisine cuisine.\n"
    val avoidLine = if (avoidTitles.isEmpty()) "" else "Do NOT repeat these recipes: ${avoidTitles.joinToString("; ")}.\n"
    val prompt = """
        Create 1 practical recipe using mostly or only these ingredients (basic staples like salt, oil and water are fine):
        ${ingredients.joinToString(", ")}.
        Make it $angle.
        ${cuisineLine}${avoidLine}Keep it SHORT: at most 8 ingredient lines and at most 5 steps, each step one brief sentence.
        Return ONLY valid JSON with this exact shape:
        {"title":"string","time":"string","difficulty":"Easy|Medium|Hard","ingredients":["string"],"steps":["string"]}
    """.trimIndent()

    val response = model.generateContent(prompt)
    val text = response.text ?: throw IllegalStateException("Gemini returned no text")
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    if (start < 0 || end <= start) {
        throw IllegalStateException("Gemini did not return valid recipe JSON")
    }
    return Recipe.fromJson(JSONObject(text.substring(start, end + 1))).copy(cuisine = cuisine)
}