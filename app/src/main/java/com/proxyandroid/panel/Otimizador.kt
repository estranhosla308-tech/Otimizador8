package com.proxyandroid.panel

import android.content.Context
import android.content.SharedPreferences
import rikka.shizuku.Shizuku

internal const val FREE_FIRE_MAX_PKG = "com.dts.freefiremax"

// Um ajuste do tipo "settings put <ns> <chave> <valor>"
// padrao = valor usado ao desativar, caso o app não tenha o valor original guardado (null = apagar a chave)
internal class Ajuste(val ns: String, val chave: String, val valor: String, val padrao: String?)

// Uma função do app (Desempenho, Zero delay, Bateria)
internal class Modulo(
    val id: String,
    val titulo: String,
    val desc: String,
    val ajustes: List<Ajuste>,
    val extrasLigar: (Context) -> List<String> = { emptyList() },
    val extrasDesligar: (Context) -> List<String> = { emptyList() }
)

internal class Resultado(val ok: Boolean, val mensagem: String)

// Coloca o valor entre aspas simples para o shell (aceita espaços)
internal fun aspas(v: String) = "'" + v.replace("'", "'\\''") + "'"

internal object Modulos {

    private fun jogosInstalados(ctx: Context): List<String> =
        listOf(FREE_FIRE_PKG, FREE_FIRE_MAX_PKG).filter {
            try {
                ctx.packageManager.getPackageInfo(it, 0)
                true
            } catch (e: Exception) {
                false
            }
        }

    // 1) Desempenho / jogos (Free Fire)
    val desempenho = Modulo(
        id = "desempenho",
        titulo = "Desempenho para jogos",
        desc = "Animações em 0, GPU/renderização, modo desempenho do Free Fire e limpa apps em segundo plano",
        ajustes = listOf(
            Ajuste("global", "window_animation_scale", "0", "1"),
            Ajuste("global", "transition_animation_scale", "0", "1"),
            Ajuste("global", "animator_duration_scale", "0", "1")
        ),
        extrasLigar = { ctx ->
            val l = mutableListOf("setprop debug.hwui.renderer skiagl")
            jogosInstalados(ctx).forEach { l += "cmd game set --mode performance $it" }
            l += "am kill-all"
            l
        },
        extrasDesligar = { ctx ->
            val l = mutableListOf("setprop debug.hwui.renderer ''")
            jogosInstalados(ctx).forEach { l += "cmd game reset $it" }
            l
        }
    )

    // 2) Zero delay (toque, cursor e pressionar)
    val delay = Modulo(
        id = "delay",
        titulo = "Zero delay (toque e cursor)",
        desc = "Cursor rápido, toque longo mais curto e resposta de toque mais ágil",
        ajustes = listOf(
            Ajuste("system", "pointer_speed", "5", "3"),
            Ajuste("secure", "long_press_timeout", "250", "400"),
            Ajuste("secure", "multi_press_timeout", "250", "300")
        )
    )

    // 3) Bateria (menos gasto com o celular parado)
    val bateria = Modulo(
        id = "bateria",
        titulo = "Economia de bateria",
        desc = "Corta buscas de Wi-Fi/Bluetooth em segundo plano e restringe o Google Play Services no modo soneca",
        ajustes = listOf(
            Ajuste("global", "wifi_scan_always_enabled", "0", "1"),
            Ajuste("global", "ble_scan_always_enabled", "0", "1"),
            Ajuste("global", "adaptive_battery_management_enabled", "1", "1")
        ),
        extrasLigar = { listOf("cmd deviceidle whitelist -com.google.android.gms") },
        extrasDesligar = { listOf("cmd deviceidle whitelist +com.google.android.gms") }
    )

    // 4) Desempenho iOS 16 Pro Max (código completo do usuário)

    // settings put <ns> <chave> <valor>  (o último valor de cada chave vale, como no script original)
    private val spoofBruto = """
global persist.sys.touch.sampling_boost 1
global persist.sys.display_high_refresh_rate true
global persist.vendor.display.use_smooth_motion true
global ro.surface_flinger.has_wide_color_display true
global persist.sys.sf.native_mode 1
global persist.sys.touch.sensitivity 10
global persist.sys.touch.responsiveness 10
global ro.board.platform T8123
global ro.vendor.apple.chip_name T8123
global ro.vendor.apple.soc_model T8123
global ro.vendor.apple.soc_name T8123
global ro.vendor.soc.manufacturer "Apple Inc."
global ro.vendor.soc.model.external_name "Apple A17 Pro"
global ro.vendor.soc.model.part_name A17 Pro
global ro.soc.manufacturer "Apple A17 Pro"
global ro.soc.model "Apple A17 Pro"
secure oppo_device_name "iPhone 16 Pro Max"
global vivo_device_name "iPhone 16 Pro Max"
global ro.product.brand Apple
global ro.product.vendor.manufacturer Apple
global ro.product.odm.manufacturer Apple
global ro.product.vendor.brand Apple
global ro.product.manufacturer Apple
global ro.product.model iPhone16,1
global ro.product.marketname "iPhone 16 Pro Max"
global ro.product.system.marketname "iPhone 16 Pro Max"
global ro.product.system.model iPhone16,1
global ro.product.vendor.model iPhone16,1
global ro.product.vendor.marketname "iPhone 16 Pro Max"
global ro.product.odm.marketname "iPhone 16 Pro Max"
global ro.product.odm.model iPhone16,1
global ro.product.product.marketname "iPhone 16 Pro Max"
global ro.product.product.model iPhone16,1
global ro.build.product iPhone16,1
global ro.chipset A17 Pro
global ro.soc.manufacturer Apple
global ro.vendor.soc.manufacturer Apple
global ro.hardware.chipname A17 Pro
global ro.chipname A17 Pro
global ro.soc.model A17 Pro
global ro.vendor.soc.model A17 Pro
global ro.soc.model.external_name "Apple A17 Pro"
global ro.soc.model.part_name A17 Pro
global ro.qti.soc_name A17 Pro
global ro.qti.soc_model A17 Pro
global ro.mtk.soc_name A17 Pro
global ro.mtk.soc_model A17 Pro
global ro.vendor.soc.model.external_name "Apple A17 Pro"
global ro.vendor.soc.model.part_name A17 Pro
global ro.vendor.qti.soc_name A17 Pro
global ro.vendor.qti.soc_model A17 Pro
global ro.vendor.mtk.soc_name A17 Pro
global ro.vendor.mtk.soc_model A17 Pro
system model "iPhone 16 Pro Max"
global ro.product.model "iPhone 16 Pro Max"
global ro.vendor.product.cpu.abilist arm64-v8a
global ro.product.device iPhone16,1
global ro.product.model iPhone16,1
global product.marketname "iPhone 16 Pro Max"
global ro.soc.vendor A17 Pro
global ro.product.system_ext.brand Apple
global ro.product.system_ext.device iPhone16,1
global ro.product.system_ext.manufacturer Apple
global ro.product.system_ext.marketname "iPhone 16 Pro Max"
global ro.product.vendor.cert "iPhone 16 Pro Max"
global ro.product.Aliases iPhone16,1
global ro.build.tf.modelnumber iPhone16,1
global ro.soc.vendor Apple
global ro.soc.manufacturer "Apple Inc."
global ro.soc.model "A17 Pro"
global ro.product.cpu.abi "Apple Inc."
global ro.product.cpu.abilist "arm64-v8a,armeabi-v7a,armeabi"
global ro.product.cpu.name "Apple A17 Pro"
global ro.hardware.chipname "Apple A17 Pro"
global ro.vendor.qti.chip_name "A17 Pro"
""".trimIndent()

    // setprop <nome> <valor>
    private val propsBruto = """
debug.sf.hw 1
debug.egl.hw 1
debug.sys.display.fps 144
debug.sys.display_refresh_rate 144
debug.sys.display.refresh_rate 144
debug.sys.game.minfps 144
debug.sys.game.maxfps 144
debug.sys.game.minframerate 144
debug.sys.game.maxframerate 144
debug.sys.min_refresh_rate 144
debug.sys.max_refresh_rate 144
debug.sys.peak_refresh_rate 144
debug.sys.sf.fps 144
debug.sys.touch.sensitivity 8
debug.sys.touch.responsiveness 8
debug.sys.smartfps 1
debug.sys.display.min_refresh_rate 144
debug.sys.vsync_optimization_enable false
debug.sys.hwui.dyn_vsync 1
debug.sys.vsync false
debug.sys.hwui.fps_mode 1
debug.sys.tran.device.name "iPhone 16 Pro Max"
debug.sys.dalvik.hyperthreading true
debug.sys.dalvik.multithread true
debug.sys.multithreaded.dexlayout.enable true
debug.sys.multithreaded.dexloader.enable true
debug.sys.first.frame.accelerates true
debug.sys.fps_unlock_allowed 144
debug.sys.display.max_fps 144
debug.sys.video.max.fps 144
debug.sys.surfaceflinger.idle_reduce_framerate_enable no
debug.sys.surfaceflinger.enable_gpu 1
debug.sys.thermal.protection 0
debug.sys.thermal.ambient_temperature 0
debug.sys.thermal.enable_detailed 0
debug.sys.thermal.level 0
debug.dev.pm.dyn_samplingrate 0
debug.egl.force_msaa false
debug.hwui.use_gpu_pixel_buffers 1
debug.hwui.target_cpu_time_percent 10
debug.hwui.render_dirty_regions false
debug.hwui.disable_vsync false
debug.hwui.level 0
debug.kill_allocating_task 0
debug.gralloc.gfx_ubwc_disable 0
debug.rs.default-CPU-driver 1
debug.rs.forcecompat 1
debug.rs.max-threads 8
debug.choreographer.skipwarning 30
debug.choreographer.frametime false
debug.display.allow_non_native_refresh_rate_override 1
debug.display.render_frame_rate_is_physical_refresh_rate 1
debug.sf.use_phase_offsets_as_durations 1
debug.sf.predict_hwc_composition_strategy 0
debug.sf.enable_transaction_tracing false
debug.sf.disable_client_composition_cache 1
debug.sf.gpu_freq_indeks 7
debug.sf.use_frame_rate_priority 1
debug.sf.disable_backpressure 1
debug.sf.enable_gl_backpressure 1
debug.atrace.tags.enableflags 0
debug.cpurend.vsync false
debug.composition.type gpu
debug.checkjni 0
debug.gr.numframebuffers 3
persist.sys.tran.device.name "iPhone 16 Pro Max"
persist.sys.devicename "iPhone 16 Pro Max"
persist.sys.device_name "iPhone 16 Pro Max"
""".trimIndent()

    private val spoofSettings: List<Triple<String, String, String>> by lazy {
        val mapa = LinkedHashMap<String, Triple<String, String, String>>()
        for (linha in spoofBruto.lines()) {
            val l = linha.trim()
            if (l.isEmpty()) continue
            val p = l.split(" ", limit = 3)
            if (p.size < 3) continue
            mapa[p[0] + " " + p[1]] = Triple(p[0], p[1], p[2].trim().removeSurrounding("\""))
        }
        mapa.values.toList()
    }

    private val propsIos: List<Pair<String, String>> by lazy {
        val mapa = LinkedHashMap<String, String>()
        for (linha in propsBruto.lines()) {
            val l = linha.trim()
            if (l.isEmpty()) continue
            val p = l.split(" ", limit = 2)
            if (p.size < 2) continue
            mapa[p[0]] = p[1].trim().removeSurrounding("\"")
        }
        mapa.toList()
    }

    private const val CPU_ZERO =
        "power_check_max_cpu_1=0,power_check_max_cpu_2=0,power_check_max_cpu_3=0,power_check_max_cpu_4=0," +
        "power_check_max_cpu_5=0,power_check_max_cpu_6=0,power_check_max_cpu_7=0,power_check_max_cpu_8=0"

    val ios = Modulo(
        id = "ios",
        titulo = "Desempenho iOS 16 Pro Max",
        desc = "Seu script completo: ajustes de FPS/GPU/toque, spoof de nome e chip do iPhone 16 Pro Max, tela em 120 Hz e modo desempenho fixo",
        ajustes = listOf(
            Ajuste("system", "peak_refresh_rate", "120", null),
            Ajuste("system", "min_refresh_rate", "120", null),
            Ajuste("global", "device_name", "iPhone 16 Pro Max", null),
            Ajuste("system", "about_name", "iPhone 16 Pro Max", null)
        ),
        extrasLigar = {
            listOf(
                "cmd notification post -S bigtext -t 'IPHONE 16 PRO MAX' Tag 'PROSES INSTALING'",
                spoofSettings.joinToString("; ") { "settings put ${it.first} ${it.second} ${aspas(it.third)}" },
                propsIos.joinToString("; ") { "setprop ${it.first} ${aspas(it.second)}" },
                "settings put global activity_manager_constants '$CPU_ZERO'",
                listOf(
                    "cmd stats clear-puller-cache",
                    "cmd display ab-logging-disable",
                    "cmd display dwb-logging-disable",
                    "cmd display set-match-content-frame-rate-pref 2",
                    "logcat -c",
                    "cmd looper_stats disable",
                    "am memory-factor set CRITICAL",
                    "cmd power set-adaptive-power-saver-enabled false",
                    "cmd power set-fixed-performance-mode-enabled true",
                    "cmd thermalservice override-status 0"
                ).joinToString("; "),
                "cmd notification post -S bigtext -t 'IPHONE 16 PRO MAX' Tag 'SUCCES RUNING,.'"
            )
        },
        extrasDesligar = {
            listOf(
                spoofSettings.joinToString("; ") { "settings delete ${it.first} ${it.second}" },
                propsIos.joinToString("; ") { "setprop ${it.first} ''" },
                "settings delete global activity_manager_constants",
                listOf(
                    "am memory-factor reset",
                    "cmd thermalservice reset",
                    "cmd power set-fixed-performance-mode-enabled false",
                    "cmd looper_stats enable",
                    "cmd display ab-logging-enable",
                    "cmd display dwb-logging-enable"
                ).joinToString("; ")
            )
        }
    )

    val todos: List<Modulo> = listOf(desempenho, delay, bateria, ios)
}

// Executa comandos de shell pelo Shizuku
internal object ShizukuShell {

    class Saida(val codigo: Int, val texto: String) {
        val falhou: Boolean
            get() = codigo != 0 || texto.contains("Exception", true) || texto.contains("Error", true)
    }

    // Shizuku.newProcess é privado a partir da API 13.1, então chamamos por reflexão
    private val metodoNewProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    // Chamar fora da thread principal
    fun rodar(comando: String): Saida {
        return try {
            val proc = metodoNewProcess.invoke(null, arrayOf("sh", "-c", comando), null, null) as Process
            val saida = proc.inputStream.bufferedReader().readText()
            val erro = proc.errorStream.bufferedReader().readText()
            val codigo = proc.waitFor()
            Saida(codigo, (saida + erro).trim())
        } catch (e: Throwable) {
            val causa = e.cause ?: e
            Saida(-1, "Exception: ${causa.message ?: causa.javaClass.simpleName}")
        }
    }
}

// Liga/desliga as funções e guarda os valores originais para restaurar depois
internal object Otimizador {

    private fun chaveOriginal(a: Ajuste) = "orig_${a.ns}_${a.chave}"



    fun ativo(prefs: SharedPreferences, m: Modulo) = prefs.getBoolean("ativo_${m.id}", false)

    private fun mesmoValor(a: String, b: String): Boolean {
        val x = a.toFloatOrNull()
        val y = b.toFloatOrNull()
        return if (x != null && y != null) x == y else a == b
    }

    fun ligar(ctx: Context, prefs: SharedPreferences, m: Modulo): Resultado {
        // Guarda os valores originais só se a função ainda não estava ativa
        if (!ativo(prefs, m)) {
            val ed = prefs.edit()
            for (a in m.ajustes) {
                val atual = ShizukuShell.rodar("settings get ${a.ns} ${a.chave}")
                if (atual.codigo == 0) ed.putString(chaveOriginal(a), atual.texto.trim())
            }
            ed.commit()
        }

        val falhas = mutableListOf<String>()
        for (a in m.ajustes) {
            val r = ShizukuShell.rodar("settings put ${a.ns} ${a.chave} ${aspas(a.valor)}")
            if (r.falhou) falhas += "${a.chave}: ${r.texto.lineSequence().firstOrNull() ?: "erro"}"
        }
        val avisos = mutableListOf<String>()
        for (c in m.extrasLigar(ctx)) {
            val r = ShizukuShell.rodar(c)
            if (r.falhou) avisos += c
        }

        return finalizar(prefs, m, true, falhas, avisos)
    }

    fun desligar(ctx: Context, prefs: SharedPreferences, m: Modulo): Resultado {
        val falhas = mutableListOf<String>()
        val ed = prefs.edit()
        for (a in m.ajustes) {
            val orig = prefs.getString(chaveOriginal(a), null)
            // Se o original não existe, é "null" ou já era o valor otimizado, usa o padrão
            val destino =
                if (orig == null || orig == "null" || orig.isEmpty() || mesmoValor(orig, a.valor)) a.padrao
                else orig
            val r = ShizukuShell.rodar(
                if (destino == null) "settings delete ${a.ns} ${a.chave}"
                else "settings put ${a.ns} ${a.chave} ${aspas(destino)}"
            )
            if (r.falhou) falhas += "${a.chave}: ${r.texto.lineSequence().firstOrNull() ?: "erro"}"
            ed.remove(chaveOriginal(a))
        }
        ed.commit()

        val avisos = mutableListOf<String>()
        for (c in m.extrasDesligar(ctx)) {
            val r = ShizukuShell.rodar(c)
            if (r.falhou) avisos += c
        }

        return finalizar(prefs, m, false, falhas, avisos)
    }

    private fun finalizar(
        prefs: SharedPreferences,
        m: Modulo,
        ligou: Boolean,
        falhas: List<String>,
        avisos: List<String>
    ): Resultado {
        val acao = if (ligou) "ativado" else "desativado"
        return if (falhas.size == m.ajustes.size && m.ajustes.isNotEmpty()) {
            // nada foi aplicado
            prefs.edit().putBoolean("ativo_${m.id}", !ligou).commit()
            Resultado(false, "${m.titulo}: não foi possível aplicar.\n${falhas.joinToString("\n")}")
        } else {
            prefs.edit().putBoolean("ativo_${m.id}", ligou).commit()
            val extra = buildString {
                if (falhas.isNotEmpty()) append("\nAlguns ajustes falharam: ${falhas.joinToString(", ")}")
                if (avisos.isNotEmpty()) append("\nIgnorado neste aparelho: ${avisos.size} comando(s) opcional(is)")
            }
            Resultado(true, "${m.titulo} $acao.$extra")
        }
    }
}
