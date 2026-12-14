package com.sst030164.memamori.camera

import android.hardware.camera2.CameraCharacteristics
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo

/** 焦点距離（mm）とセンサーの物理的な幅（mm）。校正前の距離の推定に使う。 */
data class CameraOptics(val focalLengthMm: Float, val sensorWidthMm: Float)

@OptIn(ExperimentalCamera2Interop::class)
fun CameraInfo.readOptics(): CameraOptics? {
    val info = Camera2CameraInfo.from(this)
    val focal = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        ?.firstOrNull() ?: return null
    val sensor = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
    return CameraOptics(focal, sensor.width)
}
