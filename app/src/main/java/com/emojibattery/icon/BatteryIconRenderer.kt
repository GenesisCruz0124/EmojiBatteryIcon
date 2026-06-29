package com.emojibattery.icon

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/** Draws a custom battery icon: a chosen emoji ringed by an arc showing charge level. */
object BatteryIconRenderer {

    fun render(emoji: String, percent: Int, ringColor: Int, sizePx: Int = 192): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val ringStrokeWidth = sizePx * 0.08f
        val inset = ringStrokeWidth / 2 + 4f
        val ringRect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringStrokeWidth
            color = Color.argb(40, Color.red(ringColor), Color.green(ringColor), Color.blue(ringColor))
        }
        canvas.drawOval(ringRect, trackPaint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringStrokeWidth
            strokeCap = Paint.Cap.ROUND
            color = ringColor
        }
        val sweepAngle = 360f * (percent.coerceIn(0, 100) / 100f)
        canvas.drawArc(ringRect, -90f, sweepAngle, false, arcPaint)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePx * 0.5f
            textAlign = Paint.Align.CENTER
        }
        val emojiY = sizePx / 2f - (emojiPaint.descent() + emojiPaint.ascent()) / 2f
        canvas.drawText(emoji, sizePx / 2f, emojiY, emojiPaint)

        return bitmap
    }
}
