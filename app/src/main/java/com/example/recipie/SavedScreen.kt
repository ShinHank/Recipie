package com.example.recipie

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SavedScreen(
    saved: List<Recipe>,
    activeKitchen: List<String>,
    onAddToCart: (Recipe) -> Unit,
    sharedKeys: Set<String>,
    onShare: (Recipe) -> Unit,
    onUnshare: (Recipe) -> Unit,
    onDelete: (Recipe) -> Unit,
    onEdit: (Recipe, Recipe) -> Unit,
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<Recipe?>(null) }
    Box(Modifier.fillMaxSize()) {
        SavedList(saved, activeKitchen, onAddToCart, sharedKeys, onShare, onUnshare, onDelete, { editing = it }, onBack)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedList(
    saved: List<Recipe>,
    activeKitchen: List<String>,
    onAddToCart: (Recipe) -> Unit,
    sharedKeys: Set<String>,
    onShare: (Recipe) -> Unit,
    onUnshare: (Recipe) -> Unit,
    onDelete: (Recipe) -> Unit,
    onEditRequest: (Recipe) -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var query by remember { mutableStateOf("") }
    var cuisineFilter by remember { mutableStateOf<String?>(null) }
    var difficultyFilter by remember { mutableStateOf<String?>(null) }
    var timeFilter by remember { mutableStateOf<Int?>(null) }
    var readyOnly by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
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
    val difficultiesPresent = listOf("Easy", "Medium", "Hard").filter { d -> saved.any { it.difficulty.equals(d, true) } }
    val activeCount = listOf(activeFilter != null, difficultyFilter != null, timeFilter != null, readyOnly).count { it }
    val q = query.trim()
    val filtered = saved.filter { r ->
        (activeFilter == null || r.cuisine == activeFilter) &&
                (difficultyFilter == null || r.difficulty.equals(difficultyFilter, true)) &&
                (timeFilter == null || (minutesOf(r.time) ?: Int.MAX_VALUE) <= timeFilter!!) &&
                (!readyOnly || r.ingredients.all { isIngredientAvailable(it, activeKitchen) }) &&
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
            if (filtered.size != saved.size) "${filtered.size} of ${saved.size} recipes" else "${saved.size} ${if (saved.size == 1) "recipe" else "recipes"}",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                SearchField(query, { query = it }, "Search saved recipes")
            }
            Spacer(Modifier.width(8.dp))
            val fShape = RoundedCornerShape(18.dp)
            Box(
                Modifier
                    .height(50.dp)
                    .clip(fShape)
                    .background(if (showFilters || activeCount > 0) RpMustard else Color.White)
                    .border(2.dp, RpInk, fShape)
                    .clickable { showFilters = !showFilters }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (activeCount > 0) "Filter · $activeCount" else "Filter",
                    color = RpInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
        if (showFilters) {
            Spacer(Modifier.height(16.dp))
            if (cuisinesPresent.isNotEmpty()) {
                SectionLabel("CUISINE")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuisineChip("All", activeFilter == null, { cuisineFilter = null })
                    cuisinesPresent.forEach { c ->
                        CuisineChip(c, activeFilter == c, { cuisineFilter = if (activeFilter == c) null else c })
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (difficultiesPresent.isNotEmpty()) {
                SectionLabel("DIFFICULTY")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuisineChip("Any", difficultyFilter == null, { difficultyFilter = null })
                    difficultiesPresent.forEach { d ->
                        CuisineChip(d, difficultyFilter == d, { difficultyFilter = if (difficultyFilter == d) null else d })
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            SectionLabel("TIME")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuisineChip("Any", timeFilter == null, { timeFilter = null })
                listOf(15, 30, 60).forEach { m ->
                    CuisineChip("≤ $m min", timeFilter == m, { timeFilter = if (timeFilter == m) null else m })
                }
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel("KITCHEN")
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CuisineChip("Can make now", readyOnly, { readyOnly = !readyOnly })
            }
            if (activeCount > 0) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Clear filters",
                    color = RpTomato,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clickable {
                            cuisineFilter = null; difficultyFilter = null; timeFilter = null; readyOnly = false
                        }
                        .padding(vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        if (filtered.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                if (saved.isEmpty()) "Nothing saved yet."
                else "No saved recipes match.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        filtered.forEachIndexed { index, recipe ->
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
                        secondaryLabel = if (recipe.key in sharedKeys) "Unshare" else "Share",
                        onSecondary = { if (recipe.key in sharedKeys) onUnshare(recipe) else onShare(recipe) },
                        byline = if (recipe.key in sharedKeys) "Shared with the community" else null,
                        modifier = mod
                    )
                }
            }
        }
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
        // Delete button sits behind the card, level with it (the card has 12dp top padding).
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
                Text("Delete", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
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
