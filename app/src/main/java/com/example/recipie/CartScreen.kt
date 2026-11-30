package com.example.recipie

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun CartScreen(
    cart: List<CartItem>,
    onToggleBought: (CartItem) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onClearBought: () -> Unit,
    onSetAllBought: (Boolean) -> Unit = {},
    onAddItem: (String) -> Unit,
    signedIn: Boolean = false,
    accountName: String? = null,
    onOpenAccount: () -> Unit = {},
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val unboughtCount = cart.count { !it.bought }
    val boughtCount = cart.count { it.bought }
    val addNow = {
        if (input.isNotBlank()) {
            onAddItem(input)
            input = ""
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TabHero(
            title = "Shopping",
            subtitle = if (cart.isEmpty()) "Nothing to buy yet." else cart.count { !it.bought }.let { if (it == 0) "All bought" else "$it left to buy" },
            color = RpPeach,
            signedIn = signedIn,
            accountName = accountName,
            onProfile = onOpenAccount
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp)) {
            // Add item: same input style as the rest of the app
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
                Box(Modifier.weight(1f).padding(end = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (input.isEmpty()) {
                        Text("Add an item", color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(RpInk),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addNow() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    Modifier
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(LocalTabAccent.current)
                        .clickable { addNow() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LucideIcon(LucideKind.Plus, RpInk, 16.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (cart.isEmpty()) {
                val emptyShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(emptyShape)
                        .border(2.dp, RpOffBorder, emptyShape)
                        .padding(vertical = 32.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LucideIcon(LucideKind.ShoppingBasket, RpMuted, 40.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("Your cart is empty", color = RpInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add missing ingredients from any recipe, or type an item above.",
                        color = RpMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                // Select all: ticks every item as bought; when everything is ticked it unticks them all.
                val allBought = boughtCount == cart.size
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clickable { onSetAllBought(!allBought) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (allBought) RpGreen else Color.Transparent)
                            .border(2.dp, RpInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (allBought) LucideIcon(LucideKind.Check, Color.White, 15.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (allBought) "Unselect all" else "Select all",
                        color = RpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$boughtCount of ${cart.size}", color = RpMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                cart.forEach { item ->
                    val shape = RoundedCornerShape(22.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(shape)
                            .background(if (item.bought) RpMint else Color.White)
                            .border(2.dp, RpInk, shape)
                            .clickable { onToggleBought(item) }
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (item.bought) RpGreen else Color.Transparent)
                                .border(2.dp, RpInk, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.bought) LucideIcon(LucideKind.Check, Color.White, 15.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                            Text(
                                item.name,
                                color = RpInk,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = if (item.bought) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (item.recipeTitle.isNotBlank() && item.recipeTitle != "Custom") {
                                Text(
                                    "For ${item.recipeTitle}",
                                    color = RpTomato,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onRemoveItem(item) },
                            contentAlignment = Alignment.Center
                        ) {
                            LucideIcon(LucideKind.Trash2, RpMuted, 18.dp)
                        }
                    }
                }

                if (boughtCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    val clearShape = RoundedCornerShape(24.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(clearShape)
                            .background(Color.White)
                            .border(2.dp, RpInk, clearShape)
                            .clickable { onClearBought() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                    ) {
                        LucideIcon(LucideKind.Trash2, RpInk, 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Clear $boughtCount bought item${if (boughtCount == 1) "" else "s"}",
                            color = RpInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
