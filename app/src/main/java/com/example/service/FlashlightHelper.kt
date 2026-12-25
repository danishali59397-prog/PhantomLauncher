package com.example.service

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/**
 * Lightweight CameraManager torch toggle for Home screen gestures (no camera preview or idle RAM).
 */
object FlashlightHelper {

    fun setTorchEnabled(context: Context, enabled: Boolean): Boolean {
        return runCatching {
            val manager = context.getSystemService(CameraManager::class.java) ?: return false
            val torchId = manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            manager.setTorchMode(torchId, enabled)
            true
        }.getOrDefault(false)
    }
}
