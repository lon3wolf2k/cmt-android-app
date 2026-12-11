package com.cmt.app.ui.components

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.domain.TorchPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TorchMode { OFF, STEADY, SOS, MOUNTAIN }

/**
 * The phone's flashlight, for the whole app, so a flashing pattern keeps going
 * when the user moves between screens. Uses CameraManager.setTorchMode, which
 * needs no camera permission.
 */
object TorchController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _mode = MutableStateFlow(TorchMode.OFF)
    val mode: StateFlow<TorchMode> = _mode.asStateFlow()

    private var manager: CameraManager? = null
    private var cameraId: String? = null
    private var started = false
    private var job: Job? = null

    /** Looks up the flash once; false on devices without one. */
    fun available(context: Context): Boolean {
        if (!started) {
            started = true
            manager = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cameraId = manager?.let { flashCamera(it) }
            val m = manager
            val id = cameraId
            if (m != null && id != null) {
                m.registerTorchCallback(object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(changed: String, enabled: Boolean) {
                        // Steady light switched from the quick settings or another app.
                        if (changed != id) return
                        if (enabled && _mode.value == TorchMode.OFF) _mode.value = TorchMode.STEADY
                        if (!enabled && _mode.value == TorchMode.STEADY) _mode.value = TorchMode.OFF
                    }

                    override fun onTorchModeUnavailable(changed: String) {
                        // The camera was taken by another app: nothing more to flash.
                        if (changed == id) stop()
                    }
                }, Handler(Looper.getMainLooper()))
            }
        }
        return cameraId != null
    }

    fun set(mode: TorchMode) {
        job?.cancel()
        job = null
        _mode.value = mode
        when (mode) {
            TorchMode.OFF -> light(false)
            TorchMode.STEADY -> light(true)
            TorchMode.SOS -> flash(TorchPattern.SOS)
            TorchMode.MOUNTAIN -> flash(TorchPattern.MOUNTAIN)
        }
    }

    private fun stop() {
        job?.cancel()
        job = null
        _mode.value = TorchMode.OFF
    }

    private fun flash(pattern: List<Pair<Boolean, Long>>) {
        job = scope.launch {
            try {
                while (true) {
                    for ((on, ms) in pattern) {
                        light(on)
                        delay(ms)
                    }
                }
            } finally {
                light(false)
            }
        }
    }

    private fun light(on: Boolean) {
        val m = manager ?: return
        val id = cameraId ?: return
        try {
            m.setTorchMode(id, on)
        } catch (_: CameraAccessException) {
            // The camera is in use by another app: leave the light as it is.
        } catch (_: IllegalArgumentException) {
        }
    }
}

/** The flashlight state for a screen. [available] is false on devices without a flash. */
class TorchState(val available: Boolean, val mode: TorchMode, val set: (TorchMode) -> Unit) {
    val on: Boolean get() = mode != TorchMode.OFF
}

@Composable
fun rememberTorch(): TorchState {
    val context = LocalContext.current
    val available = remember { TorchController.available(context) }
    val mode by TorchController.mode.collectAsStateWithLifecycle()
    return TorchState(available, mode, TorchController::set)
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
