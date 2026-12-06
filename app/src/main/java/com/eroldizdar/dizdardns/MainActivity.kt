package com.eroldizdar.dizdardns

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BgTop = Color(0xFF0A1428)
private val BgBottom = Color(0xFF040812)
private val CardBg = Color(0xFF101B32)
private val CardFocused = Color(0xFF1A2D4F)
private val AccentCyan = Color(0xFF00E5FF)
private val AccentGreen = Color(0xFF10B981)
private val AccentAmber = Color(0xFFFFAB40)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = AccentCyan, background = BgBottom)) {
                DizdarDnsScreen(onClose = { finish() })
            }
        }
    }
}

@Composable
private fun DizdarDnsScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("dizdar_dns_prefs", Context.MODE_PRIVATE) }

    var isEnglish by remember { mutableStateOf(prefs.getString("lang", "tr") == "en") }
    var dnsState by remember { mutableStateOf(PrivateDnsManager.readState(context)) }
    var latencies by remember { mutableStateOf<Map<String, Long?>>(emptyMap()) }
    var isTesting by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }

    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val firstPresetFocus = remember { FocusRequester() }

    fun refreshState() {
        dnsState = PrivateDnsManager.readState(context)
    }

    // Auto-refresh DNS & permission state whenever the app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Initial focus + non-blocking startup update check
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { firstPresetFocus.requestFocus() }
        UpdateChecker.checkForUpdate().onSuccess { info ->
            if (info != null) {
                availableUpdate = info
            }
        }
    }

    fun checkUpdatesManual() {
        if (isCheckingUpdate) return
        scope.launch {
            isCheckingUpdate = true
            val res = UpdateChecker.checkForUpdate()
            isCheckingUpdate = false
            res.fold(
                onSuccess = { info ->
                    if (info != null) {
                        availableUpdate = info
                        showUpdateDialog = true
                    } else {
                        Toast.makeText(
                            context,
                            if (isEnglish) "You are using the latest version (v${UpdateChecker.CURRENT_VERSION})."
                            else "En güncel sürümü kullanıyorsunuz (v${UpdateChecker.CURRENT_VERSION}).",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onFailure = {
                    Toast.makeText(
                        context,
                        if (isEnglish) "Could not check for updates (offline or unreachable)."
                        else "Güncelleme kontrol edilemedi (çevrimdışı veya erişilemiyor).",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(
                context,
                if (isEnglish) "No browser found to open link." else "Bağlantıyı açacak tarayıcı bulunamadı.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun applyHost(host: String) {
        val res = PrivateDnsManager.applyHostname(context, host)
        res.fold(
            onSuccess = {
                refreshState()
                Toast.makeText(
                    context,
                    if (isEnglish) "Private DNS active: ${host.trim().lowercase()}" else "Özel DNS aktif edildi: ${host.trim().lowercase()}",
                    Toast.LENGTH_SHORT
                ).show()
                scope.launch {
                    delay(800)
                    refreshState()
                }
            },
            onFailure = { err ->
                refreshState()
                val msg = when (err) {
                    is IllegalArgumentException ->
                        if (isEnglish) "Invalid server hostname (e.g. one.one.one.one)"
                        else "Geçersiz sunucu adı (ör: one.one.one.one)"
                    else ->
                        if (isEnglish) "Permission required (grant WRITE_SECURE_SETTINGS via ADB)."
                        else "İzin gerekli (ADB ile WRITE_SECURE_SETTINGS verin)."
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        )
    }

    fun applyMode(mode: String) {
        val res = PrivateDnsManager.applyMode(context, mode)
        res.fold(
            onSuccess = {
                refreshState()
                val label = when (mode) {
                    PrivateDnsManager.MODE_OFF -> if (isEnglish) "Private DNS turned off" else "Özel DNS kapatıldı"
                    else -> if (isEnglish) "Private DNS set to Automatic" else "Özel DNS Otomatik moda alındı"
                }
                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                scope.launch {
                    delay(800)
                    refreshState()
                }
            },
            onFailure = {
                refreshState()
                Toast.makeText(
                    context,
                    if (isEnglish) "Permission required (WRITE_SECURE_SETTINGS)." else "İzin gerekli (WRITE_SECURE_SETTINGS).",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    fun runSpeedTest() {
        if (isTesting) return
        scope.launch {
            isTesting = true
            val jobs = PrivateDnsManager.presets.map { preset ->
                async { preset.hostname to PrivateDnsManager.testDotLatencyMs(preset.hostname) }
            }
            latencies = jobs.awaitAll().toMap()
            isTesting = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        val isCompact = maxWidth < 600.dp

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top Bar
            if (isCompact) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HeaderBrand(isEnglish = isEnglish)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DnsButton(
                            text = if (isEnglish) "TR" else "EN",
                            modifier = Modifier.wrapContentWidth(),
                            onClick = {
                                isEnglish = !isEnglish
                                prefs.edit().putString("lang", if (isEnglish) "en" else "tr").apply()
                            }
                        )
                        DnsButton(
                            text = if (isTesting) (if (isEnglish) "Testing..." else "Test...") else (if (isEnglish) "⚡ Speed" else "⚡ Hız"),
                            highlight = true,
                            modifier = Modifier.weight(1f),
                            onClick = { runSpeedTest() }
                        )
                        DnsButton(
                            text = if (availableUpdate != null) "⬆ v${availableUpdate!!.latestVersion}"
                            else if (isCheckingUpdate) "..." else (if (isEnglish) "Update" else "Güncelle"),
                            highlight = availableUpdate != null,
                            modifier = Modifier.wrapContentWidth(),
                            onClick = {
                                if (availableUpdate != null) showUpdateDialog = true else checkUpdatesManual()
                            }
                        )
                        DnsButton(
                            text = "↻",
                            modifier = Modifier.wrapContentWidth(),
                            onClick = { refreshState() }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderBrand(isEnglish = isEnglish)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DnsButton(
                            text = if (isEnglish) "TR" else "EN",
                            modifier = Modifier.wrapContentWidth(),
                            onClick = {
                                isEnglish = !isEnglish
                                prefs.edit().putString("lang", if (isEnglish) "en" else "tr").apply()
                            }
                        )
                        DnsButton(
                            text = if (isTesting) (if (isEnglish) "Testing..." else "Test...") else (if (isEnglish) "⚡ Speed Test" else "⚡ Hız Testi"),
                            highlight = true,
                            modifier = Modifier.wrapContentWidth(),
                            onClick = { runSpeedTest() }
                        )
                        DnsButton(
                            text = if (availableUpdate != null) "⬆ v${availableUpdate!!.latestVersion}"
                            else if (isCheckingUpdate) "..." else (if (isEnglish) "Check Updates" else "Güncelleme"),
                            highlight = availableUpdate != null,
                            modifier = Modifier.wrapContentWidth(),
                            onClick = {
                                if (availableUpdate != null) showUpdateDialog = true else checkUpdatesManual()
                            }
                        )
                        DnsButton(
                            text = "↻",
                            modifier = Modifier.wrapContentWidth(),
                            onClick = { refreshState() }
                        )
                        DnsButton(
                            text = "✕",
                            modifier = Modifier.wrapContentWidth(),
                            onClick = onClose
                        )
                    }
                }
            }

            // Main Content: 2-column for TV/landscape, 1-column scrollable for compact/portrait
            if (isCompact) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusAndControlsPanel(
                        isEnglish = isEnglish,
                        dnsState = dnsState,
                        onOpenCustom = { showCustomDialog = true },
                        onApplyMode = { applyMode(it) },
                        onOpenSystemSettings = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                            }.onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                            }
                        },
                        showFooter = false
                    )

                    Text(
                        text = if (isEnglish) "DNS-OVER-TLS SERVERS (1-CLICK)" else "HAZIR ÖZEL DNS SUNUCULARI (TEK TIK)",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    PrivateDnsManager.presets.forEachIndexed { idx, preset ->
                        PresetCard(
                            preset = preset,
                            isEnglish = isEnglish,
                            dnsState = dnsState,
                            latencies = latencies,
                            focusRequester = if (idx == 0) firstPresetFocus else null,
                            onClick = { applyHost(preset.hostname) }
                        )
                    }

                    Text(
                        text = "Erol Dizdar  •  https://www.eroldizdar.tr  •  v${UpdateChecker.CURRENT_VERSION}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Left Panel: Scrollable Status + Mode Controls + Permission Info
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusAndControlsPanel(
                            isEnglish = isEnglish,
                            dnsState = dnsState,
                            onOpenCustom = { showCustomDialog = true },
                            onApplyMode = { applyMode(it) },
                            onOpenSystemSettings = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                                }.onFailure {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                }
                            },
                            showFooter = true
                        )
                    }

                    // Right Panel: 1-Click Preset DNS-over-TLS Servers
                    Column(
                        modifier = Modifier.weight(1.25f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEnglish) "DNS-OVER-TLS SERVERS (1-CLICK)" else "HAZIR ÖZEL DNS SUNUCULARI (TEK TIK)",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(PrivateDnsManager.presets.size, key = { PrivateDnsManager.presets[it].id }) { idx ->
                                val preset = PrivateDnsManager.presets[idx]
                                PresetCard(
                                    preset = preset,
                                    isEnglish = isEnglish,
                                    dnsState = dnsState,
                                    latencies = latencies,
                                    focusRequester = if (idx == 0) firstPresetFocus else null,
                                    onClick = { applyHost(preset.hostname) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom DoT Server Dialog
        if (showCustomDialog) {
            var inputHost by remember { mutableStateOf(dnsState.specifier.ifBlank { "one.one.one.one" }) }
            Dialog(onDismissRequest = { showCustomDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF5080D1B),
                    border = BorderStroke(1.5.dp, AccentCyan),
                    modifier = Modifier.widthIn(min = 280.dp, max = 400.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isEnglish) "Custom DNS-over-TLS Hostname" else "Özel DNS-over-TLS Sunucusu",
                            color = AccentCyan,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = inputHost,
                            onValueChange = { inputHost = it },
                            placeholder = { Text("dns.nextdns.io", color = TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                DnsButton(
                                    text = if (isEnglish) "Apply" else "Uygula",
                                    highlight = true,
                                    onClick = {
                                        showCustomDialog = false
                                        applyHost(inputHost)
                                    }
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                DnsButton(
                                    text = if (isEnglish) "Cancel" else "İptal",
                                    onClick = { showCustomDialog = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Update Available Dialog
        val update = availableUpdate
        if (showUpdateDialog && update != null) {
            Dialog(onDismissRequest = { showUpdateDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF5080D1B),
                    border = BorderStroke(1.5.dp, AccentCyan),
                    modifier = Modifier.widthIn(min = 280.dp, max = 440.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isEnglish) "New Version Available: v${update.latestVersion}"
                            else "Yeni Sürüm Mevcut: v${update.latestVersion}",
                            color = AccentCyan,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isEnglish) "Current version: v${UpdateChecker.CURRENT_VERSION}"
                            else "Mevcut sürüm: v${UpdateChecker.CURRENT_VERSION}",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (update.releaseNotes.isNotBlank()) {
                            Text(
                                text = update.releaseNotes.take(360),
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                DnsButton(
                                    text = if (isEnglish) "Download Update" else "Güncellemeyi İndir",
                                    highlight = true,
                                    onClick = {
                                        showUpdateDialog = false
                                        openUrl(update.apkDownloadUrl ?: update.releaseUrl)
                                    }
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                DnsButton(
                                    text = if (isEnglish) "Later" else "Sonra",
                                    onClick = { showUpdateDialog = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBrand(isEnglish: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher),
            contentDescription = "Dizdar DNS Logo",
            modifier = Modifier.size(38.dp)
        )
        Column {
            Text(
                text = "DİZDAR DNS",
                color = AccentCyan,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (isEnglish) "Private DNS (DNS-over-TLS) Manager • v${UpdateChecker.CURRENT_VERSION}"
                else "Özel DNS (DNS-over-TLS) Yöneticisi • v${UpdateChecker.CURRENT_VERSION}",
                color = TextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun StatusAndControlsPanel(
    isEnglish: Boolean,
    dnsState: PrivateDnsState,
    onOpenCustom: () -> Unit,
    onApplyMode: (String) -> Unit,
    onOpenSystemSettings: () -> Unit,
    showFooter: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBg,
        border = BorderStroke(1.dp, if (dnsState.mode == PrivateDnsManager.MODE_HOSTNAME) AccentCyan else Color(0x28FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isEnglish) "ACTIVE CONNECTION STATUS" else "AKTİF BAĞLANTI DURUMU",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            val modeLabel = when (dnsState.mode) {
                PrivateDnsManager.MODE_HOSTNAME -> if (isEnglish) "Private DNS (DoT Active)" else "Özel DNS (DoT Aktif)"
                PrivateDnsManager.MODE_OFF -> if (isEnglish) "Off" else "Kapalı"
                else -> if (isEnglish) "Automatic (System)" else "Otomatik (Sistem)"
            }
            Text(
                text = modeLabel,
                color = if (dnsState.mode == PrivateDnsManager.MODE_HOSTNAME) AccentGreen else AccentAmber,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleMedium
            )
            if (dnsState.mode == PrivateDnsManager.MODE_HOSTNAME && dnsState.specifier.isNotBlank()) {
                Text(
                    text = "${if (isEnglish) "Server" else "Sunucu"}: ${dnsState.specifier}",
                    color = AccentCyan,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            val netBadge = if (dnsState.networkActive) {
                val srv = dnsState.networkServer.ifBlank { dnsState.specifier }
                if (isEnglish) "✓ Verified on network ($srv)" else "✓ Ağda doğrulandı ($srv)"
            } else {
                if (isEnglish) "Standard ISP DNS active" else "Standart ISS DNS aktif"
            }
            Text(
                text = netBadge,
                color = if (dnsState.networkActive) AccentGreen else TextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }

    if (!dnsState.hasPermission) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0x28FFAB40),
            border = BorderStroke(1.dp, AccentAmber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isEnglish) "⚠ One-Time ADB Permission Required" else "⚠ Tek Seferlik ADB İzni Gerekli",
                    color = AccentAmber,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "adb shell pm grant com.eroldizdar.dizdardns android.permission.WRITE_SECURE_SETTINGS",
                    color = TextPrimary,
                    fontSize = 10.sp
                )
            }
        }
    } else {
        Text(
            text = if (isEnglish) "✓ WRITE_SECURE_SETTINGS granted (1-click switching ready)"
            else "✓ Sistem DNS yetkisi aktif (Tek tıkla geçiş hazır)",
            color = AccentGreen,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    DnsButton(
        text = if (isEnglish) "✏ Enter Custom DoT Server (NextDNS...)" else "✏ Özel DoT Sunucu Gir (NextDNS vb.)",
        highlight = true,
        onClick = onOpenCustom
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.weight(1f)) {
            DnsButton(
                text = if (isEnglish) "Auto" else "Otomatik",
                highlight = dnsState.mode == PrivateDnsManager.MODE_AUTO,
                onClick = { onApplyMode(PrivateDnsManager.MODE_AUTO) }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            DnsButton(
                text = if (isEnglish) "Off" else "Kapalı",
                highlight = dnsState.mode == PrivateDnsManager.MODE_OFF,
                onClick = { onApplyMode(PrivateDnsManager.MODE_OFF) }
            )
        }
    }

    DnsButton(
        text = if (isEnglish) "⚙ Open System Network Settings" else "⚙ Sistem Ağ Ayarlarını Aç",
        onClick = onOpenSystemSettings
    )

    if (showFooter) {
        Text(
            text = "Erol Dizdar  •  https://www.eroldizdar.tr",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun PresetCard(
    preset: DnsPreset,
    isEnglish: Boolean,
    dnsState: PrivateDnsState,
    latencies: Map<String, Long?>,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    val isActive = dnsState.mode == PrivateDnsManager.MODE_HOSTNAME &&
        dnsState.specifier.equals(preset.hostname, ignoreCase = true)
    var isFocused by remember { mutableStateOf(false) }
    val ms = latencies[preset.hostname]
    val mod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier

    Surface(
        onClick = onClick,
        modifier = mod
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused },
        shape = RoundedCornerShape(12.dp),
        color = when {
            isActive -> Color(0x2800E5FF)
            isFocused -> CardFocused
            else -> CardBg
        },
        border = BorderStroke(
            width = if (isFocused || isActive) 2.dp else 1.dp,
            color = when {
                isFocused -> Color.White
                isActive -> AccentCyan
                else -> Color(0x22FFFFFF)
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = preset.name,
                        color = if (isFocused || isActive) AccentCyan else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (isActive) {
                        Text(
                            text = if (isEnglish) "✓ ACTIVE" else "✓ AKTİF",
                            color = AccentGreen,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                    }
                }
                Text(
                    text = "${preset.hostname}  •  ${if (isEnglish) preset.descEn else preset.descTr}",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (latencies.containsKey(preset.hostname)) {
                Text(
                    text = if (ms != null) "${ms} ms" else (if (isEnglish) "Timeout" else "Yok"),
                    color = if (ms != null && ms < 120) AccentGreen else AccentAmber,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun DnsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    highlight: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused },
        shape = RoundedCornerShape(10.dp),
        color = when {
            isFocused -> AccentCyan
            highlight -> Color(0x2800E5FF)
            else -> CardBg
        },
        border = BorderStroke(1.dp, if (isFocused || highlight) AccentCyan else Color(0x22FFFFFF))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isFocused) BgBottom else TextPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
