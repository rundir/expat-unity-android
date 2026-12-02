package de.expatunity.media.video

import androidx.lifecycle.ViewModel
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.lifecycle.HiltViewModel
import de.expatunity.media.di.MediaItemFactory
import de.expatunity.media.di.PlayerFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject


// TODO: migrate to rememberTrackSelectionState after media3 1.12 stable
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

    private val _qualities = MutableStateFlow<List<QualityOption>>(emptyList())
    val qualities: StateFlow<List<QualityOption>> = _qualities.asStateFlow()

    private val qualityListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_TRACKS_CHANGED,
                    Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED,
                    Player.EVENT_AVAILABLE_COMMANDS_CHANGED,
                )
            ) updateQualities()
        }
    }

    init {
        player.addListener(qualityListener)
    }

    fun load(url: String) {
        if (url == currentUrl) return   // при повороте не перезагружаем
        currentUrl = url
        player.setMediaItem(mediaItemFactory.create(url))
        player.prepare()
        player.playWhenReady = true
    }

    override fun onCleared() {
        player.removeListener(qualityListener)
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

    private fun updateQualities() {
        if (!player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)) {
            _qualities.value = emptyList()
            return
        }
        val hasOverride = player.trackSelectionParameters.overrides.values
            .any { it.type == C.TRACK_TYPE_VIDEO }
        val specific = videoTracks()
            .map { (group, i) ->
                QualityOption(
                    height = group.getTrackFormat(i).height,
                    isSelected = hasOverride && group.isTrackSelected(i),
                )
            }
            .filter { it.height > 0 }
            .distinctBy { it.height }
            .sortedByDescending { it.height }
        _qualities.value = listOf(QualityOption(0, isSelected = !hasOverride)) + specific
    }

    fun selectQuality(option: QualityOption) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isAuto) {
            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else {
            val (group, i) = videoTracks()
                .firstOrNull { (g, i) -> g.getTrackFormat(i).height == option.height } ?: return
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
        }
        player.trackSelectionParameters = builder.build()
    }


    private fun videoTracks(): List<Pair<Tracks.Group, Int>> =
        player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_VIDEO && it.isSupported }
            .flatMap { g -> (0 until g.length).filter(g::isTrackSupported).map { g to it } }

    companion object {
        val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}