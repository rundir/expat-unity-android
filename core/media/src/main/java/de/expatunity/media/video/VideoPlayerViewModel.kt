package de.expatunity.media.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.lifecycle.HiltViewModel
import de.expatunity.media.di.MediaItemFactory
import de.expatunity.media.di.PlayerFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds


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

    private val _subtitles = MutableStateFlow<List<SubtitleOption>>(emptyList())
    val subtitles: StateFlow<List<SubtitleOption>> = _subtitles.asStateFlow()

    private val _controlsVisible = MutableStateFlow(true)
    val controlsVisible: StateFlow<Boolean> = _controlsVisible.asStateFlow()
    private var hideJob: Job? = null
    private var controlsHeld = false
    private var isPlaying = false

    private val trackListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_TRACKS_CHANGED,
                    Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED,
                    Player.EVENT_AVAILABLE_COMMANDS_CHANGED,
                )
            ) {
                updateQualities()
                updateSubtitles()
            }
        }
    }

    private val playingListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            this@VideoPlayerViewModel.isPlaying = isPlaying
            showControls()
        }
    }

    init {
        player.addListener(trackListener)
        player.addListener(playingListener)
    }

    fun load(url: String) {
        if (url == currentUrl) return   // при повороте не перезагружаем
        currentUrl = url
        player.setMediaItem(mediaItemFactory.create(url))
        player.prepare()
        player.playWhenReady = true
    }

    override fun onCleared() {
        player.removeListener(playingListener)
        player.removeListener(trackListener)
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

    private fun updateSubtitles() {
        if (!player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)) {
            _subtitles.value = emptyList()
            return
        }
        val disabled = C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes
        val options = textTracks()
            .map { (group, i) ->
                val format = group.getTrackFormat(i)
                val name = format.label ?: format.language ?: "Unknown"
                val isCc = format.sampleMimeType == MimeTypes.APPLICATION_CEA608
                SubtitleOption(
                    id = "${group.mediaTrackGroup.id}:$i",
                    label = if (isCc) "$name (CC)" else name,
                    isSelected = !disabled && group.isTrackSelected(i),
                )
            }
        if (options.isEmpty()) {
            _subtitles.value = emptyList()
            return
        }
        val anySelected = options.any { it.isSelected }
        _subtitles.value = listOf(SubtitleOption(null, "Off", isSelected = !anySelected)) + options
    }

    fun selectSubtitle(option: SubtitleOption) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isOff) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val (group, i) = textTracks()
                .firstOrNull { (g, i) -> "${g.mediaTrackGroup.id}:$i" == option.id } ?: return
            builder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
        }
        player.trackSelectionParameters = builder.build()

    }

    private fun textTracks(): List<Pair<Tracks.Group, Int>> =
        player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
            .flatMap { g -> (0 until g.length).filter(g::isTrackSupported).map { g to it } }

    fun onPlayerTap() {
        if (_controlsVisible.value) hideControls() else showControls()
    }
    fun showControls() {
        _controlsVisible.value = true
        scheduleHide()
    }
    fun holdControls(hold: Boolean) {
        controlsHeld = hold
        if (hold) hideJob?.cancel() else scheduleHide()
    }
    private fun hideControls() {
        hideJob?.cancel()
        _controlsVisible.value = false
    }
    private fun scheduleHide() {
        hideJob?.cancel()
        if (!isPlaying || controlsHeld) return
        hideJob = viewModelScope.launch {
            delay(CONTROLS_HIDE_DELAY_MS.milliseconds)
            _controlsVisible.value = false
        }
    }

    companion object {
        val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
        const val CONTROLS_HIDE_DELAY_MS = 2_000L
    }

}