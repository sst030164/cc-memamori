package com.sst030164.memamori.core

enum class MonitorState {
    /** 十分離れている。 */
    SAFE,

    /** 近すぎるが、停止するまでの猶予時間中。 */
    TOO_CLOSE,

    /** 画面を停止している。 */
    PAUSED,

    /** 顔が見えない。 */
    NO_FACE,
}

data class PauseThresholds(
    /** この距離（cm）より近いと「近すぎ」。 */
    val pauseBelowCm: Float = 30f,
    /** 停止中、この距離（cm）より離れると再開の対象。pauseBelowCm より大きくして揺れを防ぐ。 */
    val resumeAboveCm: Float = 35f,
    /** 近すぎる状態がこの時間（ms）続いたら停止する。 */
    val pauseAfterMs: Long = 2_000,
    /** 離れた状態がこの時間（ms）続いたら再開する。 */
    val resumeAfterMs: Long = 1_000,
    /** 顔が見えない状態がこの時間（ms）続いたら停止する。null なら顔が見えなくても停止しない。 */
    val noFacePauseAfterMs: Long? = null,
) {
    init {
        require(resumeAboveCm >= pauseBelowCm) { "resumeAboveCm must be >= pauseBelowCm" }
    }
}

/**
 * 距離の推定値から、画面を止めるか・再開するかを決める。
 *
 * 停止中に顔が見えなくなった場合（極端に近づいて画面外に出た場合も含む）は、停止を続ける。
 */
class PauseStateMachine(private val thresholds: PauseThresholds = PauseThresholds()) {

    var state: MonitorState = MonitorState.SAFE
        private set

    private var closeSinceMs: Long? = null
    private var farSinceMs: Long? = null
    private var noFaceSinceMs: Long? = null

    /** @param distanceCm 推定距離。顔が見えなければ null。 */
    fun update(distanceCm: Float?, nowMs: Long): MonitorState {
        state = if (state == MonitorState.PAUSED) whilePaused(distanceCm, nowMs) else whileRunning(distanceCm, nowMs)
        return state
    }

    fun reset() {
        state = MonitorState.SAFE
        closeSinceMs = null
        farSinceMs = null
        noFaceSinceMs = null
    }

    private fun whilePaused(distanceCm: Float?, nowMs: Long): MonitorState {
        if (distanceCm == null || distanceCm <= thresholds.resumeAboveCm) {
            farSinceMs = null
            return MonitorState.PAUSED
        }
        val since = farSinceMs ?: nowMs.also { farSinceMs = it }
        if (nowMs - since < thresholds.resumeAfterMs) return MonitorState.PAUSED

        farSinceMs = null
        closeSinceMs = null
        noFaceSinceMs = null
        return MonitorState.SAFE
    }

    private fun whileRunning(distanceCm: Float?, nowMs: Long): MonitorState {
        if (distanceCm == null) {
            closeSinceMs = null
            val limit = thresholds.noFacePauseAfterMs ?: return MonitorState.NO_FACE
            val since = noFaceSinceMs ?: nowMs.also { noFaceSinceMs = it }
            return if (nowMs - since >= limit) pause() else MonitorState.NO_FACE
        }
        noFaceSinceMs = null

        if (distanceCm >= thresholds.pauseBelowCm) {
            closeSinceMs = null
            return MonitorState.SAFE
        }
        val since = closeSinceMs ?: nowMs.also { closeSinceMs = it }
        return if (nowMs - since >= thresholds.pauseAfterMs) pause() else MonitorState.TOO_CLOSE
    }

    private fun pause(): MonitorState {
        closeSinceMs = null
        noFaceSinceMs = null
        farSinceMs = null
        return MonitorState.PAUSED
    }
}
