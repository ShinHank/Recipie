package com.example.recipie

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The four bottom tabs. */
internal enum class NavTab(val label: String, val icon: LucideKind) {
    Home("Home", LucideKind.House),
    Community("Community", LucideKind.Users),
    Saved("Saved", LucideKind.Bookmark),
    Cart("Cart", LucideKind.ShoppingCart)
}

/** Bottom tab bar with the same chunky ink-outline look as the rest of the app. */
@Composable
internal fun BottomNavBar(
    selected: NavTab,
    badges: Map<NavTab, Int>,
    onSelect: (NavTab) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(RpInk))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavTab.values().forEach { tab ->
                val isSel = tab == selected
                val shape = RoundedCornerShape(18.dp)
                val badge = badges[tab] ?: 0
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (isSel) RpMustard else Color.Transparent)
                            .then(if (isSel) Modifier.border(1.5.dp, RpInk, shape) else Modifier)
                            .clickable { onSelect(tab) }
                            .semantics {
                                contentDescription = tab.label
                                role = Role.Tab
                            }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            LucideIcon(tab.icon, if (isSel) RpInk else RpMuted, 22.dp)
                            if (badge > 0) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 10.dp, y = (-6).dp)
                                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                        .clip(CircleShape)
                                        .background(RpTomato)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (badge > 99) "99+" else "$badge",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tab.label,
                            color = if (isSel) RpInk else RpMuted,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Round profile button. Shows the user's initial once signed in, a person icon otherwise. */
@Composable
internal fun ProfileButton(signedIn: Boolean, name: String?, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (signedIn) RpMint else Color.White)
            .border(2.dp, RpInk, CircleShape)
            .clickable { onClick() }
            .semantics {
                contentDescription = if (signedIn) "Account" else "Sign in"
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        val initial = name?.trim()?.firstOrNull()?.uppercaseChar()
        if (signedIn && initial != null) {
            Text("$initial", color = RpInk, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        } else {
            LucideIcon(LucideKind.User, RpInk, 20.dp)
        }
    }
}

/**
 * Colourful page header shared by the Community, Saved and Cart tabs: recipie wordmark + profile button on top,
 * big title and subtitle.
 */
@Composable
internal fun TabHero(
    title: String,
    subtitle: String,
    color: Color,
    signedIn: Boolean,
    accountName: String?,
    onProfile: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(color, RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 26.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.wordmark_dark),
                contentDescription = "recipie",
                modifier = Modifier
                    .height(34.dp)
                    .offset(y = (-2).dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                trailing()
                IconPill(LucideKind.Info, "How it works", LocalOpenTutorial.current)
                ProfileButton(signedIn, accountName, onProfile)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            title,
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 40.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = RpInk.copy(alpha = 0.75f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** A real-looking search bar: magnifier icon, placeholder, and a clear (x) button once something is typed. */
@Composable
internal fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RpInk, shape)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LucideIcon(LucideKind.Search, RpInk, 20.dp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    color = RpMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(RpInk),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onValueChange("") }
                    .semantics {
                        contentDescription = "Clear search"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center
            ) { LucideIcon(LucideKind.X, RpInk, 18.dp) }
        }
    }
}

/** Small round icon button used in hero headers and toolbars. */
@Composable
internal fun IconPill(
    icon: LucideKind,
    description: String,
    onClick: () -> Unit,
    background: Color = Color.White,
    size: androidx.compose.ui.unit.Dp = 42.dp
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(2.dp, RpInk, CircleShape)
            .clickable { onClick() }
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) { LucideIcon(icon, RpInk, 20.dp) }
}

/** Chunky slider: outlined track, mustard fill, tomato thumb. Integer steps between [min] and [max]. */
@Composable
internal fun RpSlider(value: Int, min: Int, max: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val thumb = 30.dp
    val thumbPx = with(density) { thumb.toPx() }
    var widthPx by remember { mutableStateOf(0) }
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onChange)
    val frac = ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)

    fun update(x: Float) {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val f = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        val v = (min + f * (max - min)).roundToInt()
        if (v != currentValue) currentOnChange(v)
    }

    val trackShape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(min, max) { detectTapGestures { update(it.x) } }
            .pointerInput(min, max) {
                detectHorizontalDragGestures(
                    onDragStart = { update(it.x) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        update(change.position.x)
                    }
                )
            }
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(14.dp)
                .clip(trackShape)
                .background(Color.White)
                .border(2.dp, RpInk, trackShape)
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(with(density) { (thumbPx / 2f + frac * (widthPx - thumbPx).coerceAtLeast(0f)).toDp() })
                .height(14.dp)
                .clip(trackShape)
                .background(RpMustard)
                .border(2.dp, RpInk, trackShape)
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((frac * (widthPx - thumbPx).coerceAtLeast(0f)).roundToInt(), 0) }
                .size(thumb)
                .clip(CircleShape)
                .background(RpTomato)
                .border(2.5.dp, RpInk, CircleShape)
        )
    }
}

/** "Remove X?" confirmation shown after a long-press on a custom chip. */
@Composable
internal fun ConfirmRemoveDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(text, fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete", color = RpTomato, fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Small muted hint line, e.g. "Tap to toggle · hold to delete". */
@Composable
internal fun HintText(text: String) {
    Text(text, color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
}

/** Pastel palette cycled through chips so the filter/option screens aren't all grey outlines. */
internal val ChipPalette = listOf(RpMustard, RpMint, RpPeach)

/** Tile colour by cooking time: quick = mint, medium = mustard, long = peach, unknown = neutral. */
internal fun minutesColor(minutes: Int?): Color = when {
    minutes == null -> RpOff
    minutes <= 15 -> RpMint
    minutes <= 30 -> RpMustard
    else -> RpPeach
}

/** Opens the "how it works" tutorial from any header. Provided once in RecipeApp. */
internal val LocalOpenTutorial = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun TutorialDialog(onDismiss: () -> Unit) {
    val sections = listOf(
        Triple("Home · your kitchen", RpMustard, "Tap an ingredient to switch it on or off. Tap Edit (or hold one) to select ingredients to delete, and hold then drag a chip to reorder them. The magnifier searches, the sliders icon selects or unselects everything."),
        Triple("Home · preferences", RpMint, "Pick a cuisine, cooking difficulty, cooking time and tastes. Selected options turn green. Max ingredients limits how long each recipe's list is."),
        Triple("Home · dietary restrictions", RpPeach, "Turn a restriction on (red) and recipes avoid it. Ingredients that conflict are marked and switched off."),
        Triple("Find recipes", RpTomato, "Generates recipes from your switched-on ingredients. Cook a specific dish ignores your kitchen and writes a recipe for any dish you name."),
        Triple("Recipe cards", RpMustard, "The coloured tile shows cooking time: mint is 15 min or less, mustard up to 30, peach longer. Tap a card for ingredients and steps. Green items you have, red items are missing, and you can add those to your Cart."),
        Triple("Saved & cookbooks", RpMint, "Save recipes you like. Hold a saved recipe to add it to a cookbook, swipe it left to delete it. Open a cookbook to edit, share or delete it."),
        Triple("Community", RpMustard, "Browse recipes and cookbooks shared by other cooks. Save the ones you like, and share your own from Saved. Use search, Filter and the sort switch to narrow things down."),
        Triple("Cart", RpPeach, "Missing ingredients land here. Tick them off as you shop and clear what you've bought.")
    )
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How recipie works", fontWeight = FontWeight.ExtraBold, color = RpInk) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                sections.forEach { (title, color, body) ->
                    Column {
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            Modifier
                                .clip(shape)
                                .background(color)
                                .border(1.5.dp, RpInk, shape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(title, color = if (color == RpTomato) Color.White else RpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(body, color = RpInk, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got it", fontWeight = FontWeight.ExtraBold, color = RpGreen) }
        }
    )
}

/** Full-screen cookbook layout: coloured header (title, meta, actions) over a scrolling body. */
@Composable
internal fun CookbookScaffold(
    title: String,
    description: String,
    meta: String,
    color: Color,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(RpCream)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(color, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tile = RoundedCornerShape(16.dp)
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(tile)
                            .background(Color.White)
                            .border(2.dp, RpInk, tile),
                        contentAlignment = Alignment.Center
                    ) { LucideIcon(LucideKind.BookOpen, RpInk, 24.dp) }
                    Spacer(Modifier.weight(1f))
                    IconPill(LucideKind.X, "Close", onClose)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    title,
                    color = RpInk,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-1).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(description, color = RpInk.copy(alpha = 0.75f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(4.dp))
                Text(meta, color = RpInk.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    content = actions
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                content = content
            )
        }
    }
}

@Composable
internal fun CookbookActionButton(
    label: String,
    fill: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outline: Color = RpInk,
    icon: LucideKind? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .height(46.dp)
            .clip(shape)
            .background(fill)
            .border(2.dp, outline, shape)
            .clickable(enabled = enabled) { onClick() }
            .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            LucideIcon(icon, textColor, 16.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
