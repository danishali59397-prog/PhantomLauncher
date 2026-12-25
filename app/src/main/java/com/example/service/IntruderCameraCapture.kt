package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import androidx.core.content.ContextCompat
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-idle-RAM headless front-camera intruder trap using raw Camera2 API.
 * Opens camera ONLY when triggered, captures 1 compressed JPEG (~30-50KB, 70% quality),
 * saves to filesDir/intruders/, logs entry (auto-pruned to 20), and immediately releases hardware.
 */
object IntruderCameraCapture {

    private const val JPEG_QUALITY = 70
    private const val MAX_PHOTO_WIDTH = 480
    private const val SAFETY_TIMEOUT_MS = 4500L

    private val isCapturing = AtomicBoolean(false)

    @SuppressLint("MissingPermission")
    fun captureSilentSelfie(
        context: Context,
        preferencesRepository: PreferencesRepository,
        targetAppName: String,
        targetPackage: String,
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            // Still record the failed-PIN security event without a photo path
            CoroutineScope(Dispatchers.IO).launch {
                preferencesRepository.addIntruderLog(targetAppName, targetPackage, "")
            }
            return
        }

        if (!isCapturing.compareAndSet(false, true)) return

        val appCtx = context.applicationContext
        val cameraManager = appCtx.getSystemService(CameraManager::class.java)
        if (cameraManager == null) {
            isCapturing.set(false)
            return
        }

        val frontCameraId = findFrontCameraId(cameraManager)
        if (frontCameraId == null) {
            isCapturing.set(false)
            CoroutineScope(Dispatchers.IO).launch {
                preferencesRepository.addIntruderLog(targetAppName, targetPackage, "")
            }
            return
        }

        val characteristics = runCatching {
            cameraManager.getCameraCharacteristics(frontCameraId)
        }.getOrNull()
        val sensorOrientation = characteristics?.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270
        val captureSize = pickCompactJpegSize(characteristics)

        val thread = HandlerThread("PhantomIntruderCam").apply { start() }
        val handler = Handler(thread.looper)

        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null
        val imageReader = ImageReader.newInstance(captureSize.width, captureSize.height, ImageFormat.JPEG, 1)
        val released = AtomicBoolean(false)
        val savedFrame = AtomicBoolean(false)

        fun cleanup() {
            if (!released.compareAndSet(false, true)) return
            handler.removeCallbacksAndMessages(null)
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { imageReader.close() }
            runCatching { thread.quitSafely() }
            isCapturing.set(false)
        }

        // Hard safety release so camera hardware is NEVER leaked even if OEM firmware stalls
        handler.postDelayed({ cleanup() }, SAFETY_TIMEOUT_MS)

        imageReader.setOnImageAvailableListener({ reader ->
            val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                if (!savedFrame.compareAndSet(false, true)) return@setOnImageAvailableListener
                val buffer = image.planes[0].buffer
                val rawBytes = ByteArray(buffer.remaining())
                buffer.get(rawBytes)
                val photoPath = saveCompressedJpeg(
                    rawBytes = rawBytes,
                    outputDir = preferencesRepository.intrudersDir,
                    sensorOrientation = sensorOrientation,
                )
                CoroutineScope(Dispatchers.IO).launch {
                    preferencesRepository.addIntruderLog(
                        targetAppName = targetAppName,
                        targetPackage = targetPackage,
                        photoPath = photoPath.orEmpty(),
                    )
                }
            } finally {
                image.close()
                cleanup()
            }
        }, handler)

        runCatching {
            cameraManager.openCamera(
                frontCameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        runCatching {
                            @Suppress("DEPRECATION")
                            camera.createCaptureSession(
                                listOf(imageReader.surface),
                                object : CameraCaptureSession.StateCallback() {
                                    override fun onConfigured(session: CameraCaptureSession) {
                                        captureSession = session
                                        runCatching {
                                            val request = camera.createCaptureRequest(
                                                CameraDevice.TEMPLATE_STILL_CAPTURE,
                                            ).apply {
                                                addTarget(imageReader.surface)
                                                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                                                set(CaptureRequest.JPEG_QUALITY, JPEG_QUALITY.toByte())
                                            }.build()
                                            session.capture(request, null, handler)
                                        }.onFailure { cleanup() }
                                    }

                                    override fun onConfigureFailed(session: CameraCaptureSession) {
                                        cleanup()
                                    }
                                },
                                handler,
                            )
                        }.onFailure { cleanup() }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        cleanup()
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        cleanup()
                    }
                },
                handler,
            )
        }.onFailure {
            cleanup()
        }
    }

    private fun findFrontCameraId(manager: CameraManager): String? {
        return runCatching {
            manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
            }
        }.getOrNull()
    }

    private fun pickCompactJpegSize(characteristics: CameraCharacteristics?): Size {
        val map = characteristics?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val sizes = map?.getOutputSizes(ImageFormat.JPEG).orEmpty()
        return sizes
            .filter { it.width in 320..960 && it.height in 240..720 }
            .minByOrNull { it.width * it.height }
            ?: Size(640, 480)
    }

    private fun saveCompressedJpeg(
        rawBytes: ByteArray,
        outputDir: File,
        sensorOrientation: Int,
    ): String? {
        return runCatching {
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val scale = if (decoded.width > MAX_PHOTO_WIDTH) {
                MAX_PHOTO_WIDTH.toFloat() / decoded.width.toFloat()
            } else {
                1f
            }
            val matrix = Matrix().apply {
                if (scale < 1f) postScale(scale, scale)
                postRotate(sensorOrientation.toFloat())
            }
            val processed = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true,
            )
            if (processed !== decoded) decoded.recycle()

            val file = File(outputDir, "intruder_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                processed.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            processed.recycle()
            file.absolutePath
        }.getOrNull()
    }
}
