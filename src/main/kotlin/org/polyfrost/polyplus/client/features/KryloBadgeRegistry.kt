package org.polyfrost.polyplus.client.features

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.polyfrost.polyplus.client.utils.ClientPlatform
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object KryloBadgeRegistry {
    private const val BASE_URL = "https://krylo-badges.71krishivpb.workers.dev"
    private val kryloUsers = ConcurrentHashMap.newKeySet<UUID>()
    private val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "KryloBadgeRegistry").apply { isDaemon = true }
    }

    fun initialize() {
        val local = ClientPlatform.localPlayerUuid()
        if (local != null) {
            kryloUsers.add(local)
        }
        scheduler.scheduleAtFixedRate({ sendHeartbeat() }, 0L, 5L, TimeUnit.MINUTES)
        scheduler.scheduleAtFixedRate({ fetchUsers() }, 2L, 60L, TimeUnit.SECONDS)
    }

    fun isKryloUser(uuid: UUID): Boolean =
        uuid == ClientPlatform.localPlayerUuid() || kryloUsers.contains(uuid)

    private fun sendHeartbeat() {
        val local = ClientPlatform.localPlayerUuid() ?: return
        kryloUsers.add(local)
        runCatching {
            val conn = (URL("$BASE_URL/heartbeat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { out ->
                out.write("""{"uuid":"$local"}""".toByteArray(Charsets.UTF_8))
            }
            conn.responseCode
            conn.disconnect()
        }
    }

    private fun fetchUsers() {
        runCatching {
            val conn = (URL("$BASE_URL/users").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val arr = Json.parseToJsonElement(body).jsonObject["users"]?.jsonArray ?: return@runCatching
                val next = HashSet<UUID>()
                ClientPlatform.localPlayerUuid()?.let { next.add(it) }
                for (el in arr) {
                    runCatching { UUID.fromString(el.jsonPrimitive.content) }.getOrNull()?.let { next.add(it) }
                }
                kryloUsers.retainAll(next)
                kryloUsers.addAll(next)
            }
            conn.disconnect()
        }
    }
}
