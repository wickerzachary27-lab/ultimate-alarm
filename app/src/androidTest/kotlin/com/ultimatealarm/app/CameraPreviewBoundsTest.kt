package com.ultimatealarm.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.descendants
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import com.ultimatealarm.app.camera.TextBox
import com.ultimatealarm.app.camera.TextScan
import com.ultimatealarm.app.ui.challenge.ColorHuntUi
import com.ultimatealarm.app.ui.challenge.ScanPreview
import com.ultimatealarm.domain.challenge.Difficulty
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Regression: the camera's 4:3 picture fills the width of its square box, so it is taller than the box, and nothing
 * cut it off. It hid "Find: …" while Color Hunt was ringing and the instructions while registering a text or a code, and
 * it ran behind the text and the button below. CI's emulators have no camera: a picture of one color stands in for it.
 */
@RunWith(AndroidJUnit4::class)
class CameraPreviewBoundsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var window: View

    /**
     * A dialog of the system would lie over the picture. CI's Android 8.0 shows one: on a device without a navigation
     * bar, its System UI crashes when the ringing screen opens in an earlier test, and says so until someone closes it.
     */
    @Before
    fun closeSystemDialogs() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val output = automation.executeShellCommand("am broadcast -a ${Intent.ACTION_CLOSE_SYSTEM_DIALOGS}")
        // The end of the output is the end of the command.
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
    }

    @Test
    fun colorHuntPictureStaysInItsBox() {
        setScreen { ColorHuntUi(0, Difficulty.EASY, assistive = false, onInteract = {}, onSuccess = {}, onUnavailable = {}) }
        addPicture { SurfaceView(it.context) }
        assertShownOnlyInTheBox(PICTURE)
    }

    @Test
    fun scanPictureStaysInItsBox() {
        setScreen { ScanPreviewOf(scan = null) }
        addPicture { SurfaceView(it.context) }
        assertShownOnlyInTheBox(PICTURE)
    }

    /** CameraX draws on a TextureView instead where a phone's SurfaceView or camera cannot be trusted. */
    @Test
    fun scanPictureOnATextureViewStaysInItsBox() {
        setScreen { ScanPreviewOf(scan = null) }
        addPicture { TextureView(it.context) }
        assertShownOnlyInTheBox(PICTURE)
    }

    /** The whole frame is read, so text is also found in the parts of it that the box cuts off. */
    @Test
    fun outlinesOfTextStayInTheBox() {
        val lines = listOf(20f, 600f, 1200f).map { top -> TextBox("words", left = 200f, top = top, right = 760f, bottom = top + 60f) }
        setScreen { ScanPreviewOf(TextScan("words", lines, imageWidth = 960, imageHeight = 1280)) }
        assertShownOnlyInTheBox(OUTLINE)
    }

    @Composable
    private fun ScanPreviewOf(scan: TextScan?) {
        val context = LocalContext.current
        ScanPreview(remember { PreviewView(context) }, scan, highlight = { true })
    }

    private fun setScreen(content: @Composable () -> Unit) {
        compose.setContent {
            window = LocalView.current.rootView
            CompositionLocalProvider(LocalLifecycleOwner provides NoCamera) {
                Surface(Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) { content() }
                }
            }
        }
        compose.waitUntil(TIMEOUT_MS) { compose.runOnIdle { previewView()?.isLaidOut == true } }
    }

    /** Adds a view of one color the way CameraX adds the camera's: 4:3, scaled to the width of the box and centered. */
    private fun addPicture(create: (PreviewView) -> View) {
        val picture =
            compose.runOnIdle {
                val box = previewView()!!
                val scale = box.width / PICTURE_WIDTH.toFloat()
                create(box).apply {
                    pivotX = 0f
                    pivotY = 0f
                    scaleX = scale
                    scaleY = scale
                    translationY = (box.height - PICTURE_HEIGHT * scale) / 2
                    box.addView(this, PICTURE_WIDTH, PICTURE_HEIGHT)
                }
            }
        compose.waitUntil(TIMEOUT_MS) {
            compose.runOnIdle {
                // A SurfaceView gets its surface when the window draws a frame, which nothing else asks for here.
                picture.invalidate()
                picture.paint()
            }
        }
    }

    /** False while the view has no surface to paint on yet. */
    private fun View.paint(): Boolean {
        val canvas = (if (this is SurfaceView) holder.lockCanvas() else (this as TextureView).lockCanvas()) ?: return false
        canvas.drawColor(PICTURE)
        if (this is SurfaceView) holder.unlockCanvasAndPost(canvas) else (this as TextureView).unlockCanvasAndPost(canvas)
        return true
    }

    /** Waits for [color] to show in the box first: a picture that never arrives must not pass. */
    private fun assertShownOnlyInTheBox(color: Int) {
        val box = compose.runOnIdle { previewView()!!.boundsOnScreen() }
        val app = compose.runOnIdle { boundsBetweenSystemBars() }
        var outside: Rect? = null
        compose.waitUntil("the picture shows in the box at $box and nothing lies over it", TIMEOUT_MS) {
            // A screenshot of the device: a SurfaceView is not part of the app's own window.
            val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return@waitUntil false
            val pixels = screen.copy(Bitmap.Config.ARGB_8888, false)
            outside = pixels.areaOf(color) { x, y -> !box.contains(x, y) && app.contains(x, y) }
            pixels.areaOf(color) { x, y -> box.contains(x, y) } != null
        }
        assertWithMessage("drawn outside the box, which is at $box").that(outside).isNull()
    }

    private fun previewView(): PreviewView? = (window as ViewGroup).descendants.filterIsInstance<PreviewView>().firstOrNull()

    /** The status and navigation bar are not the app's, and their icons have colors of their own. */
    private fun boundsBetweenSystemBars(): Rect {
        val bars = ViewCompat.getRootWindowInsets(window)!!.getInsets(WindowInsetsCompat.Type.systemBars())
        val all = window.boundsOnScreen()
        return Rect(all.left + bars.left, all.top + bars.top, all.right - bars.right, all.bottom - bars.bottom)
    }

    private fun View.boundsOnScreen(): Rect {
        val (left, top) = IntArray(2).also(::getLocationOnScreen)
        return Rect(left, top, left + width, top + height)
    }

    /** The smallest rectangle around the pixels of about this [color] that [where] accepts, or null without any. */
    private inline fun Bitmap.areaOf(
        color: Int,
        where: (Int, Int) -> Boolean,
    ): Rect? {
        val row = IntArray(width)
        var area: Rect? = null
        for (y in 0 until height) {
            getPixels(row, 0, row.size, 0, y, row.size, 1)
            for (x in row.indices) {
                if (row[x].isAbout(color) && where(x, y)) area = area?.apply { union(x, y) } ?: Rect(x, y, x, y)
            }
        }
        return area
    }

    private fun Int.isAbout(other: Int): Boolean =
        abs(Color.red(this) - Color.red(other)) < TOLERANCE &&
            abs(Color.green(this) - Color.green(other)) < TOLERANCE &&
            abs(Color.blue(this) - Color.blue(other)) < TOLERANCE

    /** CameraX binds nothing to an owner that is destroyed, so a device that has a camera leaves the box empty too. */
    private object NoCamera : LifecycleOwner {
        override val lifecycle =
            LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.CREATED
                currentState = Lifecycle.State.DESTROYED
            }
    }

    private companion object {
        /** Violet: far from every target color and from the theme. */
        const val PICTURE = 0xFFC000FF.toInt()

        /** How ScanPreview outlines highlighted text. */
        const val OUTLINE = 0xFF7CFFB2.toInt()
        const val PICTURE_WIDTH = 480
        const val PICTURE_HEIGHT = 640
        const val TOLERANCE = 32
        const val TIMEOUT_MS = 10_000L
    }
}
