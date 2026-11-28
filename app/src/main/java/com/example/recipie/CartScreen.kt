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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDecoration

@Composable
internal fun CartScreen(
    cart: List<CartItem>,
    onToggleBought: (CartItem) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onClearBought: () -> Unit,
    onAddItem: (String) -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val unboughtCount = cart.count { !it.bought }
    val boughtCount = cart.count { it.bought }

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
            "Shopping Cart",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (unboughtCount == 0 && boughtCount == 0) "Your shopping list is empty"
            else "$unboughtCount item${if (unboughtCount == 1) "" else "s"} left to buy · $boughtCount bought",
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(2.dp, RpInk, RoundedCornerShape(20.dp))
                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        "Add item to cart...",
                        color = RpMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(RpInk),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (input.isNotBlank()) {
                            onAddItem(input)
                            input = ""
                        }
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RpMustard)
                    .clickable {
                        if (input.isNotBlank()) {
                            onAddItem(input)
                            input = ""
                        }
                    }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Add", color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Spacer(Modifier.height(20.dp))

        if (cart.isEmpty()) {
            Text(
                "No items in your cart. Tap \"Add missing to Cart\" on any recipe or type items above.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        } else {
            cart.forEach { item ->
                val shape = RoundedCornerShape(18.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(shape)
                        .background(if (item.bought) RpMint else Color.White)
                        .border(1.5.dp, if (item.bought) RpInk else RpOffBorder, shape)
                        .clickable { onToggleBought(item) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (item.bought) RpInk else Color.Transparent)
                            .border(2.dp, RpInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.bought) {
                            RpIcon(RpIconKind.Check, Color.White, 14.dp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name,
                            color = RpInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = if (item.bought) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (item.recipeTitle.isNotBlank()) {
                            Text(
                                "For: ${item.recipeTitle}",
                                color = RpMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    if (item.bought) {
                        Text(
                            "In Kitchen ✓",
                            color = RpInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Box(
                        Modifier
                            .size(32.dp)
                            .clickable { onRemoveItem(item) },
                        contentAlignment = Alignment.Center
                    ) {
                        RpIcon(RpIconKind.Close, RpMuted, 14.dp)
                    }
                }
            }

            if (boughtCount > 0) {
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(RpOff)
                        .border(1.5.dp, RpOffBorder, RoundedCornerShape(24.dp))
                        .clickable { onClearBought() },
                    contentAlignment = Alignment.Center
                ) {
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
