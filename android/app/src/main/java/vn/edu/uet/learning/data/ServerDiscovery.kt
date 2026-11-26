package vn.edu.uet.learning.data

import android.content.Context
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.BuildConfig

// Remembers the last working server URL and username so users don't re-enter the IP on every launch.
class ConnectionPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("mayhoc_connection", Context.MODE_PRIVATE)

    fun hasSavedUrl(): Boolean = !prefs.getString("server_url", null).isNullOrBlank()
    fun serverUrl(): String = prefs.getString("server_url", null)?.takeIf { it.isNotBlank() } ?: BuildConfig.API_BASE_URL
    fun username(): String = prefs.getString("username", null)?.takeIf { it.isNotBlank() } ?: "parent"

    fun save(url: String, username: String) {
        prefs.edit()
            .putString("server_url", url.trim())
            .putString("username", username.trim())
            .apply()
    }

    fun saveUrl(url: String) {
        prefs.edit().putString("server_url", url.trim()).apply()
    }
}

// Broadcasts a UDP probe on the local Wi-Fi to discover the Mây Học backend automatically.
object ServerDiscovery {
    private const val PROBE = "MAYHOC_DISCOVER"
    private const val REPLY_PREFIX = "MAYHOC_SERVER:"

    suspend fun findInLan(discoveryPort: Int = 41234, timeoutMs: Int = 1800): String? = withContext(Dispatchers.IO) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = timeoutMs
            }
            val payload = PROBE.toByteArray(Charsets.UTF_8)
            val targets = linkedSetOf<InetAddress>()
            runCatching { targets.add(InetAddress.getByName("255.255.255.255")) }
            runCatching {
                val ifaces = NetworkInterface.getNetworkInterfaces()
                while (ifaces != null && ifaces.hasMoreElements()) {
                    val iface = ifaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    for (addr in iface.interfaceAddresses) {
                        addr.broadcast?.let { targets.add(it) }
                    }
                }
            }
            for (target in targets) {
                runCatching { socket.send(DatagramPacket(payload, payload.size, target, discoveryPort)) }
            }
            val buffer = ByteArray(128)
            val reply = DatagramPacket(buffer, buffer.size)
            socket.receive(reply)
            val message = String(reply.data, reply.offset, reply.length, Charsets.UTF_8).trim()
            if (message.startsWith(REPLY_PREFIX)) {
                val port = message.removePrefix(REPLY_PREFIX).toIntOrNull() ?: 8081
                val host = reply.address?.hostAddress ?: return@withContext null
                "http://$host:$port/api/"
            } else null
        } catch (_: Exception) {
            null
        } finally {
            socket?.close()
        }
    }
}
