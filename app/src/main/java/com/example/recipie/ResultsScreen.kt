package com.example.recipie

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

@Composable
internal fun ResultsScreen(
    recipes: List<Recipe>,
    ingredients: List<String>,
    saved: List<Recipe>,
    cartCount: Int,
    isLoading: Boolean,
    error: String?,
    dishName: String?,
    offline: Boolean = false,
    onMore: () -> Unit,
    onToggleSave: (Recipe) -> Unit,
    onAddToCart: (Recipe) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenCart: () -> Unit,
    onBack: () -> Unit
) {
    val tileColors = listOf(RpMustard, RpMint, RpPeach)
    var loadingStep by remember { mutableStateOf(0) }
    val loadingMessages = listOf(
        "Checking your fridge...",
        "Gathering ingredients...",
        "Consulting the AI chef...",
        "Cooking up a storm...",
        "Almost ready..."
    )
    LaunchedEffect(isLoading) {
        if (isLoading) {
            while (true) {
                kotlinx.coroutines.delay(1500)
                loadingStep = (loadingStep + 1) % loadingMessages.size
            }
        } else {
            loadingStep = 0
        }
    }
    val currentLoadingText = if (offline) "Waiting for connection..." else loadingMessages[loadingStep]

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack, savedCount = saved.size, onOpenSaved = onOpenSaved, cartCount = cartCount, onOpenCart = onOpenCart)
        Spacer(Modifier.height(22.dp))
        Text(
            if (isLoading) currentLoadingText else if (recipes.isEmpty()) "No recipes found" else if (dishName != null) "Let's cook" else "Ideas for tonight",
            color = RpInk,
            fontSize = 32.sp,
            lineHeight = 34.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(
            dishName ?: ingredients.joinToString(", "),
            color = RpMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        recipes.forEachIndexed { index, recipe ->
            val isSaved = saved.any { it.key == recipe.key }
            RecipeCard(
                recipe = recipe,
                userIngredients = ingredients,
                matched = matchCount(recipe, ingredients),
                total = ingredients.size,
                featured = index == 0,
                tileColor = tileColors[index % tileColors.size],
                actionLabel = if (isSaved) "Saved" else "Save",
                actionFilled = isSaved,
                onAction = { onToggleSave(recipe) },
                onAddToCart = { onAddToCart(recipe) }
            )
        }
        error?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        if (recipes.isNotEmpty() || isLoading) {
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (isLoading) RpMuted else RpTomato)
                .border(2.dp, RpInk, RoundedCornerShape(28.dp))
                .clickable(enabled = !isLoading) { onMore() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                when {
                    isLoading -> currentLoadingText
                    dishName != null -> "Another version"
                    else -> "Generate more"
                },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        }
    }
}
