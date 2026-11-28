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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import com.example.recipie.ui.theme.RecipieTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/** Daily-quota block is remembered under this id. Bump it to reset a stored block after switching Firebase projects. */
private const val AI_BLOCK_ID = 1

private enum class Screen { Home, Results, Saved, Community, Account }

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
    var blockedUntil by remember { mutableStateOf(store.loadBlockedUntil(AI_BLOCK_ID)) }
    var screen by remember { mutableStateOf(Screen.Home) }
    var savedReturn by remember { mutableStateOf(Screen.Home) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var cuisine by remember { mutableStateOf("Any") }
    var customCuisines by remember { mutableStateOf(store.loadCustomCuisines()) }
    var maxIngredients by remember { mutableStateOf(store.loadMaxIngredients()) }
    var saved by remember { mutableStateOf(store.loadSavedRecipes()) }

    val active = pantry.filter { it.on }.map { it.name }

    // ---- Community (Firestore)
    var community by remember { mutableStateOf<List<SharedRecipe>>(emptyList()) }
    var communityLoading by remember { mutableStateOf(false) }
    var communityError by remember { mutableStateOf<String?>(null) }
    var communitySort by remember { mutableStateOf(CommunityRepo.Sort.NEWEST) }
    var communityJob by remember { mutableStateOf<Job?>(null) }
    var myUid by remember { mutableStateOf<String?>(null) }
    var sharedMap by remember { mutableStateOf(store.loadShared()) }
    var authorName by remember { mutableStateOf(store.loadAuthorName()) }
    var pendingShare by remember { mutableStateOf<Recipe?>(null) }
    var nameInput by remember { mutableStateOf("") }

    // ---- Account (email + password)
    var accountEmail by remember { mutableStateOf(CommunityRepo.email()) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }
    var accountReturn by remember { mutableStateOf(Screen.Home) }
    var shareAfterAuth by remember { mutableStateOf<Recipe?>(null) }

    fun toast(msg: String) = android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()

    fun loadCommunity(sort: CommunityRepo.Sort = communitySort) {
        communityJob?.cancel()
        communityLoading = true
        communityError = null
        communityJob = scope.launch {
            try {
                myUid = CommunityRepo.uid()
                community = CommunityRepo.fetch(sort)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                communityError = CommunityRepo.message(e)
            } finally {
                communityLoading = false
            }
        }
    }

    fun publish(recipe: Recipe, name: String) {
        scope.launch {
            try {
                val id = CommunityRepo.publish(recipe, name)
                sharedMap = sharedMap + (recipe.key to id)
                store.saveShared(sharedMap)
                toast("Shared with the community")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(CommunityRepo.message(e))
            }
        }
    }

    fun shareRecipe(recipe: Recipe) {
        if (accountEmail == null) {
            toast("Sign in to share recipes")
            shareAfterAuth = recipe
            authError = null
            authInfo = null
            accountReturn = screen
            screen = Screen.Account
            return
        }
        if (authorName.isBlank()) {
            nameInput = accountEmail?.substringBefore('@').orEmpty().take(30)
            pendingShare = recipe
        } else {
            publish(recipe, authorName)
        }
    }

    fun unshareById(id: String) {
        scope.launch {
            try {
                CommunityRepo.unpublish(id)
                sharedMap = sharedMap.filterValues { it != id }
                store.saveShared(sharedMap)
                community = community.filterNot { it.id == id }
                toast("Removed from the community")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(CommunityRepo.message(e))
            }
        }
    }

    fun setMaxIngredients(value: Int) {
        val clamped = value.coerceIn(1, 30)
        maxIngredients = clamped
        store.saveMaxIngredients(clamped)
    }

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

    fun removeIngredients(names: Set<String>) = updatePantry(pantry.filterNot { it.name in names })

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

    fun syncMine() {
        scope.launch {
            runCatching {
                val mine = CommunityRepo.fetchMine()
                sharedMap = mine.associate { it.recipe.key to it.id }
                store.saveShared(sharedMap)
            }
        }
    }

    fun submitAuth(email: String, password: String, create: Boolean) {
        if (email.isBlank() || password.isBlank()) {
            authError = "Enter your email and password."
            return
        }
        authBusy = true
        authError = null
        authInfo = null
        scope.launch {
            try {
                if (create) CommunityRepo.register(email, password) else CommunityRepo.signIn(email, password)
                accountEmail = CommunityRepo.email()
                myUid = CommunityRepo.uid()
                syncMine()
                toast(if (create) "Account created" else "Signed in")
                screen = accountReturn
                shareAfterAuth?.let { shareAfterAuth = null; shareRecipe(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authError = CommunityRepo.message(e)
            } finally {
                authBusy = false
            }
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            authError = "Type your email first."
            return
        }
        scope.launch {
            try {
                CommunityRepo.resetPassword(email)
                authError = null
                authInfo = "Password reset email sent. Check your inbox."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authError = CommunityRepo.message(e)
            }
        }
    }

    fun signOut() {
        CommunityRepo.signOut()
        accountEmail = null
        myUid = null
        sharedMap = emptyMap()
        store.saveShared(sharedMap)
        community = emptyList()
        authError = null
        authInfo = null
    }

    fun toggleSave(recipe: Recipe) {
        saved = if (saved.any { it.key == recipe.key }) {
            saved.filterNot { it.key == recipe.key }
        } else {
            listOf(recipe) + saved
        }
        store.saveSavedRecipes(saved)
    }

    fun saveFromCommunity(item: SharedRecipe) {
        val wasSaved = saved.any { it.key == item.recipe.key }
        toggleSave(item.recipe)
        // Count a save once per device per recipe, never for your own recipe.
        if (!wasSaved && item.authorId != myUid && item.id !in store.loadCountedSaves()) {
            store.addCountedSave(item.id)
            community = community.map { if (it.id == item.id) it.copy(saves = it.saves + 1) else it }
            scope.launch { runCatching { CommunityRepo.registerSave(item.id) } }
        }
    }

    LaunchedEffect(Unit) {
        // Signed-in users get their "shared" marks back from the server (also after a reinstall).
        if (CommunityRepo.email() != null) {
            runCatching {
                val mine = CommunityRepo.fetchMine()
                sharedMap = mine.associate { it.recipe.key to it.id }
                store.saveShared(sharedMap)
            }
        }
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
        val sig = (chosenIngredients.sortedBy { it.lowercase(Locale.ROOT) }.joinToString(",") + "|" + chosenCuisine + "|" + maxIngredients)
            .lowercase(Locale.ROOT)

        // Same ingredients + cuisine as the batch we already have: show it, spend no request.
        if (!more && recipes.isNotEmpty() && sig == lastSig) {
            error = null
            screen = Screen.Results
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
        screen = Screen.Results
        val startAt = if (more) recipes.size else 0
        val angles = (0 until RECIPES_PER_REQUEST).map { RECIPE_ANGLES[(startAt + it) % RECIPE_ANGLES.size] }
        val avoidTitles = recipes.map { it.title }
        job = scope.launch {
            try {
                val batch = RecipeAi.generate(chosenIngredients, chosenCuisine, angles, avoidTitles, maxIngredients)
                recipes = recipes + batch.filter { r -> recipes.none { it.key == r.key } }
                lastSig = sig
                store.saveLastBatch(sig, recipes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecipeAi.AiException) {
                if (e.kind == RecipeAi.Kind.DAILY_QUOTA) {
                    blockedUntil = System.currentTimeMillis() + e.retryAfterMs
                    store.saveBlockedUntil(blockedUntil, AI_BLOCK_ID)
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
        screen = Screen.Home
    }

    BackHandler(enabled = screen != Screen.Home) {
        when (screen) {
            Screen.Saved -> screen = savedReturn
            Screen.Account -> {
                shareAfterAuth = null
                screen = accountReturn
            }
            Screen.Community -> {
                communityJob?.cancel()
                communityLoading = false
                screen = Screen.Home
            }
            else -> goHome()
        }
    }

    pendingShare?.let { recipe ->
        AlertDialog(
            onDismissRequest = { pendingShare = null },
            title = { Text("Pick a display name") },
            text = {
                Column {
                    Text("Shown next to recipes you share. You can't change it later from here.", fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    SearchField(nameInput, { nameInput = it.take(30) }, "e.g. Chef Mina")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        authorName = nameInput.trim()
                        store.saveAuthorName(authorName)
                        pendingShare = null
                        publish(recipe, authorName)
                    }
                ) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { pendingShare = null }) { Text("Cancel") } }
        )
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
                sharedKeys = sharedMap.keys,
                onShare = { shareRecipe(it) },
                onUnshare = { r -> sharedMap[r.key]?.let { unshareById(it) } },
                onDelete = { toggleSave(it) },
                onBack = { screen = savedReturn }
            )
            Screen.Account -> AccountScreen(
                email = accountEmail,
                busy = authBusy,
                error = authError,
                info = authInfo,
                onSubmit = { e, p, create -> submitAuth(e, p, create) },
                onReset = { resetPassword(it) },
                onSignOut = { signOut() },
                onBack = {
                    shareAfterAuth = null
                    screen = accountReturn
                }
            )
            Screen.Community -> CommunityScreen(
                items = community,
                myUid = myUid,
                saved = saved,
                pantry = active,
                isLoading = communityLoading,
                error = communityError,
                sort = communitySort,
                onSort = { communitySort = it; loadCommunity(it) },
                onRefresh = { loadCommunity() },
                signedIn = accountEmail != null,
                onAccount = {
                    authError = null
                    authInfo = null
                    accountReturn = Screen.Community
                    screen = Screen.Account
                },
                onSave = { saveFromCommunity(it) },
                onUnshare = { unshareById(it.id) },
                onBack = {
                    communityJob?.cancel()
                    communityLoading = false
                    screen = Screen.Home
                }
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
                saved = saved,
                onOpenSaved = { savedReturn = Screen.Home; screen = Screen.Saved },
                onOpenCommunity = { loadCommunity(); screen = Screen.Community },
                isLoading = isLoading,
                error = error,
                onFind = { generate() },
                onWeb = { searchWeb() }
            )
        }
    }
}
