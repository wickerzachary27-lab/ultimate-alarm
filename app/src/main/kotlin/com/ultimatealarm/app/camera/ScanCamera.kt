package com.ultimatealarm.app.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.util.Size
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
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** A recognised text element in upright image coordinates (R-322). */
data class TextBox(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/** One OCR result. Frames themselves are never kept (R-005). */
data class TextScan(
    val text: String,
    val boxes: List<TextBox>,
    val imageWidth: Int,
    val imageHeight: Int,
)

data class CodeScan(
    val value: String,
    val format: Int,
)

/** On-device ML Kit analysis of one camera frame. Implementations must eventually call [done], saying if it worked. */
fun interface FrameScanner {
    fun scan(
        image: ImageProxy,
        done: (ok: Boolean) -> Unit,
    )
}

/**
 * CameraX binding for ML Kit scanners (OCR, QR/barcode). Preview + YUV analysis; each frame is closed as soon as
 * the scanner finishes and nothing is written anywhere (R-005).
 */
class ScanCamera(
    private val context: Context,
    private val owner: LifecycleOwner,
    private val scanner: FrameScanner,
    private val onAnalysis: (ok: Boolean) -> Unit = {},
) {
    /** Wall time of the latest delivered frame, 0 before the first; read by the stall watchdog. */
    @Volatile var lastFrameAt: Long = 0L
        private set

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null

    val hasFlash: Boolean get() = camera?.cameraInfo?.hasFlashUnit() == true

    suspend fun start(surfaceProvider: Preview.SurfaceProvider) {
        val p = ProcessCameraProvider.awaitInstance(context)
        provider = p
        val analysis =
            ImageAnalysis
                .Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(
                    ResolutionSelector
                        .Builder()
                        .setResolutionStrategy(ResolutionStrategy(SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                        .build(),
                ).build()
        analysis.setAnalyzer(executor) { image ->
            lastFrameAt = System.currentTimeMillis()
            scanner.scan(image) { ok ->
                image.close()
                onAnalysis(ok)
            }
        }
        val preview = Preview.Builder().build().also { it.surfaceProvider = surfaceProvider }
        p.unbindAll()
        camera = p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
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
        val SIZE: Size = Size(1280, 720)
    }
}

/** ML Kit Text Recognition v2, bundled Latin model (R-002, R-320 … R-323). Results arrive on the main thread. */
class TextFrameScanner(
    private val onResult: (TextScan) -> Unit,
) : FrameScanner {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    @SuppressLint("UnsafeOptInUsageError")
    override fun scan(
        image: ImageProxy,
        done: (ok: Boolean) -> Unit,
    ) {
        val media = image.image ?: return done(false)
        val rotation = image.imageInfo.rotationDegrees
        val (w, h) = if (rotation % 180 == 0) image.width to image.height else image.height to image.width
        recognizer
            .process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener { result ->
                val boxes =
                    result.textBlocks.flatMap { block ->
                        block.lines.flatMap { line -> line.elements.mapNotNull { e -> e.boundingBox?.let { box(e.text, it) } } }
                    }
                onResult(TextScan(result.text, boxes, w, h))
            }.addOnCompleteListener { done(it.isSuccessful) }
    }

    fun close() = recognizer.close()

    private fun box(
        text: String,
        r: Rect,
    ) = TextBox(text, r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat())
}

/** ML Kit barcode scanning, bundled model (R-363). */
class CodeFrameScanner(
    private val onResult: (List<CodeScan>) -> Unit,
) : FrameScanner {
    private val client = BarcodeScanning.getClient()

    @SuppressLint("UnsafeOptInUsageError")
    override fun scan(
        image: ImageProxy,
        done: (ok: Boolean) -> Unit,
    ) {
        val media = image.image ?: return done(false)
        client
            .process(InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees))
            .addOnSuccessListener { codes -> onResult(codes.mapNotNull { c -> c.rawValue?.let { CodeScan(it, c.format) } }) }
            .addOnCompleteListener { done(it.isSuccessful) }
    }

    fun close() = client.close()
}
