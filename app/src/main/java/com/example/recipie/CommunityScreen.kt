package com.example.recipie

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CommunityScreen(
    items: List<SharedRecipe>,
    sharedCookbooks: List<SharedCookbook> = emptyList(),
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
    onSaveCookbook: (SharedCookbook) -> Unit = {},
    onAddToCart: (Recipe) -> Unit,
    onUnshare: (SharedRecipe) -> Unit,
    onUnshareCookbook: (SharedCookbook) -> Unit = {},
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var activeTab by remember { mutableStateOf(0) } // 0 = Shared Recipes, 1 = Shared Cookbooks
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

    var filteredRecipes = items.filter { s ->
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
    if (pantryOnly) filteredRecipes = filteredRecipes.sortedByDescending { matchCount(it.recipe, pantry) }

    val filteredCookbooks = sharedCookbooks.filter { cb ->
        (!mineOnly || cb.authorId == myUid) &&
                (q.isEmpty() ||
                        cb.name.contains(q, ignoreCase = true) ||
                        cb.description.contains(q, ignoreCase = true) ||
                        cb.authorName.contains(q, ignoreCase = true))
    }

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
            "Recipes & Cookbooks shared by other cooks. Save the ones you like.",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))

        // Tab switcher
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabShape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .clip(tabShape)
                    .background(if (activeTab == 0) RpInk else Color.White)
                    .border(1.5.dp, RpInk, tabShape)
                    .clickable { activeTab = 0 }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Recipes (${items.size})",
                    color = if (activeTab == 0) Color.White else RpInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Box(
                Modifier
                    .clip(tabShape)
                    .background(if (activeTab == 1) RpMustard else Color.White)
                    .border(1.5.dp, RpInk, tabShape)
                    .clickable { activeTab = 1 }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Cookbooks (${sharedCookbooks.size})",
                    color = RpInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SearchField(query, { query = it }, if (activeTab == 0) "Search title, cuisine, ingredient or cook" else "Search community cookbooks")
        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CuisineChip("Newest", sort == CommunityRepo.Sort.NEWEST, { onSort(CommunityRepo.Sort.NEWEST) })
            CuisineChip("Most saved", sort == CommunityRepo.Sort.MOST_SAVED, { onSort(CommunityRepo.Sort.MOST_SAVED) })
            if (activeTab == 0) {
                CuisineChip(
                    if (activeFilters > 0) "Filters ($activeFilters)" else "Filters",
                    showFilters || activeFilters > 0,
                    { showFilters = !showFilters }
                )
            }
            CuisineChip("Refresh", false, onRefresh)
            CuisineChip(if (signedIn) "Account" else "Sign in", false, onAccount)
        }

        if (showFilters && activeTab == 0) {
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

        if (activeTab == 0) {
            // ---- SHARED RECIPES
            when {
                isLoading && items.isEmpty() -> Row(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator(color = RpTomato, strokeWidth = 3.dp) }
                error != null -> Text(error, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                filteredRecipes.isEmpty() -> Text(
                    if (items.isEmpty()) "Nothing shared yet. Open Saved and tap Share on a recipe to be the first."
                    else "No recipes match those filters.",
                    color = RpMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                else -> Text(
                    "${filteredRecipes.size} ${if (filteredRecipes.size == 1) "recipe" else "recipes"}",
                    color = RpMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            filteredRecipes.forEachIndexed { index, item ->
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
        } else {
            // ---- SHARED COOKBOOKS
            when {
                isLoading && sharedCookbooks.isEmpty() -> Row(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator(color = RpTomato, strokeWidth = 3.dp) }
                error != null -> Text(error, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                filteredCookbooks.isEmpty() -> Text(
                    if (sharedCookbooks.isEmpty()) "No community cookbooks shared yet. Open Saved and share your cookbook!"
                    else "No cookbooks match \"$q\".",
                    color = RpMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                else -> Text(
                    "${filteredCookbooks.size} ${if (filteredCookbooks.size == 1) "cookbook" else "cookbooks"}",
                    color = RpMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            filteredCookbooks.forEachIndexed { index, cb ->
                val mine = cb.authorId == myUid
                val cardShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(cardShape)
                        .background(Color.White)
                        .border(2.dp, RpInk, cardShape)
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
                            Text("📖", fontSize = 24.sp)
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
                                "${if (mine) "By You" else "By ${cb.authorName}"} · ${cb.recipes.size} recipes · ${cb.saves} saves",
                                color = RpTomato,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Preview of recipes in cookbook
                    cb.recipes.take(3).forEach { r ->
                        Text("• ${r.title} (${r.difficulty})", color = RpInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    if (cb.recipes.size > 3) {
                        Text("+ ${cb.recipes.size - 3} more recipes", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (mine) {
                            val pillShape = RoundedCornerShape(16.dp)
                            Box(
                                Modifier
                                    .clip(pillShape)
                                    .border(1.5.dp, RpInk, pillShape)
                                    .clickable { onUnshareCookbook(cb) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Unshare", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.width(8.dp))
                        }

                        val pillShape = RoundedCornerShape(16.dp)
                        Box(
                            Modifier
                                .clip(pillShape)
                                .background(RpMustard)
                                .border(1.5.dp, RpInk, pillShape)
                                .clickable { onSaveCookbook(cb) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text("Save Cookbook 📖", color = RpInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
