package com.example.recipie

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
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
    onReorderPantry: (Int, Int) -> Unit,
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
    maxMinutes: Int?,
    onMaxMinutes: (Int?) -> Unit,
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
    onCookDish: (String) -> Unit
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
    var draggingName by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val chipRects = remember { HashMap<String, androidx.compose.ui.geometry.Rect>() }

    val haptics = LocalHapticFeedback.current
    var pendingRemoveCuisine by remember { mutableStateOf<String?>(null) }
    var pendingRemoveTaste by remember { mutableStateOf<String?>(null) }
    pendingRemoveCuisine?.let { name ->
        ConfirmRemoveDialog(
            title = "Delete cuisine?",
            text = "\"$name\" will be removed from your cuisines.",
            onConfirm = { onRemoveCuisine(name); pendingRemoveCuisine = null },
            onDismiss = { pendingRemoveCuisine = null }
        )
    }
    pendingRemoveTaste?.let { name ->
        ConfirmRemoveDialog(
            title = "Delete taste?",
            text = "\"$name\" will be removed from your tastes.",
            onConfirm = { onRemoveTaste(name); pendingRemoveTaste = null },
            onDismiss = { pendingRemoveTaste = null }
        )
    }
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

    if (showDish) {
        AlertDialog(
            onDismissRequest = { showDish = false },
            title = { Text("Cook a specific dish", fontWeight = FontWeight.ExtraBold, color = RpInk) },
            text = {
                Column {
                    Text(
                        "Name any dish and we'll write the full recipe. Your kitchen items are ignored for this.",
                        fontSize = 13.sp,
                        color = RpMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    SearchBar(dishInput, { dishInput = it.take(80) }, "e.g. Chicken adobo")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = dishInput.isNotBlank() && !isLoading,
                    onClick = {
                        showDish = false
                        onCookDish(dishInput)
                    }
                ) { Text("Cook", fontWeight = FontWeight.ExtraBold, color = if (dishInput.isBlank() || isLoading) RpMuted else RpTomato) }
            },
            dismissButton = { TextButton(onClick = { showDish = false }) { Text("Cancel", color = RpInk) } }
        )
    }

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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconPill(LucideKind.Info, "How it works", LocalOpenTutorial.current)
                        ProfileButton(signedIn, accountName, onOpenAccount)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "What's in your fridge?",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
                                        contentDescription = "Select all or unselect all"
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
                                        text = { Text("Unselect all") },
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
                                .background(if (editMode) RpGreen else Color.Transparent)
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
                                val isDragging = draggingName == item.name
                                Box(
                                    Modifier
                                        .onGloballyPositioned { chipRects[item.name] = it.boundsInRoot() }
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .offset { if (isDragging) IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) else IntOffset.Zero }
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .then(
                                            if (editMode) Modifier.pointerInput(item.name, pantry) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        draggingName = item.name
                                                        dragOffset = Offset.Zero
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        dragOffset += amount
                                                    },
                                                    onDragEnd = {
                                                        val from = draggingName
                                                        val rect = from?.let { chipRects[it] }
                                                        if (from != null && rect != null) {
                                                            val center = rect.center + dragOffset
                                                            val target = chipRects.entries
                                                                .firstOrNull { it.key != from && it.value.contains(center) }?.key
                                                            if (target != null) {
                                                                val f = pantry.indexOfFirst { it.name == from }
                                                                val t = pantry.indexOfFirst { it.name == target }
                                                                if (f >= 0 && t >= 0) onReorderPantry(f, t)
                                                            }
                                                        }
                                                        draggingName = null
                                                        dragOffset = Offset.Zero
                                                    },
                                                    onDragCancel = {
                                                        draggingName = null
                                                        dragOffset = Offset.Zero
                                                    }
                                                )
                                            }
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
                                            LucideIcon(LucideKind.Ban, RpTomato, 13.dp)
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
                            Spacer(Modifier.height(10.dp))
                            HintText("Hold and drag a chip to reorder")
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
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "DIETARY RESTRICTIONS · ${dietaryRestrictions.count { it.on }}",
                        color = RpMuted,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (dietaryRestrictions.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!editModeRestriction) {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (showSearchRestriction) RpInk.copy(alpha = 0.1f) else Color.Transparent)
                                        .clickable {
                                            showSearchRestriction = !showSearchRestriction
                                            if (!showSearchRestriction) restrictionQuery = ""
                                        }
                                        .semantics {
                                            contentDescription = "Search restrictions"
                                            role = Role.Button
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    RpIcon(RpIconKind.Search, RpInk, 20.dp)
                                }
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable { showMenuRestriction = true }
                                        .semantics {
                                            contentDescription = "Select all or unselect all restrictions"
                                            role = Role.Button
                                        },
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
                                            text = { Text("Unselect all") },
                                            onClick = {
                                                onSetAllRestrictions(false)
                                                showMenuRestriction = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box(
                                Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (editModeRestriction) RpTomato else Color.Transparent)
                                    .border(1.5.dp, RpInk, RoundedCornerShape(20.dp))
                                    .clickable {
                                        editModeRestriction = !editModeRestriction
                                        if (!editModeRestriction) selectedRestrictionsForDelete = emptySet()
                                    }
                                    .semantics {
                                        contentDescription = "Edit restrictions"
                                        role = Role.Button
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
                    }
                }
                Spacer(Modifier.height(10.dp))
                val addRestrictionNow = {
                    if (restrictionInput.isNotBlank()) {
                        onAddRestriction(restrictionInput)
                        restrictionInput = ""
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(2.dp, RpInk, RoundedCornerShape(22.dp))
                        .padding(start = 18.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        if (restrictionInput.isEmpty()) {
                            Text("e.g. Peanuts, Gluten, Pork", color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                        BasicTextField(
                            value = restrictionInput,
                            onValueChange = { restrictionInput = it },
                            singleLine = true,
                            textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(RpInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addRestrictionNow() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RpMustard)
                            .clickable { addRestrictionNow() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (dietaryRestrictions.isEmpty()) {
                    Text("No restrictions yet.", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                } else {
                    if (showSearchRestriction) {
                        SearchField(restrictionQuery, { restrictionQuery = it }, "Search restrictions")
                        Spacer(Modifier.height(12.dp))
                    }
                    val rq = restrictionQuery.trim()
                    val visibleRestrictions = dietaryRestrictions.filter { rq.isEmpty() || it.name.contains(rq, ignoreCase = true) }
                    if (visibleRestrictions.isEmpty()) {
                        Text("Nothing matches \"$rq\".", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleRestrictions.forEach { item ->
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
                                    item.on -> RpInk
                                    else -> RpOffBorder
                                }
                                val textColor = when {
                                    editModeRestriction && isSelectedForDelete -> Color.White
                                    editModeRestriction -> RpInk
                                    item.on -> Color.White
                                    else -> RpOffText
                                }
                                Box(
                                    Modifier
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.5.dp, borderColor, shape)
                                        .then(
                                            if (editModeRestriction) Modifier
                                            else Modifier.holdToActivate(1000L, item.name) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                editModeRestriction = true
                                                selectedRestrictionsForDelete = setOf(item.name)
                                            }
                                        )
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
                                        if (editModeRestriction) {
                                            // Same slot in edit mode so chips never reflow.
                                            if (isSelectedForDelete) LucideIcon(LucideKind.Check, Color.White, 14.dp)
                                            else Spacer(Modifier.size(14.dp))
                                        } else if (item.on) {
                                            LucideIcon(LucideKind.Ban, Color.White, 14.dp)
                                        }
                                        Text(item.name, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                        if (editModeRestriction) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(if (selectedRestrictionsForDelete.isEmpty()) RpMuted else RpTomato)
                                    .clickable(enabled = selectedRestrictionsForDelete.isNotEmpty()) {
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
                        } else {
                            Spacer(Modifier.height(8.dp))
                            HintText("Tap to turn on or off · hold to delete")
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
                cuisineList.chunked(3).forEachIndexed { rowIdx, chunk ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chunk.forEachIndexed { colIdx, item ->
                            val isOwn = item == "+ Your own"
                            val isCustom = customCuisines.contains(item)
                            val selected = item == cuisine
                            val bg = if (isOwn && showCustom) RpMustard else if (selected) RpGreen
                            else if (isOwn) Color.White else ChipPalette[(rowIdx + colIdx) % ChipPalette.size]
                            val borderCol = RpInk
                            val textCol = if (selected) Color.White else RpInk

                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(bg)
                                    .border(1.5.dp, borderCol, RoundedCornerShape(22.dp))
                                    .then(
                                        // Only your own cuisines can be removed; the built-in ones never can.
                                        if (isCustom) Modifier.holdToActivate(700L, item) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            pendingRemoveCuisine = item
                                        } else Modifier
                                    )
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
                            }
                        }
                        repeat(3 - chunk.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (customCuisines.isNotEmpty() && !showCustom) {
                    HintText("Hold one of your own cuisines to delete it")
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
                                .background(RpTomato)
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
                        val tint = when (option) {
                            "Easy" -> RpMint
                            "Medium" -> RpMustard
                            "Hard" -> RpPeach
                            else -> Color.White
                        }
                        val bg = if (selected) RpGreen else tint
                        val borderCol = RpInk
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

                // ---- COOKING TIME (same options as the Community filter)
                Spacer(Modifier.height(26.dp))
                SectionLabel("COOKING TIME")
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf<Int?>(null, 15, 30, 60).forEach { m ->
                        val selected = maxMinutes == m
                        val tint = when (m) {
                            15 -> RpMint
                            30 -> RpMustard
                            60 -> RpPeach
                            else -> Color.White
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (selected) RpGreen else tint)
                                .border(1.5.dp, RpInk, RoundedCornerShape(22.dp))
                                .clickable { onMaxMinutes(m) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (m == null) "Any" else "≤ $m min",
                                color = if (selected) Color.White else RpInk,
                                fontSize = 13.sp,
                                maxLines = 1,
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
                    (TASTE_OPTIONS + customTastes).forEachIndexed { tasteIdx, taste ->
                        val selected = selectedTastes.contains(taste)
                        val isCustomTaste = customTastes.contains(taste)
                        val shape = RoundedCornerShape(22.dp)
                        Row(
                            Modifier
                                .clip(shape)
                                .background(if (selected) RpGreen else ChipPalette[tasteIdx % ChipPalette.size])
                                .border(1.5.dp, RpInk, shape)
                                .then(
                                    if (isCustomTaste) Modifier.holdToActivate(700L, taste) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        pendingRemoveTaste = taste
                                    } else Modifier
                                )
                                .clickable { onToggleTaste(taste) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (selected) {
                                RpIcon(RpIconKind.Check, Color.White, 14.dp)
                            }
                            Text(
                                taste,
                                color = if (selected) Color.White else RpInk,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                    val ownShape = RoundedCornerShape(22.dp)
                    Box(
                        Modifier
                            .clip(ownShape)
                            .background(if (showCustomTaste) RpMustard else Color.White)
                            .border(1.5.dp, RpInk, ownShape)
                            .clickable { showCustomTaste = !showCustomTaste }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text("+ Your own", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (customTastes.isNotEmpty() && !showCustomTaste) {
                    Spacer(Modifier.height(8.dp))
                    HintText("Hold one of your own tastes to delete it")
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
                                .background(RpTomato)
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
                    Spacer(Modifier.height(10.dp))
                    RpSlider(
                        value = maxIngredients,
                        min = 2,
                        max = 20,
                        onChange = { onMaxIngredientsChange(it.coerceIn(2, 20)) }
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("2", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("20", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    .background(RpTomato)
                    .border(2.dp, RpInk, RoundedCornerShape(34.dp))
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
                val timePart = if (maxMinutes == null) "" else " · ≤ $maxMinutes min"
                val subtitleText = when {
                    isLoading -> "Please wait..."
                    activeCount == 0 -> "Add an ingredient to start"
                    else -> "${if (activeCount == 1) "1 ingredient" else "$activeCount ingredients"} · ${if (cuisine == "Any") "Any cuisine" else cuisine}$diffPart$timePart$tastePart"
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
            Spacer(Modifier.height(10.dp))
            val dishShape = RoundedCornerShape(26.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(dishShape)
                    .background(RpMustard)
                    .border(2.dp, RpInk, dishShape)
                    .clickable { showDish = true }
                    .semantics { role = Role.Button },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LucideIcon(LucideKind.BookOpen, RpInk, 20.dp)
                Spacer(Modifier.width(10.dp))
                Text("Cook a specific dish", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
