package com.sst030164.memamori.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PauseStateMachineTest {
    private val thresholds = PauseThresholds(
        pauseBelowCm = 30f,
        resumeAboveCm = 35f,
        pauseAfterMs = 2_000,
        resumeAfterMs = 1_000,
    )

    @Test
    fun farIsSafe() {
        val sm = PauseStateMachine(thresholds)
        assertEquals(MonitorState.SAFE, sm.update(50f, 0))
    }

    @Test
    fun pausesOnlyAfterSustainedCloseness() {
        val sm = PauseStateMachine(thresholds)
        assertEquals(MonitorState.TOO_CLOSE, sm.update(25f, 0))
        assertEquals(MonitorState.TOO_CLOSE, sm.update(25f, 1_999))
        assertEquals(MonitorState.PAUSED, sm.update(25f, 2_000))
    }

    @Test
    fun briefClosenessDoesNotPause() {
        val sm = PauseStateMachine(thresholds)
        sm.update(25f, 0)
        assertEquals(MonitorState.SAFE, sm.update(40f, 1_500))
        // タイマーはリセットされている
        assertEquals(MonitorState.TOO_CLOSE, sm.update(25f, 2_000))
        assertEquals(MonitorState.TOO_CLOSE, sm.update(25f, 3_500))
        assertEquals(MonitorState.PAUSED, sm.update(25f, 4_000))
    }

    @Test
    fun hysteresisKeepsPausedBetweenThresholds() {
        val sm = pausedMachine()
        assertEquals(MonitorState.PAUSED, sm.update(32f, 3_000))
        assertEquals(MonitorState.PAUSED, sm.update(35f, 5_000))
    }

    @Test
    fun resumesAfterSustainedDistance() {
        val sm = pausedMachine()
        assertEquals(MonitorState.PAUSED, sm.update(40f, 3_000))
        assertEquals(MonitorState.PAUSED, sm.update(40f, 3_999))
        assertEquals(MonitorState.SAFE, sm.update(40f, 4_000))
    }

    @Test
    fun resumeTimerResetsWhenComingBackClose() {
        val sm = pausedMachine()
        sm.update(40f, 3_000)
        sm.update(33f, 3_500)
        assertEquals(MonitorState.PAUSED, sm.update(40f, 4_200))
        assertEquals(MonitorState.SAFE, sm.update(40f, 5_200))
    }

    @Test
    fun staysPausedWhenFaceLost() {
        val sm = pausedMachine()
        assertEquals(MonitorState.PAUSED, sm.update(null, 10_000))
    }

    @Test
    fun noFaceDoesNotPauseByDefault() {
        val sm = PauseStateMachine(thresholds)
        assertEquals(MonitorState.NO_FACE, sm.update(null, 0))
        assertEquals(MonitorState.NO_FACE, sm.update(null, 60_000))
    }

    @Test
    fun noFacePausesWhenConfigured() {
        val sm = PauseStateMachine(thresholds.copy(noFacePauseAfterMs = 5_000))
        assertEquals(MonitorState.NO_FACE, sm.update(null, 0))
        assertEquals(MonitorState.NO_FACE, sm.update(null, 4_999))
        assertEquals(MonitorState.PAUSED, sm.update(null, 5_000))
    }

    @Test
    fun noFaceInterruptsClosenessTimer() {
        val sm = PauseStateMachine(thresholds)
        sm.update(25f, 0)
        sm.update(null, 1_000)
        assertEquals(MonitorState.TOO_CLOSE, sm.update(25f, 2_500))
    }

    private fun pausedMachine(): PauseStateMachine {
        val sm = PauseStateMachine(thresholds)
        sm.update(25f, 0)
        check(sm.update(25f, 2_000) == MonitorState.PAUSED)
        return sm
    }
}
