package com.proxyandroid.panel

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import rikka.shizuku.Shizuku

internal const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
internal const val FREE_FIRE_PKG = "com.dts.freefireth"
internal const val SHIZUKU_URL = "https://shizuku.rikka.app/download/"

// Situações possíveis da conexão com o Shizuku
internal enum class Estado { NAO_INSTALADO, DESLIGADO, DESATUALIZADO, SEM_PERMISSAO, NEGADO, PRONTO }

internal data class Visual(
    val cor: Int,
    val glifo: String,
    val pill: String,
    val titulo: String,
    val desc: String,
    val botao: String
)

internal object Conexao {
    private val verde = Color.parseColor("#32D278")
    private val vermelho = Color.parseColor("#FF5A5A")
    private val amarelo = Color.parseColor("#FFC24B")

    fun instalado(ctx: Context): Boolean =
        ctx.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG) != null

    fun calcular(ctx: Context): Estado {
        return try {
            when {
                !Shizuku.pingBinder() ->
                    if (instalado(ctx)) Estado.DESLIGADO else Estado.NAO_INSTALADO
                Shizuku.isPreV11() -> Estado.DESATUALIZADO
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> Estado.PRONTO
                Shizuku.shouldShowRequestPermissionRationale() -> Estado.NEGADO
                else -> Estado.SEM_PERMISSAO
            }
        } catch (e: Throwable) {
            if (instalado(ctx)) Estado.DESLIGADO else Estado.NAO_INSTALADO
        }
    }

    fun visual(e: Estado): Visual = when (e) {
        Estado.PRONTO -> Visual(
            verde, "✓", "Online", "Shizuku conectado",
            "Tudo certo! O app está autorizado e pronto para usar.", "Verificar novamente"
        )
        Estado.SEM_PERMISSAO -> Visual(
            amarelo, "🔑", "Sem autorização", "Autorização necessária",
            "O Shizuku está rodando. Toque abaixo e permita o acesso ao Otimizador Android.", "Autorizar agora"
        )
        Estado.NEGADO -> Visual(
            vermelho, "🚫", "Acesso negado", "Acesso bloqueado",
            "A autorização foi negada. Abra o Shizuku, entre em Aplicativos autorizados e permita o Otimizador Android.", "Abrir Shizuku"
        )
        Estado.DESLIGADO -> Visual(
            vermelho, "📴", "Offline", "Shizuku não está rodando",
            "O app Shizuku está instalado, mas o serviço está desligado. Faça o pareamento por código abaixo e toque em Iniciar.", "Abrir Shizuku"
        )
        Estado.NAO_INSTALADO -> Visual(
            vermelho, "⬇", "Sem Shizuku", "Shizuku não instalado",
            "Instale o app Shizuku para conectar.", "Baixar Shizuku"
        )
        Estado.DESATUALIZADO -> Visual(
            amarelo, "⬆", "Desatualizado", "Shizuku desatualizado",
            "Atualize o app Shizuku para a versão mais recente.", "Atualizar Shizuku"
        )
    }

    fun versaoDe(ctx: Context, pkg: String): String? = try {
        ctx.packageManager.getPackageInfo(pkg, 0).versionName ?: "?"
    } catch (e: Exception) {
        null
    }

    // Texto de diagnóstico: mostra exatamente em que ponto a conexão falha
    fun diagnostico(ctx: Context): String {
        val sb = StringBuilder()
        fun linha(nome: String, valor: String) {
            sb.append(nome).append(": ").append(valor).append('\n')
        }

        linha("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        linha("Aparelho", "${Build.MANUFACTURER} ${Build.MODEL}")
        linha("Este app", "v${versaoDe(ctx, ctx.packageName) ?: "?"}")

        val provider = ctx.packageManager.resolveContentProvider(ctx.packageName + ".shizuku", 0) != null
        linha("Provider do Shizuku no app", if (provider) "presente" else "AUSENTE (APK antigo?)")

        val v = versaoDe(ctx, SHIZUKU_PKG)
        linha("App Shizuku", if (v != null) "instalado (v$v)" else "não instalado")

        val ativo = try { Shizuku.pingBinder() } catch (e: Throwable) { false }
        if (ativo) {
            val info = try {
                val uid = Shizuku.getUid()
                val quem = when (uid) { 0 -> "root"; 2000 -> "adb"; else -> "?" }
                "ativo (API ${Shizuku.getVersion()}, uid $uid = $quem)"
            } catch (e: Throwable) {
                "ativo"
            }
            linha("Servidor Shizuku", info)

            val perm = try {
                when {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "concedida"
                    Shizuku.shouldShowRequestPermissionRationale() -> "negada"
                    else -> "pendente"
                }
            } catch (e: Throwable) {
                "erro"
            }
            linha("Autorização", perm)
        } else {
            linha("Servidor Shizuku", "desligado (a conexão não chegou ao app)")
        }
        return sb.toString().trimEnd()
    }
}
