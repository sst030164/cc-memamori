package com.sst030164.memamori.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DistanceEstimatorTest {
    private val estimator = DistanceEstimator(assumedInterPupillaryMm = 52f)

    @Test
    fun eyeDistanceIsEuclidean() {
        val obs = EyeObservation(leftX = 100f, leftY = 100f, rightX = 130f, rightY = 140f)
        assertEquals(50f, estimator.correctedEyeDistancePx(obs), 0.001f)
    }

    @Test
    fun yawCorrectionEnlargesEyeDistance() {
        val obs = EyeObservation(0f, 0f, 50f, 0f, yawDegrees = 60f)
        assertEquals(100f, estimator.correctedEyeDistancePx(obs), 0.01f)
    }

    @Test
    fun yawCorrectionIsCapped() {
        val obs = EyeObservation(0f, 0f, 50f, 0f, yawDegrees = 89f)
        assertEquals(100f, estimator.correctedEyeDistancePx(obs), 0.01f)
    }

    @Test
    fun calibratedDistanceScalesInversely() {
        val k = estimator.calibrationConstant(eyeDistancePx = 120f, knownDistanceCm = 30f)
        val atSame = estimator.estimate(120f, k, focalLengthPx = null)!!
        assertEquals(30f, atSame.cm, 0.001f)
        assertEquals(EstimationMethod.CALIBRATED, atSame.method)
        // 目の間隔が半分に見える → 距離は2倍
        assertEquals(60f, estimator.estimate(60f, k, null)!!.cm, 0.001f)
    }

    @Test
    fun calibrationTakesPriorityOverFocalLength() {
        val result = estimator.estimate(100f, calibrationConstant = 3000f, focalLengthPx = 500f)!!
        assertEquals(EstimationMethod.CALIBRATED, result.method)
    }

    @Test
    fun focalLengthFallback() {
        // f=500px, 目の間隔52mm, 画像上100px → 260mm = 26cm
        val result = estimator.estimate(100f, calibrationConstant = null, focalLengthPx = 500f)!!
        assertEquals(26f, result.cm, 0.001f)
        assertEquals(EstimationMethod.FOCAL_LENGTH, result.method)
    }

    @Test
    fun noBasisReturnsNull() {
        assertNull(estimator.estimate(100f, null, null))
        assertNull(estimator.estimate(0f, 3000f, 500f))
    }

    @Test
    fun focalLengthPxConversion() {
        // 2.5mm のレンズ、幅 5mm のセンサー、幅 640px の画像 → 320px
        assertEquals(320f, DistanceEstimator.focalLengthPx(2.5f, 5f, 640)!!, 0.001f)
        assertNull(DistanceEstimator.focalLengthPx(0f, 5f, 640))
    }
}
