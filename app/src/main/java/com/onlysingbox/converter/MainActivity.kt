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
                background = Color(0xFFEAF2FF), surface = Color(0xFFF8FAFF)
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
    // Keep HTTP and SOCKS settings in separate state and preference keys.
    // Legacy shared values seed both sets once so existing users do not lose their saved data.
    val legacyHost = prefs.getString("upstreamHost", null)?.takeIf { it.isNotBlank() } ?: "104.129.203.85"
    val legacyPort = prefs.getString("upstreamPort", "9480") ?: "9480"
    val legacyUser = prefs.getString("upstreamUser", "") ?: ""
    val legacyPassword = prefs.getString("upstreamPassword", "") ?: ""
    var httpUpstreamHost by remember { mutableStateOf(prefs.getString("httpUpstreamHost", legacyHost) ?: legacyHost) }
    var httpUpstreamPort by remember { mutableStateOf(prefs.getString("httpUpstreamPort", legacyPort) ?: legacyPort) }
    var httpUpstreamUser by remember { mutableStateOf(prefs.getString("httpUpstreamUser", legacyUser) ?: legacyUser) }
    var httpUpstreamPassword by remember { mutableStateOf(prefs.getString("httpUpstreamPassword", legacyPassword) ?: legacyPassword) }
    var socksUpstreamHost by remember { mutableStateOf(prefs.getString("socksUpstreamHost", legacyHost) ?: legacyHost) }
    var socksUpstreamPort by remember { mutableStateOf(prefs.getString("socksUpstreamPort", legacyPort) ?: legacyPort) }
    var socksUpstreamUser by remember { mutableStateOf(prefs.getString("socksUpstreamUser", legacyUser) ?: legacyUser) }
    var socksUpstreamPassword by remember { mutableStateOf(prefs.getString("socksUpstreamPassword", legacyPassword) ?: legacyPassword) }
    var upstreamType by remember { mutableStateOf(prefs.getString("upstreamType", "http") ?: "http") }
    var upstreamVersion by remember { mutableStateOf(prefs.getString("upstreamVersion", "4") ?: "4") }
    var upstreamTls by remember { mutableStateOf(prefs.getBoolean("upstreamTls", false)) }
    var upstreamInsecure by remember { mutableStateOf(prefs.getBoolean("upstreamInsecure", false)) }
    var upstreamSni by remember { mutableStateOf(prefs.getString("upstreamSni", "") ?: "") }
    var versionExpanded by remember { mutableStateOf(false) }
    var upstreamTypeExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(prefix, raw, httpUpstreamHost, httpUpstreamPort, httpUpstreamUser, httpUpstreamPassword,
        socksUpstreamHost, socksUpstreamPort, socksUpstreamUser, socksUpstreamPassword,
        upstreamType, upstreamVersion, upstreamTls, upstreamInsecure, upstreamSni) {
        prefs.edit().putString("prefix", prefix).putString("raw", raw)
            .putString("httpUpstreamHost", httpUpstreamHost).putString("httpUpstreamPort", httpUpstreamPort)
            .putString("httpUpstreamUser", httpUpstreamUser).putString("httpUpstreamPassword", httpUpstreamPassword)
            .putString("socksUpstreamHost", socksUpstreamHost).putString("socksUpstreamPort", socksUpstreamPort)
            .putString("socksUpstreamUser", socksUpstreamUser).putString("socksUpstreamPassword", socksUpstreamPassword)
            .putString("upstreamType", upstreamType).putString("upstreamVersion", upstreamVersion)
            .putBoolean("upstreamTls", upstreamTls).putBoolean("upstreamInsecure", upstreamInsecure)
            .putString("upstreamSni", upstreamSni).apply()
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFEAF2FF)).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Only Singbox Converter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF174C5B))
            Text("تبدیل کانفیگ به سینگ‌باکس", style = MaterialTheme.typography.bodySmall, color = Color(0xFF76533E), textAlign = TextAlign.End)
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFD6EEFF)), elevation = CardDefaults.cardElevation(2.dp)) {
            OutlinedTextField(
                value = prefix, onValueChange = { prefix = it },
                label = { Text("نام کشور و پرچم", color = Color(0xFF0277BD)) }, modifier = Modifier.fillMaxWidth().padding(6.dp).height(54.dp), singleLine = true,
                shape = RoundedCornerShape(28.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF0288D1), unfocusedBorderColor = Color(0xFF64B5F6), focusedContainerColor = Color(0xFFE1F5FE), unfocusedContainerColor = Color(0xFFF1FAFF)), 
                textStyle = MaterialTheme.typography.bodySmall
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFDDF3F5)),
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
                supportingText = { Text("لینک‌های VLESS، VMess، Shadowsocks، Trojan، Hysteria، SOCKS، HTTP و SSH", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF1976D2), unfocusedBorderColor = Color(0xFF64B5F6), focusedContainerColor = Color(0xFFE3F2FD), unfocusedContainerColor = Color(0xFFF1F8FF)),
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 3,
                maxLines = Int.MAX_VALUE
            )
        }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("Upstream", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Box {
                        OutlinedButton(
                            onClick = { upstreamTypeExpanded = true },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                when (upstreamType) {
                                    "http" -> "HTTP/HTTPS"
                                    "socks" -> "SOCKS"
                                    else -> "Nothing"
                                },
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("⌄", fontSize = 14.sp)
                        }
                        DropdownMenu(
                            expanded = upstreamTypeExpanded,
                            onDismissRequest = { upstreamTypeExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("HTTP/HTTPS") },
                                onClick = { upstreamType = "http"; upstreamTypeExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("SOCKS") },
                                onClick = { upstreamType = "socks"; upstreamTypeExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Nothing") },
                                onClick = { upstreamType = "none"; upstreamTypeExpanded = false }
                            )
                        }
                    }
                }

                if (upstreamType == "socks") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text("نسخه SOCKS :", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Box {
                            OutlinedButton(
                                onClick = { versionExpanded = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 1.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(upstreamVersion, fontSize = 12.sp)
                                Spacer(Modifier.width(4.dp))
                                Text("⌄", fontSize = 14.sp)
                            }
                            DropdownMenu(
                                expanded = versionExpanded,
                                onDismissRequest = { versionExpanded = false }
                            ) {
                                listOf("4", "4a", "5").forEach { version ->
                                    DropdownMenuItem(
                                        text = { Text(version) },
                                        onClick = { upstreamVersion = version; versionExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }

                if (upstreamType == "http") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = httpUpstreamHost, onValueChange = { httpUpstreamHost = it },
                            label = { Text("IP", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF1976D2), unfocusedBorderColor = Color(0xFF64B5F6), focusedContainerColor = Color(0xFFE3F2FD), unfocusedContainerColor = Color(0xFFF1F8FF)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = httpUpstreamPort, onValueChange = { httpUpstreamPort = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00897B), unfocusedBorderColor = Color(0xFF4DB6AC), focusedContainerColor = Color(0xFFE0F2F1), unfocusedContainerColor = Color(0xFFF1FAF8)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = httpUpstreamUser, onValueChange = { httpUpstreamUser = it },
                            label = { Text("Username", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF7E57C2), unfocusedBorderColor = Color(0xFF9575CD), focusedContainerColor = Color(0xFFEDE7F6), unfocusedContainerColor = Color(0xFFF7F3FC)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = httpUpstreamPassword, onValueChange = { httpUpstreamPassword = it },
                            label = { Text("Password", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFEF6C00), unfocusedBorderColor = Color(0xFFFFB74D), focusedContainerColor = Color(0xFFFFF3E0), unfocusedContainerColor = Color(0xFFFFF8EE)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (upstreamType == "socks") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = socksUpstreamHost, onValueChange = { socksUpstreamHost = it },
                            label = { Text("IP", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF1976D2), unfocusedBorderColor = Color(0xFF64B5F6), focusedContainerColor = Color(0xFFE3F2FD), unfocusedContainerColor = Color(0xFFF1F8FF)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = socksUpstreamPort, onValueChange = { socksUpstreamPort = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00897B), unfocusedBorderColor = Color(0xFF4DB6AC), focusedContainerColor = Color(0xFFE0F2F1), unfocusedContainerColor = Color(0xFFF1FAF8)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = socksUpstreamUser, onValueChange = { socksUpstreamUser = it },
                            label = { Text("Username", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF7E57C2), unfocusedBorderColor = Color(0xFF9575CD), focusedContainerColor = Color(0xFFEDE7F6), unfocusedContainerColor = Color(0xFFF7F3FC)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = socksUpstreamPassword, onValueChange = { socksUpstreamPassword = it },
                            label = { Text("Password", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFEF6C00), unfocusedBorderColor = Color(0xFFFFB74D), focusedContainerColor = Color(0xFFFFF3E0), unfocusedContainerColor = Color(0xFFFFF8EE)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (upstreamType == "http") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.weight(0.82f)) {
                            Text("TLS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (upstreamTls) Color(0xFF087E65) else Color(0xFF455A64))
                            Switch(checked = upstreamTls, onCheckedChange = { upstreamTls = it }, modifier = Modifier.graphicsLayer(scaleX = 0.68f, scaleY = 0.68f))
                        }
                        OutlinedTextField(
                            value = upstreamSni, onValueChange = { upstreamSni = it },
                            label = { Text("Server Name (SNI)", style = MaterialTheme.typography.labelSmall) },
                            placeholder = { Text("shaparak.ir", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1.55f).height(54.dp), singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFC2185B), unfocusedBorderColor = Color(0xFFF06292), focusedContainerColor = Color(0xFFFCE4EC), unfocusedContainerColor = Color(0xFFFFF1F5)),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Insecure", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = upstreamInsecure, onCheckedChange = { upstreamInsecure = it },
                            enabled = upstreamTls,
                            modifier = Modifier.graphicsLayer(scaleX = 0.70f, scaleY = 0.70f)
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = {
            try {
                val countryLabel = parseCountryLabel(prefix)
                require(countryLabel.name.isNotBlank()) { "نام کشور را همراه یا بدون پرچم وارد کنید." }
                val nodes = parseInput(raw)
                val root = starterConfig()
                val outbounds = root.getJSONArray("outbounds")
                val upstreamTag: String? = when (upstreamType) {
                    "http" -> {
                        val p = httpUpstreamPort.toIntOrNull()
                        require(p != null && p in 1..65535) { "پورت Upstream نامعتبر است." }
                        require(httpUpstreamHost.isNotBlank()) { "آدرس سرور Upstream را وارد کنید." }
                        val upstream = JSONObject()
                            .put("type", "http")
                            .put("tag", "http-upstream")
                            .put("server", httpUpstreamHost.trim())
                            .put("server_port", p)
                            .put("username", httpUpstreamUser)
                            .put("password", httpUpstreamPassword)
                            .put("tls", JSONObject()
                                .put("enabled", upstreamTls)
                                .put("server_name", if (upstreamTls) upstreamSni.trim() else "")
                                .put("insecure", upstreamTls && upstreamInsecure))
                        outbounds.put(upstream)
                        "http-upstream"
                    }
                    "socks" -> {
                        val p = socksUpstreamPort.toIntOrNull()
                        require(p != null && p in 1..65535) { "پورت Upstream نامعتبر است." }
                        require(socksUpstreamHost.isNotBlank()) { "آدرس سرور Upstream را وارد کنید." }
                        require(upstreamVersion in setOf("4", "4a", "5")) { "نسخه SOCKS نامعتبر است." }
                        val upstream = JSONObject()
                            .put("type", "socks")
                            .put("tag", "socks-upstream")
                            .put("server", socksUpstreamHost.trim())
                            .put("server_port", p)
                            .put("version", upstreamVersion)
                            .put("username", socksUpstreamUser)
                            .put("password", socksUpstreamPassword)
                        outbounds.put(upstream)
                        "socks-upstream"
                    }
                    else -> null
                }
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
            } catch (e: Exception) {
                output = ""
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
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFDDF3F5)),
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
                    Modifier.fillMaxWidth().weight(1f).background(Color(0xFFF1F8FF), RoundedCornerShape(28.dp)).verticalScroll(rememberScrollState()).padding(8.dp)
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
        {"tag": "direct", "type": "direct"}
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
        "vmess" -> listOf("server", "server_port", "uuid", "detour", "security", "packet_encoding", "alter_id", "tls", "transport")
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


private fun parseInput(raw: String): List<JSONObject> {
    val clean = raw.trim()
    require(clean.isNotBlank()) { "حداقل یک کانفیگ وارد کنید." }
    val lines = clean.lines().map(String::trim).filter(String::isNotBlank)
    return lines.map(::parseNode)
}
private fun parseBoolean(value: Any?): Boolean = when (value) {
    is Boolean -> value
    is Number -> value.toInt() != 0
    null -> false
    else -> value.toString().equals("true", true) || value.toString() == "1" || value.toString().equals("yes", true)
}

private fun parseNode(link: String): JSONObject {
    val clean = link.trim()
    val scheme = clean.substringBefore("://", "").lowercase()
    require(scheme.isNotBlank()) { "پروتکل نامشخص است." }
    if (scheme == "vmess") return parseVmess(clean)
    if (scheme == "ss" || scheme == "shadowsocks") return parseShadowsocks(clean)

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
        "http" -> {
            val httpTransport = JSONObject()
                .put("type", "http")
                .put("path", v.optString("path", ""))
                .put("headers", JSONObject().put("Host", v.optString("host", "")))
            obj.put("transport", httpTransport)
        }
    }
    // Emit TLS only when it is active in the source VMess profile.
    if (v.optString("tls").equals("tls", ignoreCase = true)) {
        // VMess TLS is active: always emit insecure. It defaults to false;
        // accept common source spellings without silently enabling insecure TLS.
        val tls = JSONObject().put("enabled", true)
            .put("server_name", v.optString("sni", v.optString("host", "")))
        val insecureKey = listOf("allowInsecure", "allow_insecure", "insecure").firstOrNull { v.has(it) }
        tls.put("insecure", if (insecureKey != null) parseBoolean(v.opt(insecureKey)) else false)
        val alpnValue = v.opt("alpn")
        val alpnProtocols = when (alpnValue) {
            is JSONArray -> (0 until alpnValue.length()).mapNotNull { alpnValue.optString(it).takeIf(String::isNotBlank) }
            is String -> alpnValue.split(',').map(String::trim).filter(String::isNotBlank)
            else -> emptyList()
        }
        if (alpnProtocols.isNotEmpty()) tls.put("alpn", JSONArray(alpnProtocols))
        if (v.has("fp")) {
            tls.put("utls", JSONObject().put("enabled", true).put("fingerprint", v.optString("fp", "")))
        }
        obj.put("tls", tls)
    }
    obj.put("packet_encoding", v.optString("packet_encoding", v.optString("packetEncoding", "")))
    return obj
}

private fun addTransport(obj: JSONObject, q: Map<String, String>) {
    // Explicit transport always wins. Legacy V2Ray links may encode HTTP
    // camouflage as type=tcp&headerType=http; map that specific combination
    // to sing-box's HTTP transport without affecting plain TCP or WebSocket.
    val declaredType = (q["type"]?.takeIf { it.isNotBlank() }
        ?: q["network"]?.takeIf { it.isNotBlank() }
        ?: "tcp").lowercase()
    val type = if (declaredType == "tcp" && q["headerType"].equals("http", ignoreCase = true)) {
        "http"
    } else {
        declaredType
    }

    require(type != "xhttp" && type != "splithttp") {
        "ترنسپورت XHTTP در sing-box استاندارد پشتیبانی نمی‌شود؛ خروجی نامعتبر ساخته نشد."
    }

    // Plain TCP has no transport object in sing-box.
    if (type == "tcp") return

    val transport = JSONObject().put("type", type)
    when (type) {
        "ws" -> {
            // Keep the existing WebSocket conversion unchanged.
            transport.put("path", q["path"].orEmpty())
            transport.put("headers", JSONObject().put("Host", q["host"].orEmpty()))
        }
        "http" -> {
            // Always retain path and Host, even when the source leaves them empty.
            transport.put("path", q["path"].orEmpty())
            transport.put("headers", JSONObject().put("Host", q["host"].orEmpty()))
            q["method"]?.takeIf { it.isNotBlank() }?.let { transport.put("method", it) }
        }
        "httpupgrade" -> {
            // Keep both fields present for an explicitly selected HTTPUpgrade transport.
            transport.put("host", q["host"].orEmpty())
            transport.put("path", q["path"].orEmpty())
        }
        "grpc" -> transport.put("service_name", q["serviceName"] ?: q["service_name"].orEmpty())
        else -> throw IllegalArgumentException("نوع انتقال پشتیبانی‌نشده: $type")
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
    q["alpn"]?.takeIf { it.isNotBlank() }?.let { value ->
        val protocols = value.split(',').map(String::trim).filter(String::isNotBlank)
        if (protocols.isNotEmpty()) tls.put("alpn", JSONArray(protocols))
    }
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
