package com.example.recipie

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
internal fun CommunityScreen(
    items: List<SharedRecipe>,
    myUid: String?,
    saved: List<Recipe>,
    pantry: List<String>,
    isLoading: Boolean,
    error: String?,
    sort: CommunityRepo.Sort,
    onSort: (CommunityRepo.Sort) -> Unit,
    onRefresh: () -> Unit,
    signedIn: Boolean,
    onAccount: () -> Unit,
    onSave: (SharedRecipe) -> Unit,
    onAddToCart: (Recipe) -> Unit,
    onUnshare: (SharedRecipe) -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var query by remember { mutableStateOf("") }
    var cuisineFilter by remember { mutableStateOf<String?>(null) }
    var difficulty by remember { mutableStateOf<String?>(null) }
    var maxMinutes by remember { mutableStateOf<Int?>(null) }
    var mineOnly by remember { mutableStateOf(false) }
    var pantryOnly by remember { mutableStateOf(false) }
    var hideSaved by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }

    val cuisines = items.map { it.recipe.cuisine }.filter { it != "Any" }.distinct().sorted()
    val activeCuisine = cuisineFilter?.takeIf { it in cuisines }
    val diff = difficulty
    val maxM = maxMinutes
    val q = query.trim()

    var filtered = items.filter { s ->
        val r = s.recipe
        (activeCuisine == null || r.cuisine == activeCuisine) &&
                (diff == null || r.difficulty.equals(diff, ignoreCase = true)) &&
                (maxM == null || (s.minutes ?: Int.MAX_VALUE) <= maxM) &&
                (!mineOnly || s.authorId == myUid) &&
                (!hideSaved || saved.none { it.key == r.key }) &&
                (!pantryOnly || matchCount(r, pantry) > 0) &&
                (q.isEmpty() ||
                        r.title.contains(q, ignoreCase = true) ||
                        r.cuisine.contains(q, ignoreCase = true) ||
                        s.authorName.contains(q, ignoreCase = true) ||
                        r.ingredients.any { it.contains(q, ignoreCase = true) })
    }
    if (pantryOnly) filtered = filtered.sortedByDescending { matchCount(it.recipe, pantry) }

    val activeFilters = listOf(
        activeCuisine != null, diff != null, maxM != null, mineOnly, pantryOnly, hideSaved
    ).count { it }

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
            "Community",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Recipes shared by other cooks. Save the ones you like.",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))
        SearchField(query, { query = it }, "Search title, cuisine, ingredient or cook")
        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CuisineChip("Newest", sort == CommunityRepo.Sort.NEWEST, { onSort(CommunityRepo.Sort.NEWEST) })
            CuisineChip("Most saved", sort == CommunityRepo.Sort.MOST_SAVED, { onSort(CommunityRepo.Sort.MOST_SAVED) })
            CuisineChip(
                if (activeFilters > 0) "Filters ($activeFilters)" else "Filters",
                showFilters || activeFilters > 0,
                { showFilters = !showFilters }
            )
            CuisineChip("Refresh", false, onRefresh)
            CuisineChip(if (signedIn) "Account" else "Sign in", false, onAccount)
        }

        if (showFilters) {
            Spacer(Modifier.height(16.dp))
            SectionLabel("CUISINE")
            Spacer(Modifier.height(8.dp))
            if (cuisines.isEmpty()) {
                Text("No cuisines yet.", color = RpMuted, fontSize = 13.sp)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuisineChip("All", activeCuisine == null, { cuisineFilter = null })
                    cuisines.forEach { c -> CuisineChip(c, activeCuisine == c, { cuisineFilter = c }) }
                }
            }
            Spacer(Modifier.height(14.dp))
            SectionLabel("DIFFICULTY")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuisineChip("Any", diff == null, { difficulty = null })
                listOf("Easy", "Medium", "Hard").forEach { d ->
                    CuisineChip(d, diff.equals(d, ignoreCase = true), { difficulty = d })
                }
            }
            Spacer(Modifier.height(14.dp))
            SectionLabel("TIME")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuisineChip("Any", maxM == null, { maxMinutes = null })
                listOf(15, 30, 60).forEach { m -> CuisineChip("Under $m min", maxM == m, { maxMinutes = m }) }
            }
            Spacer(Modifier.height(14.dp))
            SectionLabel("MORE")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CuisineChip("Uses my ingredients", pantryOnly, { pantryOnly = !pantryOnly })
                CuisineChip("Hide saved", hideSaved, { hideSaved = !hideSaved })
                CuisineChip("My shares", mineOnly, { mineOnly = !mineOnly })
            }
            if (activeFilters > 0) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Clear all filters",
                    color = RpTomato,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clickable {
                        cuisineFilter = null; difficulty = null; maxMinutes = null
                        mineOnly = false; pantryOnly = false; hideSaved = false
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            isLoading && items.isEmpty() -> Row(
                Modifier.fillMaxWidth().padding(top = 24.dp),
                horizontalArrangement = Arrangement.Center
            ) { CircularProgressIndicator(color = RpTomato, strokeWidth = 3.dp) }
            error != null -> Text(error, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            filtered.isEmpty() -> Text(
                if (items.isEmpty()) "Nothing shared yet. Open Saved and tap Share on a recipe to be the first."
                else "No recipes match those filters.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            else -> Text(
                "${filtered.size} ${if (filtered.size == 1) "recipe" else "recipes"}",
                color = RpMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        filtered.forEachIndexed { index, item ->
            val isSaved = saved.any { it.key == item.recipe.key }
            val mine = item.authorId == myUid
            RecipeCard(
                recipe = item.recipe,
                userIngredients = pantry,
                matched = matchCount(item.recipe, pantry),
                total = pantry.size,
                featured = false,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = if (isSaved) "Saved" else "Save",
                actionFilled = isSaved,
                onAction = { onSave(item) },
                onAddToCart = { onAddToCart(item.recipe) },
                secondaryLabel = if (mine) "Unshare" else null,
                onSecondary = { onUnshare(item) },
                byline = "${if (mine) "You" else item.authorName} · ${item.saves} ${if (item.saves == 1L) "save" else "saves"}"
            )
        }
    }
}
