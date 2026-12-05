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
    var prefix by remember { mutableStateOf("uk") }
    var raw by remember { mutableStateOf("") }
    var base by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("کانفیگ‌ها را وارد کنید؛ برنامه به سرورها متصل نمی‌شود.") }
    var detour by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("OnlySingBoxConverter", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("تبدیل کانفیگ به فرمت Sing-box، بدون اسکن یا اتصال")
        OutlinedTextField(prefix, { prefix = it.lowercase().filter { c -> c.isLetterOrDigit() }.take(8) }, label = { Text("پیشوند نام سرورها (مثلاً uk)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(raw, { raw = it }, label = { Text("کانفیگ‌ها؛ هر خط یک سرور") }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { raw = ""; status = "ورودی سرورها پاک شد." }, modifier = Modifier.weight(1f)) { Text("پاک‌کردن سرورهای اولیه") }
            Button(onClick = { output = ""; status = "خروجی پاک شد." }, modifier = Modifier.weight(1f)) { Text("پاک‌کردن خروجی") }
        }
        OutlinedTextField(base, { base = it }, label = { Text("JSON پایه (اختیاری)") }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp))
        OutlinedTextField(detour, { detour = it }, label = { Text("تگ HTTP detour (اختیاری، باید در JSON پایه وجود داشته باشد)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = {
            try {
                val nodes = raw.lines().map { it.trim() }.filter { it.isNotBlank() }.map { parseNode(it) }
                require(nodes.isNotEmpty()) { "حداقل یک کانفیگ وارد کنید." }
                val root = if (base.isBlank()) starterConfig() else JSONObject(base)
                val outbounds = root.optJSONArray("outbounds") ?: JSONArray().also { root.put("outbounds", it) }
                val tags = mutableListOf<String>()
                nodes.forEachIndexed { i, node ->
                    val tag = prefix.ifBlank { "proxy" } + (i + 1).toString().padStart(2, '0')
                    require((0 until outbounds.length()).none { outbounds.optJSONObject(it)?.optString("tag") == tag }) { "تگ تکراری: $tag" }
                    node.put("tag", tag)
                    if (detour.isNotBlank()) node.put("detour", detour.trim())
                    outbounds.put(node)
                    tags.add(tag)
                }
                upsertGroup(outbounds, "select", "proxy", tags)
                upsertGroup(outbounds, "urltest", "auto", tags)
                output = root.toString(2)
                status = "تبدیل انجام شد: ${nodes.size} سرور"
            } catch (e: Exception) { status = "خطا: ${e.message ?: "ورودی نامعتبر"}" }
        }, modifier = Modifier.fillMaxWidth()) { Text("تبدیل به Sing-box") }
        Text(status, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(output, { output = it }, label = { Text("JSON خروجی") }, modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp))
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
    val group = JSONObject().put("type", type).put("tag", tag).put("outbounds", JSONArray(members))
    val idx = (0 until arr.length()).firstOrNull { arr.optJSONObject(it)?.optString("tag") == tag }
    if (idx == null) arr.put(group) else arr.put(idx, group)
}

private fun parseNode(link: String): JSONObject {
    val scheme = link.substringBefore("://", "").lowercase()
    require(scheme.isNotBlank()) { "پروتکل نامشخص است." }
    if (scheme == "vmess") return parseVmess(link)
    val uri = URI(link)
    val host = uri.host ?: throw IllegalArgumentException("آدرس سرور قابل تشخیص نیست: $scheme")
    val port = if (uri.port > 0) uri.port else when (scheme) { "https" -> 443; "http" -> 80; "ssh" -> 22; else -> 0 }
    require(port in 1..65535) { "پورت نامعتبر است." }
    val user = uri.rawUserInfo?.let { decode(it.substringBefore(':')) }.orEmpty()
    val pass = uri.rawUserInfo?.let { decode(it.substringAfter(':', "")) }.orEmpty()
    val obj = JSONObject().put("server", host).put("server_port", port)
    when (scheme) {
        "vless" -> obj.put("type", "vless").put("uuid", user).also { addTransportAndTls(it, uri) }
        "trojan" -> obj.put("type", "trojan").put("password", user).also { addTransportAndTls(it, uri) }
        "ss", "shadowsocks" -> {
            obj.put("type", "shadowsocks")
            val info = decode(uri.rawUserInfo ?: "").split(':', limit = 2)
            require(info.size == 2) { "روش رمزنگاری یا رمز Shadowsocks نامعتبر است." }
            obj.put("method", info[0]).put("password", info[1])
        }
        "hysteria2", "hy2" -> obj.put("type", "hysteria2").put("password", user.ifBlank { pass }).also { addTls(it, uri) }
        "hysteria" -> obj.put("type", "hysteria").put("auth_str", user.ifBlank { pass }).also { addTls(it, uri) }
        "socks", "socks5" -> obj.put("type", "socks").also { if (user.isNotBlank()) it.put("username", user); if (pass.isNotBlank()) it.put("password", pass) }
        "http", "https" -> obj.put("type", "http").also { if (user.isNotBlank()) it.put("username", user); if (pass.isNotBlank()) it.put("password", pass); if (scheme == "https") it.put("tls", JSONObject()) }
        "ssh" -> obj.put("type", "ssh").also { if (user.isNotBlank()) it.put("user", user); if (pass.isNotBlank()) it.put("password", pass) }
        else -> throw IllegalArgumentException("پروتکل پشتیبانی‌نشده: $scheme")
    }
    return obj
}

private fun parseVmess(link: String): JSONObject {
    val payload = link.substringAfter("://").substringBefore('#')
    val decoded = try { String(Base64.getDecoder().decode(payload)) } catch (_: Exception) { String(Base64.getUrlDecoder().decode(payload)) }
    val v = JSONObject(decoded)
    val obj = JSONObject().put("type", "vmess").put("server", v.getString("add")).put("server_port", v.optInt("port", 443))
        .put("uuid", v.getString("id")).put("alter_id", v.optInt("aid", 0)).put("security", v.optString("scy", "auto"))
    val net = v.optString("net", "tcp")
    if (net == "ws") obj.put("transport", JSONObject().put("type", "ws").put("path", v.optString("path", "/")).also { t -> if (v.optString("host").isNotBlank()) t.put("headers", JSONObject().put("Host", v.optString("host"))) })
    if (v.optString("tls") == "tls") obj.put("tls", JSONObject().put("enabled", true).put("server_name", v.optString("sni", v.optString("host"))))
    return obj
}

private fun addTransportAndTls(obj: JSONObject, uri: URI) {
    val q = query(uri.rawQuery)
    val type = q["type"] ?: q["network"] ?: "tcp"
    if (type != "tcp") obj.put("transport", JSONObject().put("type", type).also { if (type == "ws") it.put("path", q["path"] ?: "/") })
    addTls(obj, uri)
}
private fun addTls(obj: JSONObject, uri: URI) {
    val q = query(uri.rawQuery)
    if (q["security"] == "tls" || q["tls"] == "1" || uri.scheme == "https" || uri.scheme == "hysteria2" || uri.scheme == "hy2")
        obj.put("tls", JSONObject().put("enabled", true).also { if (q["sni"].orEmpty().isNotBlank()) it.put("server_name", q["sni"]) })
}
private fun query(raw: String?): Map<String, String> = raw.orEmpty().split("&").mapNotNull {
    val p = it.split("=", limit = 2); if (p.isEmpty()) null else p[0] to decode(p.getOrElse(1) { "" })
}.toMap()
private fun decode(s: String): String = java.net.URLDecoder.decode(s.replace("+", "%2B"), "UTF-8")
