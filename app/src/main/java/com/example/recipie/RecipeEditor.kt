package com.example.recipie

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Full-screen editor for a saved recipe: title, time, difficulty, cuisine, ingredients and steps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecipeEditor(
    recipe: Recipe,
    onSave: (Recipe) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }
    var title by remember { mutableStateOf(recipe.title) }
    var time by remember { mutableStateOf(recipe.time) }
    var difficulty by remember { mutableStateOf(recipe.difficulty) }
    var cuisine by remember { mutableStateOf(recipe.cuisine) }
    val ingredients = remember { mutableStateListOf<String>().apply { addAll(recipe.ingredients) } }
    val steps = remember { mutableStateListOf<String>().apply { addAll(recipe.steps) } }
    val canSave = title.isNotBlank() && ingredients.any { it.isNotBlank() }

    Column(
        Modifier
            .fillMaxSize()
            .background(RpCream)
            .pointerInput(Unit) { detectTapGestures { } } // keep touches from reaching the list underneath
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        IconPill(LucideKind.ArrowLeft, "Back", onCancel)
        Spacer(Modifier.height(14.dp))
        Text(
            "Edit recipe",
            color = RpInk,
            fontSize = 34.sp,
            lineHeight = 36.sp,
            letterSpacing = (-1.2).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Spacer(Modifier.height(20.dp))

        SectionLabel("TITLE")
        Spacer(Modifier.height(8.dp))
        EditField(title, { title = it }, "Recipe title")

        Spacer(Modifier.height(20.dp))
        SectionLabel("TIME")
        Spacer(Modifier.height(8.dp))
        EditField(time, { time = it }, "e.g. 25 minutes")

        Spacer(Modifier.height(20.dp))
        SectionLabel("DIFFICULTY")
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Easy", "Medium", "Hard").forEach { d ->
                val on = difficulty.equals(d, true)
                val tint = when (d) {
                    "Easy" -> RpMint
                    "Medium" -> RpMustard
                    else -> RpPeach
                }
                val chipShape = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .clip(chipShape)
                        .background(tint)
                        .border(if (on) 3.5.dp else 1.5.dp, RpInk, chipShape)
                        .clickable { difficulty = d }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (on) LucideIcon(LucideKind.Check, RpInk, 14.dp)
                    Text(d, color = RpInk, fontSize = 14.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("CUISINE")
        Spacer(Modifier.height(8.dp))
        EditField(cuisine, { cuisine = it }, "Cuisine (or Any)")

        Spacer(Modifier.height(20.dp))
        SectionLabel("INGREDIENTS")
        Spacer(Modifier.height(8.dp))
        ingredients.forEachIndexed { i, text ->
            EditField(
                value = text,
                onChange = { ingredients[i] = it },
                placeholder = "Ingredient",
                onRemove = { ingredients.removeAt(i) }
            )
            Spacer(Modifier.height(8.dp))
        }
        AddRowButton("+ Add ingredient") { ingredients.add("") }

        Spacer(Modifier.height(20.dp))
        SectionLabel("STEPS")
        Spacer(Modifier.height(8.dp))
        steps.forEachIndexed { i, text ->
            EditField(
                value = text,
                onChange = { steps[i] = it },
                placeholder = "Step ${i + 1}",
                singleLine = false,
                onRemove = { steps.removeAt(i) }
            )
            Spacer(Modifier.height(8.dp))
        }
        AddRowButton("+ Add step") { steps.add("") }

        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val shape = RoundedCornerShape(26.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(shape)
                    .border(2.dp, RpInk, shape)
                    .clickable { onCancel() },
                contentAlignment = Alignment.Center
            ) {
                Text("Cancel", color = RpInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(shape)
                    .background(if (canSave) LocalTabAccent.current else RpOff)
                    .border(2.dp, if (canSave) RpInk else RpOffBorder, shape)
                    .clickable(enabled = canSave) {
                        onSave(
                            recipe.copy(
                                title = title.trim(),
                                time = time.trim().ifEmpty { "Time not specified" },
                                difficulty = difficulty,
                                cuisine = cuisine.trim().ifEmpty { "Any" },
                                ingredients = ingredients.map { it.trim() }.filter { it.isNotEmpty() },
                                steps = steps.map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Save", color = if (canSave) RpInk else RpOffText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun AddRowButton(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .clip(shape)
            .border(1.5.dp, RpMuted, shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, color = RpInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun EditField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    onRemove: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RpInk, shape)
            .padding(start = 16.dp, end = if (onRemove != null) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(vertical = 13.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, color = RpMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                textStyle = TextStyle(color = RpInk, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(RpInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (onRemove != null) {
            Box(
                Modifier
                    .clickable { onRemove() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                RpIcon(RpIconKind.Close, RpMuted, 16.dp)
            }
        }
    }
}
