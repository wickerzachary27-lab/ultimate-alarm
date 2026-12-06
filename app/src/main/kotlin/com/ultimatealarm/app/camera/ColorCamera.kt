package com.ultimatealarm.app.camera

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.util.Size
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.color.Frame
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Camera adapter for Color Hunt (R-308). Binds a preview and an RGBA analysis stream to [owner]; each analysis
 * frame is converted to an in-memory [Frame], handed to [onFrame] on a background thread and then discarded.
 * There is deliberately no ImageCapture use case: nothing can be saved (R-005).
 */
class ColorCamera(
    private val context: Context,
    private val owner: LifecycleOwner,
    private val onFrame: (Frame, Long) -> Unit,
) {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private var camera: Camera? = null
    private var provider: ProcessCameraProvider? = null

    /** Wall time of the latest delivered analysis frame, 0 before the first; read by the stall watchdog. */
    @Volatile var lastFrameAt: Long = 0L
        private set

    val hasFlash: Boolean get() = camera?.cameraInfo?.hasFlashUnit() == true

    /** Binds the use cases. Throws if no back camera is available; the caller falls back to the backup (R-205). */
    suspend fun start(preview: Preview.SurfaceProvider) {
        val p = ProcessCameraProvider.awaitInstance(context)
        provider = p
        val selector =
            ResolutionSelector
                .Builder()
                .setResolutionStrategy(ResolutionStrategy(ANALYSIS_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                .build()
        val analysis =
            ImageAnalysis
                .Builder()
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(selector)
                .build()
        analysis.setAnalyzer(executor) { image -> analyze(image) }
        val previewUseCase = Preview.Builder().build().also { it.surfaceProvider = preview }
        p.unbindAll()
        camera = p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, previewUseCase, analysis)
    }

    private fun analyze(image: ImageProxy) {
        image.use {
            val plane = it.planes[0]
            val frame =
                FrameConverter
                    .fromRgba(
                        buffer = plane.buffer,
                        width = it.width,
                        height = it.height,
                        rowStride = plane.rowStride,
                        pixelStride = plane.pixelStride,
                        // A fresh array per frame: the engine keeps the latest frame for lock-in on the main thread,
                        // so reusing one buffer would let the next frame overwrite it mid-grade.
                        reuse = null,
                    ).also { lastFrameAt = System.currentTimeMillis() }
            onFrame(frame, System.currentTimeMillis())
        }
    }

    /** Locks or unlocks auto-exposure and auto-white-balance so the room's colors stay stable while grading. */
    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    fun setExposureLocked(locked: Boolean) {
        val c = camera ?: return
        val options =
            CaptureRequestOptions
                .Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, locked)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, locked)
                .build()
        runCatching { Camera2CameraControl.from(c.cameraControl).setCaptureRequestOptions(options) }
            .onFailure { LocalLog.w("COLOR_CAMERA", "AE/AWB lock failed: ${it.javaClass.simpleName}") }
    }

    fun setTorch(on: Boolean) {
        camera?.cameraControl?.enableTorch(on)
    }

    fun stop() {
        runCatching { provider?.unbindAll() }
        camera = null
        executor.shutdown()
    }

    companion object {
        /** Analysis resolution; the 24×24 reticle is measured in these coordinates (R-301). */
        val ANALYSIS_SIZE: Size = Size(320, 240)

        /** Metering pass before AE/AWB lock (R-308). */
        const val METERING_MILLIS: Long = 1_000
    }
}
