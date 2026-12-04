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
fun PlaybackSpeedButton(
    speed: Float,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onMenuToggle: (Boolean) -> Unit = {},
    ) {
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) { onMenuToggle(expanded) }

    Box(modifier) {
        TextButton(onClick = { expanded = true }) {
            Text("${speed}x", color = Color.White)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            VideoPlayerViewModel.SPEEDS.forEach { option ->
                DropdownMenuItem(
                    text = { Text("${option}x") },
                    onClick = {
                        onSpeedSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}