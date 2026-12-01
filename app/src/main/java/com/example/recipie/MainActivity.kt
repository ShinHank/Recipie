package com.example.recipie

import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.font.FontWeight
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
import com.google.firebase.Firebase

private const val AI_BLOCK_ID = 1

private enum class Screen { Home, Results, Saved, Cart, Community, Account }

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    remember { NetworkMonitor.start(context) }
    val online by NetworkMonitor.online.collectAsState()
    var input by remember { mutableStateOf("") }
    var pantry by remember { mutableStateOf(store.loadPantry()) }
    val lastBatch = remember { store.loadLastBatch() }
    var recipes by remember { mutableStateOf(lastBatch.second) }
    var lastSig by remember { mutableStateOf(lastBatch.first) }
    var blockedUntil by remember { mutableStateOf(store.loadBlockedUntil(AI_BLOCK_ID)) }
    var screenStack by remember { mutableStateOf(listOf(Screen.Home)) }
    val screen = screenStack.last()
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var retryRequest by remember { mutableStateOf<(() -> Unit)?>(null) }
    var resumeOnReconnect by remember { mutableStateOf(false) }
    var autoResumes by remember { mutableStateOf(0) }
    var cuisine by remember { mutableStateOf("Any") }
    var dishName by remember { mutableStateOf<String?>(null) }
    var customCuisines by remember { mutableStateOf(store.loadCustomCuisines()) }
    var maxIngredients by remember { mutableStateOf(store.loadMaxIngredients()) }
    var saved by remember { mutableStateOf(store.loadSavedRecipes()) }
    var cookbooks by remember { mutableStateOf(store.loadCookbooks()) }
    var selectedTastes by remember { mutableStateOf(store.loadTastes()) }
    var customTastes by remember { mutableStateOf(store.loadCustomTastes()) }
    var difficulty by remember { mutableStateOf(store.loadDifficulty()) }
    var maxMinutes by remember { mutableStateOf(store.loadMaxMinutes()) }
    var dietaryRestrictions by remember { mutableStateOf(store.loadRestrictions()) }
    var cart by remember { mutableStateOf(store.loadCart()) }

    val active = pantry.filter { it.on }.map { it.name }
    val activeRestrictions = dietaryRestrictions.filter { it.on }.map { it.name }

    var community by remember { mutableStateOf<List<SharedRecipe>>(emptyList()) }
    var sharedCookbooks by remember { mutableStateOf<List<SharedCookbook>>(emptyList()) }
    var communityLoading by remember { mutableStateOf(false) }
    var communityError by remember { mutableStateOf<String?>(null) }
    var communitySort by remember { mutableStateOf(CommunityRepo.Sort.NEWEST) }
    var communityJob by remember { mutableStateOf<Job?>(null) }
    var communityRetryPending by remember { mutableStateOf(false) }
    var communityAutoRetries by remember { mutableStateOf(0) }
    var myUid by remember { mutableStateOf<String?>(null) }
    var sharedMap by remember { mutableStateOf(store.loadShared()) }
    var communityKeys by remember { mutableStateOf(store.loadCommunityKeys()) }
    var authorName by remember { mutableStateOf(store.loadAuthorName()) }
    var pendingShare by remember { mutableStateOf<Recipe?>(null) }
    var nameInput by remember { mutableStateOf("") }

    var accountEmail by remember { mutableStateOf(CommunityRepo.email()) }
    var accountName by remember { mutableStateOf(CommunityRepo.username()) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }
    var shareAfterAuth by remember { mutableStateOf<Recipe?>(null) }

    fun navigateTo(next: Screen) {
        if (screenStack.last() != next) screenStack = screenStack + next
    }

    fun popBack() {
        if (screenStack.size <= 1) return
        when (screenStack.last()) {
            Screen.Results -> {
                job?.cancel()
                isLoading = false
            }
            Screen.Community -> {
                communityJob?.cancel()
                communityLoading = false
            }
            Screen.Account -> shareAfterAuth = null
            else -> Unit
        }
        screenStack = screenStack.dropLast(1)
    }

    fun toast(msg: String) = android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()

    fun loadCommunity(sort: CommunityRepo.Sort = communitySort, auto: Boolean = false) {
        communityJob?.cancel()
        if (!auto) communityAutoRetries = 0
        communityRetryPending = false
        communityLoading = true
        communityError = null
        val dropsBefore = NetworkMonitor.dropCount
        communityJob = scope.launch {
            try {
                myUid = CommunityRepo.uid()
                community = CommunityRepo.fetch(sort)
                sharedCookbooks = CommunityRepo.fetchCookbooks(sort)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (CommunityRepo.isNetworkError(e) || NetworkMonitor.dropCount != dropsBefore) {
                    communityError = "No connection. It will reload by itself when you're back online."
                    communityRetryPending = true
                } else {
                    communityError = CommunityRepo.message(e)
                }
            } finally {
                communityLoading = false
            }
        }
    }

    fun openTab(tab: NavTab) {
        val target = when (tab) {
            NavTab.Home -> Screen.Home
            NavTab.Community -> Screen.Community
            NavTab.Saved -> Screen.Saved
            NavTab.Cart -> Screen.Cart
        }
        if (screenStack.last() == target) return
        when (screenStack.last()) {
            Screen.Results -> { job?.cancel(); isLoading = false }
            Screen.Community -> { communityJob?.cancel(); communityLoading = false }
            else -> Unit
        }
        screenStack = if (target == Screen.Home) listOf(Screen.Home) else listOf(Screen.Home, target)
        if (target == Screen.Community) loadCommunity()
    }

    fun openAccount() {
        authError = null
        authInfo = null
        navigateTo(Screen.Account)
    }

    fun updateCommunityKeys(keys: Set<String>) {
        communityKeys = keys
        store.saveCommunityKeys(keys)
    }

    fun publish(recipe: Recipe, name: String) {
        scope.launch {
            try {
                val uid = CommunityRepo.uid()
                val live = runCatching { CommunityRepo.fetch(CommunityRepo.Sort.NEWEST) }.getOrDefault(community)
                if (live.any { it.recipe.key == recipe.key && it.authorId != uid }) {
                    toast("This recipe is already in the community")
                    return@launch
                }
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
        if (recipe.key in communityKeys) {
            toast("This recipe came from the community, so it can't be shared again")
            return
        }
        if (accountEmail == null) {
            toast("Sign in to share recipes")
            shareAfterAuth = recipe
            authError = null
            authInfo = null
            navigateTo(Screen.Account)
            return
        }
        val name = accountName ?: authorName.ifBlank { null }
        if (name == null) {
            nameInput = accountEmail?.substringBefore('@').orEmpty().take(30)
            pendingShare = recipe
        } else {
            publish(recipe, name)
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

    fun unshareCookbookById(id: String) {
        scope.launch {
            try {
                CommunityRepo.unpublishCookbook(id)
                sharedCookbooks = sharedCookbooks.filterNot { it.id == id }
                toast("Cookbook removed from the community")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(CommunityRepo.message(e))
            }
        }
    }

    fun saveCookbooksState(list: List<Cookbook>) {
        cookbooks = list
        store.saveCookbooks(list)
    }

    fun createCookbook(name: String, description: String = "", initialRecipeKeys: List<String> = emptyList()) {
        val newCb = Cookbook(
            name = name.trim(),
            description = description.trim(),
            recipeKeys = initialRecipeKeys.distinct()
        )
        saveCookbooksState(listOf(newCb) + cookbooks)
        toast("Created cookbook \"${newCb.name}\"")
    }

    fun updateCookbook(updated: Cookbook) {
        saveCookbooksState(cookbooks.map { if (it.id == updated.id) updated else it })
    }

    fun deleteCookbook(id: String) {
        saveCookbooksState(cookbooks.filterNot { it.id == id })
        toast("Deleted cookbook")
    }

    fun toggleRecipeInCookbook(cookbookId: String, recipeKey: String) {
        val target = cookbooks.firstOrNull { it.id == cookbookId } ?: return
        val newKeys = if (recipeKey in target.recipeKeys) {
            target.recipeKeys.filterNot { it == recipeKey }
        } else {
            target.recipeKeys + recipeKey
        }
        updateCookbook(target.copy(recipeKeys = newKeys))
    }

    fun shareCookbook(cookbook: Cookbook) {
        if (accountEmail == null) {
            toast("Sign in to share cookbooks")
            authError = null
            authInfo = null
            navigateTo(Screen.Account)
            return
        }
        val name = accountName ?: authorName.ifBlank { null } ?: accountEmail?.substringBefore('@') ?: "Cook"
        val recipesInCookbook = saved.filter { it.key in cookbook.recipeKeys }
        if (recipesInCookbook.isEmpty()) {
            toast("Cookbook has no recipes to share")
            return
        }
        if (cookbook.fromCommunity) {
            toast("This cookbook came from the community, so it can't be shared again")
            return
        }
        if (recipesInCookbook.any { it.key in communityKeys }) {
            toast("This cookbook has recipes from the community, so it can't be shared")
            return
        }
        scope.launch {
            try {
                val uid = CommunityRepo.uid()
                val keys = recipesInCookbook.map { it.key }.toSet()
                val live = runCatching { CommunityRepo.fetchCookbooks(CommunityRepo.Sort.NEWEST) }.getOrDefault(sharedCookbooks)
                if (live.any { it.authorId != uid && it.recipes.map { r -> r.key }.toSet() == keys }) {
                    toast("A cookbook with these recipes is already in the community")
                    return@launch
                }
                CommunityRepo.publishCookbook(cookbook, recipesInCookbook, name)
                toast("Shared cookbook \"${cookbook.name}\" with community!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(CommunityRepo.message(e))
            }
        }
    }

    fun importSharedCookbook(sharedCb: SharedCookbook) {
        val keys = sharedCb.recipes.map { it.key }.toSet()
        if (cookbooks.any { it.name == sharedCb.name && it.recipeKeys.toSet() == keys }) {
            toast("You already saved \"${sharedCb.name}\"")
            return
        }
        var newSaved = saved
        var newKeys = communityKeys
        sharedCb.recipes.forEach { r ->
            if (newSaved.none { it.key == r.key }) {
                newSaved = listOf(r) + newSaved
                if (sharedCb.authorId != myUid) newKeys = newKeys + r.key
            }
        }
        saved = newSaved
        store.saveSavedRecipes(saved)
        updateCommunityKeys(newKeys)

        val cb = Cookbook(
            name = sharedCb.name,
            description = sharedCb.description,
            recipeKeys = sharedCb.recipes.map { it.key },
            fromCommunity = sharedCb.authorId != myUid
        )
        saveCookbooksState(listOf(cb) + cookbooks)
        scope.launch { runCatching { CommunityRepo.registerCookbookSave(sharedCb.id) } }
        toast("Imported \"${sharedCb.name}\" to your cookbooks!")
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

    fun movePantry(from: Int, to: Int) {
        if (from !in pantry.indices || to !in pantry.indices || from == to) return
        val list = pantry.toMutableList()
        val item = list.removeAt(from)
        list.add(to, item)
        updatePantry(list)
    }

    fun updateCart(list: List<CartItem>) {
        cart = list
        store.saveCart(list)
    }

    fun addToCart(recipe: Recipe) {
        val missing = recipe.ingredients.filterNot { isIngredientAvailable(it, active) || isRestricted(it, activeRestrictions) }
        if (missing.isEmpty()) {
            toast("All ingredients for \"${recipe.title}\" are already available!")
            return
        }
        var newCart = cart
        var addedCount = 0
        missing.forEach { raw ->
            val item = simpleCartName(raw)
            val existingIdx = newCart.indexOfFirst { it.name.equals(item, ignoreCase = true) }
            if (existingIdx < 0) {
                newCart = newCart + CartItem(name = item, bought = false, recipeTitle = recipe.title)
                addedCount++
            }
        }
        updateCart(newCart)
        toast("Added $addedCount missing ${if (addedCount == 1) "ingredient" else "ingredients"} to Cart")
    }

    fun toggleCartItemBought(item: CartItem) {
        val nowBought = !item.bought
        val updatedCart = cart.map { if (it.name == item.name && it.recipeTitle == item.recipeTitle) it.copy(bought = nowBought) else it }
        updateCart(updatedCart)

        if (nowBought) {
            addIngredients(item.name)
        }
    }

    fun setAllCartBought(bought: Boolean) {
        val newlyBought = if (bought) cart.filter { !it.bought }.map { it.name } else emptyList()
        updateCart(cart.map { it.copy(bought = bought) })
        // Same as ticking items one by one: newly bought items go into the Home pantry.
        newlyBought.forEach { addIngredients(it) }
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

    fun setDifficulty(diff: String) {
        difficulty = diff
        store.saveDifficulty(diff)
    }

    fun setMaxMinutes(minutes: Int?) {
        maxMinutes = minutes
        store.saveMaxMinutes(minutes)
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

    fun addCustomTaste(raw: String) {
        val parts = raw.split(',', '\n').map { it.trim().replaceFirstChar { c -> c.uppercase() } }.filter { it.isNotEmpty() }
        var custom = customTastes
        var selected = selectedTastes
        parts.forEach { name ->
            val existing = (TASTE_OPTIONS + custom).firstOrNull { it.equals(name, ignoreCase = true) }
            val finalName = existing ?: name
            if (existing == null) custom = custom + name
            if (finalName !in selected) selected = selected + finalName
        }
        customTastes = custom
        selectedTastes = selected
        store.saveCustomTastes(custom)
        store.saveTastes(selected)
    }

    fun removeCustomTaste(name: String) {
        customTastes = customTastes.filterNot { it == name }
        selectedTastes = selectedTastes.filterNot { it == name }
        store.saveCustomTastes(customTastes)
        store.saveTastes(selectedTastes)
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

    fun syncMine() {
        scope.launch {
            runCatching {
                val mine = CommunityRepo.fetchMine()
                sharedMap = mine.associate { it.recipe.key to it.id }
                store.saveShared(sharedMap)
            }
        }
    }

    fun afterSignIn(message: String) {
        accountEmail = CommunityRepo.email()
        accountName = CommunityRepo.username()
        accountName?.let { authorName = it; store.saveAuthorName(it) }
        toast(message)
        val pending = shareAfterAuth
        if (screenStack.last() == Screen.Account) popBack()
        shareAfterAuth = null
        pending?.let { shareRecipe(it) }
    }

    fun googleSignIn() {
        authBusy = true
        authError = null
        authInfo = null
        scope.launch {
            try {
                val g = requestGoogleAccount(context)
                CommunityRepo.signInWithGoogle(g.idToken, g.displayName)
                myUid = CommunityRepo.uid()
                syncMine()
                afterSignIn("Signed in with Google")
            } catch (e: GoogleSignInCancelled) {
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authError = CommunityRepo.message(e)
            } finally {
                authBusy = false
            }
        }
    }

    fun saveUsername(name: String) {
        val clean = name.trim()
        if (clean.length < 2) {
            authError = "Username must be at least 2 characters."
            return
        }
        scope.launch {
            try {
                CommunityRepo.setUsername(clean)
                accountName = clean
                authorName = clean
                store.saveAuthorName(clean)
                authError = null
                authInfo = "Username saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authError = CommunityRepo.message(e)
            }
        }
    }

    fun submitAuth(email: String, password: String, create: Boolean, username: String) {
        if (email.isBlank() || password.isBlank()) {
            authError = "Enter your email and password."
            return
        }
        if (create && username.trim().length < 2) {
            authError = "Pick a username (at least 2 characters)."
            return
        }
        authBusy = true
        authError = null
        authInfo = null
        scope.launch {
            try {
                if (create) CommunityRepo.register(email, password, username.trim()) else CommunityRepo.signIn(email, password)
                myUid = CommunityRepo.uid()
                syncMine()
                afterSignIn(if (create) "Account created" else "Signed in")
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
        accountName = null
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
        if (saved.none { it.key == recipe.key } && recipe.key in communityKeys) updateCommunityKeys(communityKeys - recipe.key)
    }

    fun editSaved(old: Recipe, new: Recipe) {
        saved = saved.mapNotNull { r ->
            when {
                r.key == old.key -> new
                r.key == new.key -> null
                else -> r
            }
        }
        store.saveSavedRecipes(saved)
        if (old.key != new.key && old.key in communityKeys) updateCommunityKeys(communityKeys - old.key + new.key)
        if (old.key != new.key) {
            sharedMap[old.key]?.let { id ->
                sharedMap = sharedMap - old.key + (new.key to id)
                store.saveShared(sharedMap)
            }
        }
    }

    fun saveFromCommunity(item: SharedRecipe) {
        val wasSaved = saved.any { it.key == item.recipe.key }
        toggleSave(item.recipe)
        if (!wasSaved && item.authorId != myUid) updateCommunityKeys(communityKeys + item.recipe.key)
        if (!wasSaved && item.authorId != myUid && item.id !in store.loadCountedSaves()) {
            store.addCountedSave(item.id)
            community = community.map { if (it.id == item.id) it.copy(saves = it.saves + 1) else it }
            scope.launch { runCatching { CommunityRepo.registerSave(item.id) } }
        }
    }

    LaunchedEffect(communityRetryPending, screen) {
        if (!communityRetryPending || screen != Screen.Community) return@LaunchedEffect
        if (communityAutoRetries >= 5) {
            communityRetryPending = false
            return@LaunchedEffect
        }
        if (!NetworkMonitor.isOnline()) NetworkMonitor.awaitOnline(Long.MAX_VALUE) else kotlinx.coroutines.delay(3_000)
        communityAutoRetries++
        loadCommunity(auto = true)
    }

    LaunchedEffect(Unit) {
        if (CommunityRepo.email() != null) {
            runCatching {
                val mine = CommunityRepo.fetchMine()
                sharedMap = mine.associate { it.recipe.key to it.id }
                store.saveShared(sharedMap)
            }
        }
    }

    fun cookDish(dish: String, more: Boolean = false) {
        val name = dish.trim()
        if (name.length < 2) {
            error = "Type the dish you want to cook."
            return
        }
        val restrSig = activeRestrictions.sorted().joinToString(",")
        val sig = "dish|${name.lowercase(Locale.ROOT)}|${restrSig.lowercase(Locale.ROOT)}"
        if (!more && recipes.isNotEmpty() && sig == lastSig) {
            dishName = name
            error = null
            navigateTo(Screen.Results)
            return
        }
        if (blockedUntil > System.currentTimeMillis()) {
            error = "Free daily AI limit reached. It resets around ${RecipeAi.clock(blockedUntil)}. " +
                    "Saved recipes still work."
            return
        }
        retryRequest = { cookDish(dish, more) }
        resumeOnReconnect = false
        job?.cancel()
        isLoading = true
        error = null
        if (!more || dishName?.equals(name, ignoreCase = true) != true) recipes = emptyList()
        dishName = name
        screenStack = listOf(Screen.Home, Screen.Results)
        val avoidTitles = recipes.map { it.title }
        job = scope.launch {
            try {
                val batch = RecipeAi.generateDish(name, avoidTitles, activeRestrictions, (BASE_CUISINES + customCuisines).filter { it != "Any" })
                recipes = recipes + batch.filter { r -> recipes.none { it.key == r.key } }
                lastSig = sig
                autoResumes = 0
                store.saveLastBatch(sig, recipes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecipeAi.AiException) {
                if (e.kind == RecipeAi.Kind.DAILY_QUOTA) {
                    blockedUntil = System.currentTimeMillis() + e.retryAfterMs
                    store.saveBlockedUntil(blockedUntil, AI_BLOCK_ID)
                }
                if (e.kind == RecipeAi.Kind.NETWORK) resumeOnReconnect = true
                error = if (e.kind == RecipeAi.Kind.BAD_RESPONSE) "Couldn't make a recipe for \"$name\". Check the spelling or try another dish."
                else RecipeAi.userMessage(e)
            } catch (e: Exception) {
                error = e.message?.take(120) ?: "Could not generate a recipe."
            } finally {
                isLoading = false
            }
        }
    }

    fun generate(more: Boolean = false) {
        if (!more) dishName = null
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
        val sig = (chosenIngredients.sortedBy { it.lowercase(Locale.ROOT) }.joinToString(",") + "|" + chosenCuisine + "|" + maxIngredients + "|" + difficulty + "|" + (maxMinutes ?: 0) + "|" + tastesSig + "|" + restrSig)
            .lowercase(Locale.ROOT)

        if (!more && recipes.isNotEmpty() && sig == lastSig) {
            error = null
            navigateTo(Screen.Results)
            return
        }
        if (blockedUntil > System.currentTimeMillis()) {
            error = "Free daily AI limit reached. It resets around ${RecipeAi.clock(blockedUntil)}. " +
                    "Saved recipes still work."
            return
        }

        retryRequest = { generate(more) }
        resumeOnReconnect = false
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
                val batch = RecipeAi.generate(chosenIngredients, chosenCuisine, angles, avoidTitles, maxIngredients, selectedTastes, difficulty, activeRestrictions, maxMinutes)
                recipes = recipes + batch.filter { r -> recipes.none { it.key == r.key } }
                lastSig = sig
                autoResumes = 0
                store.saveLastBatch(sig, recipes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecipeAi.AiException) {
                if (e.kind == RecipeAi.Kind.DAILY_QUOTA) {
                    blockedUntil = System.currentTimeMillis() + e.retryAfterMs
                    store.saveBlockedUntil(blockedUntil, AI_BLOCK_ID)
                }
                if (e.kind == RecipeAi.Kind.NETWORK) resumeOnReconnect = true
                error = RecipeAi.userMessage(e)
            } catch (e: Exception) {
                error = e.message?.take(120) ?: "Could not generate recipes."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(online) {
        if (!online) {
            autoResumes = 0
            if (screen == Screen.Results && (isLoading || (error != null && recipes.isEmpty()))) resumeOnReconnect = true
        }
    }

    // Retries the last recipe request once the connection (wifi or cellular) is back.
    LaunchedEffect(resumeOnReconnect, screen) {
        if (!resumeOnReconnect || screen != Screen.Results) return@LaunchedEffect
        if (autoResumes >= 5) {
            resumeOnReconnect = false
            return@LaunchedEffect
        }
        while (true) {
            while (!NetworkMonitor.isOnline()) kotlinx.coroutines.delay(1_000)
            kotlinx.coroutines.delay(1_500)
            if (NetworkMonitor.isOnline()) break
        }
        resumeOnReconnect = false
        autoResumes++
        retryRequest?.invoke()
    }

    BackHandler(enabled = screenStack.size > 1) {
        popBack()
    }

    pendingShare?.let { recipe ->
        AlertDialog(
            containerColor = RpDialogContainer,
            shape = RpDialogShape,
            titleContentColor = RpInk,
            textContentColor = RpInk,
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
                        scope.launch { runCatching { CommunityRepo.setUsername(authorName) } }
                        accountName = authorName
                        pendingShare = null
                        publish(recipe, authorName)
                    }
                ) { Text("Share", color = RpInk, fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = { TextButton(onClick = { pendingShare = null }) { Text("Cancel", color = RpMuted) } }
        )
    }

    var showTutorial by remember { mutableStateOf(false) }

    val isTabScreen = screen in listOf(Screen.Home, Screen.Community, Screen.Saved, Screen.Cart) && !WindowInsets.isImeVisible
    var navVisible by remember(screen) { mutableStateOf(screen != Screen.Home) }
    val showNav = isTabScreen && navVisible
    val navProgress by androidx.compose.animation.core.animateFloatAsState(if (showNav) 1f else 0f, label = "nav")
    val navScrollConnection = remember(screen) {
        val scrolled = floatArrayOf(0f)
        val topSlop = 8f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 6f) navVisible = true
                else if (available.y < -6f && scrolled[0] > topSlop) navVisible = false
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val before = scrolled[0]
                scrolled[0] = (before - consumed.y).coerceAtLeast(0f)
                if (available.y > 0f) scrolled[0] = 0f
                if (scrolled[0] <= topSlop && (screen != Screen.Home || before > topSlop)) navVisible = true
                return Offset.Zero
            }
        }
    }
    val tabAccent = when (screen) {
        Screen.Saved -> RpMint
        Screen.Cart -> RpPeach
        else -> RpMustard
    }
    CompositionLocalProvider(
        LocalOpenTutorial provides { showTutorial = true },
        LocalTabAccent provides tabAccent,
        LocalRestrictions provides activeRestrictions
    ) {
    if (showTutorial) TutorialDialog(
        current = when (screen) {
            Screen.Community -> NavTab.Community
            Screen.Saved -> NavTab.Saved
            Screen.Cart -> NavTab.Cart
            else -> NavTab.Home
        }
    ) { showTutorial = false }
    Column(
        Modifier
            .fillMaxSize()
            .background(RpCream)
            .imePadding()
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (isTabScreen) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)
                .then(if (isTabScreen) Modifier.nestedScroll(navScrollConnection) else Modifier)
        ) {
        when (screen) {
            Screen.Cart -> CartScreen(
                cart = cart,
                onToggleBought = { toggleCartItemBought(it) },
                onRemoveItem = { removeCartItem(it) },
                onClearBought = { clearBoughtCartItems() },
                onSetAllBought = { bought -> setAllCartBought(bought) },
                onAddItem = { name -> updateCart(cart + CartItem(name = name, bought = false, recipeTitle = "Custom")) },
                signedIn = accountEmail != null,
                accountName = accountName,
                onOpenAccount = { openAccount() },
                onBack = { popBack() }
            )
            Screen.Results -> ResultsScreen(
                recipes = recipes,
                ingredients = active,
                saved = saved,
                cartCount = cart.count { !it.bought },
                isLoading = isLoading,
                offline = !online,
                error = error,
                dishName = dishName,
                onMore = { dishName?.let { cookDish(it, more = true) } ?: generate(more = true) },
                onToggleSave = { toggleSave(it) },
                onAddToCart = { addToCart(it) },
                onOpenSaved = { navigateTo(Screen.Saved) },
                onOpenCart = { navigateTo(Screen.Cart) },
                onBack = { popBack() }
            )
            Screen.Saved -> SavedScreen(
                saved = saved,
                cookbooks = cookbooks,
                activeKitchen = active,
                onAddToCart = { addToCart(it) },
                sharedKeys = sharedMap.keys,
                communityKeys = communityKeys,
                onShare = { shareRecipe(it) },
                onUnshare = { r -> sharedMap[r.key]?.let { unshareById(it) } },
                onDelete = { toggleSave(it) },
                onEdit = { old, new -> editSaved(old, new) },
                onCreateCookbook = { name, desc, keys -> createCookbook(name, desc, keys) },
                onUpdateCookbook = { updateCookbook(it) },
                onDeleteCookbook = { deleteCookbook(it) },
                onShareCookbook = { shareCookbook(it) },
                onToggleRecipeInCookbook = { cbId, key -> toggleRecipeInCookbook(cbId, key) },
                signedIn = accountEmail != null,
                accountName = accountName,
                onOpenAccount = { openAccount() },
                onBack = { popBack() }
            )
            Screen.Account -> AccountScreen(
                email = accountEmail,
                username = accountName,
                busy = authBusy,
                error = authError,
                info = authInfo,
                onSubmit = { e, p, create, u -> submitAuth(e, p, create, u) },
                onGoogle = { googleSignIn() },
                onSaveUsername = { saveUsername(it) },
                onReset = { resetPassword(it) },
                onSignOut = { signOut() },
                onBack = { popBack() }
            )
            Screen.Community -> CommunityScreen(
                items = community,
                sharedCookbooks = sharedCookbooks,
                cookbooks = cookbooks,
                myUid = myUid,
                saved = saved,
                pantry = active,
                isLoading = communityLoading,
                error = communityError,
                sort = communitySort,
                onSort = { communitySort = it; loadCommunity(it) },
                onRefresh = { loadCommunity() },
                signedIn = accountEmail != null,
                accountName = accountName,
                onAccount = { openAccount() },
                onSave = { saveFromCommunity(it) },
                onSaveCookbook = { importSharedCookbook(it) },
                onAddToCart = { addToCart(it) },
                onUnshare = { unshareById(it.id) },
                onUnshareCookbook = { unshareCookbookById(it.id) },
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
                onReorderPantry = { from, to -> movePantry(from, to) },
                cuisine = cuisine,
                onCuisine = { cuisine = it },
                customCuisines = customCuisines,
                onAddCuisine = { addCustomCuisine(it) },
                onRemoveCuisine = { removeCustomCuisine(it) },
                maxIngredients = maxIngredients,
                onMaxIngredientsChange = { setMaxIngredients(it) },
                selectedTastes = selectedTastes,
                onToggleTaste = { toggleTaste(it) },
                customTastes = customTastes,
                onAddTaste = { addCustomTaste(it) },
                onRemoveTaste = { removeCustomTaste(it) },
                difficulty = difficulty,
                onDifficulty = { setDifficulty(it) },
                maxMinutes = maxMinutes,
                onMaxMinutes = { setMaxMinutes(it) },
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
                onOpenCommunity = { loadCommunity(); navigateTo(Screen.Community) },
                accountName = accountName,
                signedIn = accountEmail != null,
                onOpenAccount = {
                    authError = null
                    authInfo = null
                    navigateTo(Screen.Account)
                },
                isLoading = isLoading,
                error = error,
                onFind = { generate() },
                onCookDish = { cookDish(it) }
            )
        }
        }
        if (isTabScreen) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints)
                        val h = Math.round(p.height * navProgress)
                        layout(p.width, h) { p.place(0, h - p.height) }
                    }
            ) {
                BottomNavBar(
                selected = when (screen) {
                    Screen.Community -> NavTab.Community
                    Screen.Saved -> NavTab.Saved
                    Screen.Cart -> NavTab.Cart
                    else -> NavTab.Home
                },
                badges = mapOf(
                    NavTab.Cart to cart.count { !it.bought }
                ),
                onSelect = { openTab(it) }
            )
            }
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = navProgress))
            )
        }
    }
    }
}