package com.example.chatapplication.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect

object AvatarHelper {

    private val colors = listOf(
        "#E91E63", "#9C27B0", "#673AB7", "#3F51B5",
        "#2196F3", "#00BCD4", "#009688", "#4CAF50",
        "#8BC34A", "#FF9800", "#FF5722", "#795548"
    )

    /**
     * Get initials from a name (first letter of first two words)
     */
    fun getInitials(name: String): String {
        if (name.isEmpty()) return "?"

        val words = name.trim().split(" ")
        return when {
            words.size >= 2 -> {
                "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            }
            words[0].length >= 2 -> {
                "${words[0][0].uppercaseChar()}${words[0][1].uppercaseChar()}"
            }
            else -> {
                words[0].first().uppercaseChar().toString()
            }
        }
    }

    /**
     * Get a color based on the name (consistent color for same name)
     */
    fun getColorForName(name: String): Int {
        val hash = name.hashCode()
        val index = Math.abs(hash) % colors.size
        return Color.parseColor(colors[index])
    }

    /**
     * Generate a bitmap with initials and background color
     */
    fun generateInitialsAvatar(name: String, size: Int = 200): Bitmap {
        val initials = getInitials(name)
        val backgroundColor = getColorForName(name)

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw background
        val backgroundPaint = Paint().apply {
            color = backgroundColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, backgroundPaint)

        // Draw initials text
        val textPaint = Paint().apply {
            color = Color.WHITE
            textSize = size * 0.4f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)

        val x = size / 2f
        val y = size / 2f - textBounds.exactCenterY()

        canvas.drawText(initials, x, y, textPaint)

        return bitmap
    }
}
