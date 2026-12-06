package com.onlysingbox.converter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.util.Base64

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { ConverterScreen() } }
    }
}

@Composable
private fun ConverterScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("converter_state", Context.MODE_PRIVATE) }
    var prefix by remember { mutableStateOf(prefs.getString("prefix", "uk") ?: "uk") }
    var raw by remember { mutableStateOf(prefs.getString("raw", "") ?: "") }
    var base by remember { mutableStateOf(prefs.getString("base", "") ?: "") }
    var output by remember { mutableStateOf(prefs.getString("output", "") ?: "") }
    var status by remember { mutableStateOf("کانفیگ‌ها را وارد کنید؛ برنامه به سرورها متصل نمی‌شود.") }
    var detour by remember { mutableStateOf(prefs.getString("detour", "") ?: "") }
    var upstreamHost by remember { mutableStateOf(prefs.getString("upstreamHost", "") ?: "") }
    var upstreamPort by remember { mutableStateOf(prefs.getString("upstreamPort", "8080") ?: "8080") }
    var upstreamUser by remember { mutableStateOf(prefs.getString("upstreamUser", "") ?: "") }
    var upstreamPassword by remember { mutableStateOf(prefs.getString("upstreamPassword", "") ?: "") }

    LaunchedEffect(prefix, raw, base, output, detour, upstreamHost, upstreamPort, upstreamUser, upstreamPassword) {
        prefs.edit().putString("prefix", prefix).putString("raw", raw).putString("base", base)
            .putString("output", output).putString("detour", detour)
            .putString("upstreamHost", upstreamHost).putString("upstreamPort", upstreamPort)
            .putString("upstreamUser", upstreamUser).putString("upstreamPassword", upstreamPassword).apply()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("OnlySingBoxConverter", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تبدیل کانفیگ به فرمت Sing-box، بدون اسکن یا اتصال")
        OutlinedTextField(
            value = prefix, onValueChange = { prefix = it.lowercase().filter(Char::isLetterOrDigit).take(8) },
            label = { Text("پیشوند نام سرورها (مثلاً uk)") }, modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        OutlinedTextField(
            value = raw, onValueChange = { raw = it },
            label = { Text("کانفیگ‌ها؛ هر خط یک سرور") },
            supportingText = { Text("لینک‌های VLESS، VMess، Shadowsocks، Trojan، Hysteria، SOCKS و HTTP") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { raw = ""; status = "ورودی سرورها پاک شد." }, modifier = Modifier.weight(1f)) {
                Text("پاک‌کردن سرورهای اولیه")
            }
            OutlinedButton(onClick = { output = ""; status = "خروجی پاک شد." }, modifier = Modifier.weight(1f)) {
                Text("پاک‌کردن خروجی")
            }
        }
        OutlinedTextField(
            value = base, onValueChange = { base = it },
            label = { Text("JSON پایه (اختیاری؛ ساختار آن حفظ می‌شود)") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp)
        )
        Text("HTTP upstream برای Detour", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(upstreamHost, { upstreamHost = it }, label = { Text("آدرس سرور HTTP") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(upstreamPort, { upstreamPort = it.filter(Char::isDigit).take(5) }, label = { Text("پورت HTTP") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(upstreamUser, { upstreamUser = it }, label = { Text("نام کاربری (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(upstreamPassword, { upstreamPassword = it }, label = { Text("رمز عبور (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = detour, onValueChange = { detour = it }, label = { Text("تگ HTTP upstream (خالی = بدون Detour)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = {
            try {
                require(prefix.isNotBlank()) { "پیشوند نام‌گذاری را وارد کنید." }
                val lines = raw.lines().map(String::trim).filter(String::isNotBlank)
                require(lines.isNotEmpty()) { "حداقل یک کانفیگ وارد کنید." }
                val nodes = lines.map(::parseNode)
                val root = if (base.isBlank()) starterConfig() else JSONObject(base)
                val outbounds = root.optJSONArray("outbounds") ?: JSONArray().also { root.put("outbounds", it) }
                if (upstreamHost.isNotBlank()) {
                    val p = upstreamPort.toIntOrNull()
                    require(p != null && p in 1..65535) { "پورت HTTP upstream نامعتبر است." }
                    val http = JSONObject().put("type", "http").put("tag", "http-upstream").put("server", upstreamHost.trim()).put("server_port", p)
                    if (upstreamUser.isNotBlank()) http.put("username", upstreamUser)
                    if (upstreamPassword.isNotBlank()) http.put("password", upstreamPassword)
                    val oldHttp = (0 until outbounds.length()).firstOrNull { outbounds.optJSONObject(it)?.optString("tag") == "http-upstream" }
                    if (oldHttp == null) outbounds.put(http) else outbounds.put(oldHttp, http)
                    if (detour.isBlank()) detour = "http-upstream"
                }
                if (detour.isNotBlank()) {
                    val target = (0 until outbounds.length()).mapNotNull { outbounds.optJSONObject(it) }.firstOrNull { it.optString("tag") == detour.trim() }
                    require(target != null && target.optString("type") == "http") { "Detour باید به یک outbound از نوع HTTP اشاره کند." }
                }
                val existingTags = (0 until outbounds.length()).mapNotNull { outbounds.optJSONObject(it)?.optString("tag") }.toMutableSet()
                val tags = mutableListOf<String>()
                nodes.forEachIndexed { i, node ->
                    val tag = prefix + (i + 1).toString().padStart(2, '0')
                    require(tag !in existingTags) { "تگ تکراری در JSON پایه: $tag" }
                    val orderedNode = orderNodeFields(node, tag, detour.trim().takeIf { detour.isNotBlank() })
                    outbounds.put(orderedNode)
                    existingTags.add(tag)
                    tags.add(tag)
                }
                upsertGroup(outbounds, "selector", "proxy", tags + listOf("direct").filter { "direct" in existingTags })
                upsertGroup(outbounds, "urltest", "auto", tags)
                val route = root.optJSONObject("route") ?: JSONObject().also { root.put("route", it) }
                if (!route.has("final")) route.put("final", "proxy")
                output = root.toString(2)
                status = "تبدیل انجام شد: ${nodes.size} سرور"
            } catch (e: Exception) {
                status = "خطا: ${e.message ?: "ورودی نامعتبر"}"
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("تبدیل به Sing-box") }
        Text(status, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = output, onValueChange = { output = it }, label = { Text("JSON خروجی") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)
        )
        Button(onClick = {
            if (output.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Sing-box JSON", output))
                status = "JSON کپی شد."
            } else status = "ابتدا تبدیل را انجام دهید."
        }, modifier = Modifier.fillMaxWidth()) { Text("کپی کل خروجی") }
    }
}

private fun starterConfig() = JSONObject().apply {
    put("log", JSONObject().put("level", "info"))
    put("inbounds", JSONArray())
    put("outbounds", JSONArray().put(JSONObject().put("type", "direct").put("tag", "direct")))
    put("route", JSONObject().put("final", "proxy"))
}

private fun upsertGroup(arr: JSONArray, type: String, tag: String, members: List<String>) {
    val group = JSONObject().put("type", type).put("tag", tag).put("outbounds", JSONArray(members.distinct()))
    if (type == "urltest") {
        group.put("url", "https://www.gstatic.com/generate_204")
        group.put("interval", "3m")
        group.put("tolerance", 50)
    }
    val idx = (0 until arr.length()).firstOrNull { arr.optJSONObject(it)?.optString("tag") == tag }
    if (idx == null) arr.put(group) else arr.put(idx, group)
}

private fun orderNodeFields(node: JSONObject, tag: String, detour: String?): JSONObject {
    val ordered = JSONObject()
    val type = node.optString("type")
    ordered.put("type", type)
    ordered.put("tag", tag)

    val authKeys = when (type) {
        "vless", "vmess" -> listOf("uuid")
        "shadowsocks", "trojan", "hysteria2" -> listOf("password")
        "hysteria" -> listOf("auth_str")
        "socks", "http" -> listOf("username", "password")
        "ssh" -> listOf("user", "password")
        else -> emptyList()
    }
    var detourAdded = false
    val keys = node.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "type" || key == "tag" || key == "detour") continue
        ordered.put(key, node.get(key))
        if (!detourAdded && detour != null && key in authKeys &&
            (key != "username" || !node.has("password"))) {
            ordered.put("detour", detour)
            detourAdded = true
        }
    }
    if (detour != null && !detourAdded) {
        ordered.put("detour", detour)
    }
    return ordered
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
            obj.put("type", "vless").put("uuid", user).put("packet_encoding", "xudp")
            if (query["flow"].orEmpty().isNotBlank()) obj.put("flow", query["flow"])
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
            obj.put("type", "hysteria")
            if (user.isNotBlank()) obj.put("auth_str", user) else if (pass.isNotBlank()) obj.put("auth_str", pass)
            addTls(obj, query, force = true)
        }
        "socks", "socks5" -> {
            obj.put("type", "socks")
            if (user.isNotBlank()) obj.put("username", user)
            if (pass.isNotBlank()) obj.put("password", pass)
        }
        "http", "https" -> {
            obj.put("type", "http")
            if (user.isNotBlank()) obj.put("username", user)
            if (pass.isNotBlank()) obj.put("password", pass)
            if (scheme == "https") addTls(obj, query, force = true)
        }
        "ssh" -> {
            obj.put("type", "ssh")
            if (user.isNotBlank()) obj.put("user", user)
            if (pass.isNotBlank()) obj.put("password", pass)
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
        "ws" -> obj.put("transport", JSONObject().put("type", "ws").put("path", v.optString("path", "/"))
            .also { t -> if (v.optString("host").isNotBlank()) t.put("headers", JSONObject().put("Host", v.optString("host"))) })
        "grpc" -> obj.put("transport", JSONObject().put("type", "grpc").put("service_name", v.optString("path")))
        "http" -> obj.put("transport", JSONObject().put("type", "http").put("path", JSONArray().put(v.optString("path", "/"))))
    }
    if (v.optString("tls") == "tls") {
        obj.put("tls", JSONObject().put("enabled", true)
            .also { if (v.optString("sni", v.optString("host")).isNotBlank()) it.put("server_name", v.optString("sni", v.optString("host"))) })
    }
    return obj
}

private fun addTransport(obj: JSONObject, q: Map<String, String>) {
    val type = (q["type"] ?: q["network"] ?: "tcp").lowercase()
    if (type == "tcp") return
    val transport = JSONObject().put("type", type)
    when (type) {
        "ws", "httpupgrade" -> {
            transport.put("path", q["path"] ?: "/")
            val host = q["host"]
            if (!host.isNullOrBlank()) transport.put("headers", JSONObject().put("Host", host))
        }
        "grpc" -> transport.put("service_name", q["serviceName"] ?: q["service_name"] ?: "")
        "http" -> transport.put("path", JSONArray().put(q["path"] ?: "/"))
    }
    obj.put("transport", transport)
}

private fun addTls(obj: JSONObject, q: Map<String, String>, force: Boolean = false) {
    val security = q["security"].orEmpty()
    if (!force && security != "tls" && q["tls"] != "1" && q["fp"].isNullOrBlank() && q["pbk"].isNullOrBlank()) return
    val tls = JSONObject().put("enabled", true)
    val sni = q["sni"] ?: q["serverName"]
    if (!sni.isNullOrBlank()) tls.put("server_name", sni)
    if (!q["fp"].isNullOrBlank()) tls.put("utls", JSONObject().put("enabled", true).put("fingerprint", q["fp"]))
    if (!q["pbk"].isNullOrBlank()) {
        tls.put("reality", JSONObject().put("enabled", true).put("public_key", q["pbk"]).put("short_id", q["sid"].orEmpty()))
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
