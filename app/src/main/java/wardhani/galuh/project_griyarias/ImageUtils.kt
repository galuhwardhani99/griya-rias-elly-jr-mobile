package wardhani.galuh.project_griyarias.auth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object ImageUtils {

    suspend fun rotateBitmap(bitmap: Bitmap, degrees: Float, isMirrored: Boolean = false): Bitmap =
        withContext(Dispatchers.Default) {
            if (degrees == 0f && !isMirrored) return@withContext bitmap
            val matrix = Matrix().apply {
                postRotate(degrees)
                if (isMirrored) {
                    postScale(-1f, 1f)
                }
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

    suspend fun cropToSquare(bitmap: Bitmap): Bitmap =
        withContext(Dispatchers.Default) {
            val width = bitmap.width
            val height = bitmap.height
            if (width == height) return@withContext bitmap
            val dim = minOf(width, height)
            val x = (width - dim) / 2
            val y = (height - dim) / 2
            Bitmap.createBitmap(bitmap, x, y, dim, dim)
        }

    suspend fun drawRecognitionOnBitmap(
        source: Bitmap,
        label: String,
        confidence: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(bitmap)

        val displayText = if (confidence > 0f) {
            "$label (${String.format(Locale.US, "%.1f", confidence * 100)}%)"
        } else {
            label
        }

        val textSize = (bitmap.width * 0.045f).coerceIn(28f, 54f)
        val paddingHorizontal = textSize * 0.7f
        val paddingVertical = textSize * 0.5f

        val textPaint = Paint().apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val textBounds = Rect()
        textPaint.getTextBounds(displayText, 0, displayText.length, textBounds)

        val margin = 24f
        val left = margin
        val top = margin
        val right = (left + textBounds.width() + (paddingHorizontal * 2))
            .coerceAtMost(bitmap.width.toFloat() - margin)
        val bottom = top + textBounds.height() + (paddingVertical * 2)

        val bgPaint = Paint().apply {
            color = Color.parseColor("#B3000000")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val rectF = RectF(left, top, right, bottom)
        canvas.drawRoundRect(rectF, 16f, 16f, bgPaint)

        val dotRadius = textSize * 0.22f
        val dotPaint = Paint().apply {
            color = Color.parseColor("#4CAF50")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val dotCenterX = left + paddingHorizontal * 0.6f + dotRadius
        val dotCenterY = top + (bottom - top) / 2f
        canvas.drawCircle(dotCenterX, dotCenterY, dotRadius, dotPaint)

        val textStartX = dotCenterX + dotRadius + paddingHorizontal * 0.6f
        val textStartY = top + paddingVertical + textBounds.height()
        canvas.drawText(displayText, textStartX, textStartY, textPaint)

        bitmap
    }
}