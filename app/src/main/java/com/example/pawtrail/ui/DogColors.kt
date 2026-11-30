// Reference: GenAI see prompt 16 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.pawtrail.R

// The 6 chart colours a dog can have, each with a name (read out by TalkBack).
val dogColorOptions = listOf(
    Color(0xFF2E7D32) to R.string.color_green,
    Color(0xFF1565C0) to R.string.color_blue,
    Color(0xFFEF6C00) to R.string.color_orange,
    Color(0xFF8E24AA) to R.string.color_purple,
    Color(0xFFD81B60) to R.string.color_pink,
    Color(0xFF00838F) to R.string.color_teal
)

// The colour for a dog's colorIndex (mod = wraps around, so any number is safe).
fun dogColor(index: Int): Color = dogColorOptions[index.mod(dogColorOptions.size)].first

// A row of colour circles; the chosen one has a border and a tick.
@Composable
fun DogColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.dog_chart_color), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            dogColorOptions.forEachIndexed { index, (color, nameRes) ->
                val isSelected = index == selected
                val colorName = stringResource(nameRes)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier
                        )
                        .clip(CircleShape)
                        .background(color)
                        // Works like a radio button for TalkBack: "Green, selected"
                        .selectable(selected = isSelected, onClick = { onSelect(index) }, role = Role.RadioButton)
                        .semantics { contentDescription = colorName },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// A small coloured circle, used in the chart's legend.
@Composable
fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
    )
}