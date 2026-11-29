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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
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
    cookbooks: List<Cookbook> = emptyList(),
    myUid: String?,
    saved: List<Recipe>,
    pantry: List<String>,
    isLoading: Boolean,
    error: String?,
    sort: CommunityRepo.Sort,
    onSort: (CommunityRepo.Sort) -> Unit,
    onRefresh: () -> Unit,
    signedIn: Boolean,
    accountName: String? = null,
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
    var openCookbookId by remember { mutableStateOf<String?>(null) }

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
    ) {
        TabHero(
            title = "Community",
            subtitle = "Recipes and cookbooks shared by other cooks.",
            color = RpMustard,
            icon = LucideKind.Users,
            signedIn = signedIn,
            accountName = accountName,
            onProfile = onAccount,
            stats = listOf(
                "${items.size} ${if (items.size == 1) "recipe" else "recipes"}",
                "${sharedCookbooks.size} ${if (sharedCookbooks.size == 1) "cookbook" else "cookbooks"}"
            ),
            trailing = { IconPill(LucideKind.RefreshCw, "Refresh", onRefresh) }
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp)) {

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

        // Search + filter button (same row layout as Saved)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                SearchField(query, { query = it }, if (activeTab == 0) "Search title, cuisine, ingredient or cook" else "Search community cookbooks")
            }
            if (activeTab == 0) {
                Spacer(Modifier.width(8.dp))
                val fShape = RoundedCornerShape(18.dp)
                Box(
                    Modifier
                        .height(50.dp)
                        .clip(fShape)
                        .background(if (showFilters || activeFilters > 0) RpMustard else Color.White)
                        .border(2.dp, RpInk, fShape)
                        .clickable { showFilters = !showFilters }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LucideIcon(LucideKind.SlidersHorizontal, RpInk, 18.dp)
                        Text(
                            if (activeFilters > 0) "$activeFilters" else "Filter",
                            color = RpInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Sort: segmented control
        run {
            val segShape = RoundedCornerShape(20.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(segShape)
                    .background(Color.White)
                    .border(2.dp, RpInk, segShape)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("Newest" to CommunityRepo.Sort.NEWEST, "Most saved" to CommunityRepo.Sort.MOST_SAVED).forEach { (label, value) ->
                    val on = sort == value
                    Box(
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (on) RpInk else Color.Transparent)
                            .clickable { onSort(value) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (on) Color.White else RpInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (showFilters && activeTab == 0) {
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
                    if (activeFilters > 0) {
                        Text(
                            "Clear all",
                            color = RpTomato,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clickable {
                                    cuisineFilter = null; difficulty = null; maxMinutes = null
                                    mineOnly = false; pantryOnly = false; hideSaved = false
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
                if (cuisines.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("CUISINE")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CuisineChip("All", activeCuisine == null, { cuisineFilter = null })
                        cuisines.forEach { c -> CuisineChip(c, activeCuisine == c, { cuisineFilter = if (activeCuisine == c) null else c }) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("DIFFICULTY")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<String?>(null, "Easy", "Medium", "Hard").forEach { d ->
                        val on = if (d == null) diff == null else diff.equals(d, ignoreCase = true)
                        val chipShape = RoundedCornerShape(22.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(chipShape)
                                .background(if (on) RpInk else Color.Transparent)
                                .border(1.5.dp, if (on) RpInk else RpMuted, chipShape)
                                .clickable { difficulty = d },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                d ?: "Any",
                                color = if (on) Color.White else RpInk,
                                fontSize = 13.sp,
                                fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("TIME")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<Int?>(null, 15, 30, 60).forEach { m ->
                        val on = maxM == m
                        val chipShape = RoundedCornerShape(22.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(chipShape)
                                .background(if (on) RpInk else Color.Transparent)
                                .border(1.5.dp, if (on) RpInk else RpMuted, chipShape)
                                .clickable { maxMinutes = m },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (m == null) "Any" else "$m min",
                                color = if (on) Color.White else RpInk,
                                fontSize = 13.sp,
                                fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("SHOW ONLY")
                Spacer(Modifier.height(8.dp))
                FilterToggleRow("Uses my ingredients", pantryOnly) { pantryOnly = !pantryOnly }
                Spacer(Modifier.height(6.dp))
                FilterToggleRow("Hide recipes I saved", hideSaved) { hideSaved = !hideSaved }
                Spacer(Modifier.height(6.dp))
                FilterToggleRow("My shares", mineOnly) { mineOnly = !mineOnly }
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

            Spacer(Modifier.height(8.dp))
            filteredCookbooks.forEachIndexed { index, cb ->
                val mine = cb.authorId == myUid
                val alreadySaved = isCookbookSaved(cb, cookbooks)
                val cardShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(cardShape)
                        .background(Color.White)
                        .border(2.dp, RpInk, cardShape)
                        .clickable { openCookbookId = cb.id }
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
                            Text(cb.name, color = RpInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            if (cb.description.isNotBlank()) {
                                Text(cb.description, color = RpMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                "${cb.recipes.size} ${if (cb.recipes.size == 1) "recipe" else "recipes"}",
                                color = RpTomato,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LucideIcon(LucideKind.User, RpMuted, 12.dp)
                                Text(
                                    "${if (mine) "You" else cb.authorName} · ${cb.saves} ${if (cb.saves == 1L) "save" else "saves"}",
                                    color = RpMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pillShape = RoundedCornerShape(16.dp)
                        if (mine) {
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
                        Box(
                            Modifier
                                .clip(pillShape)
                                .background(RpMustard)
                                .border(1.5.dp, RpInk, pillShape)
                                .clickable { openCookbookId = cb.id }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Open", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                LucideIcon(LucideKind.BookOpen, RpInk, 14.dp)
                            }
                        }
                    }
                }
            }

            // Detail view, same layout as a cookbook in Saved.
            sharedCookbooks.firstOrNull { it.id == openCookbookId }?.let { cb ->
                CommunityCookbookDetailModal(
                    cookbook = cb,
                    mine = cb.authorId == myUid,
                    alreadySaved = isCookbookSaved(cb, cookbooks),
                    pantry = pantry,
                    tileColors = tileColors,
                    onSaveCookbook = { onSaveCookbook(cb) },
                    onUnshare = {
                        onUnshareCookbook(cb)
                        openCookbookId = null
                    },
                    onAddToCart = onAddToCart,
                    onDismiss = { openCookbookId = null }
                )
            }
        }
        }
    }
}

/** True when the user already has a cookbook with this name and the same recipes. */
private fun isCookbookSaved(cb: SharedCookbook, mine: List<Cookbook>): Boolean {
    val keys = cb.recipes.map { it.key }.toSet()
    return mine.any { it.name == cb.name && it.recipeKeys.toSet() == keys }
}

/** Opened community cookbook: same look as the saved cookbook dialog, but read-only with a Save action. */
@Composable
private fun CommunityCookbookDetailModal(
    cookbook: SharedCookbook,
    mine: Boolean,
    alreadySaved: Boolean,
    pantry: List<String>,
    tileColors: List<Color>,
    onSaveCookbook: () -> Unit,
    onUnshare: () -> Unit,
    onAddToCart: (Recipe) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(cookbook.name, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = RpInk)
                if (cookbook.description.isNotBlank()) {
                    Text(cookbook.description, fontSize = 13.sp, color = RpMuted, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LucideIcon(LucideKind.User, RpMuted, 12.dp)
                    Text(
                        "${if (mine) "You" else cookbook.authorName} · ${cookbook.saves} ${if (cookbook.saves == 1L) "save" else "saves"}",
                        fontSize = 12.sp,
                        color = RpMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val pillShape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .clip(pillShape)
                            .background(if (alreadySaved) RpMint else RpMustard)
                            .border(1.5.dp, RpInk, pillShape)
                            .clickable(enabled = !alreadySaved) { onSaveCookbook() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LucideIcon(if (alreadySaved) LucideKind.Check else LucideKind.Download, RpInk, 12.dp)
                            Text(
                                if (alreadySaved) "Saved" else "Save Cookbook",
                                color = RpInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (mine) {
                        Box(
                            Modifier
                                .clip(pillShape)
                                .border(1.5.dp, RpTomato, pillShape)
                                .clickable { onUnshare() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Unshare", color = RpTomato, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (cookbook.recipes.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("No recipes in this cookbook.", color = RpMuted, fontSize = 14.sp)
                } else {
                    cookbook.recipes.forEachIndexed { index, recipe ->
                        RecipeCard(
                            recipe = recipe,
                            userIngredients = pantry,
                            matched = matchCount(recipe, pantry),
                            total = recipe.ingredients.size,
                            featured = false,
                            tileColor = tileColors[index % tileColors.size],
                            actionLabel = "View",
                            actionFilled = false,
                            onAction = {},
                            onAddToCart = { onAddToCart(recipe) }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.ExtraBold, color = RpInk)
            }
        }
    )
}

/** A labelled on/off row used in the filter panel. */
@Composable
private fun FilterToggleRow(label: String, on: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (on) RpMint else RpOff)
            .border(1.5.dp, if (on) RpInk else RpOffBorder, shape)
            .clickable { onToggle() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = if (on) RpInk else RpOffText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (on) RpInk else Color.Transparent)
                .border(2.dp, if (on) RpInk else RpOffBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (on) LucideIcon(LucideKind.Check, Color.White, 13.dp)
        }
    }
}
