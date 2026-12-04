package de.expatunity.media.video

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import de.expatunity.media.di.PlayerFactory
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class VideoPlayerViewModelControlsTest {

    private val listeners = mutableListOf<Player.Listener>()
    private val player = mockk<ExoPlayer>(relaxed = true)
    private lateinit var viewModel: VideoPlayerViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { player.addListener(capture(listeners)) } just Runs
        val factory = mockk<PlayerFactory> { every { create() } returns player }
        viewModel = VideoPlayerViewModel(factory, mockk(relaxed = true))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setPlaying(playing: Boolean) {
        listeners.forEach { it.onIsPlayingChanged(playing) }
    }

    @Test
    fun `controls are visible initially`() {
        assertTrue(viewModel.controlsVisible.value)
    }

    @Test
    fun `controls hide two seconds after playback starts`() = runTest {
        setPlaying(true)

        advanceTimeBy(1_999.milliseconds)
        assertTrue(viewModel.controlsVisible.value)

        advanceTimeBy(2.milliseconds)
        assertFalse(viewModel.controlsVisible.value)
    }

    @Test
    fun `controls stay visible while paused`() = runTest {
        setPlaying(false)

        advanceTimeBy(10_000.milliseconds)

        assertTrue(viewModel.controlsVisible.value)
    }

    @Test
    fun `controls reappear when playback pauses`() = runTest {
        setPlaying(true)
        advanceTimeBy(2_001.milliseconds)
        assertFalse(viewModel.controlsVisible.value)

        setPlaying(false)
        assertTrue(viewModel.controlsVisible.value)
    }

    @Test
    fun `tap toggles controls`() = runTest {
        viewModel.onPlayerTap()
        assertFalse(viewModel.controlsVisible.value)

        viewModel.onPlayerTap()
        assertTrue(viewModel.controlsVisible.value)
    }

    @Test
    fun `interaction restarts the hide timer`() = runTest {
        setPlaying(true)
        advanceTimeBy(1_500.milliseconds)

        viewModel.showControls()
        advanceTimeBy(1_500.milliseconds)
        assertTrue(viewModel.controlsVisible.value)

        advanceTimeBy(600.milliseconds)
        assertFalse(viewModel.controlsVisible.value)
    }

    @Test
    fun `held controls do not hide until released`() = runTest {
        setPlaying(true)
        viewModel.holdControls(true)

        advanceTimeBy(5_000.milliseconds)
        assertTrue(viewModel.controlsVisible.value)

        viewModel.holdControls(false)
        advanceTimeBy(2_001.milliseconds)
        assertFalse(viewModel.controlsVisible.value)
    }
}