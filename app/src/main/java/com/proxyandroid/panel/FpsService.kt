package com.proxyandroid.panel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

// Mostra o FPS do Free Fire no canto inferior esquerdo, atualizando a cada 1 segundo.
// O FPS é lido pelo Shizuku: dumpsys SurfaceFlinger --latency <camada do jogo>
class FpsService : Service() {

    companion object {
        @Volatile var rodando = false
        @Volatile var camada: String? = null
        @Volatile var debug: String = ""

        private const val CANAL = "fps"
        private const val ID_NOTIF = 4201

        fun iniciar(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, FpsService::class.java))
        }

        fun parar(ctx: Context) {
            ctx.stopService(Intent(ctx, FpsService::class.java))
        }
    }

    private class Medida(val fps: Int, val ref: Long, val validos: Int, val cru: String)

    private val ui = Handler(Looper.getMainLooper())
    private var janela: WindowManager? = null
    private var texto: TextView? = null
    @Volatile private var ativo = false
    private var fio: Thread? = null
    private var cache: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("parar", false) == true) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!ativo) {
            iniciarForeground()
            if (!criarOverlay()) {
                stopSelf()
                return START_NOT_STICKY
            }
            ativo = true
            rodando = true
            fio = Thread { laco() }.also {
                it.isDaemon = true
                it.start()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ativo = false
        rodando = false
        camada = null
        fio?.interrupt()
        try {
            texto?.let { janela?.removeView(it) }
        } catch (e: Exception) {
        }
        texto = null
        super.onDestroy()
    }

    // ---------- Notificação (obrigatória para manter o serviço vivo) ----------
    private fun iniciarForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CANAL, "FPS na tela", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val parar = PendingIntent.getService(
            this, 1, Intent(this, FpsService::class.java).putExtra("parar", true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_turbo_fg)
            .setContentTitle("Mostrando FPS")
            .setContentText("Toque em Parar para esconder o contador")
            .setContentIntent(abrir)
            .addAction(0, "Parar", parar)
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(this, ID_NOTIF, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    }

    // ---------- Texto na tela ----------
    private fun criarOverlay(): Boolean {
        if (!Settings.canDrawOverlays(this)) return false
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d + 0.5f).toInt()

        val tv = TextView(this).apply {
            text = "FPS --"
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(8), dp(3), dp(12), dp(3))
            // barrinha preta atrás do número, colada no canto inferior esquerdo
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D9000000"))
                val r = dp(8).toFloat()
                cornerRadii = floatArrayOf(0f, 0f, r, r, 0f, 0f, 0f, 0f)
            }
        }

        @Suppress("DEPRECATION")
        val tipo = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            tipo,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = dp(22) // afastado da borda curva da tela
            y = 0
        }

        return try {
            janela = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            janela?.addView(tv, lp)
            texto = tv
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- Medição ----------
    private fun laco() {
        val refs = HashMap<String, Long>()
        while (ativo) {
            val t0 = SystemClock.elapsedRealtime()
            val fps: Int? = try {
                amostrar(refs)
            } catch (e: Throwable) {
                null
            }
            ui.post { texto?.text = if (fps == null) "FPS --" else "FPS $fps" }
            val dormir = 1000 - (SystemClock.elapsedRealtime() - t0)
            if (dormir > 0) {
                try {
                    Thread.sleep(dormir)
                } catch (e: InterruptedException) {
                    break
                }
            }
        }
    }

    // Devolve o FPS atual, 0 se a camada existe mas não há quadros novos, ou null se o jogo não foi achado
    private fun amostrar(refs: MutableMap<String, Long>): Int? {
        cache?.let { c ->
            val m = medir(c)
            if (m != null) {
                val parado = refs[c] == m.ref
                refs[c] = m.ref
                val fps = if (parado) 0 else m.fps
                if (fps > 0) {
                    camada = c
                    return fps
                }
            }
        }

        // Sem quadros na camada atual: procura de novo e fica com a que mais gera quadros
        val candidatas = descobrirCamadas()
        if (candidatas.isEmpty()) {
            cache = null
            camada = null
            debug = "Nenhuma camada do Free Fire na lista do SurfaceFlinger (jogo aberto?)"
            return null
        }
        val sb = StringBuilder("Camadas do jogo: ${candidatas.size}\n")
        var melhor: String? = null
        var melhorFps = -1
        var amostra = ""
        for (c in candidatas) {
            val m = medir(c)
            if (m == null) {
                sb.append("- ${c.take(70)} | erro ao ler\n")
                continue
            }
            val parado = refs[c] == m.ref
            refs[c] = m.ref
            val fps = if (parado) 0 else m.fps
            sb.append("- ${c.take(70)} | horarios=${m.validos} fps=$fps\n")
            if (amostra.isEmpty()) amostra = m.cru
            if (fps > melhorFps) {
                melhorFps = fps
                melhor = c
            }
        }
        if (amostra.isNotEmpty()) sb.append("Amostra: $amostra")
        debug = sb.toString()
        cache = melhor
        camada = melhor
        return if (melhor == null) null else melhorFps
    }

    private fun descobrirCamadas(): List<String> {
        val r = ShizukuShell.rodar("dumpsys SurfaceFlinger --list")
        if (r.codigo != 0) return emptyList()
        val pacotes = listOf(FREE_FIRE_PKG, FREE_FIRE_MAX_PKG)
        // camadas auxiliares que nunca geram quadros
        val excluir = listOf("Bounds for", "Task=", "ActivityRecord", "Background for", "WindowToken", "Wallpaper", "Letterbox")
        return r.texto.lines()
            .map { it.trim() }
            .filter { l -> l.isNotEmpty() && pacotes.any { l.contains(it) } && excluir.none { l.startsWith(it) } }
            .sortedBy { if (it.startsWith("SurfaceView")) 0 else 1 }
            .take(8)
    }

    // Lê os horários de apresentação dos últimos quadros e conta quantos couberam em 1 segundo
    private fun medir(camadaNome: String): Medida? {
        val r = ShizukuShell.rodar("dumpsys SurfaceFlinger --latency ${aspas(camadaNome)}")
        if (r.codigo != 0) return null

        // 3 colunas: desejado, apresentado, pronto. Usa a que tiver mais horários válidos.
        val col = Array(3) { ArrayList<Long>() }
        for (linha in r.texto.lineSequence().drop(1)) {
            val p = linha.trim().split(Regex("\\s+"))
            if (p.size < 3) continue
            for (i in 0..2) {
                val t = p[i].toLongOrNull() ?: continue
                if (t > 0L && t < Long.MAX_VALUE / 2) col[i] += t
            }
        }
        val tempos = listOf(col[1], col[2], col[0]).maxByOrNull { it.size } ?: ArrayList()
        val cru = r.texto.lines().take(4).joinToString(" / ") { it.trim() }
        if (tempos.isEmpty()) return Medida(0, 0L, 0, cru)

        tempos.sort()
        val ref = tempos.last()
        val ultimoSegundo = tempos.filter { it > ref - 1_000_000_000L }
        val fps = if (ultimoSegundo.size == tempos.size && ultimoSegundo.size >= 2) {
            // a lista toda coube em menos de 1 s (FPS alto): calcula pela duração
            val span = ultimoSegundo.last() - ultimoSegundo.first()
            if (span > 0) ((ultimoSegundo.size - 1) * 1_000_000_000.0 / span).roundToInt() else ultimoSegundo.size
        } else {
            ultimoSegundo.size
        }
        return Medida(fps, ref, tempos.size, cru)
    }
}
