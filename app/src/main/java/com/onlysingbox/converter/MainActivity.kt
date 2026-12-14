package com.onlysingbox.converter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.util.Base64

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF176B87), secondary = Color(0xFFB85C38), tertiary = Color(0xFF6C63A8),
                background = Color(0xFFF4F1EA), surface = Color(0xFFFFFBF5)
            )) { ConverterScreen() }
        }
    }
}

@Composable
private fun ConverterScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("converter_state", Context.MODE_PRIVATE) }
    var prefix by remember { mutableStateOf(prefs.getString("prefix", "uk") ?: "uk") }
    var raw by remember { mutableStateOf(prefs.getString("raw", "") ?: "") }
    var output by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("کانفیگ‌ها را وارد کنید؛ برنامه به سرورها متصل نمی‌شود.") }
    var upstreamHost by remember { mutableStateOf(prefs.getString("upstreamHost", null)?.takeIf { it.isNotBlank() } ?: "104.129.203.85") }
    var upstreamPort by remember { mutableStateOf(prefs.getString("upstreamPort", "9480") ?: "9480") }
    var upstreamUser by remember { mutableStateOf(prefs.getString("upstreamUser", "") ?: "") }
    var upstreamPassword by remember { mutableStateOf(prefs.getString("upstreamPassword", "") ?: "") }
    var upstreamType by remember { mutableStateOf(prefs.getString("upstreamType", "http") ?: "http") }
    var upstreamVersion by remember { mutableStateOf(prefs.getString("upstreamVersion", "5") ?: "5") }
    var upstreamTls by remember { mutableStateOf(prefs.getBoolean("upstreamTls", false)) }
    var upstreamInsecure by remember { mutableStateOf(prefs.getBoolean("upstreamInsecure", false)) }
    var upstreamSni by remember { mutableStateOf(prefs.getString("upstreamSni", "") ?: "") }
    var versionExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(prefix, raw, upstreamHost, upstreamPort, upstreamUser, upstreamPassword, upstreamType, upstreamVersion, upstreamTls, upstreamInsecure, upstreamSni) {
        prefs.edit().putString("prefix", prefix).putString("raw", raw)
            .putString("upstreamHost", upstreamHost).putString("upstreamPort", upstreamPort)
            .putString("upstreamUser", upstreamUser).putString("upstreamPassword", upstreamPassword)
            .putString("upstreamType", upstreamType).putString("upstreamVersion", upstreamVersion)
            .putBoolean("upstreamTls", upstreamTls).putBoolean("upstreamInsecure", upstreamInsecure)
            .putString("upstreamSni", upstreamSni).apply()
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF4F1EA)).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Only Singbox Converter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF174C5B))
            Text("تبدیل کانفیگ به سینگ‌باکس", style = MaterialTheme.typography.bodySmall, color = Color(0xFF76533E), textAlign = TextAlign.End)
        }
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8CC)), elevation = CardDefaults.cardElevation(2.dp)) {
            OutlinedTextField(
                value = prefix, onValueChange = { prefix = it },
                label = { Text("نام کشور و پرچم (مثلاً France 🇫🇷)") }, modifier = Modifier.fillMaxWidth().padding(6.dp).height(54.dp), singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("ورودی سرورها", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { raw = ""; status = "ورودی سرورها پاک شد." },
                    modifier = Modifier.height(28.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF6C00))
                ) { Text("پاک‌کردن", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
            OutlinedTextField(
                value = raw, onValueChange = { raw = it },
                label = { Text("کانفیگ‌ها؛ هر خط یک سرور") },
                supportingText = { Text("لینک‌های VLESS، VMess، Shadowsocks، Trojan، Hysteria، SOCKS و HTTP؛ فایل WireGuard و OpenVPN (.ovpn)", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 3,
                maxLines = Int.MAX_VALUE
            )
        }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Upstream (HTTP) برای Detour", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = upstreamHost, onValueChange = { upstreamHost = it },
                label = { Text("سرور HTTP", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = upstreamPort, onValueChange = { upstreamPort = it.filter(Char::isDigit).take(5) },
                label = { Text("پورت", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = upstreamUser, onValueChange = { upstreamUser = it },
                label = { Text("نام کاربری", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = upstreamPassword, onValueChange = { upstreamPassword = it },
                label = { Text("رمز عبور", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall
            )
        }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.weight(0.82f)) {
                    Text("TLS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (upstreamTls) Color(0xFF087E65) else Color(0xFF455A64))
                    Switch(checked = upstreamTls, onCheckedChange = { upstreamTls = it }, modifier = Modifier.graphicsLayer(scaleX = 0.68f, scaleY = 0.68f))
                }
                OutlinedTextField(value = upstreamSni, onValueChange = { upstreamSni = it },
                    label = { Text("Server Name (SNI)", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("shaparak.ir", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1.55f).height(54.dp), singleLine = true, textStyle = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Insecure", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(checked = upstreamInsecure, onCheckedChange = { upstreamInsecure = it }, enabled = upstreamTls,
                    modifier = Modifier.graphicsLayer(scaleX = 0.70f, scaleY = 0.70f))
            }
        }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = {
            try {
                val countryLabel = parseCountryLabel(prefix)
                require(countryLabel.name.isNotBlank()) { "نام کشور را همراه یا بدون پرچم وارد کنید." }
                val parsed = parseInput(raw)
                val nodes = parsed.outbounds
                val endpoints = parsed.endpoints
                val root = starterConfig()
                if (endpoints.isNotEmpty()) {
                    require(nodes.isEmpty()) { "کانفیگ WireGuard یا OpenVPN را جدا از لینک‌های پروکسی تبدیل کنید." }
                    val endpointTags = endpoints.mapIndexed { index, endpoint ->
                        val tag = countryLabel.name.trimEnd() + (index + 1).toString().padStart(2, '0') + countryLabel.flag
                        endpoint.put("tag", tag)
                        tag
                    }
                    val endpointTag = endpointTags.first()
                    root.put("endpoints", JSONArray(endpoints))
                    val outbounds = root.getJSONArray("outbounds")
                    for (i in outbounds.length() - 1 downTo 0) {
                        val tag = outbounds.optJSONObject(i)?.optString("tag")
                        if (tag == "proxy" || tag == "auto") outbounds.remove(i)
                    }
                    val dnsServers = root.getJSONObject("dns").getJSONArray("servers")
                    for (i in 0 until dnsServers.length()) {
                        val server = dnsServers.optJSONObject(i) ?: continue
                        if (server.optString("detour") == "auto") server.put("detour", endpointTag)
                    }
                    val route = root.getJSONObject("route")
                    route.put("final", endpointTag)
                    val rules = route.getJSONArray("rules")
                    for (i in 0 until rules.length()) {
                        val rule = rules.optJSONObject(i) ?: continue
                        if (rule.optString("outbound") == "proxy") rule.put("outbound", endpointTag)
                    }
                    output = root.toString(2)
                    status = "تبدیل انجام شد: ${endpoints.size} Endpoint؛ مسیر پیش‌فرض: ${endpointTag}"
                } else {
                val outbounds = root.getJSONArray("outbounds")
                val p = upstreamPort.toIntOrNull()
                require(p != null && p in 1..65535) { "پورت Upstream نامعتبر است." }
                require(upstreamHost.isNotBlank()) { "آدرس سرور Upstream را وارد کنید." }
                val upstreamTag = "http-upstream"
                val upstreamIndex = (0 until outbounds.length()).first {
                    outbounds.optJSONObject(it)?.optString("tag") == "http-upstream"
                }
                val upstream = JSONObject()
                    .put("type", "http")
                    .put("tag", "http-upstream")
                    .put("server", upstreamHost.trim())
                    .put("server_port", p)
                    .put("username", upstreamUser)
                    .put("password", upstreamPassword)
                    .put("tls", JSONObject()
                        .put("enabled", upstreamTls)
                        .put("server_name", if (upstreamTls) upstreamSni.trim() else "")
                        .put("insecure", upstreamTls && upstreamInsecure))
                outbounds.put(upstreamIndex, upstream)
                val existingTags = (0 until outbounds.length()).mapNotNull { outbounds.optJSONObject(it)?.optString("tag") }.toMutableSet()
                val tags = mutableListOf<String>()
                nodes.forEachIndexed { i, node ->
                    val tag = countryLabel.name.trimEnd() + (i + 1).toString().padStart(2, '0') + countryLabel.flag
                    require(tag !in existingTags) { "تگ تکراری در JSON پایه: $tag" }
                    val orderedNode = orderNodeFields(node, tag, upstreamTag)
                    outbounds.put(orderedNode)
                    existingTags.add(tag)
                    tags.add(tag)
                }
                upsertGroup(outbounds, "selector", "proxy", listOf("auto", "direct") + tags)
                upsertGroup(outbounds, "urltest", "auto", tags)
                val route = root.optJSONObject("route") ?: JSONObject().also { root.put("route", it) }
                route.put("final", "proxy")
                output = root.toString(2)
                status = "تبدیل انجام شد: ${nodes.size} سرور"
                }
            } catch (e: Exception) {
                status = "خطا: ${e.message ?: "ورودی نامعتبر"}"
            }
        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0), contentColor = Color.White)) { Text("تبدیل به سینگ باکس", fontWeight = FontWeight.Bold) }
            Button(onClick = {
                if (output.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Sing-box JSON", output))
                    status = "JSON کپی شد."
                } else status = "ابتدا تبدیل را انجام دهید."
            }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32), contentColor = Color.White)) { Text("کپی خروجی", fontWeight = FontWeight.Bold) }
        }
        Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        Card(
            modifier = Modifier.fillMaxWidth().height(190.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE1F3EC)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("خروجی JSON", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(
                        onClick = { output = ""; status = "خروجی پاک شد." },
                        modifier = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                    ) { Text("پاک‌کردن", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
                Box(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 4.dp)
                ) {
                    if (output.isBlank()) {
                        Text("خروجی JSON پس از تبدیل اینجا نمایش داده می‌شود.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(output, fontSize = 10.sp, lineHeight = 12.sp)
                    }
                }
            }
        }
    }
}

private data class CountryLabel(val name: String, val flag: String)

private fun parseCountryLabel(input: String): CountryLabel {
    val clean = input.trim()
    if (clean.isEmpty()) return CountryLabel("", "")

    // Android keyboards may append invisible emoji variation selectors.
    fun previousEmojiCodePoint(end: Int): Pair<Int, Int>? {
        var cursor = end
        while (cursor > 0) {
            val cp = clean.codePointBefore(cursor)
            val start = cursor - Character.charCount(cp)
            if (cp == 0xFE0E || cp == 0xFE0F || cp == 0x200D) {
                cursor = start
            } else {
                return start to cp
            }
        }
        return null
    }

    val last = previousEmojiCodePoint(clean.length)
    if (last != null && last.second in 0x1F1E6..0x1F1FF) {
        val previous = previousEmojiCodePoint(last.first)
        if (previous != null && previous.second in 0x1F1E6..0x1F1FF) {
            val countryName = clean.substring(0, previous.first).trim()
            val flag = clean.substring(previous.first).trim()
            return CountryLabel(countryName, flag)
        }
    }

    return CountryLabel(clean.trimEnd { it.isWhitespace() || it == '\u00A0' }, "")
}

private fun starterConfig(): JSONObject = JSONObject(
    """
    {
      "dns": {
        "final": "local-dns",
        "rules": [
          {
            "action": "route",
            "clash_mode": "telegramch: @OnlySingBox",
            "server": "proxy-dns",
            "source_ip_cidr": ["172.19.0.0/30", "fdfe:dcba:9876::1/126"]
          },
          {
            "action": "route",
            "server": "proxy-dns",
            "source_ip_cidr": ["172.19.0.0/30", "fdfe:dcba:9876::1/126"]
          },
          {
            "action": "route",
            "clash_mode": "telegramch: @OnlySingBox",
            "server": "proxy-dns"
          },
          {"action": "route", "clash_mode": "Direct", "server": "direct-dns"},
          {"action": "route", "rule_set": ["geosite-ir"], "server": "direct-dns"}
        ],
        "servers": [
          {"type": "tcp", "tag": "proxy-dns", "server": "1.1.1.1", "server_port": 53, "detour": "auto"},
          {"type": "local", "tag": "local-dns"},
          {"type": "tcp", "tag": "direct-dns", "server": "8.8.8.8", "server_port": 53, "detour": "auto"}
        ],
        "strategy": "prefer_ipv4"
      },
      "inbounds": [
        {
          "address": ["172.19.0.1/30", "fdfe:dcba:9876::1/126"],
          "auto_route": true,
          "endpoint_independent_nat": false,
          "mtu": 1500,
          "platform": {"http_proxy": {"enabled": true, "server": "127.0.0.1", "server_port": 2080}},
          "stack": "system",
          "strict_route": false,
          "type": "tun"
        },
        {"listen": "127.0.0.1", "listen_port": 2080, "type": "mixed", "users": []}
      ],
      "outbounds": [
        {"outbounds": ["auto", "direct"], "tag": "proxy", "type": "selector", "default": "auto"},
        {"interval": "10m", "outbounds": [], "tag": "auto", "tolerance": 50, "type": "urltest", "url": "http://www.gstatic.com/generate_204"},
        {"tag": "direct", "type": "direct"},
        {
          "type": "http",
          "tag": "http-upstream",
          "server": "104.129.203.85",
          "server_port": 9480,
          "username": "",
          "password": "",
          "tls": {"enabled": false, "server_name": "", "insecure": false}
        }
      ],
      "route": {
        "auto_detect_interface": true,
        "final": "proxy",
        "rule_set": [
          {"download_detour": "direct", "format": "binary", "tag": "geosite-ads", "type": "remote", "url": "https://raw.githubusercontent.com/itsyebekhe/meta-rules-dat-sing/main/geo/geosite/category-ads-all.srs"},
          {"download_detour": "direct", "format": "binary", "tag": "geosite-private", "type": "remote", "url": "https://raw.githubusercontent.com/itsyebekhe/meta-rules-dat-sing/main/geo/geosite/private.srs"},
          {"download_detour": "direct", "format": "binary", "tag": "geosite-ir", "type": "remote", "url": "https://raw.githubusercontent.com/itsyebekhe/meta-rules-dat-sing/main/geo/geosite/category-ir.srs"},
          {"download_detour": "direct", "format": "binary", "tag": "geoip-private", "type": "remote", "url": "https://raw.githubusercontent.com/itsyebekhe/meta-rules-dat-sing/main/geo/geoip/private.srs"},
          {"download_detour": "direct", "format": "binary", "tag": "geoip-ir", "type": "remote", "url": "https://raw.githubusercontent.com/itsyebekhe/meta-rules-dat-sing/main/geo/geoip/ir.srs"}
        ],
        "rules": [
          {"action": "sniff"},
          {"action": "route", "clash_mode": "Direct", "outbound": "direct"},
          {"action": "route", "clash_mode": "telegramch: @OnlySingBox", "outbound": "proxy"},
          {"action": "hijack-dns", "protocol": "dns"},
          {"action": "route", "outbound": "direct", "rule_set": ["geoip-private", "geosite-private", "geosite-ir", "geoip-ir"]},
          {"action": "reject", "rule_set": ["geosite-ads"]}
        ]
      }
    }
    """.trimIndent()
)

private fun upsertGroup(arr: JSONArray, type: String, tag: String, members: List<String>) {
    val group = JSONObject().put("type", type).put("tag", tag).put("outbounds", JSONArray(members.distinct()))
    if (type == "urltest") {
        group.put("url", "http://www.gstatic.com/generate_204")
        group.put("interval", "10m")
        group.put("tolerance", 50)
    } else {
        group.put("default", "auto")
    }
    val idx = (0 until arr.length()).firstOrNull { arr.optJSONObject(it)?.optString("tag") == tag }
    if (idx == null) arr.put(group) else arr.put(idx, group)
}

private fun orderNodeFields(node: JSONObject, tag: String, detour: String?): JSONObject {
    val ordered = JSONObject()
    val type = node.optString("type")
    ordered.put("type", type)
    ordered.put("tag", tag)
    val preferred = when (type) {
        "vless" -> listOf("server", "server_port", "uuid", "detour", "flow", "packet_encoding", "tls", "transport")
        "vmess" -> listOf("server", "server_port", "uuid", "detour", "security", "alter_id", "tls", "transport", "packet_encoding")
        "shadowsocks" -> listOf("server", "server_port", "method", "password", "detour", "plugin", "plugin_opts")
        "trojan", "hysteria2" -> listOf("server", "server_port", "password", "detour", "tls", "transport", "obfs", "multiplex")
        "hysteria" -> listOf("server", "server_port", "auth_str", "detour", "tls", "obfs")
        "socks" -> listOf("server", "server_port", "version", "username", "password", "detour")
        "http" -> listOf("server", "server_port", "username", "password", "detour", "tls")
        "ssh" -> listOf("server", "server_port", "user", "password", "detour")
        else -> listOf("server", "server_port", "detour")
    }
    val emitted = mutableSetOf("type", "tag")
    for (key in preferred) {
        if (key == "detour") {
            if (detour != null) ordered.put("detour", detour)
            emitted.add("detour")
        } else if (node.has(key)) {
            ordered.put(key, node.get(key))
            emitted.add(key)
        }
    }
    val remaining = node.keys().asSequence().filter { it !in emitted }.sorted().toList()
    remaining.forEach { ordered.put(it, node.get(it)) }
    return ordered
}


private data class ParsedInput(val outbounds: List<JSONObject>, val endpoints: List<JSONObject>)
private fun parseInput(raw: String): ParsedInput {
    val clean = raw.trim()
    require(clean.isNotBlank()) { "حداقل یک کانفیگ وارد کنید." }
    if (clean.contains("[Interface]", true) && clean.contains("[Peer]", true))
        return ParsedInput(emptyList(), listOf(parseWireGuardConfig(clean)))
    if (clean.contains("<ca>", true) || (clean.lineSequence().any { it.trim().equals("client", true) } &&
        clean.lineSequence().any { it.trim().startsWith("remote ", true) }))
        return ParsedInput(emptyList(), listOf(parseOpenVpnConfig(clean)))
    val lines = clean.lines().map(String::trim).filter(String::isNotBlank)
    val wgLines = lines.filter { it.startsWith("wireguard://", true) || it.startsWith("wg://", true) }
    if (wgLines.isNotEmpty()) {
        require(wgLines.size == lines.size) { "لینک‌های WireGuard را جدا از پروتکل‌های دیگر وارد کنید." }
        return ParsedInput(emptyList(), wgLines.map(::parseWireGuardUri))
    }
    return ParsedInput(lines.map(::parseNode), emptyList())
}
private fun parseBoolean(value: Any?): Boolean = when (value) {
    is Boolean -> value
    is Number -> value.toInt() != 0
    null -> false
    else -> value.toString().equals("true", true) || value.toString() == "1" || value.toString().equals("yes", true)
}
private fun splitValues(value: String) = JSONArray(value.split(',', ';', ' ').map(String::trim).filter(String::isNotBlank))
private fun parseHostPort(value: String): Pair<String, Int> {
    val uri = URI("udp://" + value.trim())
    val host = uri.host ?: throw IllegalArgumentException("آدرس Endpoint نامعتبر است: " + value)
    val port = uri.port
    require(port in 1..65535) { "پورت Endpoint نامعتبر است: " + value }
    return host to port
}
private fun parseWireGuardConfig(text: String): JSONObject {
    val sections = mutableListOf<MutableMap<String, String>>()
    var current: MutableMap<String, String>? = null
    text.lineSequence().forEach { rawLine ->
        val line = rawLine.substringBefore('#').substringBefore(';').trim()
        if (line.isBlank()) return@forEach
        if (line.startsWith("[") && line.endsWith("]")) {
            current = linkedMapOf()
            sections.add(current!!)
        } else {
            val target = current ?: return@forEach
            val split = line.indexOf('=')
            if (split > 0) target[line.substring(0, split).trim().lowercase()] = line.substring(split + 1).trim()
        }
    }
    val iface = sections.firstOrNull() ?: throw IllegalArgumentException("بخش [Interface] پیدا نشد.")
    val privateKey = iface["privatekey"].orEmpty()
    val address = iface["address"].orEmpty()
    require(privateKey.isNotBlank() && address.isNotBlank()) { "PrivateKey و Address در [Interface] الزامی هستند." }
    require(iface["dns"].isNullOrBlank()) { "DNS در قالب اصلی برنامه تغییر نمی‌کند؛ DNS را جداگانه تنظیم کنید." }
    val peers = JSONArray()
    sections.drop(1).forEach { section ->
        val publicKey = section["publickey"].orEmpty()
        val endpointValue = section["endpoint"].orEmpty()
        val allowed = section["allowedips"].orEmpty()
        require(publicKey.isNotBlank() && endpointValue.isNotBlank() && allowed.isNotBlank()) {
            "هر [Peer] باید PublicKey، Endpoint و AllowedIPs داشته باشد."
        }
        val (host, port) = parseHostPort(endpointValue)
        val peer = JSONObject().put("address", host).put("port", port)
            .put("public_key", publicKey).put("allowed_ips", splitValues(allowed))
        section["presharedkey"]?.takeIf { it.isNotBlank() }?.let { peer.put("pre_shared_key", it) }
        section["persistentkeepalive"]?.toIntOrNull()?.let { peer.put("persistent_keepalive_interval", it) }
        peers.put(peer)
    }
    require(peers.length() > 0) { "هیچ Peer معتبری پیدا نشد." }
    val endpoint = JSONObject().put("type", "wireguard").put("address", splitValues(address))
        .put("private_key", privateKey).put("peers", peers)
    iface["listenport"]?.toIntOrNull()?.let { endpoint.put("listen_port", it) }
    iface["mtu"]?.toIntOrNull()?.let { endpoint.put("mtu", it) }
    return endpoint
}
private fun inlineBlock(text: String, name: String): String? {
    val escaped = Regex.escape(name)
    return Regex("(?is)<" + escaped + ">\\s*(.*?)\\s*</" + escaped + ">").find(text)?.groupValues?.get(1)?.trim()
}
private fun directive(text: String, name: String): List<List<String>> =
    text.lineSequence().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith(";") }
        .mapNotNull { line ->
            val parts = line.split(Regex("\\s+"))
            if (parts.firstOrNull()?.equals(name, true) == true) parts.drop(1) else null
        }.toList()
private fun parseOpenVpnConfig(text: String): JSONObject {
    val staticKey = inlineBlock(text, "secret")
    val staticKeyPath = directive(text, "secret").firstOrNull()?.firstOrNull()
    val remotes = directive(text, "remote")
    require(remotes.isNotEmpty()) { "دستور remote در فایل OpenVPN موجود نیست." }
    val proto = directive(text, "proto").firstOrNull()?.firstOrNull()?.lowercase().orEmpty()
    val network = if (proto.startsWith("tcp")) "tcp" else "udp"
    if (!staticKey.isNullOrBlank() || !staticKeyPath.isNullOrBlank()) {
        val ifconfig = directive(text, "ifconfig").firstOrNull()
        require(ifconfig != null && ifconfig.size >= 2) {
            "حالت OpenVPN static-key به دستور ifconfig با آدرس محلی و آدرس Peer نیاز دارد."
        }
        val localAddress = if (ifconfig[0].contains('/')) ifconfig[0] else ifconfig[0] + "/32"
        val (server, serverPort) = run {
            val remote = remotes.first()
            remote.getOrNull(0).orEmpty() to (remote.getOrNull(1)?.toIntOrNull() ?: 1194)
        }
        require(server.isNotBlank() && serverPort in 1..65535) { "دستور remote در فایل OpenVPN نامعتبر است." }
        val endpoint = JSONObject().put("type", "openvpn-client").put("mode", "static_key")
            .put("server", server).put("server_port", serverPort).put("network", network)
            .put("address", JSONArray().put(localAddress)).put("peer_address", ifconfig[1])
        if (!staticKey.isNullOrBlank()) endpoint.put("static_key", JSONArray().put(staticKey))
        else endpoint.put("static_key_path", staticKeyPath)
        directive(text, "key-direction").firstOrNull()?.firstOrNull()?.let {
            endpoint.put("key_direction", when (it) { "0" -> "server"; "1" -> "client"; else -> it })
        }
        directive(text, "cipher").firstOrNull()?.firstOrNull()?.let { endpoint.put("cipher", it) }
        directive(text, "auth").firstOrNull()?.firstOrNull()?.let { endpoint.put("auth", it) }
        directive(text, "tun-mtu").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("mtu", it) }
        directive(text, "fragment").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("fragment", it) }
        directive(text, "mssfix").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("mss_fix", it) }
        return endpoint
    }
    val servers = JSONArray()
    remotes.forEach { args ->
        val host = args.getOrNull(0).orEmpty()
        val port = args.getOrNull(1)?.toIntOrNull() ?: 1194
        val remoteProto = args.getOrNull(2)?.lowercase().orEmpty()
        val remoteNetwork = if (remoteProto.startsWith("tcp")) "tcp" else network
        require(host.isNotBlank() && port in 1..65535) { "دستور remote نامعتبر است." }
        servers.put(JSONObject().put("server", host).put("server_port", port).put("network", remoteNetwork))
    }
    val endpoint = JSONObject().put("type", "openvpn-client").put("mode", "tls")
    if (servers.length() == 1) endpoint.put("server", servers.getJSONObject(0).getString("server"))
        .put("server_port", servers.getJSONObject(0).getInt("server_port"))
        .put("network", servers.getJSONObject(0).optString("network", network))
    else {
        endpoint.put("servers", servers)
        if (directive(text, "remote-random").isNotEmpty()) endpoint.put("remote_random", true)
    }
    val auth = directive(text, "auth-user-pass").firstOrNull()
    require(auth == null || auth.isEmpty()) { "فایل OpenVPN به فایل جداگانه نام کاربری/رمز اشاره می‌کند؛ مسیر آن قابل استخراج نیست." }
    val tls = JSONObject()
    val ca = inlineBlock(text, "ca")
    val caPath = directive(text, "ca").firstOrNull()?.firstOrNull()
    require(!ca.isNullOrBlank() || !caPath.isNullOrBlank()) { "گواهی CA در فایل OpenVPN موجود نیست." }
    if (!ca.isNullOrBlank()) tls.put("certificate", JSONArray().put(ca)) else tls.put("certificate_path", caPath)
    inlineBlock(text, "cert")?.let { tls.put("client_certificate", JSONArray().put(it)) }
    directive(text, "cert").firstOrNull()?.firstOrNull()?.let { if (!tls.has("client_certificate")) tls.put("client_certificate_path", it) }
    inlineBlock(text, "key")?.let { tls.put("client_key", JSONArray().put(it)) }
    directive(text, "key").firstOrNull()?.firstOrNull()?.let { if (!tls.has("client_key")) tls.put("client_key_path", it) }
    require(tls.has("client_certificate") == tls.has("client_key") &&
        tls.has("client_certificate_path") == tls.has("client_key_path")) {
        "گواهی کلاینت و کلید خصوصی OpenVPN باید هر دو با هم ارائه شوند."
    }
    directive(text, "verify-x509-name").firstOrNull()?.let { a ->
        if (a.isNotEmpty()) tls.put("server_name", a[0])
        if (a.size > 1) tls.put("server_name_type", a[1].lowercase())
    }
    directive(text, "remote-cert-tls").firstOrNull()?.firstOrNull()?.let { tls.put("remote_certificate_tls", it) }
    directive(text, "remote-cert-ku").firstOrNull()?.takeIf { it.isNotEmpty() }?.let { tls.put("remote_certificate_ku", JSONArray(it)) }
    directive(text, "remote-cert-eku").firstOrNull()?.firstOrNull()?.let { tls.put("remote_certificate_eku", it) }
    directive(text, "tls-cert-profile").firstOrNull()?.firstOrNull()?.let { tls.put("certificate_profile", it) }
    directive(text, "ns-cert-type").firstOrNull()?.firstOrNull()?.let { tls.put("ns_certificate_type", it) }
    directive(text, "tls-version-min").firstOrNull()?.firstOrNull()?.let { tls.put("version_min", it) }
    directive(text, "tls-version-max").firstOrNull()?.firstOrNull()?.let { tls.put("version_max", it) }
    directive(text, "tls-cipher").firstOrNull()?.firstOrNull()?.let { tls.put("cipher", it) }
    directive(text, "tls-groups").firstOrNull()?.firstOrNull()?.let { tls.put("groups", it) }
    val ta = inlineBlock(text, "tls-auth")
    val tc = inlineBlock(text, "tls-crypt")
    val tc2 = inlineBlock(text, "tls-crypt-v2")
    val taPath = directive(text, "tls-auth").firstOrNull()?.firstOrNull()
    val tcPath = directive(text, "tls-crypt").firstOrNull()?.firstOrNull()
    val tc2Path = directive(text, "tls-crypt-v2").firstOrNull()?.firstOrNull()
    val wrapType = when {
        ta != null || taPath != null -> "tls_auth"
        tc != null || tcPath != null -> "tls_crypt"
        tc2 != null || tc2Path != null -> "tls_crypt_v2"
        else -> null
    }
    if (wrapType != null) {
        val key = ta ?: tc ?: tc2
        val keyPath = taPath ?: tcPath ?: tc2Path
        val wrap = JSONObject().put("type", wrapType)
        if (!key.isNullOrBlank()) wrap.put("key", JSONArray().put(key))
        else if (!keyPath.isNullOrBlank()) wrap.put("key_path", keyPath)
        directive(text, "key-direction").firstOrNull()?.firstOrNull()?.let { wrap.put("direction", it) }
        tls.put("control_wrap", wrap)
    }
    endpoint.put("tls", tls)
    directive(text, "data-ciphers").firstOrNull()?.firstOrNull()?.let { endpoint.put("data_ciphers", splitValues(it)) }
    val fallbackCipher = directive(text, "data-ciphers-fallback").firstOrNull()?.firstOrNull()
        ?: directive(text, "cipher").firstOrNull()?.firstOrNull()
    fallbackCipher?.let { endpoint.put("data_ciphers_fallback", it) }
    directive(text, "auth").firstOrNull()?.firstOrNull()?.let { endpoint.put("auth", it) }
    directive(text, "compress").firstOrNull()?.firstOrNull()?.let { endpoint.put("compression", it) }
    directive(text, "comp-lzo").firstOrNull()?.firstOrNull()?.let { endpoint.put("compression_lzo", it) }
    directive(text, "allow-compression").firstOrNull()?.firstOrNull()?.let { endpoint.put("allow_compression", it) }
    directive(text, "route-metric").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("route_metric", it) }
    directive(text, "explicit-exit-notify").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("explicit_exit_notify", it) }
    if (directive(text, "redirect-private").isNotEmpty()) endpoint.put("redirect_private", true)
    if (directive(text, "block-ipv6").isNotEmpty()) endpoint.put("block_ipv6", true)
    directive(text, "keepalive").firstOrNull()?.let { values ->
        values.getOrNull(0)?.toIntOrNull()?.let { endpoint.put("ping_interval", it.toString() + "s") }
        values.getOrNull(1)?.toIntOrNull()?.let { endpoint.put("ping_restart", it.toString() + "s") }
    }
    directive(text, "ping").firstOrNull()?.firstOrNull()?.let { endpoint.put("ping_interval", it + "s") }
    directive(text, "ping-restart").firstOrNull()?.firstOrNull()?.let { endpoint.put("ping_restart", it + "s") }
    directive(text, "reneg-sec").firstOrNull()?.firstOrNull()?.let { endpoint.put("renegotiate_interval", it + "s") }
    directive(text, "tls-timeout").firstOrNull()?.firstOrNull()?.let { endpoint.put("tls_timeout", it + "s") }
    directive(text, "hand-window").firstOrNull()?.firstOrNull()?.let { endpoint.put("handshake_window", it + "s") }
    directive(text, "mssfix").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("mss_fix", it) }
    directive(text, "fragment").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("fragment", it) }
    directive(text, "tun-mtu").firstOrNull()?.firstOrNull()?.toIntOrNull()?.let { endpoint.put("mtu", it) }
    if (directive(text, "route-nopull").isNotEmpty()) endpoint.put("route_no_pull", true)
    if (directive(text, "redirect-gateway").isNotEmpty()) {
        endpoint.put("redirect_gateway", true)
        val flags = directive(text, "redirect-gateway").firstOrNull().orEmpty()
        if (flags.isNotEmpty()) endpoint.put("redirect_gateway_flags", JSONArray(flags))
    }
    val routes = directive(text, "route").mapNotNull { a ->
        val dest = a.getOrNull(0) ?: return@mapNotNull null
        val mask = a.getOrNull(1)
        if (mask == null) dest else {
            val octets = mask.split('.').mapNotNull(String::toIntOrNull)
            if (octets.size != 4) dest else dest + "/" + octets.sumOf { Integer.bitCount(it.coerceIn(0, 255)) }
        }
    }
    if (routes.isNotEmpty()) endpoint.put("routes", JSONArray(routes))
    return endpoint
}

private fun parseNode(link: String): JSONObject {
    val clean = link.trim()
    val scheme = clean.substringBefore("://", "").lowercase()
    require(scheme.isNotBlank()) { "پروتکل نامشخص است." }
    if (scheme == "vmess") return parseVmess(clean)
    if (scheme == "ss" || scheme == "shadowsocks") return parseShadowsocks(clean)
    if (scheme == "wireguard" || scheme == "wg") return parseWireGuardUri(clean)

    val uri = URI(clean)
    val host = uri.host ?: throw IllegalArgumentException("آدرس سرور قابل تشخیص نیست: $scheme")
    val query = query(uri.rawQuery)
    val port = if (uri.port > 0) uri.port else when (scheme) {
        "https" -> 443; "http" -> 80; "ssh" -> 22; "hysteria2", "hy2" -> 443; else -> 0
    }
    require(port in 1..65535) { "پورت نامعتبر است: $host" }
    val userInfo = uri.rawUserInfo.orEmpty()
    val user = userInfo.substringBefore(':').takeIf { userInfo.isNotEmpty() }?.let(::decode).orEmpty()
    val pass = if (userInfo.contains(':')) decode(userInfo.substringAfter(':')) else ""
    val obj = JSONObject().put("server", host).put("server_port", port)

    when (scheme) {
        "vless" -> {
            obj.put("type", "vless").put("uuid", user)
                .put("packet_encoding", query["packetEncoding"] ?: query["packet_encoding"].orEmpty())
            // Always retain the flow key; use an empty string when the source link has no flow.
            obj.put("flow", query["flow"].orEmpty())
            addTransport(obj, query)
            addTls(obj, query)
        }
        "trojan" -> {
            obj.put("type", "trojan").put("password", user)
            addTransport(obj, query)
            addTls(obj, query)
        }
        "hysteria2", "hy2" -> {
            obj.put("type", "hysteria2").put("password", user.ifBlank { pass })
            if (query["obfs"].orEmpty().isNotBlank()) obj.put("obfs", JSONObject().put("type", query["obfs"]).put("password", query["obfs-password"].orEmpty()))
            addTls(obj, query, force = true)
        }
        "hysteria" -> {
            obj.put("type", "hysteria").put("auth_str", user.ifBlank { pass })
            addTls(obj, query, force = true)
        }
        "socks", "socks5", "socks4", "socks4a" -> {
            val version = when (scheme) {
                "socks4" -> "4"
                "socks4a" -> "4a"
                "socks5" -> "5"
                else -> query["version"] ?: "5"
            }
            obj.put("type", "socks").put("version", version)
            if (user.isNotBlank()) obj.put("username", user)
            if (pass.isNotBlank() && version == "5") obj.put("password", pass)
        }
        "http", "https" -> {
            obj.put("type", "http").put("username", user).put("password", pass)
            if (scheme == "https") addTls(obj, query, force = true)
        }
        "ssh" -> {
            obj.put("type", "ssh").put("user", user).put("password", pass)
        }
        else -> throw IllegalArgumentException("پروتکل پشتیبانی‌نشده: $scheme")
    }
    return obj
}


private fun parseWireGuardUri(link: String): JSONObject {
    val uri = URI(link)
    val q = query(uri.rawQuery).mapKeys { it.key.lowercase() }
    val privateKey = uri.rawUserInfo?.let(::decode)?.substringBefore(':').orEmpty()
        .ifBlank { q["privatekey"] ?: q["private_key"].orEmpty() }
    val publicKey = q["publickey"] ?: q["public_key"].orEmpty()
    val endpointFromQuery = q["endpoint"]?.let(::parseHostPort)
    val host = uri.host ?: endpointFromQuery?.first.orEmpty()
    val port = if (uri.port > 0) uri.port else q["port"]?.toIntOrNull() ?: endpointFromQuery?.second ?: 51820
    val address = q["address"] ?: q["local_address"].orEmpty()
    val allowed = q["allowedips"] ?: q["allowed_ips"].orEmpty()
    require(privateKey.isNotBlank() && publicKey.isNotBlank() && host.isNotBlank() &&
        port in 1..65535 && address.isNotBlank() && allowed.isNotBlank()) {
        "لینک WireGuard باید PrivateKey، PublicKey، Endpoint، Address و AllowedIPs داشته باشد."
    }
    require(q["dns"].isNullOrBlank()) { "DNS در قالب اصلی برنامه تغییر نمی‌کند؛ آن را جداگانه تنظیم کنید." }
    val peer = JSONObject().put("address", host).put("port", port)
        .put("public_key", publicKey).put("allowed_ips", splitValues(allowed))
    (q["presharedkey"] ?: q["pre_shared_key"])?.takeIf { it.isNotBlank() }?.let { peer.put("pre_shared_key", it) }
    (q["keepalive"] ?: q["persistent_keepalive_interval"])?.toIntOrNull()?.let { peer.put("persistent_keepalive_interval", it) }
    q["reserved"]?.let { v ->
        val bytes = v.split(',', ';').mapNotNull { it.trim().toIntOrNull() }
        if (bytes.isNotEmpty()) peer.put("reserved", JSONArray(bytes))
    }
    val endpoint = JSONObject().put("type", "wireguard").put("address", splitValues(address))
        .put("private_key", privateKey).put("peers", JSONArray().put(peer))
    q["mtu"]?.toIntOrNull()?.let { endpoint.put("mtu", it) }
    q["listenport"]?.toIntOrNull()?.let { endpoint.put("listen_port", it) }
    return endpoint
}

private fun parseShadowsocks(link: String): JSONObject {
    val body = link.substringAfter("://").substringBefore('#')
    val authority = body.substringBefore('?')
    val queryPart = body.substringAfter('?', "")
    val serverPart: String
    val credentials: String
    if (authority.contains('@')) {
        credentials = authority.substringBeforeLast('@')
        serverPart = authority.substringAfterLast('@')
    } else {
        val decoded = decodeBase64(authority.substringBefore('@'))
        val at = decoded.lastIndexOf('@')
        require(at > 0) { "لینک Shadowsocks نامعتبر است." }
        credentials = decoded.substring(0, at)
        serverPart = decoded.substring(at + 1)
    }
    val credentialText = if (credentials.contains(':')) credentials else decodeBase64(credentials)
    val method = credentialText.substringBefore(':')
    val password = credentialText.substringAfter(':', "")
    require(method.isNotBlank() && password.isNotBlank()) { "روش رمزنگاری یا رمز Shadowsocks نامعتبر است." }
    val serverUri = URI("ss://x@$serverPart")
    val port = serverUri.port
    require(serverUri.host != null && port in 1..65535) { "آدرس یا پورت Shadowsocks نامعتبر است." }
    return JSONObject().put("type", "shadowsocks").put("server", serverUri.host)
        .put("server_port", port).put("method", method).put("password", password)
}

private fun parseVmess(link: String): JSONObject {
    val payload = link.substringAfter("://").substringBefore('#').substringBefore('?')
    val v = JSONObject(decodeBase64(payload))
    val host = v.optString("add")
    require(host.isNotBlank()) { "آدرس VMess موجود نیست." }
    val port = v.optInt("port", 443)
    require(port in 1..65535) { "پورت VMess نامعتبر است." }
    val obj = JSONObject().put("type", "vmess").put("server", host).put("server_port", port)
        .put("uuid", v.getString("id")).put("alter_id", v.optInt("aid", 0))
        .put("security", v.optString("scy", "auto"))
    val net = v.optString("net", "tcp").lowercase()
    when (net) {
        "ws" -> obj.put("transport", JSONObject().put("type", "ws").put("path", v.optString("path", ""))
            .put("headers", JSONObject().put("Host", v.optString("host", ""))))
        "grpc" -> obj.put("transport", JSONObject().put("type", "grpc").put("service_name", v.optString("path", "")))
        "http" -> obj.put("transport", JSONObject().put("type", "http").put("path", JSONArray().put(v.optString("path", ""))))
    }
    // Emit TLS only when it is active in the source VMess profile.
    if (v.optString("tls").equals("tls", ignoreCase = true)) {
        // VMess TLS is active: always emit insecure. It defaults to false;
        // accept common source spellings without silently enabling insecure TLS.
        val tls = JSONObject().put("enabled", true)
            .put("server_name", v.optString("sni", v.optString("host", "")))
        val insecureKey = listOf("allowInsecure", "allow_insecure", "insecure").firstOrNull { v.has(it) }
        tls.put("insecure", if (insecureKey != null) parseBoolean(v.opt(insecureKey)) else false)
        if (v.has("fp")) {
            tls.put("utls", JSONObject().put("enabled", true).put("fingerprint", v.optString("fp", "")))
        }
        obj.put("tls", tls)
    }
    obj.put("packet_encoding", v.optString("packet_encoding", v.optString("packetEncoding", "")))
    return obj
}

private fun addTransport(obj: JSONObject, q: Map<String, String>) {
    val type = (q["type"] ?: q["network"] ?: "tcp").lowercase()
    require(type != "xhttp" && type != "splithttp") { "ترنسپورت XHTTP در sing-box استاندارد پشتیبانی نمی‌شود؛ خروجی نامعتبر ساخته نشد." }
    // TCP is the default; do not create an inactive transport object.
    if (type == "tcp") return
    val transport = JSONObject().put("type", type)
    when (type) {
        "ws", "httpupgrade" -> {
            transport.put("path", q["path"].orEmpty())
            transport.put("headers", JSONObject().put("Host", q["host"].orEmpty()))
        }
        "grpc" -> transport.put("service_name", q["serviceName"] ?: q["service_name"].orEmpty())
        "http" -> transport.put("path", JSONArray().put(q["path"].orEmpty()))
    }
    obj.put("transport", transport)
}

private fun addTls(obj: JSONObject, q: Map<String, String>, force: Boolean = false) {
    val security = q["security"].orEmpty()
    val realityActive = security == "reality" || !q["pbk"].isNullOrBlank()
    if (!force && security != "tls" && q["tls"] != "1" && !realityActive && q["fp"].isNullOrBlank()) return
    val tls = JSONObject().put("enabled", true)
    val sni = q["sni"] ?: q["serverName"].orEmpty()
    tls.put("server_name", sni)
    val insecureKey = listOf("allowInsecure", "allow_insecure", "insecure").firstOrNull { q.containsKey(it) }
    tls.put("insecure", if (insecureKey != null) parseBoolean(q[insecureKey]) else false)
    if (realityActive) {
        // Reality is active: retain its structure even when an individual value is missing.
        tls.put("utls", JSONObject().put("enabled", true).put("fingerprint", q["fp"].orEmpty()))
        tls.put("reality", JSONObject().put("enabled", true)
            .put("public_key", q["pbk"].orEmpty())
            .put("short_id", q["sid"].orEmpty()))
    } else if (!q["fp"].isNullOrBlank()) {
        tls.put("utls", JSONObject().put("enabled", true).put("fingerprint", q["fp"]))
    }
    obj.put("tls", tls)
}

private fun query(raw: String?): Map<String, String> = raw.orEmpty().split("&").mapNotNull { item ->
    if (item.isBlank()) null else {
        val p = item.split("=", limit = 2)
        decode(p[0]) to decode(p.getOrElse(1) { "" })
    }
}.toMap()

private fun decode(s: String): String = URLDecoder.decode(s.replace("+", "%2B"), "UTF-8")

private fun decodeBase64(value: String): String {
    val normalized = value.replace('-', '+').replace('_', '/')
    val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
    val bytes = try { Base64.getDecoder().decode(padded) } catch (_: IllegalArgumentException) {
        Base64.getUrlDecoder().decode(padded)
    }
    return String(bytes, Charsets.UTF_8)
}
