package com.proxyandroid.panel

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import rikka.shizuku.Shizuku

private enum class Pagina { FUNCOES, CONECTAR, INFO }

private class ItemMenu(val linha: View, val tile: View, val rotulo: TextView)

class MainActivity : BaseUi() {

    private companion object {
        const val REQ_PERMISSAO = 1001
    }

    // Troque para true se quiser esconder também a barra de status/navegação (modo imersivo)
    private val telaCheiaImersiva = false

    // ---------- Dados ----------
    private val modulos = Modulos.todos
    private val switches = mutableMapOf<String, Switch>()
    private var ignorarSwitch = false
    private var ocupado = false
    private lateinit var swFps: Switch
    private var estado = Estado.DESLIGADO
    private var menuAberto = false
    private var larguraMenu = 0
    private var paginaAtual = Pagina.FUNCOES
    private val paginas = mutableMapOf<Pagina, View>()
    private val itensMenu = mutableMapOf<Pagina, ItemMenu>()

    private val prefs by lazy { getSharedPreferences("proxy_android", MODE_PRIVATE) }

    // ---------- Views ----------
    private lateinit var root: FrameLayout
    private lateinit var areaPagina: FrameLayout
    private lateinit var principal: LinearLayout
    private lateinit var menuLateral: FrameLayout
    private lateinit var menuConteudo: LinearLayout
    private lateinit var cortina: View
    private lateinit var pillDot: View
    private lateinit var pillTexto: TextView
    private lateinit var aviso: LinearLayout
    private lateinit var avisoTexto: TextView
    private lateinit var heroGlifo: TextView
    private lateinit var heroTitulo: TextView
    private lateinit var heroDesc: TextView
    private lateinit var heroBotao: TextView
    private lateinit var diagTexto: TextView

    // ---------- Ouvintes do Shizuku ----------
    private val permissaoListener = Shizuku.OnRequestPermissionResultListener { _, resultado ->
        runOnUiThread {
            refreshShizuku()
            if (resultado == PackageManager.PERMISSION_GRANTED) toast("Autorização concedida")
        }
    }
    // Chamado quando o Shizuku entrega a conexão ao app (e também se já estava conectado)
    private val binderRecebido = Shizuku.OnBinderReceivedListener { runOnUiThread { refreshShizuku() } }
    // Chamado quando o Shizuku é desligado
    private val binderMorto = Shizuku.OnBinderDeadListener { runOnUiThread { refreshShizuku() } }

    // =====================================================================
    // Ciclo de vida
    // =====================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        montarTela()
        configurarTelaCheia()

        Shizuku.addRequestPermissionResultListener(permissaoListener)
        Shizuku.addBinderReceivedListenerSticky(binderRecebido)
        Shizuku.addBinderDeadListener(binderMorto)

        refreshShizuku()
    }

    override fun onResume() {
        super.onResume()
        refreshShizuku()
        marcarFps(FpsService.rodando)
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissaoListener)
        Shizuku.removeBinderReceivedListener(binderRecebido)
        Shizuku.removeBinderDeadListener(binderMorto)
        super.onDestroy()
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() {
        when {
            menuAberto -> alternarMenu(false)
            paginaAtual != Pagina.FUNCOES -> irPara(Pagina.FUNCOES, false)
            else -> super.onBackPressed()
        }
    }

    // =====================================================================
    // Tela cheia (edge-to-edge)
    // =====================================================================
    private fun configurarTelaCheia() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (Build.VERSION.SDK_INT >= 28) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode =
                if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = attrs
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (telaCheiaImersiva) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // =====================================================================
    // Montagem da interface
    // =====================================================================
    private fun montarTela() {
        root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(fundo2, fundo, fundo)
        )
        root.addView(
            brilho(380, 80),
            FrameLayout.LayoutParams(dp(380), dp(380)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = -dp(150)
                marginEnd = -dp(130)
            }
        )

        // ----- Conteúdo principal: cabeçalho + página atual -----
        principal = vbox()
        principal.addView(
            montarCabecalho(),
            lp(MATCH, WRAP).apply { setMargins(dp(18), dp(14), dp(18), dp(6)) }
        )
        areaPagina = FrameLayout(this)
        principal.addView(areaPagina, lp(MATCH, 0, 1f))
        root.addView(principal, FrameLayout.LayoutParams(MATCH, MATCH))

        paginas[Pagina.FUNCOES] = montarPaginaFuncoes()
        paginas[Pagina.CONECTAR] = montarPaginaConectar()
        paginas[Pagina.INFO] = montarPaginaInfo()
        paginas.values.forEach { areaPagina.addView(it, FrameLayout.LayoutParams(MATCH, MATCH)) }

        // ----- Menu lateral (3 traços) -----
        larguraMenu = (resources.displayMetrics.widthPixels * 0.74f).toInt().coerceIn(dp(250), dp(330))

        cortina = View(this).apply {
            setBackgroundColor(Color.parseColor("#B3000000"))
            visibility = View.GONE
            alpha = 0f
            setOnClickListener { alternarMenu(false) }
        }
        root.addView(cortina, FrameLayout.LayoutParams(MATCH, MATCH))

        menuLateral = montarMenuLateral()
        root.addView(menuLateral, FrameLayout.LayoutParams(larguraMenu, MATCH).apply { gravity = Gravity.START })

        // Ajusta margens para não ficar embaixo das barras do sistema / notch
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val b = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            principal.setPadding(b.left, b.top, b.right, b.bottom)
            menuConteudo.setPadding(dp(14) + b.left, dp(18) + b.top, dp(14), dp(16) + b.bottom)
            insets
        }

        setContentView(root)
        irPara(Pagina.FUNCOES, false)
    }

    private fun montarCabecalho(): View {
        val header = hbox()

        val hamburguer = vbox().apply {
            gravity = Gravity.CENTER
            background = ripple(rounded(Color.parseColor("#1B0F27"), 14, borda), 14)
            contentDescription = "Menu"
            isClickable = true
            listOf(20, 14, 20).forEachIndexed { i, largura ->
                addView(
                    View(context).apply { background = rounded(claro, 2) },
                    lp(dp(largura), dp(2)).apply { if (i > 0) topMargin = dp(5) }
                )
            }
            setOnClickListener { alternarMenu(true) }
        }
        pressEfeito(hamburguer)
        header.addView(hamburguer, lp(dp(46), dp(46)))

        val titulo = hbox()
        titulo.addView(label("OTIMIZADOR ", 18f, Color.WHITE, true))
        titulo.addView(label("ANDROID", 18f, claro, true))
        header.addView(titulo, lp(0, WRAP, 1f).apply { marginStart = dp(12) })

        // Status no canto (Online / Offline)
        pillDot = View(this)
        header.addView(pillDot, lp(dp(8), dp(8)).apply { marginEnd = dp(7) })
        pillTexto = label("Verificando", 14f, amarelo, true)
        header.addView(pillTexto)
        return header
    }

    private fun tituloPagina(titulo: String, sub: String): View {
        val v = vbox()
        v.addView(label(titulo, 26f, Color.WHITE, true))
        v.addView(label(sub, 12f, mudo).apply { setPadding(0, dp(4), 0, 0) })
        return v
    }

    private fun paginaRolavel(col: LinearLayout): ScrollView = ScrollView(this).apply {
        isFillViewport = true
        overScrollMode = View.OVER_SCROLL_NEVER
        isVerticalScrollBarEnabled = false
        addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
    }

    // ----- Página: Funções -----
    private fun montarPaginaFuncoes(): View {
        val col = vbox().apply { setPadding(dp(20), dp(14), dp(20), dp(16)) }
        col.addView(tituloPagina("Funções", "Cada interruptor aplica na hora, ou use o combo"), lp(MATCH, WRAP))
        col.addView(montarBanner(), lp(MATCH, WRAP).apply { topMargin = dp(16) })

        // Aviso quando o Shizuku não está conectado
        aviso = hbox().apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = ripple(rounded(alfa(amarelo, 28), 14, alfa(amarelo, 100)), 14)
            isClickable = true
            setOnClickListener { irPara(Pagina.CONECTAR, false) }
        }
        avisoTexto = label("", 12f, amarelo, true)
        aviso.addView(avisoTexto, lp(0, WRAP, 1f))
        aviso.addView(label("›", 20f, amarelo, true))
        col.addView(aviso, lp(MATCH, WRAP).apply { topMargin = dp(16) })

        col.addView(View(this), lp(MATCH, dp(8)))
        modulos.forEach { m ->
            col.addView(linhaFuncao(m), lp(MATCH, WRAP))
            col.addView(divisor(), lp(MATCH, dp(1)))
        }
        col.addView(linhaFps(), lp(MATCH, WRAP))
        col.addView(divisor(), lp(MATCH, dp(1)))

        // Espaço flexível: empurra o COMBO para baixo
        col.addView(View(this), lp(MATCH, 0, 1f).apply { topMargin = dp(8) })

        val botaoInjetar = TextView(this).apply {
            text = "ATIVAR COMBO (TUDO)"
            textSize = 16f
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            isClickable = true
            background = ripple(gradiente(roxo, rosa, 16), 16)
            elevation = dp(8).toFloat()
            if (Build.VERSION.SDK_INT >= 28) {
                outlineSpotShadowColor = roxo
                outlineAmbientShadowColor = roxo
            }
            setOnClickListener { aplicarTodos(true) }
        }
        pressEfeito(botaoInjetar)
        col.addView(botaoInjetar, lp(MATCH, dp(58)).apply { topMargin = dp(16) })

        col.addView(
            botao("DESATIVAR TUDO (RESTAURAR)", false) { aplicarTodos(false) },
            lp(MATCH, dp(50)).apply { topMargin = dp(10) }
        )

        // Abrir o jogo direto pelo app
        val jogar = hbox()
        jogar.addView(
            botao("▶  FREE FIRE", false) { abrirJogo(FREE_FIRE_PKG, "Free Fire") },
            lp(0, dp(50), 1f).apply { marginEnd = dp(6) }
        )
        jogar.addView(
            botao("▶  FREE FIRE MAX", false) { abrirJogo(FREE_FIRE_MAX_PKG, "Free Fire MAX") },
            lp(0, dp(50), 1f).apply { marginStart = dp(6) }
        )
        col.addView(jogar, lp(MATCH, WRAP).apply { topMargin = dp(10) })

        col.addView(
            label("FREE FIRE  •  $FREE_FIRE_PKG  •  $FREE_FIRE_MAX_PKG", 10f, mudo).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, 0)
            },
            lp(MATCH, WRAP)
        )
        return paginaRolavel(col)
    }

    // Banner do topo com o ícone de turbo girando
    private fun montarBanner(): View {
        val card = hbox().apply {
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#5A1596"), roxo, rosa)
            ).apply { cornerRadius = dp(22).toFloat() }
            elevation = dp(8).toFloat()
            if (Build.VERSION.SDK_INT >= 28) {
                outlineSpotShadowColor = roxo
                outlineAmbientShadowColor = roxo
            }
        }

        card.addView(TurboView(this), lp(dp(64), dp(64)))

        val textos = vbox()
        textos.addView(label("MODO TURBO", 22f, Color.WHITE, true).apply { letterSpacing = 0.1f })
        textos.addView(
            label("Desempenho  •  Zero delay  •  Bateria", 12f, Color.parseColor("#F1DEFF"))
                .apply { setPadding(0, dp(4), 0, 0) }
        )
        card.addView(textos, lp(0, WRAP, 1f).apply { marginStart = dp(16) })
        return card
    }

    private fun abrirJogo(pkg: String, nome: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) startActivity(intent)
        else toast("$nome não encontrado. Instale o jogo primeiro.")
    }

    private fun diagnosticoCompleto(): String =
        Conexao.diagnostico(this) + "\nContador de FPS: " +
            (if (FpsService.rodando) "ligado" else "desligado") +
            "\nCamada do jogo: ${FpsService.camada ?: "não encontrada"}" +
            "\n${FpsService.debug}"

    // Linha "Mostrar FPS" (interruptor próprio, fora do combo)
    private fun linhaFps(): View {
        val row = hbox().apply { setPadding(0, dp(16), 0, dp(16)) }

        val col = vbox()
        col.addView(label("Mostrar FPS", 15f, Color.WHITE, true))
        col.addView(
            label("Contador no canto inferior esquerdo, atualiza a cada 1 segundo (Free Fire)", 12f, mudo)
                .apply { setPadding(0, dp(4), 0, 0) }
        )
        row.addView(col, lp(0, WRAP, 1f).apply { marginEnd = dp(12) })

        swFps = Switch(this).apply {
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.parseColor("#8E8C99"))
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(roxo, Color.parseColor("#2B2B36"))
            )
            isChecked = FpsService.rodando
            setOnCheckedChangeListener { _, marcado ->
                if (!ignorarSwitch) alternarFps(marcado)
            }
        }
        row.addView(swFps)
        return row
    }

    private fun marcarFps(valor: Boolean) {
        if (!::swFps.isInitialized) return
        ignorarSwitch = true
        swFps.isChecked = valor
        ignorarSwitch = false
    }

    private fun alternarFps(ligar: Boolean) {
        if (!ligar) {
            FpsService.parar(this)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            marcarFps(false)
            AlertDialog.Builder(this)
                .setTitle("Permissão necessária")
                .setMessage(
                    "Para mostrar o FPS sobre o jogo, permita \"Exibir sobre outros apps\" para o " +
                        "Otimizador Android. Depois volte aqui e ative de novo."
                )
                .setPositiveButton("Abrir configuração") { _, _ ->
                    try {
                        startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                        )
                    } catch (e: Exception) {
                        toast("Abra Configurações > Apps > Otimizador Android > Exibir sobre outros apps")
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
            return
        }
        if (!shizukuPronto()) {
            marcarFps(false)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2002)
        }
        FpsService.iniciar(this)
        // confirma o estado real do serviço um instante depois
        root.postDelayed({ marcarFps(FpsService.rodando) }, 900)
    }

    private fun linhaFuncao(m: Modulo): View {
        val row = hbox().apply { setPadding(0, dp(16), 0, dp(16)) }

        val col = vbox()
        col.addView(label(m.titulo, 15f, Color.WHITE, true))
        col.addView(label(m.desc, 12f, mudo).apply { setPadding(0, dp(4), 0, 0) })
        row.addView(col, lp(0, WRAP, 1f).apply { marginEnd = dp(12) })

        val sw = Switch(this).apply {
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.parseColor("#8E8C99"))
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(roxo, Color.parseColor("#2B2B36"))
            )
            isChecked = Otimizador.ativo(prefs, m)
            setOnCheckedChangeListener { _, marcado ->
                if (!ignorarSwitch) aplicarUm(m, marcado)
            }
        }
        switches[m.id] = sw
        row.addView(sw)
        return row
    }

    // ----- Página: Conectar -----
    private fun montarPaginaConectar(): View {
        val col = vbox().apply { setPadding(dp(20), dp(14), dp(20), dp(28)) }
        col.addView(tituloPagina("Conectar", "Ligue o Shizuku para o app funcionar"), lp(MATCH, WRAP))
        col.addView(montarHero(), lp(MATCH, WRAP).apply { topMargin = dp(18) })

        // Pareamento por código (ADB sem fio)
        val pareamento = vbox().apply {
            background = rounded(cartao, 22, borda)
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        pareamento.addView(secao("PAREAR POR CÓDIGO (ADB SEM FIO)"))
        listOf(
            "Conecte no Wi-Fi e ative as Opções do desenvolvedor (toque 7 vezes em Número da versão).",
            "Ative a Depuração sem fio.",
            "Toque em Parear dispositivo com código de pareamento. Vai aparecer um código de 6 dígitos.",
            "Abra o Shizuku, escolha Depuração sem fio > Parear e digite o código na notificação do Shizuku.",
            "Toque em Iniciar no Shizuku, volte aqui e toque em Verificar conexão."
        ).forEachIndexed { i, t ->
            pareamento.addView(passo(i + 1, t), lp(MATCH, WRAP).apply { topMargin = dp(12) })
        }
        pareamento.addView(
            botao("Abrir opções do desenvolvedor", false) { abrirOpcoesDesenvolvedor() },
            lp(MATCH, dp(46)).apply { topMargin = dp(16) }
        )
        pareamento.addView(
            botao("Abrir Shizuku", true) { abrirShizuku() },
            lp(MATCH, dp(46)).apply { topMargin = dp(10) }
        )
        col.addView(pareamento, lp(MATCH, WRAP).apply { topMargin = dp(16) })

        // Diagnóstico
        val diag = vbox().apply {
            background = rounded(cartao, 22, borda)
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        diag.addView(secao("DIAGNÓSTICO"))
        diagTexto = label("", 11f, Color.parseColor("#C9C4D6")).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(0, dp(12), 0, 0)
        }
        diag.addView(diagTexto, lp(MATCH, WRAP))
        diag.addView(
            botao("Verificar conexão", false) { refreshShizuku(true) },
            lp(MATCH, dp(46)).apply { topMargin = dp(14) }
        )
        diag.addView(
            botao("Copiar diagnóstico", false) { copiarDiagnostico() },
            lp(MATCH, dp(46)).apply { topMargin = dp(10) }
        )
        col.addView(diag, lp(MATCH, WRAP).apply { topMargin = dp(16) })
        return paginaRolavel(col)
    }

    private fun montarHero(): View {
        val card = vbox().apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#2E1150"), Color.parseColor("#15121D"))
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#3D2760"))
            }
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }

        val topo = hbox()
        heroGlifo = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        topo.addView(heroGlifo, lp(dp(56), dp(56)))

        val textos = vbox()
        textos.addView(label("CONEXÃO SHIZUKU", 10f, claro, true).apply { letterSpacing = 0.15f })
        heroTitulo = label("Verificando…", 20f, Color.WHITE, true).apply { setPadding(0, dp(2), 0, 0) }
        textos.addView(heroTitulo)
        heroDesc = label("", 12f, mudo).apply { setPadding(0, dp(4), 0, 0) }
        textos.addView(heroDesc)
        topo.addView(textos, lp(0, WRAP, 1f).apply { marginStart = dp(16) })
        card.addView(topo)

        heroBotao = botao("Verificar", true) { acaoPrincipal() }
        card.addView(heroBotao, lp(MATCH, dp(48)).apply { topMargin = dp(18) })
        return card
    }

    private fun passo(numero: Int, texto: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val n = label(numero.toString(), 12f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = gradiente(roxo, rosa, 12)
        }
        row.addView(n, lp(dp(24), dp(24)))
        row.addView(
            label(texto, 13f, Color.parseColor("#D8D4E2")),
            lp(0, WRAP, 1f).apply { marginStart = dp(12) }
        )
        return row
    }

    // ----- Página: Info -----
    private fun montarPaginaInfo(): View {
        val col = vbox().apply { setPadding(dp(20), dp(14), dp(20), dp(28)) }
        col.addView(tituloPagina("Info", "Sobre o app"), lp(MATCH, WRAP))

        val card = vbox().apply {
            background = rounded(cartao, 22, borda)
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        card.addView(secao("OTIMIZADOR ANDROID"))
        card.addView(
            label(
                "Versão ${Conexao.versaoDe(this, packageName) ?: "?"}\nPacote: $packageName",
                13f, Color.parseColor("#D8D4E2")
            ).apply { setPadding(0, dp(12), 0, 0) }
        )
        card.addView(
            label(
                "Aplica ajustes do sistema (settings, propriedades e modo de jogo) pelo Shizuku. " +
                "Ao ativar, o app guarda os valores originais do seu aparelho e devolve eles ao desativar. " +
                "Algumas configurações podem ser ignoradas dependendo da versão do Android/HyperOS. " +
                "O app não altera a memória do jogo nem contorna anti-cheat.",
                12f, mudo
            ).apply { setPadding(0, dp(14), 0, 0) }
        )
        col.addView(card, lp(MATCH, WRAP).apply { topMargin = dp(18) })
        return paginaRolavel(col)
    }

    // ----- Menu lateral (igual ao da foto): Funções, Conectar, Info -----
    private fun montarMenuLateral(): FrameLayout {
        val painel = FrameLayout(this)
        val r = dp(28).toFloat()
        painel.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1A1625"))
            setCornerRadii(floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f))
        }
        painel.elevation = dp(16).toFloat()
        painel.isClickable = true // não deixa o toque "vazar" para a cortina
        painel.visibility = View.GONE
        painel.translationX = -larguraMenu.toFloat()

        menuConteudo = vbox().apply { setPadding(dp(14), dp(18), dp(14), dp(16)) }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            addView(menuConteudo, FrameLayout.LayoutParams(MATCH, WRAP))
        }
        painel.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))

        // Topo: título + subtítulo + botão fechar
        val topo = hbox().apply { setPadding(dp(10), dp(6), 0, dp(14)) }
        val textos = vbox()
        val marca = hbox()
        marca.addView(label("OTIMIZADOR ", 18f, Color.WHITE))
        marca.addView(label("ANDROID ${Conexao.versaoDe(this, packageName) ?: ""}", 18f, claro))
        textos.addView(marca)
        textos.addView(
            label("PAINEL DE CONTROLE", 11f, mudo).apply {
                letterSpacing = 0.2f
                setPadding(0, dp(8), 0, 0)
            }
        )
        topo.addView(textos, lp(0, WRAP, 1f))
        val fechar = label("✕", 16f, Color.parseColor("#C9C4D6")).apply {
            gravity = Gravity.CENTER
            isClickable = true
            background = ripple(anelComFundo(Color.parseColor("#241E31"), Color.parseColor("#3A3249")), 20)
            setOnClickListener { alternarMenu(false) }
        }
        topo.addView(fechar, lp(dp(40), dp(40)))
        menuConteudo.addView(topo, lp(MATCH, WRAP))
        menuConteudo.addView(divisor().apply { setBackgroundColor(Color.parseColor("#2A2436")) }, lp(MATCH, dp(1)))

        // Itens
        menuConteudo.addView(itemMenu(Pagina.FUNCOES, "+", "Funções"), lp(MATCH, WRAP).apply { topMargin = dp(14) })
        menuConteudo.addView(itemMenu(Pagina.CONECTAR, "↔", "Conectar"), lp(MATCH, WRAP).apply { topMargin = dp(6) })
        menuConteudo.addView(itemMenu(Pagina.INFO, "i", "Info"), lp(MATCH, WRAP).apply { topMargin = dp(6) })

        // Espaço + atalho no rodapé
        menuConteudo.addView(View(this), lp(MATCH, 0, 1f))
        menuConteudo.addView(divisor().apply { setBackgroundColor(Color.parseColor("#2A2436")) }, lp(MATCH, dp(1)))
        val rodape = TextView(this).apply {
            text = "Abrir Shizuku"
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#B79CFF"))
            isClickable = true
            background = ripple(rounded(Color.parseColor("#2A1F46"), 16), 16)
            setOnClickListener { alternarMenu(false); abrirShizuku() }
        }
        pressEfeito(rodape)
        menuConteudo.addView(rodape, lp(MATCH, dp(54)).apply { topMargin = dp(14) })
        return painel
    }

    private fun anelComFundo(fundoCor: Int, contorno: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fundoCor)
        setStroke(dp(1), contorno)
    }

    private fun itemMenu(p: Pagina, glifo: String, texto: String): View {
        val linha = hbox().apply {
            setPadding(dp(8), dp(8), dp(8), dp(8))
            isClickable = true
            setOnClickListener { irPara(p) }
        }

        val tile = FrameLayout(this)
        val icone = label(glifo, 13f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = anel(Color.WHITE, 2)
        }
        tile.addView(icone, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        linha.addView(tile, lp(dp(46), dp(46)))

        val rotulo = label(texto, 18f, Color.WHITE)
        linha.addView(rotulo, lp(0, WRAP, 1f).apply { marginStart = dp(14) })

        itensMenu[p] = ItemMenu(linha, tile, rotulo)
        pressEfeito(linha)
        return linha
    }

    private fun estilizarItem(item: ItemMenu, selecionado: Boolean) {
        item.linha.background = ripple(
            rounded(if (selecionado) Color.parseColor("#2E2252") else Color.TRANSPARENT, 18), 18
        )
        item.tile.background =
            if (selecionado) gradiente(Color.parseColor("#8B3DDB"), Color.parseColor("#B050F0"), 14)
            else rounded(Color.parseColor("#241E31"), 14, Color.parseColor("#30283F"))
        item.rotulo.setTextColor(if (selecionado) Color.WHITE else Color.parseColor("#B0A8C2"))
    }

    // =====================================================================
    // Navegação e menu lateral
    // =====================================================================
    private fun irPara(p: Pagina, fecharMenu: Boolean = true) {
        paginaAtual = p
        paginas.forEach { (k, v) -> v.visibility = if (k == p) View.VISIBLE else View.GONE }
        paginas[p]?.let { v ->
            v.alpha = 0f
            v.animate().alpha(1f).setDuration(200).start()
        }
        itensMenu.forEach { (k, item) -> estilizarItem(item, k == p) }
        if (fecharMenu) alternarMenu(false)
    }

    private fun alternarMenu(abrir: Boolean) {
        if (abrir == menuAberto) return
        menuAberto = abrir
        if (abrir) {
            menuLateral.visibility = View.VISIBLE
            cortina.visibility = View.VISIBLE
            menuLateral.animate().translationX(0f).setDuration(260)
                .setInterpolator(DecelerateInterpolator()).start()
            cortina.animate().alpha(1f).setDuration(260).start()
        } else {
            menuLateral.animate().translationX(-larguraMenu.toFloat()).setDuration(220)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    if (!menuAberto) {
                        menuLateral.visibility = View.GONE
                        cortina.visibility = View.GONE
                    }
                }.start()
            cortina.animate().alpha(0f).setDuration(220).start()
        }
    }

    // =====================================================================
    // Shizuku
    // =====================================================================
    private fun refreshShizuku(avisar: Boolean = false) {
        aplicarEstado(Conexao.calcular(this))
        if (avisar) toast(Conexao.visual(estado).titulo)
    }

    private fun aplicarEstado(e: Estado) {
        estado = e
        val v = Conexao.visual(e)

        pillDot.background = bolinha(v.cor)
        pillTexto.text = v.pill
        pillTexto.setTextColor(v.cor)

        heroGlifo.text = v.glifo
        heroGlifo.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(alfa(v.cor, 45))
            setStroke(dp(2), v.cor)
        }
        heroTitulo.text = v.titulo
        heroDesc.text = v.desc
        heroBotao.text = v.botao
        estilizarBotao(heroBotao, e != Estado.PRONTO)

        aviso.visibility = if (e == Estado.PRONTO) View.GONE else View.VISIBLE
        avisoTexto.text = "Shizuku: ${v.titulo}. Toque para conectar."

        diagTexto.text = diagnosticoCompleto()
    }

    private fun acaoPrincipal() {
        when (estado) {
            Estado.PRONTO -> refreshShizuku(true)
            Estado.SEM_PERMISSAO -> pedirPermissao()
            Estado.NEGADO, Estado.DESLIGADO -> abrirShizuku()
            Estado.NAO_INSTALADO, Estado.DESATUALIZADO -> baixarShizuku()
        }
    }

    private fun pedirPermissao() {
        try {
            Shizuku.requestPermission(REQ_PERMISSAO)
        } catch (e: Throwable) {
            refreshShizuku()
            toast("Não foi possível pedir a autorização. Abra o Shizuku e tente de novo.")
        }
    }

    private fun abrirShizuku() {
        val intent = packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        if (intent != null) startActivity(intent) else baixarShizuku()
    }

    private fun baixarShizuku() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SHIZUKU_URL)))
        } catch (e: Exception) {
            toast("Instale o Shizuku primeiro")
        }
    }

    private fun abrirOpcoesDesenvolvedor() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (e2: Exception) {
                toast("Abra Configurações > Opções do desenvolvedor")
            }
        }
    }

    private fun copiarDiagnostico() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("diagnostico", diagnosticoCompleto()))
        toast("Diagnóstico copiado")
    }

    // =====================================================================
    // Aplicar funções pelo Shizuku
    // =====================================================================
    private fun shizukuPronto(): Boolean {
        refreshShizuku()
        if (estado == Estado.PRONTO) return true
        val v = Conexao.visual(estado)
        AlertDialog.Builder(this)
            .setTitle(v.titulo)
            .setMessage(v.desc)
            .setPositiveButton("Ir para Conectar") { _, _ -> irPara(Pagina.CONECTAR, false) }
            .setNegativeButton("Cancelar", null)
            .show()
        return false
    }

    // Muda o interruptor sem disparar o ouvinte
    private fun marcarSwitch(id: String, valor: Boolean) {
        val sw = switches[id] ?: return
        ignorarSwitch = true
        sw.isChecked = valor
        ignorarSwitch = false
    }

    private fun mostrarResultado(r: Resultado) {
        if (r.ok) toast(r.mensagem)
        else AlertDialog.Builder(this)
            .setTitle("Não deu certo")
            .setMessage(r.mensagem)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun aplicarUm(m: Modulo, ligar: Boolean) {
        if (ocupado) {
            marcarSwitch(m.id, !ligar)
            toast("Aguarde terminar a ação anterior")
            return
        }
        if (!shizukuPronto()) {
            marcarSwitch(m.id, !ligar)
            return
        }
        ocupado = true
        val ctx = applicationContext
        Thread {
            val r = if (ligar) Otimizador.ligar(ctx, prefs, m) else Otimizador.desligar(ctx, prefs, m)
            runOnUiThread {
                ocupado = false
                marcarSwitch(m.id, Otimizador.ativo(prefs, m))
                mostrarResultado(r)
            }
        }.start()
    }

    // Combo: liga ou desliga todas as funções de uma vez
    private fun aplicarTodos(ligar: Boolean) {
        if (ocupado) {
            toast("Aguarde terminar a ação anterior")
            return
        }
        if (!shizukuPronto()) return
        ocupado = true
        val ctx = applicationContext
        Thread {
            val resultados = modulos.map {
                if (ligar) Otimizador.ligar(ctx, prefs, it) else Otimizador.desligar(ctx, prefs, it)
            }
            runOnUiThread {
                ocupado = false
                modulos.forEach { marcarSwitch(it.id, Otimizador.ativo(prefs, it)) }
                val falhas = resultados.filter { !it.ok }
                if (falhas.isEmpty()) toast(if (ligar) "Combo ativado" else "Tudo restaurado")
                else mostrarResultado(Resultado(false, falhas.joinToString("\n\n") { it.mensagem }))
            }
        }.start()
    }
}
