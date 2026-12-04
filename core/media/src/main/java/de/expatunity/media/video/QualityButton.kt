package de.expatunity.media.video

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.media3.common.util.UnstableApi

@OptIn(UnstableApi::class)
@Composable
fun QualityButton(
    options: List<QualityOption>,
    onQualitySelected: (QualityOption) -> Unit,
    modifier: Modifier = Modifier,
    onMenuToggle: (Boolean) -> Unit = {},
    ) {
    if (options.size < 2) return
    val selected = options.firstOrNull { it.isSelected } ?: options.first()
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) { onMenuToggle(expanded) }

    Box(modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(selected.label, color = Color.White)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onQualitySelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
