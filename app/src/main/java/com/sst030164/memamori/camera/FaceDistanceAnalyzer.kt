package com.sst030164.memamori.camera

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.sst030164.memamori.core.EyeObservation

/**
 * 1回の解析結果。
 * @param eyes 一番大きく映っている顔の両目。顔（または目）が見つからなければ null。
 * @param imageWidthPx 回転前（センサーの向き）の画像の幅。焦点距離の換算に使う。
 */
data class FaceMeasurement(val eyes: EyeObservation?, val imageWidthPx: Int)

/**
 * CameraX の画像を ML Kit で解析し、両目の位置を返す。
 * 電池の消費を抑えるため、[minIntervalMs] より短い間隔のフレームは捨てる。
 * [onResult] はメインスレッドで呼ばれる。
 */
class FaceDistanceAnalyzer(
    private val minIntervalMs: Long = 200,
    private val onResult: (FaceMeasurement) -> Unit,
) : ImageAnalysis.Analyzer {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.15f)
            .build(),
    )

    private var lastRunMs = 0L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        val mediaImage = imageProxy.image
        if (mediaImage == null || now - lastRunMs < minIntervalMs) {
            imageProxy.close()
            return
        }
        lastRunMs = now

        val imageWidth = imageProxy.width
        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        detector.process(input)
            .addOnSuccessListener { faces ->
                val largest = faces.maxByOrNull { it.boundingBox.width() }
                onResult(FaceMeasurement(largest?.toEyeObservation(), imageWidth))
            }
            .addOnFailureListener { onResult(FaceMeasurement(null, imageWidth)) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = detector.close()

    private fun Face.toEyeObservation(): EyeObservation? {
        val left = getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val right = getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        return EyeObservation(left.x, left.y, right.x, right.y, headEulerAngleY)
    }
}
