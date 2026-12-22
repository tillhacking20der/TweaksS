package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Battery-conscious native Canvas live wallpaper for lqs Android Tweaks.
 * Renders an obsidian perspective circuit grid with soft cyan/violet ambient pulses
 * and halts drawing completely whenever the wallpaper is not visible.
 */
class LqsLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = PulseGridEngine()

    private inner class PulseGridEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var phase = 0f
        private val frameDelayMs = 50L // ~20 fps keeps OLED look smooth with minimal battery use

        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 0, 229, 255)
            strokeWidth = 1.6f
        }
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val bgPaint = Paint()

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    phase += 0.025f
                    handler.postDelayed(this, frameDelayMs)
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                handler.removeCallbacks(drawRunnable)
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onDestroy() {
            super.onDestroy()
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()

                // Deep obsidian background gradient
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(
                        Color.rgb(5, 8, 14),
                        Color.rgb(9, 14, 24),
                        Color.rgb(6, 9, 15)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                // Ambient neon glow orbs drifting slowly
                val cx1 = w * (0.28f + 0.14f * cos(phase * 0.7f))
                val cy1 = h * (0.36f + 0.1f * sin(phase * 0.5f))
                glowPaint.shader = RadialGradient(
                    cx1, cy1, w * 0.65f,
                    Color.argb(46, 0, 229, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx1, cy1, w * 0.65f, glowPaint)

                val cx2 = w * (0.76f + 0.12f * sin(phase * 0.6f))
                val cy2 = h * (0.68f + 0.1f * cos(phase * 0.45f))
                glowPaint.shader = RadialGradient(
                    cx2, cy2, w * 0.58f,
                    Color.argb(38, 139, 92, 246),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx2, cy2, w * 0.58f, glowPaint)

                // Subtle architectural grid lines
                val step = (w / 7f).coerceAtLeast(72f)
                var x = step * 0.5f
                while (x < w) {
                    gridPaint.color = Color.argb(24, 0, 229, 255)
                    canvas.drawLine(x, 0f, x, h, gridPaint)
                    x += step
                }

                val driftY = ((phase * 38f) % step)
                var y = driftY
                while (y < h) {
                    val alpha = (18 + 14 * (y / h)).toInt().coerceIn(10, 40)
                    gridPaint.color = Color.argb(alpha, 56, 189, 248)
                    canvas.drawLine(0f, y, w, y, gridPaint)
                    y += step
                }

                // Glowing pulse nodes at intersections
                val cols = (w / step).toInt() + 1
                val rows = (h / step).toInt() + 1
                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val pulse = sin(phase * 1.4f + r * 0.9f + c * 1.1f)
                        if (pulse > 0.72f) {
                            val nx = c * step + step * 0.5f
                            val ny = r * step + driftY
                            val strength = ((pulse - 0.72f) / 0.28f).coerceIn(0f, 1f)
                            nodePaint.color = Color.argb((strength * 155).toInt(), 0, 229, 255)
                            canvas.drawCircle(nx, ny, 3.5f + strength * 4f, nodePaint)
                        }
                    }
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                        // Surface may have been destroyed mid-draw
                    }
                }
            }
        }
    }
}
