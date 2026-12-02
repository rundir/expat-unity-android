package de.expatunity.media.video

import androidx.media3.common.C
import androidx.media3.common.FlagSet
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.expatunity.media.di.PlayerFactory
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoPlayerViewModelTest {

    private val player = mockk<Player>(relaxed = true)
    private lateinit var viewModel: VideoPlayerViewModel
    private val listener = slot<Player.Listener>()
    private var params: TrackSelectionParameters = TrackSelectionParameters.DEFAULT

    @Before
    fun setUp() {
        every { player.addListener(capture(listener)) } just Runs
        every { player.trackSelectionParameters } answers { params }
        every { player.trackSelectionParameters = any() } answers { params = firstArg() }
        every { player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS) } returns true
        val factory = mockk<PlayerFactory> { every { create() } returns player }
        viewModel = VideoPlayerViewModel(factory, mockk(relaxed = true))
    }

    @Test
    fun `load prepares and plays the media`() {
        viewModel.load("https://example.com/video.mp4")

        verify {
            player.setMediaItem(any())
            player.prepare()
            player.playWhenReady = true
        }
    }

    @Test
    fun `load with same url does not reload`() {
        viewModel.load("https://example.com/video.mp4")
        viewModel.load("https://example.com/video.mp4")

        verify(exactly = 1) { player.prepare() }
    }

    @Test
    fun `stop pauses and start resumes when it was playing`() {
        every { player.isPlaying } returns true

        viewModel.onStop()
        viewModel.onStart()

        verify { player.pause() }
        verify { player.play() }
    }

    @Test
    fun `start does not resume when it was paused`() {
        every { player.isPlaying } returns false

        viewModel.onStop()
        viewModel.onStart()

        verify(exactly = 0) { player.play() }
    }

    // ---------- speed ----------
    @Test
    fun `default speed is 1x`() {
        assertEquals(1f, viewModel.playbackSpeed.value)
    }

    @Test
    fun `setPlaybackSpeed updates state and player`() {
        viewModel.setPlaybackSpeed(1.5f)

        assertEquals(1.5f, viewModel.playbackSpeed.value)
        verify { player.setPlaybackSpeed(1.5f) }
    }

    // ---------- quality list ----------
    @Test
    fun `qualities are empty before tracks arrive`() {
        assertTrue(viewModel.qualities.value.isEmpty())
    }

    @Test
    fun `tracks become Auto plus distinct heights sorted descending`() {
        emitTracks(videoGroup(360, 1080, 720, 720))

        assertEquals(listOf(0, 1080, 720, 360), viewModel.qualities.value.map { it.height })
        assertTrue(viewModel.qualities.value.first().isSelected)   // Auto by default
    }

    @Test
    fun `unsupported tracks are filtered out`() {
        emitTracks(videoGroup(1080, 720, unsupported = setOf(0)))

        assertEquals(listOf(0, 720), viewModel.qualities.value.map { it.height })
    }

    @Test
    fun `no qualities when track selection command is unavailable`() {
        every { player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS) } returns false

        emitTracks(videoGroup(1080, 720))

        assertTrue(viewModel.qualities.value.isEmpty())
    }


    // ---------- selection ----------
    @Test
    fun `selecting a height sets override for matching track`() {
        val group = videoGroup(1080, 720, 360)
        emitTracks(group)

        viewModel.selectQuality(QualityOption(720, isSelected = false))

        val override = params.overrides.values.single { it.type == C.TRACK_TYPE_VIDEO }
        assertEquals(group.mediaTrackGroup, override.mediaTrackGroup)
        assertEquals(listOf(1), override.trackIndices)
    }

    @Test
    fun `selecting Auto clears video override`() {
        val group = videoGroup(1080, 720)
        params = params.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
            .build()
        emitTracks(group)

        viewModel.selectQuality(QualityOption(0, isSelected = false))

        assertTrue(params.overrides.values.none { it.type == C.TRACK_TYPE_VIDEO })
    }

    @Test
    fun `overridden track is marked selected instead of Auto`() {
        emitTracks(videoGroup(1080, 720))

        viewModel.selectQuality(QualityOption(720, isSelected = false))

        emitTracks(
            videoGroup(1080, 720, selected = 1),
            event = Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED,
        )

        val q = viewModel.qualities.value
        assertFalse(q.first { it.isAuto }.isSelected)
        assertTrue(q.first { it.height == 720 }.isSelected)
    }

    // ---------- helpers ----------
    private fun videoGroup(
        vararg heights: Int,
        unsupported: Set<Int> = emptySet(),
        selected: Int = -1,
    ): Tracks.Group {
        val formats = heights.map {
            Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).setHeight(it).build()
        }
        return Tracks.Group(
            TrackGroup(*formats.toTypedArray()),
            /* adaptiveSupported = */ true,
            IntArray(heights.size) { if (it in unsupported) C.FORMAT_UNSUPPORTED_SUBTYPE else C.FORMAT_HANDLED },
            BooleanArray(heights.size) { it == selected },
        )
    }

    private fun emitTracks(vararg groups: Tracks.Group, event: Int = Player.EVENT_TRACKS_CHANGED) {
        every { player.currentTracks } returns Tracks(groups.toList())
        listener.captured.onEvents(player, Player.Events(FlagSet.Builder().add(event).build()))
    }

}