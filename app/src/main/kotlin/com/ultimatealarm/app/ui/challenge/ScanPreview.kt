package com.ultimatealarm.app.ui.challenge

import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.ultimatealarm.app.camera.TextBox
import com.ultimatealarm.app.camera.TextScan

/**
 * Square camera preview (FILL_CENTER) with recognised-text boxes drawn over it (R-322). Matches are highlighted.
 * The camera picture is taller than the square: the clip cuts off the rest of it, and the boxes around text in there.
 */
@Composable
fun ScanPreview(
    previewView: PreviewView,
    scan: TextScan?,
    highlight: (TextBox) -> Boolean = { false },
) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black),
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        if (scan != null && scan.imageWidth > 0 && scan.imageHeight > 0) {
            Canvas(Modifier.fillMaxSize()) {
                val t = BoxTransform.fillCenter(scan.imageWidth, scan.imageHeight, size.width, size.height)
                scan.boxes.forEach { b ->
                    val tl = t.map(b.left, b.top)
                    val br = t.map(b.right, b.bottom)
                    drawRect(
                        color = if (highlight(b)) Color(0xFF7CFFB2) else Color(0xCCFFFFFF),
                        topLeft = Offset(tl.first, tl.second),
                        size = Size(br.first - tl.first, br.second - tl.second),
                        style = Stroke(if (highlight(b)) 4.dp.toPx() else 2.dp.toPx()),
                    )
                }
            }
        }
    }
}

/** Maps image coordinates to view coordinates for PreviewView's FILL_CENTER scale type. */
data class BoxTransform(
    val scale: Float,
    val dx: Float,
    val dy: Float,
) {
    fun map(
        x: Float,
        y: Float,
    ): Pair<Float, Float> = (x * scale + dx) to (y * scale + dy)

    companion object {
        fun fillCenter(
            imageWidth: Int,
            imageHeight: Int,
            viewWidth: Float,
            viewHeight: Float,
        ): BoxTransform {
            val scale = maxOf(viewWidth / imageWidth, viewHeight / imageHeight)
            return BoxTransform(scale, (viewWidth - imageWidth * scale) / 2, (viewHeight - imageHeight * scale) / 2)
        }
    }
}
