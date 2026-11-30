package com.example.recipie

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text,
        color = RpMuted,
        fontSize = 13.sp,
        letterSpacing = 1.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
internal fun CuisineChip(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null,
    selectedColor: Color = RpGreen
) {
    val shape = RoundedCornerShape(22.dp)
    // White text only reads on the default green; the pastel header colours need ink.
    val onSelected = if (selectedColor == RpGreen) Color.White else RpInk
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) selectedColor else Color.Transparent)
            .border(1.5.dp, if (selected) RpInk else RpMuted, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = if (selected) onSelected else RpInk,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            modifier = Modifier
                .clickable { onSelect() }
                .padding(
                    start = 14.dp,
                    end = if (onRemove != null) 6.dp else 14.dp,
                    top = 8.dp,
                    bottom = 8.dp
                )
        )
        if (onRemove != null) {
            Box(
                Modifier
                    .clickable { onRemove() }
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                RpIcon(RpIconKind.Close, if (selected) onSelected else RpMuted, 14.dp)
            }
        }
    }
}

@Composable
internal fun ScreenHeader(
    onBack: () -> Unit,
    savedCount: Int? = null,
    onOpenSaved: () -> Unit = {},
    cartCount: Int? = null,
    onOpenCart: () -> Unit = {}
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(2.dp, RpInk, CircleShape)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            RpIcon(RpIconKind.ArrowRight, RpInk, 22.dp, Modifier.rotate(180f))
        }
        Spacer(Modifier.width(10.dp))
        Image(
            painter = painterResource(id = R.drawable.wordmark_on_cream),
            contentDescription = "recipie",
            modifier = Modifier.height(34.dp).offset(y = (-2).dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cartCount != null) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(RpMustard)
                        .border(2.dp, RpInk, shape)
                        .clickable { onOpenCart() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Cart ($cartCount)", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (savedCount != null) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(RpMint)
                        .border(2.dp, RpInk, shape)
                        .clickable { onOpenSaved() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Saved ($savedCount)", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RpInk, shape)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(vertical = 13.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(RpInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier
                    .clickable { onChange("") }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                RpIcon(RpIconKind.Close, RpMuted, 16.dp)
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun RecipeCard(
    recipe: Recipe,
    userIngredients: List<String> = emptyList(),
    matched: Int,
    total: Int,
    featured: Boolean,
    tileColor: Color,
    actionLabel: String,
    actionFilled: Boolean,
    onAction: () -> Unit,
    onAddToCart: (() -> Unit)? = null,
    onAddToCookbook: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    byline: String? = null,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    shared: Boolean = false,
    /** A lone action button keeps the same width as in a two-button row (right half of the card). */
    halfWidthSingle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalTabAccent.current
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val minutes = minutesOf(recipe.time)
    val fg = if (featured) Color.White else RpInk
    val sub = if (featured) Color.White else RpMuted
    val shape = RoundedCornerShape(if (featured) 28.dp else 24.dp)
    val cuisineLabel = if (recipe.cuisine == "Any") "" else "${recipe.cuisine} · "

    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(shape)
            .background(if (featured) RpTomato else Color.White)
            .then(if (featured) Modifier else Modifier.border(2.dp, RpInk, shape))
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelect?.invoke() else expanded = !expanded },
                onLongClick = onAddToCookbook?.let { add ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        add()
                    }
                }
            )
            .padding(if (featured) 22.dp else 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode && !featured) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else Color.White)
                        .border(2.dp, RpInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) { if (selected) LucideIcon(LucideKind.Check, RpInk, 16.dp) }
                Spacer(Modifier.width(10.dp))
            }
            if (!featured) {
                Column(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(minutesColor(minutes)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        minutes?.toString() ?: "–",
                        color = RpInk,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("min", color = RpInk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                if (featured) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(RpMustard)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text("Top pick", color = RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    recipe.title,
                    color = fg,
                    fontSize = if (featured) 27.sp else 18.sp,
                    lineHeight = if (featured) 28.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (featured) "${cuisineLabel}Uses $matched of your $total ingredients · ${recipe.difficulty}"
                    else "$cuisineLabel${recipe.difficulty} · ${recipe.ingredients.size} ingredients",
                    color = sub,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                if (byline != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(byline, color = sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (!featured) {
                Spacer(Modifier.width(8.dp))
                LucideIcon(LucideKind.ChevronDown, sub, 20.dp, Modifier.rotate(if (expanded) 180f else 0f))
            }
            if (featured) {
                Spacer(Modifier.width(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        minutes?.toString() ?: "–",
                        color = Color.White,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("min", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(2.dp))
                    LucideIcon(LucideKind.ChevronDown, Color.White, 20.dp, Modifier.rotate(if (expanded) 180f else 0f))
                }
            }
        }
        if (expanded) {
            Spacer(Modifier.height(14.dp))
            Text("Ingredients", color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            val availableColor = Color(0xFF2E7D32)
            val missingColor = Color(0xFFD32F2F)
            val blockedColor = Color(0xFF7A6F66)
            val restrictions = LocalRestrictions.current
            val (blockedList, usableList) = recipe.ingredients.partition { isRestricted(it, restrictions) }
            val (availableList, missingList) = usableList.partition { item ->
                isIngredientAvailable(item, userIngredients)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (featured) Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(10.dp)
                        else Modifier
                    )
            ) {
                availableList.forEach {
                    Text("• $it", color = availableColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                missingList.forEach {
                    Text("• $it", color = missingColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                blockedList.forEach {
                    Text(
                        "• $it · not allowed",
                        color = blockedColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
            if (onAddToCart != null && missingList.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (featured) Color.White else LocalTabAccent.current)
                        .border(1.5.dp, RpInk, RoundedCornerShape(16.dp))
                        .clickable { onAddToCart() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RpIcon(RpIconKind.Cart, RpInk, 14.dp)
                        Text(
                            "Add ${missingList.size} missing to Cart",
                            color = RpInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            if (recipe.steps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Directions", color = fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                recipe.steps.forEachIndexed { i, step ->
                    Text("${i + 1}. $step", color = fg, fontSize = 13.sp, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
        }
        val buttonCount = if (selectionMode) 0 else listOf(secondaryLabel != null, actionLabel.isNotBlank()).count { it }
        if (buttonCount > 0) {
            Spacer(Modifier.height(12.dp))
            val pillShape = RoundedCornerShape(20.dp)
            val half = buttonCount == 1 && halfWidthSingle
            val fill = buttonCount > 1 || half
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = if (fill) Arrangement.spacedBy(8.dp) else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (half) Spacer(Modifier.weight(1f))
                val btnMod: Modifier = if (fill) Modifier.weight(1f) else Modifier
                if (secondaryLabel != null) {
                    Box(
                        btnMod
                            .height(40.dp)
                            .clip(pillShape)
                            .background(if (shared && !featured) accent else Color.Transparent)
                            .border(1.5.dp, if (featured) Color.White else RpInk, pillShape)
                            .clickable { onSecondary() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(secondaryLabel, color = if (shared && !featured) RpInk else fg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
                if (actionLabel.isNotBlank()) {
                    Box(
                        btnMod
                            .height(40.dp)
                            .clip(pillShape)
                            .background(if (actionFilled) LocalTabAccent.current else Color.Transparent)
                            .border(1.5.dp, if (featured) Color.White else RpInk, pillShape)
                            .clickable { onAction() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            actionLabel,
                            color = if (actionFilled) RpInk else fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

internal fun matchCount(recipe: Recipe, mine: List<String>): Int =
    mine.count { m -> recipe.ingredients.any { it.contains(m, ignoreCase = true) } }

internal fun minutesOf(time: String): Int? {
    val hours = Regex("(\\d+)\\s*(?:hours|hour|hrs|hr|h)\\b", RegexOption.IGNORE_CASE)
        .find(time)?.groupValues?.get(1)?.toIntOrNull()
    val mins = Regex("(\\d+)\\s*(?:minutes|minute|mins|min|m)\\b", RegexOption.IGNORE_CASE)
        .find(time)?.groupValues?.get(1)?.toIntOrNull()
    if (hours != null || mins != null) return (hours ?: 0) * 60 + (mins ?: 0)
    return Regex("\\d+").find(time)?.value?.toIntOrNull()
}

@Composable
internal fun AuthField(value: String, onChange: (String) -> Unit, placeholder: String, password: Boolean = false) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RpInk, shape)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(RpInk),
            visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (password) KeyboardType.Password else KeyboardType.Email,
                imeAction = if (password) ImeAction.Done else ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}


/** Fires [onHold] once if a finger stays down (without moving or lifting) for [millis]. Doesn't block taps or scrolling. */
internal fun Modifier.holdToActivate(millis: Long, key: Any? = null, onHold: () -> Unit): Modifier = pointerInput(millis, key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val released = withTimeoutOrNull(millis) {
            var done = false
            while (!done) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val c = ev.changes.firstOrNull { it.id == down.id }
                done = c == null || !c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop
            }
            true
        }
        if (released == null) {
            onHold()
            // Swallow the rest of this touch so lifting the finger doesn't also expand the card.
            do {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                ev.changes.forEach { it.consume() }
            } while (ev.changes.any { it.pressed })
        }
    }
}


