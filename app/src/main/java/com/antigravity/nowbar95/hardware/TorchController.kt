package com.antigravity.nowbar95.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

class TorchController(
    context: Context,
    private val onTorchChanged: (Boolean, Boolean, String) -> Unit
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private var torchCameraId: String? = null
    private var callbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                onTorchChanged(enabled, true, if (enabled) "Encendida (hardware real)" else "Apagada (hardware real)")
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                onTorchChanged(false, false, "Flash ocupado o no disponible")
            }
        }
    }

    init {
        findTorchCamera()
        registerCallback()
    }

    private fun findTorchCamera() {
        val cm = cameraManager ?: return
        try {
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id
                    return
                }
            }
            // Fallback to any camera with flash
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                    torchCameraId = id
                    return
                }
            }
        } catch (_: Exception) {
            torchCameraId = null
        }
    }

    private fun registerCallback() {
        val cm = cameraManager ?: return
        if (torchCameraId != null && !callbackRegistered) {
            try {
                cm.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
                callbackRegistered = true
            } catch (_: Exception) {
            }
        }
    }

    fun hasHardwareTorch(): Boolean = torchCameraId != null

    /**
     * Tries to toggle the real device flashlight via CameraManager.setTorchMode.
     * Falls back cleanly to simulated UI state if device has no flash or permission is denied.
     */
    fun setTorch(enabled: Boolean): Pair<Boolean, String> {
        val cm = cameraManager
        val id = torchCameraId
        if (cm == null || id == null) {
            return false to "Sin flash físico (modo simulado)"
        }
        return try {
            cm.setTorchMode(id, enabled)
            true to if (enabled) "Encendida (CameraManager)" else "Apagada (CameraManager)"
        } catch (_: SecurityException) {
            false to "Permiso de cámara requerido (simulado)"
        } catch (_: Exception) {
            false to "Flash no disponible (simulado)"
        }
    }
}
