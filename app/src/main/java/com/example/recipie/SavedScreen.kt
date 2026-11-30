package com.example.recipie

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
internal fun SavedScreen(
    saved: List<Recipe>,
    cookbooks: List<Cookbook> = emptyList(),
    activeKitchen: List<String>,
    onAddToCart: (Recipe) -> Unit,
    sharedKeys: Set<String>,
    communityKeys: Set<String> = emptySet(),
    onShare: (Recipe) -> Unit,
    onUnshare: (Recipe) -> Unit,
    onDelete: (Recipe) -> Unit,
    onEdit: (Recipe, Recipe) -> Unit,
    onCreateCookbook: (String, String, List<String>) -> Unit = { _, _, _ -> },
    onUpdateCookbook: (Cookbook) -> Unit = {},
    onDeleteCookbook: (String) -> Unit = {},
    onShareCookbook: (Cookbook) -> Unit = {},
    onToggleRecipeInCookbook: (String, String) -> Unit = { _, _ -> },
    signedIn: Boolean = false,
    accountName: String? = null,
    onOpenAccount: () -> Unit = {},
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<Recipe?>(null) }
    // Hold a recipe to start picking several; a bar then offers "Add to cookbook" for all of them.
    var picked by remember { mutableStateOf(setOf<String>()) }
    var showMultiAdd by remember { mutableStateOf(false) }
    val pickedRecipes = saved.filter { it.key in picked }
    BackHandler(enabled = pickedRecipes.isNotEmpty() && !showMultiAdd) { picked = emptySet() }
    Box(Modifier.fillMaxSize()) {
        SavedList(
            saved = saved,
            cookbooks = cookbooks,
            activeKitchen = activeKitchen,
            onAddToCart = onAddToCart,
            sharedKeys = sharedKeys,
            communityKeys = communityKeys,
            onShare = onShare,
            onUnshare = onUnshare,
            onDelete = onDelete,
            onEditRequest = { editing = it },
            onCreateCookbook = onCreateCookbook,
            onUpdateCookbook = onUpdateCookbook,
            onDeleteCookbook = onDeleteCookbook,
            onShareCookbook = onShareCookbook,
            onToggleRecipeInCookbook = onToggleRecipeInCookbook,
            picked = picked,
            onTogglePicked = { k -> picked = if (k in picked) picked - k else picked + k },
            signedIn = signedIn,
            accountName = accountName,
            onOpenAccount = onOpenAccount,
            onBack = onBack
        )
        AnimatedVisibility(
            visible = pickedRecipes.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Column(Modifier.fillMaxWidth().background(RpCream)) {
                Box(Modifier.fillMaxWidth().height(1.5.dp).background(RpInk.copy(alpha = 0.15f)))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconPill(LucideKind.X, "Clear selection", { picked = emptySet() })
                    CookbookActionButton(
                        label = if (pickedRecipes.size == 1) "Add to cookbook" else "Add ${pickedRecipes.size} to cookbook",
                        fill = LocalTabAccent.current,
                        textColor = RpInk,
                        onClick = { showMultiAdd = true },
                        modifier = Modifier.weight(1f),
                        icon = LucideKind.BookOpen
                    )
                }
            }
        }
        if (showMultiAdd && pickedRecipes.isNotEmpty()) {
            val keys = pickedRecipes.map { it.key }
            AddToCookbookModal(
                recipes = pickedRecipes,
                cookbooks = cookbooks,
                onToggleCookbook = { cb ->
                    val allIn = keys.all { it in cb.recipeKeys }
                    val newKeys = if (allIn) cb.recipeKeys.filterNot { it in keys } else (cb.recipeKeys + keys).distinct()
                    onUpdateCookbook(cb.copy(recipeKeys = newKeys))
                },
                onCreateAndAdd = { name, desc -> onCreateCookbook(name, desc, keys) },
                onDismiss = {
                    showMultiAdd = false
                    picked = emptySet()
                }
            )
        }
        editing?.let { original ->
            RecipeEditor(
                recipe = original,
                onSave = { updated ->
                    onEdit(original, updated)
                    editing = null
                },
                onCancel = { editing = null }
            )
        }
    }
}

private enum class RecipeSort(val label: String) {
    RECENT("Recently saved"), AZ("A–Z"), QUICKEST("Quickest"), EASIEST("Easiest"), READY("Most on hand")
}

private enum class CookbookSort(val label: String) {
    RECENT("Newest"), AZ("A–Z"), MOST("Most recipes")
}

/** Sort button shown next to Filter / New cookbook. */
@Composable
private fun SortButton(label: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .height(42.dp)
            .clip(shape)
            .background(if (active) LocalTabAccent.current else Color.White)
            .border(2.dp, RpInk, shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LucideIcon(LucideKind.ArrowUpDown, RpInk, 18.dp)
            Text(label, color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedList(
    saved: List<Recipe>,
    cookbooks: List<Cookbook>,
    activeKitchen: List<String>,
    onAddToCart: (Recipe) -> Unit,
    sharedKeys: Set<String>,
    communityKeys: Set<String> = emptySet(),
    onShare: (Recipe) -> Unit,
    onUnshare: (Recipe) -> Unit,
    onDelete: (Recipe) -> Unit,
    onEditRequest: (Recipe) -> Unit,
    onCreateCookbook: (String, String, List<String>) -> Unit,
    onUpdateCookbook: (Cookbook) -> Unit,
    onDeleteCookbook: (String) -> Unit,
    onShareCookbook: (Cookbook) -> Unit,
    onToggleRecipeInCookbook: (String, String) -> Unit,
    picked: Set<String>,
    onTogglePicked: (String) -> Unit,
    signedIn: Boolean,
    accountName: String?,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var activeTab by remember { mutableStateOf(0) } // 0 = Recipes, 1 = Cookbooks
    var query by remember { mutableStateOf("") }
    var cuisineFilter by remember { mutableStateOf<String?>(null) }
    var difficultyFilter by remember { mutableStateOf<String?>(null) }
    var timeFilter by remember { mutableStateOf<Int?>(null) }
    var readyOnly by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var recipeSort by remember { mutableStateOf(RecipeSort.RECENT) }
    var cookbookSort by remember { mutableStateOf(CookbookSort.RECENT) }
    var showSort by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Recipe?>(null) }

    // Cookbook dialog states
    var showCreateCookbookDialog by remember { mutableStateOf(false) }
    var selectedCookbookId by remember { mutableStateOf<String?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            containerColor = RpDialogContainer,
            shape = RpDialogShape,
            titleContentColor = RpInk,
            textContentColor = RpInk,
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete recipe?") },
            text = { Text("\"${target.title}\" will be removed from your saved recipes.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    pendingDelete = null
                }) { Text("Delete", color = RpTomato, fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = RpMuted) } }
        )
    }

    // Modal dialog to create a new Cookbook
    if (showCreateCookbookDialog) {
        CreateCookbookModal(
            savedRecipes = saved,
            onCreate = { name, desc, selectedKeys ->
                onCreateCookbook(name, desc, selectedKeys)
                showCreateCookbookDialog = false
            },
            onDismiss = { showCreateCookbookDialog = false }
        )
    }

    // Modal view to view a Cookbook in detail
    cookbooks.firstOrNull { it.id == selectedCookbookId }?.let { activeCb ->
        val cbRecipes = saved.filter { it.key in activeCb.recipeKeys }
        CookbookDetailModal(
            cookbook = activeCb,
            recipes = cbRecipes,
            allSavedRecipes = saved,
            activeKitchen = activeKitchen,
            sharedKeys = sharedKeys,
            tileColors = tileColors,
            onAddToCart = onAddToCart,
            onShareCookbook = { onShareCookbook(activeCb) },
            onDeleteCookbook = {
                onDeleteCookbook(activeCb.id)
                selectedCookbookId = null
            },
            onToggleRecipeInCookbook = { key -> onToggleRecipeInCookbook(activeCb.id, key) },
            onUpdate = onUpdateCookbook,
            onDismiss = { selectedCookbookId = null }
        )
    }

    val cuisinesPresent = saved.map { it.cuisine }.filter { it != "Any" }.distinct()
    val activeFilter = cuisineFilter?.takeIf { it in cuisinesPresent }
    val difficultiesPresent = listOf("Easy", "Medium", "Hard").filter { d -> saved.any { it.difficulty.equals(d, true) } }
    val activeCount = listOf(activeFilter != null, difficultyFilter != null, timeFilter != null, readyOnly).count { it }
    val q = query.trim()
    val filteredRecipes = saved.filter { r ->
        (activeFilter == null || r.cuisine == activeFilter) &&
                (difficultyFilter == null || r.difficulty.equals(difficultyFilter, true)) &&
                (timeFilter == null || (minutesOf(r.time) ?: Int.MAX_VALUE) <= timeFilter!!) &&
                (!readyOnly || r.ingredients.all { isIngredientAvailable(it, activeKitchen) }) &&
                (q.isEmpty() ||
                        r.title.contains(q, ignoreCase = true) ||
                        r.cuisine.contains(q, ignoreCase = true) ||
                        r.ingredients.any { it.contains(q, ignoreCase = true) })
    }.let { list ->
        fun rank(d: String) = when (d.lowercase()) { "easy" -> 0; "medium" -> 1; "hard" -> 2; else -> 3 }
        when (recipeSort) {
            RecipeSort.RECENT -> list
            RecipeSort.AZ -> list.sortedBy { it.title.lowercase() }
            RecipeSort.QUICKEST -> list.sortedBy { minutesOf(it.time) ?: Int.MAX_VALUE }
            RecipeSort.EASIEST -> list.sortedBy { rank(it.difficulty) }
            RecipeSort.READY -> list.sortedByDescending { r ->
                if (r.ingredients.isEmpty()) 0f else matchCount(r, activeKitchen).toFloat() / r.ingredients.size
            }
        }
    }

    val filteredCookbooks = cookbooks.filter { cb ->
        q.isEmpty() ||
                cb.name.contains(q, ignoreCase = true) ||
                cb.description.contains(q, ignoreCase = true)
    }.let { list ->
        when (cookbookSort) {
            CookbookSort.RECENT -> list.sortedByDescending { it.createdAt }
            CookbookSort.AZ -> list.sortedBy { it.name.lowercase() }
            CookbookSort.MOST -> list.sortedByDescending { cb -> cb.recipeKeys.count { k -> saved.any { it.key == k } } }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TabHero(
            title = "Saved",
            subtitle = "Your recipes and cookbooks, all in one place.",
            color = RpMint,
            signedIn = signedIn,
            accountName = accountName,
            onProfile = onOpenAccount
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = if (picked.isNotEmpty()) 100.dp else 24.dp)) {

        // Main Tab Switcher: Recipes vs Cookbooks
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabShape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .clip(tabShape)
                    .background(if (activeTab == 0) RpMint else Color.White)
                    .border(1.5.dp, RpInk, tabShape)
                    .clickable { activeTab = 0 }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Recipes (${saved.size})",
                    color = RpInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Box(
                Modifier
                    .clip(tabShape)
                    .background(if (activeTab == 1) RpMint else Color.White)
                    .border(1.5.dp, RpInk, tabShape)
                    .clickable { activeTab = 1 }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Cookbooks (${cookbooks.size})",
                    color = RpInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (activeTab == 0) {
            // ---- RECIPES TAB (search + filter laid out like Community)
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search saved recipes"
            )
            Spacer(Modifier.height(10.dp))
            val fShape = RoundedCornerShape(18.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .height(42.dp)
                    .clip(fShape)
                    .background(if (showFilters || activeCount > 0) LocalTabAccent.current else Color.White)
                    .border(2.dp, RpInk, fShape)
                    .clickable { showFilters = !showFilters }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LucideIcon(LucideKind.SlidersHorizontal, RpInk, 18.dp)
                    Text(
                        if (activeCount > 0) "Filter · $activeCount" else "Filter",
                        color = RpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
            SortButton(
                label = if (recipeSort == RecipeSort.RECENT) "Sort" else "Sort · ${recipeSort.label}",
                active = showSort || recipeSort != RecipeSort.RECENT,
                onClick = { showSort = !showSort }
            )
            }
            if (showSort) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecipeSort.values().forEach { o ->
                        CuisineChip(o.label, recipeSort == o, { recipeSort = o; showSort = false }, selectedColor = RpMint)
                    }
                }
            }

            if (showFilters) {
                Spacer(Modifier.height(14.dp))
                val panelShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(panelShape)
                        .background(Color.White)
                        .border(2.dp, RpInk, panelShape)
                        .padding(16.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Filters",
                            color = RpInk,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeCount > 0) {
                            Text(
                                "Unselect all",
                                color = RpInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clickable {
                                        cuisineFilter = null; difficultyFilter = null; timeFilter = null; readyOnly = false
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                    if (cuisinesPresent.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        SectionLabel("CUISINE")
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CuisineChip("All", activeFilter == null, { cuisineFilter = null }, selectedColor = RpMint)
                            cuisinesPresent.forEach { c ->
                                CuisineChip(c, activeFilter == c, { cuisineFilter = if (activeFilter == c) null else c }, selectedColor = RpMint)
                            }
                        }
                    }
                    if (difficultiesPresent.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        SectionLabel("DIFFICULTY")
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CuisineChip("Any", difficultyFilter == null, { difficultyFilter = null }, selectedColor = RpMint)
                            difficultiesPresent.forEach { d ->
                                CuisineChip(d, difficultyFilter == d, { difficultyFilter = if (difficultyFilter == d) null else d }, selectedColor = RpMint)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("TIME")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CuisineChip("Any", timeFilter == null, { timeFilter = null }, selectedColor = RpMint)
                        listOf(15, 30, 60).forEach { m ->
                            CuisineChip("≤ $m min", timeFilter == m, { timeFilter = if (timeFilter == m) null else m }, selectedColor = RpMint)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("KITCHEN")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CuisineChip("Can make now", readyOnly, { readyOnly = !readyOnly }, selectedColor = RpMint)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (filteredRecipes.isEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (saved.isEmpty()) "Nothing saved yet."
                    else "No saved recipes match.",
                    color = RpMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            filteredRecipes.forEachIndexed { index, recipe ->
                key(recipe.key) {
                    SwipeToDelete(onDelete = { pendingDelete = recipe }) { mod ->
                        RecipeCard(
                            recipe = recipe,
                            userIngredients = activeKitchen,
                            matched = matchCount(recipe, activeKitchen),
                            total = recipe.ingredients.size,
                            featured = false,
                            tileColor = tileColors[index % tileColors.size],
                            actionLabel = "Edit",
                            actionFilled = false,
                            onAction = { onEditRequest(recipe) },
                            onAddToCart = { onAddToCart(recipe) },
                            onAddToCookbook = { onTogglePicked(recipe.key) },
                            selectionMode = picked.isNotEmpty(),
                            selected = recipe.key in picked,
                            onToggleSelect = { onTogglePicked(recipe.key) },
                            // Recipes copied from the community can't be shared again.
                            secondaryLabel = when {
                                recipe.key in communityKeys -> null
                                recipe.key in sharedKeys -> "Unshare"
                                else -> "Share"
                            },
                            onSecondary = { if (recipe.key in sharedKeys) onUnshare(recipe) else onShare(recipe) },
                            byline = when {
                                recipe.key in communityKeys -> "From the community"
                                recipe.key in sharedKeys -> "Shared with community"
                                else -> null
                            },
                            shared = recipe.key in sharedKeys,
                            modifier = mod
                        )
                    }
                }
            }
        } else {
            // ---- COOKBOOKS TAB (Playlist view)
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search cookbooks"
            )
            Spacer(Modifier.height(10.dp))
            val btnShape = RoundedCornerShape(18.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .height(42.dp)
                    .clip(btnShape)
                    .background(LocalTabAccent.current)
                    .border(2.dp, RpInk, btnShape)
                    .clickable { showCreateCookbookDialog = true }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LucideIcon(LucideKind.Plus, RpInk, 16.dp)
                    Text("New cookbook", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            SortButton(
                label = if (cookbookSort == CookbookSort.RECENT) "Sort" else "Sort · ${cookbookSort.label}",
                active = showSort || cookbookSort != CookbookSort.RECENT,
                onClick = { showSort = !showSort }
            )
            }
            if (showSort) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CookbookSort.values().forEach { o ->
                        CuisineChip(o.label, cookbookSort == o, { cookbookSort = o; showSort = false }, selectedColor = RpMint)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (filteredCookbooks.isEmpty()) {
                Text(
                    if (cookbooks.isEmpty()) "No cookbooks created yet. Tap \"New cookbook\" above to group your recipes into custom collections."
                    else "No cookbooks match \"$q\".",
                    color = RpMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                filteredCookbooks.forEachIndexed { index, cb ->
                    val cbRecipesCount = cb.recipeKeys.count { k -> saved.any { it.key == k } }
                    val cardShape = RoundedCornerShape(22.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(cardShape)
                            .background(Color.White)
                            .border(2.dp, RpInk, cardShape)
                            .clickable { selectedCookbookId = cb.id }
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tileColors[index % tileColors.size]),
                                contentAlignment = Alignment.Center
                            ) {
                                LucideIcon(LucideKind.BookOpen, RpInk, 26.dp)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    cb.name,
                                    color = RpInk,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (cb.description.isNotBlank()) {
                                    Text(
                                        cb.description,
                                        color = RpMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    "$cbRecipesCount ${if (cbRecipesCount == 1) "recipe" else "recipes"}",
                                    color = RpInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pillShape = RoundedCornerShape(20.dp)
                            if (cb.fromCommunity) {
                                Text("From the community", color = RpMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            } else Box(
                                Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(pillShape)
                                    .border(1.5.dp, RpInk, pillShape)
                                    .clickable { onShareCookbook(cb) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Share", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** Modal dialog to add the selected recipes to any Cookbook (or to a new one). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddToCookbookModal(
    recipes: List<Recipe>,
    cookbooks: List<Cookbook>,
    onToggleCookbook: (Cookbook) -> Unit,
    onCreateAndAdd: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    val cardShape = RoundedCornerShape(28.dp)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(cardShape)
                .background(RpCream)
                .border(2.dp, RpInk, cardShape)
        ) {
            // Header: mint, like the Saved tab
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(RpMint)
                    .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tile = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(tile)
                        .background(Color.White)
                        .border(2.dp, RpInk, tile),
                    contentAlignment = Alignment.Center
                ) { LucideIcon(LucideKind.BookOpen, RpInk, 24.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Add to cookbook", color = RpInk, fontSize = 22.sp, letterSpacing = (-0.5).sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (recipes.size == 1) recipes[0].title else "${recipes.size} recipes selected",
                        color = RpInk.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                IconPill(LucideKind.X, "Close", onDismiss)
            }

            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
            ) {
                if (cookbooks.isEmpty()) {
                    val empty = RoundedCornerShape(18.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(empty)
                            .background(Color.White)
                            .border(1.5.dp, RpOffBorder, empty)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No cookbooks yet", color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(2.dp))
                        Text("Create your first one below.", color = RpMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    SectionLabel("YOUR COOKBOOKS")
                    Spacer(Modifier.height(10.dp))
                    cookbooks.forEach { cb ->
                        val have = recipes.count { it.key in cb.recipeKeys }
                        val inCookbook = have == recipes.size
                        val shape = RoundedCornerShape(18.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(shape)
                                .background(if (inCookbook) RpMint else Color.White)
                                .border(if (inCookbook) 2.dp else 1.5.dp, if (inCookbook) RpInk else RpOffBorder, shape)
                                .clickable { onToggleCookbook(cb) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (inCookbook) RpInk else Color.Transparent)
                                    .border(2.dp, if (inCookbook) RpInk else RpOffBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (inCookbook) LucideIcon(LucideKind.Check, Color.White, 14.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    cb.name,
                                    color = RpInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                val n = cb.recipeKeys.size
                                Text(
                                    (if (n == 1) "1 recipe" else "$n recipes") +
                                        if (have > 0 && !inCookbook) " · $have of ${recipes.size} already in" else "",
                                    color = RpMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                if (inCookbook) "Remove" else "Add",
                                color = RpInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("NEW COOKBOOK")
                Spacer(Modifier.height(8.dp))
                SearchField(newName, { newName = it }, "Name your cookbook")
                Spacer(Modifier.height(8.dp))
                SearchField(newDesc, { newDesc = it.take(120) }, "Description (optional)")
                Spacer(Modifier.height(10.dp))
                val canCreate = newName.isNotBlank()
                CookbookActionButton(
                    label = "Create & add",
                    fill = if (canCreate) LocalTabAccent.current else RpOff,
                    textColor = if (canCreate) RpInk else RpOffText,
                    onClick = {
                        onCreateAndAdd(newName.trim(), newDesc.trim())
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    outline = if (canCreate) RpInk else RpOffBorder,
                    icon = LucideKind.Plus,
                    enabled = canCreate
                )
            }

            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
                CookbookActionButton("Done", RpInk, Color.White, onDismiss, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Modal dialog to create a new Cookbook with an optional initial selection of saved recipes. */
@Composable
private fun CreateCookbookModal(
    savedRecipes: List<Recipe>,
    onCreate: (name: String, desc: String, selectedKeys: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        containerColor = RpDialogContainer,
        shape = RpDialogShape,
        titleContentColor = RpInk,
        textContentColor = RpInk,
        onDismissRequest = onDismiss,
        title = { Text("Create Cookbook", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Cookbook Name", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RpMuted)
                Spacer(Modifier.height(4.dp))
                SearchField(name, { name = it }, "e.g. Sunday Dinners, Desserts")
                Spacer(Modifier.height(12.dp))
                Text("Description (optional)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RpMuted)
                Spacer(Modifier.height(4.dp))
                SearchField(desc, { desc = it }, "e.g. Favorite recipes for family weekends")
                Spacer(Modifier.height(16.dp))

                if (savedRecipes.isNotEmpty()) {
                    Text("Select Saved Recipes to include:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    savedRecipes.forEach { r ->
                        val selected = r.key in selectedKeys
                        RecipePickRow(
                            title = r.title,
                            selected = selected,
                            onClick = { selectedKeys = if (selected) selectedKeys - r.key else selectedKeys + r.key }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, desc, selectedKeys.toList()) }
            ) { Text("Create", color = if (name.isNotBlank()) RpInk else RpOffText, fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RpMuted) }
        }
    )
}

/** Full-screen view of one cookbook: edit its recipes, share it or delete it. */
@Composable
private fun CookbookDetailModal(
    cookbook: Cookbook,
    recipes: List<Recipe>,
    allSavedRecipes: List<Recipe>,
    activeKitchen: List<String>,
    sharedKeys: Set<String>,
    tileColors: List<Color>,
    onAddToCart: (Recipe) -> Unit,
    onShareCookbook: () -> Unit,
    onDeleteCookbook: () -> Unit,
    onToggleRecipeInCookbook: (recipeKey: String) -> Unit,
    onUpdate: (Cookbook) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddMore by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }

    if (showEdit) {
        var nameDraft by remember { mutableStateOf(cookbook.name) }
        var descDraft by remember { mutableStateOf(cookbook.description) }
        AlertDialog(
            containerColor = RpDialogContainer,
            shape = RpDialogShape,
            titleContentColor = RpInk,
            textContentColor = RpInk,
            onDismissRequest = { showEdit = false },
            title = { Text("Edit cookbook", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text("Name", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RpMuted)
                    Spacer(Modifier.height(4.dp))
                    SearchField(nameDraft, { nameDraft = it.take(60) }, "Cookbook name")
                    Spacer(Modifier.height(12.dp))
                    Text("Description", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RpMuted)
                    Spacer(Modifier.height(4.dp))
                    SearchField(descDraft, { descDraft = it.take(120) }, "Description (optional)")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameDraft.isNotBlank(),
                    onClick = {
                        onUpdate(cookbook.copy(name = nameDraft.trim(), description = descDraft.trim()))
                        showEdit = false
                    }
                ) { Text("Save", color = if (nameDraft.isNotBlank()) RpInk else RpOffText, fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel", color = RpMuted) } }
        )
    }

    CookbookScaffold(
        title = cookbook.name,
        description = cookbook.description,
        meta = "${recipes.size} ${if (recipes.size == 1) "recipe" else "recipes"}" + if (cookbook.fromCommunity) " · From the community" else "",
        color = RpMint,
        onClose = onDismiss,
        onEdit = { showEdit = true },
        actions = {
            if (!cookbook.fromCommunity) {
                CookbookActionButton("Share", Color.White, RpInk, onShareCookbook, Modifier.weight(1f))
            }
            CookbookActionButton("Delete", RpTomato, Color.White, onDeleteCookbook, Modifier.weight(1f), icon = LucideKind.Trash2)
        }
    ) {
        if (recipes.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("No recipes in this cookbook yet.", color = RpMuted, fontSize = 14.sp)
        } else {
            recipes.forEachIndexed { index, recipe ->
                RecipeCard(
                    recipe = recipe,
                    userIngredients = activeKitchen,
                    matched = matchCount(recipe, activeKitchen),
                    total = recipe.ingredients.size,
                    featured = false,
                    tileColor = tileColors[index % tileColors.size],
                    actionLabel = "Remove",
                    actionFilled = false,
                    onAction = { onToggleRecipeInCookbook(recipe.key) },
                    onAddToCart = { onAddToCart(recipe) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        CookbookActionButton(
            label = if (showAddMore) "Done adding" else "Add saved recipes",
            fill = if (showAddMore) Color.White else LocalTabAccent.current,
            textColor = RpInk,
            onClick = { showAddMore = !showAddMore },
            modifier = Modifier.fillMaxWidth(),
            icon = if (showAddMore) LucideKind.Check else LucideKind.Plus
        )

        if (showAddMore) {
            Spacer(Modifier.height(12.dp))
            if (allSavedRecipes.isEmpty()) {
                Text("No saved recipes available.", fontSize = 13.sp, color = RpMuted)
            } else {
                allSavedRecipes.forEach { r ->
                    RecipePickRow(
                        title = r.title,
                        selected = r.key in cookbook.recipeKeys,
                        onClick = { onToggleRecipeInCookbook(r.key) }
                    )
                }
            }
        }
    }
}

/**
 * One selectable recipe in a "pick recipes" list. Every row has the same layout whatever the title length:
 * round check marker on the left, title (wrapping up to 2 lines) in the middle, so nothing gets pushed out.
 */
@Composable
private fun RecipePickRow(title: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) LocalTabAccent.current else Color.White)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) RpInk else RpOffBorder, shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) RpInk else Color.Transparent)
                .border(2.dp, if (selected) RpInk else RpOffBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) LucideIcon(LucideKind.Check, Color.White, 14.dp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = RpInk,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Slide a row left to reveal a Delete button behind it. Slide back (or tap the row's area again) to close. */
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, content: @Composable (Modifier) -> Unit) {
    val revealPx = with(LocalDensity.current) { 92.dp.toPx() }
    var offsetPx by remember { mutableStateOf(0f) }
    val animated by animateFloatAsState(offsetPx, label = "swipe")
    val dragState = rememberDraggableState { delta ->
        offsetPx = (offsetPx + delta).coerceIn(-revealPx, 0f)
    }
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(RpTomato)
                    .clickable {
                        offsetPx = 0f
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LucideIcon(LucideKind.Trash2, Color.White, 22.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("Delete", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        content(
            Modifier
                .offset { IntOffset(animated.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { offsetPx = if (offsetPx < -revealPx / 2f) -revealPx else 0f }
                )
        )
    }
}
