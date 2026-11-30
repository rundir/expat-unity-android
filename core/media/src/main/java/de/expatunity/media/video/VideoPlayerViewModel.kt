package de.expatunity.media.video

import androidx.lifecycle.ViewModel
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.lifecycle.HiltViewModel
import de.expatunity.media.di.MediaItemFactory
import de.expatunity.media.di.PlayerFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@UnstableApi
@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    factory: PlayerFactory,
    private val mediaItemFactory: MediaItemFactory
) : ViewModel() {

    val player: Player = factory.create()

    private var currentUrl: String? = null

    private var resumeOnStart = false

    private val _playbackSpeed = MutableStateFlow(1f)

    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    fun load(url: String) {
        if (url == currentUrl) return   // при повороте не перезагружаем
        currentUrl = url
        player.setMediaItem(mediaItemFactory.create(url))
        player.prepare()
        player.playWhenReady = true
    }

    override fun onCleared() {
        player.release()
    }

    fun onStart() {
        if (resumeOnStart) player.play()
    }

    fun onStop() {
        resumeOnStart = player.isPlaying
        player.pause()
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
        _playbackSpeed.value = speed
    }

    companion object {
        val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}