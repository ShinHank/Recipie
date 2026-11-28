package com.example.recipie

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun HomeScreen(
    input: String,
    onInputChange: (String) -> Unit,
    pantry: List<PantryItem>,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRemoveMany: (Set<String>) -> Unit,
    onSetAll: (Boolean) -> Unit,
    cuisine: String,
    onCuisine: (String) -> Unit,
    customCuisines: List<String>,
    onAddCuisine: (String) -> Unit,
    onRemoveCuisine: (String) -> Unit,
    maxIngredients: Int,
    onMaxIngredientsChange: (Int) -> Unit,
    selectedTastes: List<String>,
    onToggleTaste: (String) -> Unit,
    customTastes: List<String>,
    onAddTaste: (String) -> Unit,
    onRemoveTaste: (String) -> Unit,
    difficulty: String,
    onDifficulty: (String) -> Unit,
    dietaryRestrictions: List<DietaryItem>,
    activeRestrictions: List<String>,
    onAddRestriction: (String) -> Unit,
    onToggleRestriction: (String) -> Unit,
    onRemoveRestriction: (String) -> Unit,
    onRemoveManyRestrictions: (Set<String>) -> Unit,
    onSetAllRestrictions: (Boolean) -> Unit,
    saved: List<Recipe>,
    cart: List<CartItem>,
    onOpenSaved: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenCommunity: () -> Unit,
    accountName: String?,
    signedIn: Boolean,
    onOpenAccount: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onFind: () -> Unit,
    onCookDish: (String) -> Unit,
    onWeb: () -> Unit
) {
    var pantryQuery by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf(false) }
    var selectedForDelete by remember { mutableStateOf(setOf<String>()) }
    var showSearch by remember { mutableStateOf(false) }
    var restrictionInput by remember { mutableStateOf("") }
    var restrictionQuery by remember { mutableStateOf("") }
    var editModeRestriction by remember { mutableStateOf(false) }
    var selectedRestrictionsForDelete by remember { mutableStateOf(setOf<String>()) }
    var showSearchRestriction by remember { mutableStateOf(false) }
    var showMenuRestriction by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    var showCustom by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }
    var dishInput by remember { mutableStateOf("") }
    var showDish by remember { mutableStateOf(false) }
    var showCustomTaste by remember { mutableStateOf(false) }
    var customTasteInput by remember { mutableStateOf("") }
    val chipColors = listOf(RpMustard, RpMint, RpPeach)

    var bottomBarHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomBarHeightDp + 16.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(RpTomato, RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 44.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.wordmark_on_tomato),
                        contentDescription = "recipie",
                        modifier = Modifier
                            .height(34.dp)
                            .offset(y = (-2).dp),
                        contentScale = ContentScale.Fit
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(1.5.dp, RpInk, RoundedCornerShape(18.dp))
                                .clickable { onOpenCommunity() }
                                .semantics {
                                    contentDescription = "Community recipes"
                                    role = Role.Button
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Community", color = RpInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        val unboughtCount = cart.count { !it.bought }
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.5.dp, RpInk, CircleShape)
                                    .clickable { onOpenCart() }
                                    .semantics {
                                        contentDescription = "Shopping cart"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Cart, RpInk, 18.dp)
                            }
                            if (unboughtCount > 0) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(CircleShape)
                                        .background(RpMustard)
                                        .border(1.5.dp, RpInk, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$unboughtCount",
                                        color = RpInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.5.dp, RpInk, CircleShape)
                                    .clickable { onOpenSaved() }
                                    .semantics {
                                        contentDescription = "Saved recipes"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Bookmark, RpInk, 19.dp)
                            }
                            if (saved.isNotEmpty()) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(CircleShape)
                                        .background(RpMustard)
                                        .border(1.5.dp, RpInk, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${saved.size}",
                                        color = RpInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "What's in your fridge?",
                        color = Color.White,
                        fontSize = 30.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.5).sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .widthIn(max = 130.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (signedIn) RpMint else RpMustard)
                            .border(1.5.dp, RpInk, RoundedCornerShape(18.dp))
                            .clickable { onOpenAccount() }
                            .semantics {
                                contentDescription = if (signedIn) "Account" else "Sign in"
                                role = Role.Button
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (signedIn) (accountName ?: "Account") else "Sign in",
                            color = RpInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // The input bar overlaps the bottom edge of the hero block.
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val pull = 26.dp.roundToPx()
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
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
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
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                // ---- IN YOUR KITCHEN: permanent pantry with on/off toggles
                val activeCount = pantry.count { item -> item.on }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "IN YOUR KITCHEN · $activeCount",
                        color = RpMuted,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!editMode) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (showSearch) RpInk.copy(alpha = 0.1f) else Color.Transparent)
                                    .clickable {
                                        showSearch = !showSearch
                                        if (!showSearch) pantryQuery = ""
                                    }
                                    .semantics {
                                        contentDescription = "Search ingredients"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Search, RpInk, 20.dp)
                            }
                            var showMenu by remember { mutableStateOf(false) }
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showMenu = true }
                                    .semantics {
                                        contentDescription = "Select all or clear"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RpIcon(RpIconKind.Tune, RpInk, 20.dp)
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Select all") },
                                        onClick = {
                                            onSetAll(true)
                                            showMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear all") },
                                        onClick = {
                                            onSetAll(false)
                                            showMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (editMode) RpInk else Color.Transparent)
                                .border(1.5.dp, RpInk, RoundedCornerShape(20.dp))
                                .clickable {
                                    editMode = !editMode
                                    if (!editMode) selectedForDelete = emptySet()
                                }
                                .semantics {
                                    contentDescription = "Edit ingredients"
                                    role = Role.Button
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (editMode) "Done" else "Edit",
                                color = if (editMode) Color.White else RpInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (pantry.isEmpty()) {
                    Text(
                        "No ingredients yet.",
                        color = RpMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    if (showSearch) {
                        SearchField(pantryQuery, { pantryQuery = it }, "Search your ingredients")
                        Spacer(Modifier.height(12.dp))
                    }
                    val q = pantryQuery.trim()
                    val visible = pantry.withIndex().filter { q.isEmpty() || it.value.name.contains(q, ignoreCase = true) }
                    if (visible.isEmpty()) {
                        Text("Nothing matches \"$q\".", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visible.forEach { (index, item) ->
                                val shape = RoundedCornerShape(22.dp)
                                val isSelectedForDelete = selectedForDelete.contains(item.name)
                                val restricted = isRestricted(item.name, activeRestrictions)
                                val bg = when {
                                    editMode && isSelectedForDelete -> RpTomato
                                    editMode -> RpMint
                                    item.on -> chipColors[index % chipColors.size]
                                    else -> RpOff
                                }
                                val borderColor = when {
                                    editMode && isSelectedForDelete -> RpTomato
                                    editMode -> RpInk
                                    restricted -> Color(0xFFE57373)
                                    item.on -> RpInk
                                    else -> RpOffBorder
                                }
                                val textColor = when {
                                    editMode && isSelectedForDelete -> Color.White
                                    item.on || editMode -> RpInk
                                    else -> RpOffText
                                }
                                val showCheck = item.on
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .then(
                                            if (editMode) Modifier
                                            else Modifier.holdToActivate(1000L, item.name) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                editMode = true
                                                selectedForDelete = setOf(item.name)
                                            }
                                        )
                                        .clickable {
                                            if (editMode) {
                                                selectedForDelete = if (isSelectedForDelete) {
                                                    selectedForDelete - item.name
                                                } else {
                                                    selectedForDelete + item.name
                                                }
                                            } else {
                                                onToggle(item.name)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (showCheck) {
                                            // Same slot in edit mode (empty unless selected) so chips never reflow.
                                            if (editMode && !isSelectedForDelete) {
                                                Spacer(Modifier.size(15.dp))
                                            } else {
                                                RpIcon(RpIconKind.Check, if (editMode) Color.White else RpInk, 15.dp)
                                            }
                                        } else if (restricted) {
                                            Text("🚫", fontSize = 12.sp)
                                        }
                                        Text(
                                            item.name,
                                            color = textColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                        if (editMode) {
                            // Always present in edit mode (greyed until something is selected) so nothing jumps.
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(if (selectedForDelete.isEmpty()) RpMuted else RpTomato)
                                    .clickable(enabled = selectedForDelete.isNotEmpty()) {
                                        onRemoveMany(selectedForDelete)
                                        selectedForDelete = emptySet()
                                        editMode = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Delete Selected (${selectedForDelete.size})",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // ---- DIETARY RESTRICTIONS
                Spacer(Modifier.height(26.dp))
                SectionLabel("DIETARY RESTRICTIONS")
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, RpOffBorder, RoundedCornerShape(20.dp))
                        .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        if (restrictionInput.isEmpty()) {
                            Text(
                                "Add restriction",
                                color = RpMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BasicTextField(
                            value = restrictionInput,
                            onValueChange = { restrictionInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = RpInk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(RpInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (restrictionInput.isNotBlank()) {
                                    onAddRestriction(restrictionInput)
                                    restrictionInput = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RpInk)
                            .clickable {
                                if (restrictionInput.isNotBlank()) {
                                    onAddRestriction(restrictionInput)
                                    restrictionInput = ""
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (dietaryRestrictions.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (showSearchRestriction) RpMustard else Color.White)
                                .border(1.5.dp, RpInk, CircleShape)
                                .clickable {
                                    showSearchRestriction = !showSearchRestriction
                                    if (!showSearchRestriction) restrictionQuery = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            RpIcon(RpIconKind.Search, RpInk, 18.dp)
                        }
                        Spacer(Modifier.width(6.dp))
                        if (!editModeRestriction) {
                            Box {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, RpInk, CircleShape)
                                        .clickable { showMenuRestriction = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    RpIcon(RpIconKind.Tune, RpInk, 20.dp)
                                    DropdownMenu(
                                        expanded = showMenuRestriction,
                                        onDismissRequest = { showMenuRestriction = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Select all") },
                                            onClick = {
                                                onSetAllRestrictions(true)
                                                showMenuRestriction = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Clear all") },
                                            onClick = {
                                                onSetAllRestrictions(false)
                                                showMenuRestriction = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (editModeRestriction) RpInk else Color.Transparent)
                                .border(1.5.dp, RpInk, RoundedCornerShape(20.dp))
                                .clickable {
                                    editModeRestriction = !editModeRestriction
                                    if (!editModeRestriction) selectedRestrictionsForDelete = emptySet()
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (editModeRestriction) "Done" else "Edit",
                                color = if (editModeRestriction) Color.White else RpInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (dietaryRestrictions.isEmpty()) {
                    Text(
                        "No restrictions yet.",
                        color = RpMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    if (showSearchRestriction) {
                        SearchField(restrictionQuery, { restrictionQuery = it }, "Search restrictions")
                        Spacer(Modifier.height(12.dp))
                    }
                    val rq = restrictionQuery.trim()
                    val visibleRestrictions = dietaryRestrictions.withIndex().filter { rq.isEmpty() || it.value.name.contains(rq, ignoreCase = true) }
                    if (visibleRestrictions.isEmpty()) {
                        Text("Nothing matches \"$rq\".", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleRestrictions.forEach { (index, item) ->
                                val shape = RoundedCornerShape(22.dp)
                                val isSelectedForDelete = selectedRestrictionsForDelete.contains(item.name)
                                val bg = when {
                                    editModeRestriction && isSelectedForDelete -> RpTomato
                                    editModeRestriction -> RpMint
                                    item.on -> RpTomato
                                    else -> RpOff
                                }
                                val borderColor = when {
                                    editModeRestriction && isSelectedForDelete -> RpTomato
                                    editModeRestriction -> RpInk
                                    item.on -> RpTomato
                                    else -> RpOffBorder
                                }
                                val textColor = when {
                                    editModeRestriction && isSelectedForDelete -> Color.White
                                    item.on -> Color.White
                                    else -> RpOffText
                                }
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .clickable {
                                            if (editModeRestriction) {
                                                selectedRestrictionsForDelete = if (isSelectedForDelete) {
                                                    selectedRestrictionsForDelete - item.name
                                                } else {
                                                    selectedRestrictionsForDelete + item.name
                                                }
                                            } else {
                                                onToggleRestriction(item.name)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.on && !editModeRestriction) {
                                            Text("🚫", fontSize = 12.sp)
                                        }
                                        Text(
                                            item.name,
                                            color = textColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                        if (editModeRestriction && selectedRestrictionsForDelete.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(RpTomato)
                                    .clickable {
                                        onRemoveManyRestrictions(selectedRestrictionsForDelete)
                                        selectedRestrictionsForDelete = emptySet()
                                        editModeRestriction = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Delete Selected (${selectedRestrictionsForDelete.size})",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // ---- CUISINE (3-column grid)
                Spacer(Modifier.height(26.dp))
                SectionLabel("CUISINE")
                Spacer(Modifier.height(12.dp))
                val cuisineList = BASE_CUISINES + customCuisines + "+ Your own"
                var cuisineFontSp by remember { mutableStateOf(13f) }
                LaunchedEffect(customCuisines) {
                    cuisineFontSp = 13f
                }
                cuisineList.chunked(3).forEach { chunk ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chunk.forEach { item ->
                            val isOwn = item == "+ Your own"
                            val isCustom = customCuisines.contains(item)
                            val selected = item == cuisine
                            val bg = if (isOwn && showCustom) RpMustard else if (selected) RpInk else Color.Transparent
                            val borderCol = if (selected) RpInk else RpMuted
                            val textCol = if (selected) Color.White else RpInk

                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(bg)
                                    .border(1.5.dp, borderCol, RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (isOwn) {
                                            showCustom = !showCustom
                                        } else {
                                            onCuisine(item)
                                        }
                                    }
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    item,
                                    color = textCol,
                                    fontSize = cuisineFontSp.sp,
                                    fontWeight = if (isOwn || selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    onTextLayout = { textLayoutResult ->
                                        if (textLayoutResult.hasVisualOverflow && cuisineFontSp > 11f) {
                                            cuisineFontSp -= 0.5f
                                        }
                                    }
                                )
                                if (isCustom) {
                                    Box(
                                        Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(36.dp)
                                            .clickable { onRemoveCuisine(item) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        RpIcon(RpIconKind.Close, if (selected) Color.White else RpMuted, 12.dp)
                                    }
                                }
                            }
                        }
                        repeat(3 - chunk.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (showCustom) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SearchField(customInput, { customInput = it }, "Add your own cuisine")
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RpInk)
                                .clickable {
                                    onAddCuisine(customInput)
                                    customInput = ""
                                    showCustom = false
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // ---- COOKING DIFFICULTY
                Spacer(Modifier.height(26.dp))
                SectionLabel("COOKING DIFFICULTY")
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DIFFICULTY_OPTIONS.forEach { option ->
                        val selected = option == difficulty
                        val bg = if (selected) RpInk else Color.Transparent
                        val borderCol = if (selected) RpInk else RpMuted
                        val textCol = if (selected) Color.White else RpInk

                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(bg)
                                .border(1.5.dp, borderCol, RoundedCornerShape(22.dp))
                                .clickable { onDifficulty(option) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                option,
                                color = textCol,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                // ---- TASTE PREFERENCE (Sweet, Salty, Sour, Bitter, Umami, Spicy)
                Spacer(Modifier.height(26.dp))
                SectionLabel("TASTE PREFERENCE")
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (TASTE_OPTIONS + customTastes).forEach { taste ->
                        val selected = selectedTastes.contains(taste)
                        val isCustomTaste = customTastes.contains(taste)
                        val shape = RoundedCornerShape(22.dp)
                        val bg = if (selected) RpMustard else Color.White
                        val borderColor = if (selected) RpInk else RpOffBorder
                        Row(
                            Modifier
                                .clip(shape)
                                .background(bg)
                                .border(1.5.dp, borderColor, shape),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                Modifier
                                    .clickable { onToggleTaste(taste) }
                                    .padding(
                                        start = 14.dp,
                                        end = if (isCustomTaste) 6.dp else 14.dp,
                                        top = 9.dp,
                                        bottom = 9.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selected) {
                                    RpIcon(RpIconKind.Check, RpInk, 14.dp)
                                }
                                Text(
                                    taste,
                                    color = RpInk,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                )
                            }
                            if (isCustomTaste) {
                                Box(
                                    Modifier
                                        .clickable { onRemoveTaste(taste) }
                                        .padding(start = 4.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RpIcon(RpIconKind.Close, RpMuted, 14.dp)
                                }
                            }
                        }
                    }
                    val ownShape = RoundedCornerShape(22.dp)
                    Box(
                        Modifier
                            .clip(ownShape)
                            .background(if (showCustomTaste) RpMustard else Color.Transparent)
                            .border(1.5.dp, if (showCustomTaste) RpInk else RpMuted, ownShape)
                            .clickable { showCustomTaste = !showCustomTaste }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text("+ Your own", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (showCustomTaste) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SearchField(customTasteInput, { customTasteInput = it }, "Add your own taste")
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RpInk)
                                .clickable {
                                    if (customTasteInput.isNotBlank()) {
                                        onAddTaste(customTasteInput)
                                        customTasteInput = ""
                                        showCustomTaste = false
                                    }
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // ---- MAX INGREDIENTS
                Spacer(Modifier.height(26.dp))
                SectionLabel("MAX INGREDIENTS")
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(2.dp, RpInk, RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            "Up to",
                            color = RpMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                "$maxIngredients",
                                color = RpInk,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                " ingredients",
                                color = RpMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = maxIngredients.toFloat(),
                        onValueChange = { onMaxIngredientsChange(it.roundToInt().coerceIn(2, 20)) },
                        valueRange = 2f..20f,
                        steps = 17,
                        colors = SliderDefaults.colors(
                            thumbColor = RpTomato,
                            activeTrackColor = RpTomato,
                            inactiveTrackColor = RpOffBorder
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("2", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("20", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // ---- COOK A SPECIFIC DISH (optional, collapsed by default): ignores the pantry
                Spacer(Modifier.height(26.dp))
                val dishShape = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(dishShape)
                        .border(1.5.dp, RpMuted, dishShape)
                        .clickable { showDish = !showDish }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Cook a specific dish",
                        color = RpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(if (showDish) "▴" else "▾", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (showDish) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SearchField(dishInput, { dishInput = it.take(80) }, "e.g. Chicken adobo")
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (dishInput.isBlank() || isLoading) RpMuted else RpTomato)
                                .clickable(enabled = dishInput.isNotBlank() && !isLoading) { onCookDish(dishInput) }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cook", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomBarHeightPx = it.height }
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
                    .height(68.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(RpInk)
                    .clickable(enabled = !isLoading) { onFind() }
                    .padding(start = 24.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val activeCount = pantry.count { it.on }
                val diffPart = if (difficulty == "Any") "" else " · $difficulty"
                val tastePart = when {
                    selectedTastes.isEmpty() -> ""
                    selectedTastes.size == 1 -> " · ${selectedTastes[0]}"
                    selectedTastes.size == 2 -> " · ${selectedTastes[0]} & ${selectedTastes[1]}"
                    else -> " · ${selectedTastes.joinToString("+")}"
                }
                val subtitleText = when {
                    isLoading -> "Please wait..."
                    activeCount == 0 -> "Add an ingredient to start"
                    else -> "${if (activeCount == 1) "1 ingredient" else "$activeCount ingredients"} · ${if (cuisine == "Any") "Any cuisine" else cuisine}$diffPart$tastePart"
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isLoading) "Cooking..." else "Find recipes",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitleText,
                        color = Color(0xFFD5CEC6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        RpIcon(RpIconKind.ArrowRight, RpInk, 22.dp)
                    }
                }
            }
            Text(
                "Search the web instead",
                color = RpInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onWeb() }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}
