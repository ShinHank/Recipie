package com.example.recipie

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recipie.ui.theme.Ink
import com.example.recipie.ui.theme.RecipieTheme
import com.example.recipie.ui.theme.SoftStone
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
        enableEdgeToEdge()
        setContent {
            RecipieTheme(dynamicColor = false) {
                RecipeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ingredientInput by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf(listOf<String>()) }
    var recipes by remember { mutableStateOf(listOf<Recipe>()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun generate() {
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
                recipes = result
            } catch (e: Exception) {
                error = e.message?.take(180) ?: "Could not generate recipes."
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Good morning", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("What are we cooking?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SoftStone
                        ) {
                            Text(
                                "Firebase AI",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                fontSize = 11.sp,
                                color = Ink
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    Text("Add your ingredients", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ingredientInput,
                        onValueChange = { ingredientInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Try chicken, rice, tomatoes") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            val parts = ingredientInput.split(',', '\n')
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                            ingredients = (ingredients + parts).distinct()
                            ingredientInput = ""
                        }),
                        trailingIcon = {
                            TextButton(onClick = {
                                val parts = ingredientInput.split(',', '\n')
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                ingredients = (ingredients + parts).distinct()
                                ingredientInput = ""
                            }) { Text("Add") }
                        }
                    )

                    if (ingredients.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ingredients.take(6).forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SoftStone
                                ) {
                                    Text(
                                        text = "$item  ×",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        fontSize = 13.sp,
                                        color = Ink
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { generate() },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (isLoading) "Cooking..." else "Find recipes")
                        }
                        Button(
                            onClick = {
                                val query = ingredients.joinToString("+")
                                if (query.isNotEmpty()) {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=recipes+with+$query"))
                                    )
                                } else {
                                    error = "Add ingredients before searching."
                                }
                            },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) { Text("Web") }
                    }

                    error?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            }

            if (recipes.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Recipe ideas",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(recipes) { recipe ->
                    RecipeCard(recipe)
                }
            }
        }
    }

}

@Composable
fun RecipeCard(recipe: Recipe) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SoftStone),
                    contentAlignment = Alignment.Center
                ) { Text("🍽", fontSize = 24.sp) }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(recipe.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("${recipe.time}  •  ${recipe.difficulty}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Ingredients", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            recipe.ingredients.take(6).forEach { Text("• $it", fontSize = 13.sp) }
            if (recipe.steps.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Directions", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                recipe.steps.take(3).forEachIndexed { index, step ->
                    Text("${index + 1}. $step", fontSize = 13.sp)
                }
            }
        }
    }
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
