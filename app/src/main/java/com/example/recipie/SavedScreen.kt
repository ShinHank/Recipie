package com.example.recipie

import androidx.compose.foundation.layout.Arrangement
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SavedScreen(
    saved: List<Recipe>,
    activeKitchen: List<String>,
    onAddToCart: (Recipe) -> Unit,
    sharedKeys: Set<String>,
    onShare: (Recipe) -> Unit,
    onUnshare: (Recipe) -> Unit,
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
                userIngredients = activeKitchen,
                matched = matchCount(recipe, activeKitchen),
                total = recipe.ingredients.size,
                featured = false,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = "Delete",
                actionFilled = false,
                onAction = { pendingDelete = recipe },
                onAddToCart = { onAddToCart(recipe) },
                secondaryLabel = if (recipe.key in sharedKeys) "Unshare" else "Share",
                onSecondary = { if (recipe.key in sharedKeys) onUnshare(recipe) else onShare(recipe) },
                byline = if (recipe.key in sharedKeys) "Shared with the community" else null
            )
        }
    }
}
