package com.sst030164.memamori.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import com.sst030164.memamori.camera.CameraOptics
import com.sst030164.memamori.camera.FaceMeasurement
import com.sst030164.memamori.core.DistanceEstimator
import com.sst030164.memamori.core.EstimationMethod
import com.sst030164.memamori.core.MedianSmoother
import com.sst030164.memamori.core.MonitorState
import com.sst030164.memamori.core.PauseStateMachine
import com.sst030164.memamori.core.PauseThresholds
import com.sst030164.memamori.data.CalibrationStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MeasureUiState(
    val distanceCm: Float? = null,
    val method: EstimationMethod? = null,
    val eyeDistancePx: Float? = null,
    val monitorState: MonitorState = MonitorState.NO_FACE,
    val calibrated: Boolean = false,
    val thresholds: PauseThresholds = PauseThresholds(),
)

class MeasureViewModel(application: Application) : AndroidViewModel(application) {

    private val estimator = DistanceEstimator()
    private val smoother = MedianSmoother(windowSize = 5)
    private val thresholds = PauseThresholds()
    private val stateMachine = PauseStateMachine(thresholds)
    private val calibrationStore = CalibrationStore(application)

    private var calibrationConstant: Float? = calibrationStore.load()
    private var optics: CameraOptics? = null

    private val _ui = MutableStateFlow(
        MeasureUiState(calibrated = calibrationConstant != null, thresholds = thresholds),
    )
    val ui: StateFlow<MeasureUiState> = _ui.asStateFlow()

    fun onOptics(optics: CameraOptics?) {
        this.optics = optics
    }

    fun onMeasurement(measurement: FaceMeasurement) {
        val now = SystemClock.elapsedRealtime()
        val eyes = measurement.eyes
        if (eyes == null) {
            smoother.reset()
            val state = stateMachine.update(null, now)
            _ui.update { it.copy(distanceCm = null, method = null, eyeDistancePx = null, monitorState = state) }
            return
        }

        val eyePx = smoother.add(estimator.correctedEyeDistancePx(eyes))
        val focalPx = optics?.let {
            DistanceEstimator.focalLengthPx(it.focalLengthMm, it.sensorWidthMm, measurement.imageWidthPx)
        }
        val estimate = estimator.estimate(eyePx, calibrationConstant, focalPx)
        val state = stateMachine.update(estimate?.cm, now)
        _ui.update {
            it.copy(
                distanceCm = estimate?.cm,
                method = estimate?.method,
                eyeDistancePx = eyePx,
                monitorState = state,
            )
        }
    }

    /** 今の顔の位置を [knownDistanceCm] として校正する。顔が見えていなければ false。 */
    fun calibrate(knownDistanceCm: Float = CALIBRATION_DISTANCE_CM): Boolean {
        val eyePx = smoother.current() ?: return false
        val k = estimator.calibrationConstant(eyePx, knownDistanceCm)
        calibrationConstant = k
        calibrationStore.save(k)
        _ui.update { it.copy(calibrated = true) }
        return true
    }

    fun clearCalibration() {
        calibrationConstant = null
        calibrationStore.clear()
        _ui.update { it.copy(calibrated = false) }
    }

    companion object {
        const val CALIBRATION_DISTANCE_CM = 30f
    }
}
