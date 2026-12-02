package com.proxyandroid.panel

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

internal const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
internal const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

// Base com cores e funções de desenho usadas pela tela principal
abstract class BaseUi : Activity() {

    // ---------- Cores ----------
    protected val fundo = Color.parseColor("#08070C")
    protected val fundo2 = Color.parseColor("#16082A")
    protected val cartao = Color.parseColor("#14141C")
    protected val borda = Color.parseColor("#2A2238")
    protected val roxo = Color.parseColor("#9223DC")
    protected val rosa = Color.parseColor("#D946EF")
    protected val claro = Color.parseColor("#BE5CFF")
    protected val mudo = Color.parseColor("#918F99")
    protected val verde = Color.parseColor("#32D278")
    protected val vermelho = Color.parseColor("#FF5A5A")
    protected val amarelo = Color.parseColor("#FFC24B")

    protected fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    protected fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    protected fun lp(w: Int, h: Int, peso: Float = 0f) = LinearLayout.LayoutParams(w, h, peso)

    protected fun vbox() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    protected fun hbox() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    protected fun label(texto: String, sp: Float, cor: Int, negrito: Boolean = false) = TextView(this).apply {
        text = texto
        textSize = sp
        setTextColor(cor)
        typeface = Typeface.create("sans-serif", if (negrito) Typeface.BOLD else Typeface.NORMAL)
    }

    protected fun alfa(cor: Int, a: Int): Int = (a shl 24) or (cor and 0x00FFFFFF)

    protected fun rounded(cor: Int, raio: Int, contorno: Int? = null) = GradientDrawable().apply {
        setColor(cor)
        cornerRadius = dp(raio).toFloat()
        if (contorno != null) setStroke(dp(1), contorno)
    }

    protected fun gradiente(c1: Int, c2: Int, raio: Int) =
        GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = dp(raio).toFloat()
        }

    protected fun bolinha(cor: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(cor)
    }

    protected fun anel(cor: Int, espessuraDp: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.TRANSPARENT)
        setStroke(dp(espessuraDp), cor)
    }

    protected fun ripple(conteudo: Drawable, raio: Int): RippleDrawable {
        val mascara = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(raio).toFloat()
        }
        return RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), conteudo, mascara)
    }

    protected fun brilho(tamanhoDp: Int, intensidade: Int): View = View(this).apply {
        background = GradientDrawable().apply {
            setGradientType(GradientDrawable.RADIAL_GRADIENT)
            setGradientRadius(dp(tamanhoDp / 2).toFloat())
            setGradientCenter(0.5f, 0.5f)
            setColors(intArrayOf(alfa(roxo, intensidade), Color.TRANSPARENT))
        }
    }

    protected fun divisor(): View = View(this).apply { setBackgroundColor(Color.parseColor("#22222C")) }

    protected fun secao(texto: String): View {
        val h = hbox()
        h.addView(View(this).apply { background = rounded(claro, 2) }, lp(dp(4), dp(14)))
        h.addView(
            label(texto, 11f, claro, true).apply { letterSpacing = 0.14f },
            lp(WRAP, WRAP).apply { marginStart = dp(8) }
        )
        return h
    }

    protected fun botao(texto: String, primario: Boolean, aoClicar: () -> Unit): TextView {
        val tv = TextView(this).apply {
            text = texto
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { aoClicar() }
        }
        estilizarBotao(tv, primario)
        pressEfeito(tv)
        return tv
    }

    protected fun estilizarBotao(tv: TextView, primario: Boolean) {
        tv.background =
            if (primario) ripple(gradiente(roxo, rosa, 14), 14)
            else ripple(rounded(Color.parseColor("#1B1B25"), 14, Color.parseColor("#33224A")), 14)
        tv.setTextColor(if (primario) Color.WHITE else claro)
    }

    // Efeito de "apertar" nos botões
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    protected fun pressEfeito(v: View) {
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }
            false
        }
    }
}
