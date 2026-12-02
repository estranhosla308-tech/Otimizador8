package com.proxyandroid.panel

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.min

// Ícone de turbo: turbina com 8 pás que gira sozinha
class TurboView(context: Context) : View(context) {

    private var angulo = 0f

    private val anel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(200, 255, 255, 255)
    }
    private val pa = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(235, 255, 255, 255)
    }
    private val miolo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#4A1280")
    }
    private val caminho = Path()

    private val animador = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1400
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            angulo = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animador.isStarted) animador.start()
    }

    override fun onDetachedFromWindow() {
        animador.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val raio = min(width, height) / 2f - 3f
        if (raio <= 0f) return

        // Anel externo
        anel.strokeWidth = raio * 0.08f
        canvas.drawCircle(cx, cy, raio, anel)

        // Pá curva (desenhada na origem, apontando para a direita)
        val r = raio * 0.86f
        caminho.reset()
        caminho.moveTo(r * 0.16f, 0f)
        caminho.quadTo(r * 0.50f, -r * 0.42f, r * 0.92f, -r * 0.14f)
        caminho.quadTo(r * 0.58f, -r * 0.06f, r * 0.16f, r * 0.14f)
        caminho.close()

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angulo)
        for (i in 0 until 8) {
            canvas.drawPath(caminho, pa)
            canvas.rotate(45f)
        }
        canvas.restore()

        // Centro
        canvas.drawCircle(cx, cy, raio * 0.17f, pa)
        canvas.drawCircle(cx, cy, raio * 0.08f, miolo)
    }
}
