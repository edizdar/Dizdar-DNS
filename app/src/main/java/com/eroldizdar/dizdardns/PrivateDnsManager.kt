package com.eroldizdar.dizdardns

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class DnsPreset(
    val id: String,
    val name: String,
    val hostname: String,
    val descTr: String,
    val descEn: String
)

data class PrivateDnsState(
    val mode: String, // "off", "opportunistic", "hostname"
    val specifier: String,
    val networkActive: Boolean,
    val networkServer: String,
    val hasPermission: Boolean
)

object PrivateDnsManager {

    const val MODE_OFF = "off"
    const val MODE_AUTO = "opportunistic"
    const val MODE_HOSTNAME = "hostname"

    val presets = listOf(
        DnsPreset(
            id = "cloudflare",
            name = "Cloudflare DNS",
            hostname = "one.one.one.one",
            descTr = "En hızlı, gizlilik odaklı DNS-over-TLS",
            descEn = "Fastest privacy-first DNS-over-TLS"
        ),
        DnsPreset(
            id = "adguard",
            name = "AdGuard DNS",
            hostname = "dns.adguard-dns.com",
            descTr = "Reklam, pop-up ve izleyici engelleme",
            descEn = "Ad, pop-up, and tracker blocking"
        ),
        DnsPreset(
            id = "google",
            name = "Google Public DNS",
            hostname = "dns.google",
            descTr = "Yüksek kararlılık ve küresel erişim",
            descEn = "High reliability and global reach"
        ),
        DnsPreset(
            id = "quad9",
            name = "Quad9 Security",
            hostname = "dns.quad9.net",
            descTr = "Zararlı yazılım ve kimlik avı koruması",
            descEn = "Malware and phishing protection"
        ),
        DnsPreset(
            id = "cloudflare_sec",
            name = "Cloudflare Security",
            hostname = "security.cloudflare-dns.com",
            descTr = "Cloudflare hızı + zararlı site engeli",
            descEn = "Cloudflare speed + malware blocking"
        ),
        DnsPreset(
            id = "mullvad",
            name = "Mullvad AdBlock DNS",
            hostname = "adblock.dns.mullvad.net",
            descTr = "Kayıt tutmayan, reklam engelleyici DNS",
            descEn = "No-log DNS with ad & tracker blocking"
        )
    )

    fun hasWriteSecureSettings(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun readState(context: Context): PrivateDnsState {
        val cr = context.contentResolver
        val mode = runCatching {
            Settings.Global.getString(cr, "private_dns_mode")
        }.getOrNull()?.ifBlank { MODE_AUTO } ?: MODE_AUTO

        val specifier = runCatching {
            Settings.Global.getString(cr, "private_dns_specifier")
        }.getOrNull().orEmpty()

        var netActive = false
        var netServer = ""
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val lp = cm?.getLinkProperties(cm.activeNetwork)
            if (lp != null) {
                netActive = lp.isPrivateDnsActive
                netServer = lp.privateDnsServerName.orEmpty()
            }
        } catch (_: Exception) {}

        return PrivateDnsState(
            mode = mode,
            specifier = specifier,
            networkActive = netActive,
            networkServer = netServer,
            hasPermission = hasWriteSecureSettings(context)
        )
    }

    fun applyHostname(context: Context, rawHost: String): Result<Unit> {
        val host = rawHost.trim().lowercase()
        val valid = host.isNotBlank() &&
            host.contains(".") &&
            !host.contains(" ") &&
            !host.contains("/") &&
            !host.contains("://")
        if (!valid) {
            return Result.failure(IllegalArgumentException("Geçersiz sunucu adı (ör: one.one.one.one)"))
        }
        return try {
            val cr = context.contentResolver
            Settings.Global.putString(cr, "private_dns_specifier", host)
            Settings.Global.putString(cr, "private_dns_mode", MODE_HOSTNAME)
            Result.success(Unit)
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun applyMode(context: Context, mode: String): Result<Unit> {
        return try {
            Settings.Global.putString(context.contentResolver, "private_dns_mode", mode)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Measures real TCP connection latency to port 853 (DNS-over-TLS).
     */
    suspend fun testDotLatencyMs(hostname: String): Long? = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(hostname, 853), 2500)
            }
            ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
    }
}
