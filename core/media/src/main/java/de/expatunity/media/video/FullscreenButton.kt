package de.expatunity.media.video

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.expatunity.core.media.R

@Composable
fun FullscreenButton(
    isFullscreen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggle, modifier = modifier) {
        Icon(
            painter = painterResource(
                if (isFullscreen) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen
            ),
            contentDescription = stringResource(
                if (isFullscreen) R.string.exit_fullscreen else R.string.fullscreen
            ),
            tint = Color.White,
        )
    }
}