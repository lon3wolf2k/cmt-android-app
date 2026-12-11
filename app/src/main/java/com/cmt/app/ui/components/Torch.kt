package com.cmt.app.ui.components

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** The phone's flashlight. [available] is false on devices without a flash. */
class TorchState(val available: Boolean, val on: Boolean, val toggle: () -> Unit)

/**
 * Flashlight through CameraManager.setTorchMode: needs no camera permission.
 * A TorchCallback keeps [TorchState.on] right when the light is switched from
 * the quick settings or by another app.
 */
@Composable
fun rememberTorch(): TorchState {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    val cameraId = remember(manager) { manager?.let { flashCamera(it) } }
    var on by remember { mutableStateOf(false) }

    DisposableEffect(manager, cameraId) {
        if (manager == null || cameraId == null) return@DisposableEffect onDispose { }
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) {
                if (id == cameraId) on = enabled
            }

            override fun onTorchModeUnavailable(id: String) {
                if (id == cameraId) on = false
            }
        }
        manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { manager.unregisterTorchCallback(callback) }
    }

    return TorchState(available = cameraId != null, on = on) {
        if (manager != null && cameraId != null) {
            try {
                manager.setTorchMode(cameraId, !on)
            } catch (_: CameraAccessException) {
                // The camera is in use by another app: leave the light as it is.
            } catch (_: IllegalArgumentException) {
            }
        }
    }
}

private fun flashCamera(manager: CameraManager): String? = try {
    manager.cameraIdList.firstOrNull { id ->
        val c = manager.getCameraCharacteristics(id)
        c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
            c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
    } ?: manager.cameraIdList.firstOrNull { id ->
        manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }
} catch (_: CameraAccessException) {
    null
}
