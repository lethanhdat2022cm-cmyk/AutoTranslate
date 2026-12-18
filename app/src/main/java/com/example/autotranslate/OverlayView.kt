package com.example.autotranslate

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View

class OverlayView(context: Context) : View(context) {

    private var items: List<TranslatorService.Item> = emptyList()
    private val bgPaint = Paint().apply { color = 0xF2202124.toInt() }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val loc = IntArray(2)

    fun setItems(list: List<TranslatorService.Item>) {
        items = list
        invalidate()
    }

    fun clear() = setItems(emptyList())

    override fun onDraw(canvas: Canvas) {
        getLocationOnScreen(loc)
        for (item in items) {
            val r = RectF(item.rect)
            r.offset(-loc[0].toFloat(), -loc[1].toFloat())
            if (r.width() < 8f || r.height() < 8f) continue

            canvas.drawRoundRect(r, 8f, 8f, bgPaint)

            val width = (r.width() - 8f).toInt().coerceAtLeast(1)
            var size = (r.height() * 0.6f).coerceIn(26f, 48f)
            var layout: StaticLayout
            while (true) {
                textPaint.textSize = size
                layout = StaticLayout.Builder
                    .obtain(item.text, 0, item.text.length, textPaint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                if (layout.height <= r.height() - 4f || size <= 20f) break
                size -= 2f
            }

            canvas.save()
            canvas.clipRect(r)
            canvas.translate(r.left + 4f, r.top + ((r.height() - layout.height) / 2f).coerceAtLeast(0f))
            layout.draw(canvas)
            canvas.restore()
        }
    }
}
