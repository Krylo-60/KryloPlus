package org.polyfrost.polyplus.client.features

import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import java.io.File

object KryloRpcBridge {
    private var tickCounter = 0
    private var lastWritten: String? = null

    private val statusFile: File by lazy {
        val envPath = System.getenv("KRYLO_RPC_STATUS_FILE")?.takeIf { it.isNotBlank() }
        if (envPath != null) {
            File(envPath)
        } else {
            val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
            if (appData != null) {
                File(appData, "Polyfrost/OneClient/rpc_status.txt")
            } else {
                File(System.getProperty("user.home"), ".local/share/OneClient/rpc_status.txt")
            }
        }
    }

    fun initialize() {
        writeStatus("")
        eventHandler<TickEvent.End> {
            tickCounter++
            if (tickCounter >= 40) {
                tickCounter = 0
                update()
            }
        }
    }

    private fun update() {
        val status = runCatching { resolveStatus() }.getOrDefault("")
        if (status != lastWritten) {
            writeStatus(status)
        }
    }

    private fun formatServerLabel(rawIp: String): String {
        val host = rawIp.trim().substringBefore(':').trimEnd('.').lowercase()
        if (host.isEmpty()) return ""
        val known = mapOf(
            "hypixel.net" to "Hypixel",
            "donutsmp.net" to "DonutSMP",
            "cubecraft.net" to "CubeCraft",
            "wynncraft.com" to "Wynncraft",
            "mccisland.net" to "MCC Island",
            "hoplite.gg" to "Hoplite",
            "2b2t.org" to "2b2t",
            "mineplex.com" to "Mineplex",
            "hivemc.com" to "The Hive",
            "playhive.com" to "The Hive",
            "gommehd.net" to "GommeHD",
            "lunar.gg" to "Lunar Network",
            "minemen.club" to "Minemen Club",
            "pika-network.net" to "PikaNetwork",
            "jartexnetwork.com" to "JartexNetwork",
        )
        for ((domain, display) in known) {
            if (host == domain || host.endsWith(".$domain")) return display
        }
        if (host == "localhost" || host.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$"""))) {
            return "a Server"
        }
        val parts = host.split('.')
        return if (parts.size >= 2) {
            parts.takeLast(2).joinToString(".")
        } else {
            host
        }
    }

    private fun resolveStatus(): String {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        if (mc.hasSingleplayerServer()) return "Playing Singleplayer|"
        val data = mc.currentServer ?: return ""
        if (data.isRealm) return "Playing Minecraft Realms|"
        val ip = data.ip.trim()
        val label = formatServerLabel(ip)
        return if (label.isNotEmpty()) "Playing $label|$ip" else ""
        //?} else {
        /*if (mc.isIntegratedServerRunning) return "Playing Singleplayer|"
        if (mc.isConnectedToRealms) return "Playing Minecraft Realms|"
        val data = mc.currentServerEntry ?: return ""
        val ip = data.ip?.trim().orEmpty()
        val label = formatServerLabel(ip)
        return if (label.isNotEmpty()) "Playing $label|$ip" else ""
        *///?}
    }

    private fun writeStatus(value: String) {
        lastWritten = value
        runCatching {
            statusFile.parentFile?.mkdirs()
            statusFile.writeText(value, Charsets.UTF_8)
        }
    }
}
