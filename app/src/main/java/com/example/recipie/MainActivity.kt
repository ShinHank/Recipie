package com.example.recipie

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.example.recipie.ui.theme.RecipieTheme
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val RpTomato = Color(0xFFD93A1C)
private val RpMustard = Color(0xFFFFC83D)
private val RpMint = Color(0xFFBFE3CB)
private val RpPeach = Color(0xFFFFC2B0)
private val RpCream = Color(0xFFFFF3E6)
private val RpInk = Color(0xFF1E1A17)
private val RpMuted = Color(0xFF6B625A)

data class Recipe(
    val title: String,
    val time: String,
    val difficulty: String,
    val ingredients: List<String>,
    val steps: List<String>
)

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
    var input by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf(listOf<String>()) }
    var recipes by remember { mutableStateOf(listOf<Recipe>()) }
    var showResults by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun addIngredients(raw: String) {
        val parts = raw.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        ingredients = (ingredients + parts).distinctBy { it.lowercase() }
        input = ""
        error = null
    }

    fun generate() {
        if (input.isNotBlank()) addIngredients(input)
        val cleaned = ingredients.filter { it.isNotBlank() }
        if (cleaned.isEmpty()) {
            error = "Add at least one ingredient."
            return
        }
        isLoading = true
        error = null
        scope.launch {
            try {
                val result = fetchRecipes(cleaned)
                recipes = result.sortedByDescending { matchCount(it, cleaned) }
                showResults = true
            } catch (e: Exception) {
                error = e.message?.take(180) ?: "Could not generate recipes."
            } finally {
                isLoading = false
            }
        }
    }

    fun searchWeb() {
        if (input.isNotBlank()) addIngredients(input)
        val query = ingredients.joinToString("+")
        if (query.isNotEmpty()) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=recipes+with+$query"))
            )
        } else {
            error = "Add ingredients before searching."
        }
    }

    BackHandler(enabled = showResults) { showResults = false }

    Box(
        Modifier
            .fillMaxSize()
            .background(RpCream)
            .imePadding()
    ) {
        if (showResults) {
            ResultsScreen(
                recipes = recipes,
                ingredients = ingredients,
                onBack = { showResults = false }
            )
        } else {
            HomeScreen(
                input = input,
                onInputChange = { input = it },
                ingredients = ingredients,
                onAdd = { addIngredients(it) },
                onRemove = { item -> ingredients = ingredients.filter { it != item } },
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
    ingredients: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    isLoading: Boolean,
    error: String?,
    onFind: () -> Unit,
    onWeb: () -> Unit
) {
    val chipColors = listOf(RpMustard, RpMint, RpPeach)
    val suggestions = listOf("eggs", "onion", "pasta", "potato", "garlic", "rice")
        .filter { s -> ingredients.none { it.equals(s, ignoreCase = true) } }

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
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(RpMustard)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("AI chef", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
                    "Add what you have. Get 6 dinner ideas in seconds.",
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
                SectionLabel("IN YOUR KITCHEN")
                Spacer(Modifier.height(12.dp))
                if (ingredients.isEmpty()) {
                    Text(
                        "Nothing yet. Add a few ingredients to begin.",
                        color = RpMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ingredients.forEachIndexed { index, item ->
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(chipColors[index % chipColors.size])
                                    .clickable { onRemove(item) }
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    "$item ×",
                                    color = RpInk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                if (suggestions.isNotEmpty()) {
                    Spacer(Modifier.height(26.dp))
                    SectionLabel("QUICK ADD")
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { s ->
                            val shape = RoundedCornerShape(22.dp)
                            Box(
                                Modifier
                                    .clip(shape)
                                    .border(1.5.dp, RpMuted, shape)
                                    .clickable { onAdd(s) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("+ $s", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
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
private fun ResultsScreen(
    recipes: List<Recipe>,
    ingredients: List<String>,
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
        Row(verticalAlignment = Alignment.CenterVertically) {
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
            Text("recipie", color = RpInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "${recipes.size} ideas for tonight",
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
            RecipeCard(
                recipe = recipe,
                matched = matchCount(recipe, ingredients),
                total = ingredients.size,
                featured = index == 0,
                tileColor = tileColors[index % tileColors.size]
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
    tileColor: Color
) {
    var expanded by remember { mutableStateOf(false) }
    val minutes = minutesOf(recipe.time)
    val fg = if (featured) Color.White else RpInk
    val sub = if (featured) Color.White else RpMuted
    val shape = RoundedCornerShape(if (featured) 28.dp else 24.dp)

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
                    if (featured) "Uses $matched of your $total ingredients · ${recipe.difficulty}"
                    else "${recipe.difficulty} · ${recipe.ingredients.size} ingredients",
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
        Text(
            if (expanded) "Tap to collapse" else "Tap for ingredients and steps",
            color = sub,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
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

private suspend fun fetchRecipes(ingredients: List<String>): List<Recipe> {
    val model = Firebase.ai(
        backend = GenerativeBackend.googleAI()
    ).generativeModel("gemini-3.8-flash")

    val prompt = """
        Create 6 practical recipes using mostly or only these ingredients:
        ${ingredients.joinToString(", ")}.
        Return ONLY valid JSON with this exact shape:
        {"recipes":[{"title":"string","time":"string","difficulty":"Easy|Medium|Hard","ingredients":["string"],"steps":["string"]}]}
    """.trimIndent()

    val response = model.generateContent(prompt)
    val text = response.text ?: throw IllegalStateException("Gemini returned no text")
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    if (start < 0 || end <= start) {
        throw IllegalStateException("Gemini did not return valid recipe JSON")
    }

    val root = JSONObject(text.substring(start, end + 1))
    val array = root.optJSONArray("recipes") ?: JSONArray()
    return buildList {
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val ingredientArray = item.optJSONArray("ingredients") ?: JSONArray()
            val stepArray = item.optJSONArray("steps") ?: JSONArray()
            add(
                Recipe(
                    title = item.optString("title", "Untitled recipe"),
                    time = item.optString("time", "Time not specified"),
                    difficulty = item.optString("difficulty", "Easy"),
                    ingredients = (0 until ingredientArray.length()).map { ingredientArray.optString(it) },
                    steps = (0 until stepArray.length()).map { stepArray.optString(it) }
                )
            )
        }
    }
}
