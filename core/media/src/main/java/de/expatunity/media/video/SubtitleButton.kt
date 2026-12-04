package de.expatunity.media.video

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import de.expatunity.core.media.R

@Composable
fun SubtitleButton(
    options: List<SubtitleOption>,
    onSubtitleSelected: (SubtitleOption) -> Unit,
    modifier: Modifier = Modifier,
    onMenuToggle: (Boolean) -> Unit = {},
) {
    if (options.size < 2) return
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) { onMenuToggle(expanded) }

    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_subtitles), contentDescription = "Subtitles", tint = Color.White)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    trailingIcon = { if (option.isSelected) Icon(Icons.Default.Check, null) },
                    onClick = { onSubtitleSelected(option); expanded = false },
                )
            }
        }
    }
}