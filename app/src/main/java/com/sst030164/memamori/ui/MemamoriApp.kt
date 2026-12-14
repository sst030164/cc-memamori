package com.sst030164.memamori.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sst030164.memamori.camera.CameraPreview
import com.sst030164.memamori.core.EstimationMethod
import com.sst030164.memamori.core.MonitorState
import kotlin.math.roundToInt

@Composable
fun MemamoriApp() {
    MaterialTheme {
        val context = LocalContext.current
        var hasCamera by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED,
            )
        }
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            hasCamera = it
        }
        LaunchedEffect(Unit) {
            if (!hasCamera) launcher.launch(Manifest.permission.CAMERA)
        }

        if (hasCamera) {
            MeasureScreen()
        } else {
            PermissionScreen(onRequest = { launcher.launch(Manifest.permission.CAMERA) })
        }
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "画面との距離を測るために、前面カメラを使います。\n映像は保存も送信もしません。",
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) { Text("カメラを許可する") }
    }
}

@Composable
private fun MeasureScreen(viewModel: MeasureViewModel = viewModel()) {
    val ui by viewModel.ui.collectAsState()
    var message by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        CameraPreview(
            onMeasurement = viewModel::onMeasurement,
            onOptics = viewModel::onOptics,
            modifier = Modifier.fillMaxSize(),
        )

        if (ui.monitorState == MonitorState.PAUSED) {
            Box(
                Modifier.fillMaxSize().background(Color(0xCC1E3A5F)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "もうすこし はなれてね",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = ui.distanceCm?.let { "${it.roundToInt()} cm" } ?: "-- cm",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(stateLabel(ui.monitorState), color = stateColor(ui.monitorState), fontWeight = FontWeight.Bold)
                Text(
                    text = methodLabel(ui.method) +
                        (ui.eyeDistancePx?.let { "　目の間隔 ${it.roundToInt()}px" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "停止: ${ui.thresholds.pauseBelowCm.roundToInt()}cm未満が${ui.thresholds.pauseAfterMs / 1000}秒" +
                        "　再開: ${ui.thresholds.resumeAboveCm.roundToInt()}cm超が${ui.thresholds.resumeAfterMs / 1000}秒",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        message = if (viewModel.calibrate()) {
                            "校正しました（今の位置 = ${MeasureViewModel.CALIBRATION_DISTANCE_CM.roundToInt()}cm）"
                        } else {
                            "顔が見えていません"
                        }
                    }) {
                        Text("${MeasureViewModel.CALIBRATION_DISTANCE_CM.roundToInt()}cmで校正")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.clearCalibration()
                            message = "校正をリセットしました"
                        },
                        enabled = ui.calibrated,
                    ) { Text("校正をリセット") }
                }
                message?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun stateLabel(state: MonitorState) = when (state) {
    MonitorState.SAFE -> "OK"
    MonitorState.TOO_CLOSE -> "近すぎ（まもなく停止）"
    MonitorState.PAUSED -> "停止中（本番ではここで画面を止める）"
    MonitorState.NO_FACE -> "顔が見えません"
}

private fun stateColor(state: MonitorState) = when (state) {
    MonitorState.SAFE -> Color(0xFF2E7D32)
    MonitorState.TOO_CLOSE -> Color(0xFFEF6C00)
    MonitorState.PAUSED -> Color(0xFFC62828)
    MonitorState.NO_FACE -> Color.Gray
}

private fun methodLabel(method: EstimationMethod?) = when (method) {
    EstimationMethod.CALIBRATED -> "校正値で計算"
    EstimationMethod.FOCAL_LENGTH -> "推定値（未校正・目安）"
    null -> "計測なし"
}
