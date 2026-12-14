package com.sst030164.memamori.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/** 1枚の画像から得た両目の位置（画像座標・px）と、顔の左右の向き（度）。 */
data class EyeObservation(
    val leftX: Float,
    val leftY: Float,
    val rightX: Float,
    val rightY: Float,
    val yawDegrees: Float = 0f,
)

/** 距離をどの方法で求めたか。 */
enum class EstimationMethod {
    /** 30cm などの既知の距離で校正した定数を使った（高精度）。 */
    CALIBRATED,

    /** カメラの焦点距離と、子どもの目の間隔の平均値から推定した（目安）。 */
    FOCAL_LENGTH,
}

data class DistanceEstimate(val cm: Float, val method: EstimationMethod)

/**
 * 両目の間隔（px）から顔までの距離を求める。
 *
 * ピンホールカメラモデルでは「距離 × 画像上の大きさ = 一定」なので、
 * 既知の距離で一度測れば `K = 距離 × 目の間隔(px)` として以後 `距離 = K ÷ 目の間隔(px)` で求まる。
 */
class DistanceEstimator(
    /** 校正していないときに仮定する目の間隔（mm）。子ども（小学生前後）の平均的な値。 */
    private val assumedInterPupillaryMm: Float = 52f,
    /** 横向きの補正で割る cos(yaw) の下限。真横に近いときに値が発散しないようにする。 */
    private val minYawCosine: Float = 0.5f,
) {

    /** 顔の横向き（yaw）を補正した両目の間隔（px）。 */
    fun correctedEyeDistancePx(obs: EyeObservation): Float {
        val raw = hypot(obs.leftX - obs.rightX, obs.leftY - obs.rightY)
        val yawCos = cos(Math.toRadians(abs(obs.yawDegrees).toDouble())).toFloat()
        return raw / yawCos.coerceAtLeast(minYawCosine)
    }

    /** 既知の距離（cm）で測った目の間隔（px）から校正定数を作る。 */
    fun calibrationConstant(eyeDistancePx: Float, knownDistanceCm: Float): Float {
        require(eyeDistancePx > 0f) { "eyeDistancePx must be positive" }
        require(knownDistanceCm > 0f) { "knownDistanceCm must be positive" }
        return eyeDistancePx * knownDistanceCm
    }

    /**
     * 距離（cm）を求める。校正定数があればそれを優先し、なければ焦点距離（px）から推定する。
     * どちらもなければ null。
     */
    fun estimate(
        eyeDistancePx: Float,
        calibrationConstant: Float?,
        focalLengthPx: Float?,
    ): DistanceEstimate? {
        if (eyeDistancePx <= 0f) return null
        if (calibrationConstant != null && calibrationConstant > 0f) {
            return DistanceEstimate(calibrationConstant / eyeDistancePx, EstimationMethod.CALIBRATED)
        }
        if (focalLengthPx != null && focalLengthPx > 0f) {
            val mm = focalLengthPx * assumedInterPupillaryMm / eyeDistancePx
            return DistanceEstimate(mm / 10f, EstimationMethod.FOCAL_LENGTH)
        }
        return null
    }

    companion object {
        /**
         * 焦点距離（mm）をカメラ画像上のピクセル単位に換算する。
         * センサーの物理幅と画像の幅は、どちらも回転前（センサーの向き）の値を渡すこと。
         */
        fun focalLengthPx(focalLengthMm: Float, sensorWidthMm: Float, imageWidthPx: Int): Float? {
            if (focalLengthMm <= 0f || sensorWidthMm <= 0f || imageWidthPx <= 0) return null
            return focalLengthMm * imageWidthPx / sensorWidthMm
        }
    }
}
