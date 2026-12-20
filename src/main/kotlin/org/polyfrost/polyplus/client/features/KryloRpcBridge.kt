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

    private fun resolveStatus(): String {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        if (mc.hasSingleplayerServer()) return "Playing Singleplayer|"
        val data = mc.currentServer ?: return ""
        if (data.isRealm) return "Playing Minecraft Realms|"
        val ip = data.ip.trim()
        val label = data.name.trim().ifEmpty { ip }
        return if (label.isNotEmpty()) "Playing $label|$ip" else ""
        //?} else {
        /*if (mc.isIntegratedServerRunning) return "Playing Singleplayer|"
        if (mc.isConnectedToRealms) return "Playing Minecraft Realms|"
        val data = mc.currentServerEntry ?: return ""
        val ip = data.ip?.trim().orEmpty()
        val label = data.serverName?.trim()?.takeIf { it.isNotEmpty() } ?: ip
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
