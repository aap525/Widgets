package com.example.appgroupwidget.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.appgroupwidget.data.BackgroundType
import com.example.appgroupwidget.data.PatternType
import com.example.appgroupwidget.data.WidgetAppearance

/**
 * Renders a WidgetAppearance into a Bitmap. Used both for the actual widget background
 * (shown via an ImageView layer behind the widget content, since RemoteViews can't set
 * arbitrary drawables directly) and for the live preview in AppearanceEditActivity.
 */
object WidgetAppearanceRenderer {

    fun render(appearance: WidgetAppearance, widthPx: Int, heightPx: Int, densityDpi: Float): Bitmap {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cornerRadiusPx = appearance.cornerRadiusDp * densityDpi
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val roundedPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }
        canvas.clipPath(roundedPath)

        val alpha = (appearance.opacityPercent.coerceIn(0, 100) * 255 / 100)

        when (appearance.backgroundType) {
            BackgroundType.TRANSPARENT -> {
                // No base fill drawn; canvas stays transparent. A pattern can still be
                // drawn on top for a subtle transparent+pattern look.
            }
            BackgroundType.SOLID -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = appearance.color1
                    this.alpha = alpha
                }
                canvas.drawRect(rect, paint)
            }
            BackgroundType.GRADIENT -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        appearance.color1, appearance.color2,
                        Shader.TileMode.CLAMP
                    )
                    this.alpha = alpha
                }
                canvas.drawRect(rect, paint)
            }
        }

        drawPattern(canvas, appearance, w, h, densityDpi)

        return bitmap
    }

    private fun drawPattern(canvas: Canvas, appearance: WidgetAppearance, w: Int, h: Int, densityDpi: Float) {
        if (appearance.pattern == PatternType.NONE) return

        val baseColor = if (appearance.backgroundType == BackgroundType.TRANSPARENT) {
            Color.WHITE
        } else appearance.color1
        val overlayColor = if (isLight(baseColor)) Color.BLACK else Color.WHITE

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = overlayColor
            alpha = 45
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * densityDpi
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = overlayColor
            alpha = 55
            style = Paint.Style.FILL
        }

        val spacing = 18f * densityDpi

        when (appearance.pattern) {
            PatternType.DOTS -> {
                val radius = 2.2f * densityDpi
                var y = spacing / 2
                while (y < h) {
                    var x = spacing / 2
                    while (x < w) {
                        canvas.drawCircle(x, y, radius, fillPaint)
                        x += spacing
                    }
                    y += spacing
                }
            }
            PatternType.STRIPES -> {
                val diagonal = w + h
                var offset = -h.toFloat()
                while (offset < diagonal) {
                    canvas.drawLine(offset, 0f, offset + h, h.toFloat(), strokePaint)
                    offset += spacing
                }
            }
            PatternType.GRID -> {
                var x = 0f
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h.toFloat(), strokePaint)
                    x += spacing
                }
                var y = 0f
                while (y < h) {
                    canvas.drawLine(0f, y, w.toFloat(), y, strokePaint)
                    y += spacing
                }
            }
            PatternType.NONE -> {}
        }
    }

    private fun isLight(color: Int): Boolean {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255
        return luminance > 0.6
    }

    /** Preset swatch palette shown in the color picker (in addition to a custom RGB picker). */
    val PRESET_COLORS: List<Int> = listOf(
        0xFF1E1E2E.toInt(), // dark slate
        0xFF000000.toInt(), // black
        0xFFFFFFFF.toInt(), // white
        0xFF3A3A5C.toInt(), // indigo
        0xFF6650A4.toInt(), // purple
        0xFFEF476F.toInt(), // pink/red
        0xFFFF9F1C.toInt(), // orange
        0xFFFFD166.toInt(), // yellow
        0xFF06D6A0.toInt(), // teal green
        0xFF118AB2.toInt(), // blue
        0xFF073B4C.toInt(), // deep navy
        0xFF8D99AE.toInt(), // grey-blue
        0xFF2B2D42.toInt(), // charcoal
        0xFFEF233C.toInt(), // red
        0xFF06A77D.toInt(), // green
        0xFF7209B7.toInt()  // violet
    )
}
