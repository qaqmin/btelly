// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.iptv

import com.btelly.core.common.json.GsonHolder
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 局域网手机控制台 HTTP 服务（v1.4.0）：
 * 1. 手机网页即时搜索全部频道并一键点播切台
 * 2. 局域网遥控器（上一台 / 下一台 / 回看上一台 / 收藏 / 菜单）
 * 3. 多 M3U 订阅源管理（保存多条订阅、一键切换、删除、上传本地 .m3u、恢复内置精选源）
 */
class LanM3uServer(
    private val preferredPort: Int = 8989,
    private val onUrlSubmitted: (String) -> Unit,
    private val onM3uContentSubmitted: (String) -> Unit,
    private val onResetRequested: () -> Unit,
    private val onSearchChannels: (String) -> List<RemoteChannelItem> = { emptyList() },
    private val onPlayChannelUrl: (String) -> Boolean = { false },
    private val onRemoteAction: (String) -> Boolean = { false },
    private val onListSources: () -> RemoteSourcesState = { RemoteSourcesState("", emptyList()) },
    private val onDeleteSource: (String) -> Unit = {},
    private val onListGroups: () -> List<RemoteGroupItem> = { emptyList() },
    private val onToggleGroupAction: (String, String) -> Boolean = { _, _ -> false },
    private val onExportBackup: () -> String = { "{}" },
    private val onImportBackup: (String) -> Boolean = { false }
) {
    data class RemoteChannelItem(
        val num: Int,
        val group: String,
        val name: String,
        val url: String,
        val favorite: Boolean
    )

    data class RemoteGroupItem(
        val name: String,
        val count: Int,
        val hidden: Boolean,
        val pinned: Boolean
    )

    data class RemoteSourcesState(
        val activeUrl: String,
        val sources: List<IptvSourceRepository.SavedM3uSource>
    )

    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    val actualPort: Int
        get() = serverSocket?.localPort ?: -1

    fun start(): Int {
        if (running.get()) return actualPort
        val ss = runCatching { ServerSocket(preferredPort) }
            .getOrElse { ServerSocket(0) }
        serverSocket = ss
        running.set(true)
        acceptThread = Thread({
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                Thread { handleClient(client) }.start()
            }
        }, "LanM3uServer-Accept").apply {
            isDaemon = true
            start()
        }
        return ss.localPort
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 8000
                val input = BufferedInputStream(s.getInputStream())
                val headerBytes = ByteArrayOutputStream()
                var matched = 0
                val delimiter = byteArrayOf('\r'.code.toByte(), '\n'.code.toByte(), '\r'.code.toByte(), '\n'.code.toByte())
                while (headerBytes.size() < 32 * 1024) {
                    val b = input.read()
                    if (b == -1) break
                    headerBytes.write(b)
                    if (b.toByte() == delimiter[matched]) {
                        matched++
                        if (matched == 4) break
                    } else {
                        matched = if (b.toByte() == delimiter[0]) 1 else 0
                    }
                }
                val headerText = headerBytes.toString(StandardCharsets.UTF_8.name())
                val lines = headerText.split("\r\n")
                val requestLine = lines.firstOrNull().orEmpty().split(" ")
                if (requestLine.size < 2) return
                val method = requestLine[0].uppercase()
                val rawTarget = requestLine[1]
                val path = rawTarget.substringBefore("?")
                val query = rawTarget.substringAfter("?", "")

                var contentLength = 0
                for (line in lines.drop(1)) {
                    if (line.startsWith("Content-Length:", ignoreCase = true)) {
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                }
                val bodyText = if (contentLength > 0 && contentLength <= 8 * 1024 * 1024) {
                    val buf = ByteArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = input.read(buf, read, contentLength - read)
                        if (n <= 0) break
                        read += n
                    }
                    String(buf, 0, read, StandardCharsets.UTF_8)
                } else ""

                val out = s.getOutputStream()
                when {
                    method == "GET" && (path == "/" || path == "/index.html") -> {
                        writeResponse(out, 200, "text/html; charset=utf-8", UPLOAD_PAGE_HTML)
                    }
                    method == "GET" && path == "/api/channels" -> {
                        val q = parseQueryParam(query, "q")
                        val results = onSearchChannels(q).take(80)
                        writeResponse(out, 200, "application/json; charset=utf-8", GsonHolder.DEFAULT.toJson(results))
                    }
                    method == "POST" && path == "/api/play" -> {
                        val targetUrl = bodyText.trim()
                        val ok = targetUrl.isNotEmpty() && onPlayChannelUrl(targetUrl)
                        val json = if (ok) """{"ok":true,"msg":"电视正在切换频道..."}""" else """{"ok":false,"msg":"未找到该频道"}"""
                        writeResponse(out, if (ok) 200 else 404, "application/json; charset=utf-8", json)
                    }
                    method == "POST" && path == "/api/remote" -> {
                        val action = bodyText.trim().lowercase()
                        val ok = onRemoteAction(action)
                        val json = if (ok) """{"ok":true,"msg":"指令已发送"}""" else """{"ok":false,"msg":"不支持的遥控指令"}"""
                        writeResponse(out, if (ok) 200 else 400, "application/json; charset=utf-8", json)
                    }
                    method == "GET" && path == "/api/groups" -> {
                        writeResponse(out, 200, "application/json; charset=utf-8", GsonHolder.DEFAULT.toJson(onListGroups()))
                    }
                    method == "POST" && path == "/api/groups/toggle" -> {
                        val action = bodyText.substringBefore("|").trim()
                        val gName = bodyText.substringAfter("|", "").trim()
                        val ok = gName.isNotEmpty() && onToggleGroupAction(action, gName)
                        val json = if (ok) """{"ok":true,"msg":"分组设置已更新"}""" else """{"ok":false,"msg":"参数无效"}"""
                        writeResponse(out, if (ok) 200 else 400, "application/json; charset=utf-8", json)
                    }
                    method == "GET" && path == "/api/backup" -> {
                        writeResponse(out, 200, "application/json; charset=utf-8", onExportBackup())
                    }
                    method == "POST" && path == "/api/restore" -> {
                        val ok = onImportBackup(bodyText)
                        val json = if (ok) """{"ok":true,"msg":"配置已恢复，电视正在刷新..."}""" else """{"ok":false,"msg":"备份 JSON 格式无效"}"""
                        writeResponse(out, if (ok) 200 else 400, "application/json; charset=utf-8", json)
                    }
                    method == "GET" && path == "/api/sources" -> {
                        val state = onListSources()
                        writeResponse(out, 200, "application/json; charset=utf-8", GsonHolder.DEFAULT.toJson(state))
                    }
                    method == "POST" && path == "/api/sources/delete" -> {
                        val u = bodyText.trim()
                        if (u.isNotEmpty()) onDeleteSource(u)
                        writeResponse(out, 200, "application/json; charset=utf-8", """{"ok":true,"msg":"已删除该订阅源"}""")
                    }
                    method == "POST" && path == "/api/url" -> {
                        val url = bodyText.trim()
                        if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                            onUrlSubmitted(url)
                            writeResponse(out, 200, "application/json; charset=utf-8", """{"ok":true,"msg":"订阅链接已推送并保存，电视正在刷新..."}""")
                        } else {
                            writeResponse(out, 400, "application/json; charset=utf-8", """{"ok":false,"msg":"请输入以 http:// 或 https:// 开头的有效订阅地址"}""")
                        }
                    }
                    method == "POST" && path == "/api/m3u" -> {
                        val raw = bodyText.trim()
                        if (raw.contains("#EXTINF", ignoreCase = true) || raw.contains("http://", ignoreCase = true) || raw.contains("https://", ignoreCase = true)) {
                            onM3uContentSubmitted(raw)
                            writeResponse(out, 200, "application/json; charset=utf-8", """{"ok":true,"msg":"M3U 节目单已接收，电视端正在刷新..."}""")
                        } else {
                            writeResponse(out, 400, "application/json; charset=utf-8", """{"ok":false,"msg":"未识别到有效的 M3U 频道内容"}""")
                        }
                    }
                    method == "POST" && path == "/api/reset" -> {
                        onResetRequested()
                        writeResponse(out, 200, "application/json; charset=utf-8", """{"ok":true,"msg":"已恢复内置精选直播源"}""")
                    }
                    else -> {
                        writeResponse(out, 404, "text/plain; charset=utf-8", "Not Found")
                    }
                }
                out.flush()
            }
        }
    }

    private fun parseQueryParam(query: String, key: String): String {
        if (query.isBlank()) return ""
        for (pair in query.split("&")) {
            val k = pair.substringBefore("=")
            if (k == key) {
                return runCatching { URLDecoder.decode(pair.substringAfter("=", ""), "UTF-8") }.getOrDefault("")
            }
        }
        return ""
    }

    private fun writeResponse(out: java.io.OutputStream, code: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val statusText = when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            else -> "Not Found"
        }
        val header = "HTTP/1.1 $code $statusText\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(header.toByteArray(StandardCharsets.US_ASCII))
        out.write(bytes)
    }

    companion object {
        fun findLanIpv4(): String {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
                var fallback = "127.0.0.1"
                for (ni in interfaces) {
                    if (!ni.isUp || ni.isLoopback) continue
                    for (addr in ni.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                                return ip
                            }
                            fallback = ip
                        }
                    }
                }
                fallback
            }.getOrDefault("127.0.0.1")
        }

        private const val UPLOAD_PAGE_HTML = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>B视机 · 直播手机控制台</title>
<style>
*{box-sizing:border-box}
body{margin:0;padding:16px;background:#080C14;color:#F8FAFC;font-family:-apple-system,BlinkMacSystemFont,sans-serif}
.wrap{max-width:520px;margin:0 auto}
.card{background:#111827;border:1px solid #1E293B;border-radius:16px;padding:16px;margin-bottom:14px}
h1{font-size:19px;margin:0 0 6px;color:#38BDF8}
h2{font-size:15px;margin:0 0 10px;color:#E2E8F0}
p{margin:0 0 10px;color:#94A3B8;font-size:13px}
input[type=text]{width:100%;background:#0B1120;border:1px solid #334155;border-radius:10px;padding:11px;color:#fff;font-size:14px;margin-bottom:10px}
input[type=file]{width:100%;margin-bottom:10px;color:#CBD5E1}
button{padding:10px 12px;border:0;border-radius:10px;background:#0EA5E9;color:#fff;font-size:14px;font-weight:600;cursor:pointer}
button.full{width:100%}
button.sec{background:#1E293B;color:#CBD5E1}
button.danger{background:#7F1D1D;color:#FECACA;padding:6px 10px;font-size:12px}
.row{display:grid;grid-template-columns:repeat(4,1fr);gap:8px;margin-bottom:8px}
.list{max-height:260px;overflow-y:auto}
.item{display:flex;align-items:center;justify-content:space-between;padding:9px 10px;border-bottom:1px solid #1E293B;gap:8px}
.item:last-child{border-bottom:0}
.meta{font-size:12px;color:#94A3B8}
#status{margin-top:8px;font-size:13px;color:#38BDF8;min-height:18px;text-align:center}
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>B视机 · 直播手机控制台</h1>
    <p>同一 Wi-Fi 下直接搜台切台、遥控电视或管理多条 M3U 订阅源。</p>
    <div class="row">
      <button class="sec" onclick="cmd('up')">▲ 上一台</button>
      <button class="sec" onclick="cmd('down')">▼ 下一台</button>
      <button class="sec" onclick="cmd('recall')">↩ 上一频道</button>
      <button class="sec" onclick="cmd('fav')">★ 收藏</button>
    </div>
    <input id="q" type="text" placeholder="搜索频道（如 CCTV、卫视、电影、虎牙）..." oninput="searchCh()"/>
    <div id="chList" class="list"></div>
  </div>
  <div class="card">
    <h2>多订阅源管理 &amp; 本地上传</h2>
    <input id="url" type="text" placeholder="输入新的 M3U 订阅链接 https://..."/>
    <button class="full" onclick="sendUrl()">添加并切换至该订阅</button>
    <div id="srcList" class="list" style="margin-top:10px"></div>
    <div style="margin-top:12px">
      <input id="file" type="file" accept=".m3u,.m3u8,.txt"/>
      <button class="full sec" onclick="sendFile()">上传本地 .m3u 文件</button>
      <button class="full sec" style="margin-top:8px" onclick="resetSrc()">恢复内置精选源</button>
      <button class="full sec" style="margin-top:8px" onclick="downloadBackup()">导出配置备份 (JSON)</button>
      <input id="bakFile" type="file" accept=".json" style="margin-top:8px"/>
      <button class="full sec" onclick="restoreBackup()">导入配置恢复</button>
    </div>
    <div id="status"></div>
  </div>
</div>
<script>
const st = m => document.getElementById('status').textContent = m;
async function cmd(a){ const r=await fetch('/api/remote',{method:'POST',body:a}); const j=await r.json(); st(j.msg); }
async function searchCh(){
  const q=document.getElementById('q').value.trim();
  const r=await fetch('/api/channels?q='+encodeURIComponent(q));
  const arr=await r.json();
  const el=document.getElementById('chList');
  if(!arr.length){ el.innerHTML='<p style="text-align:center;margin:10px 0">无匹配频道</p>'; return; }
  el.innerHTML=arr.map(function(c){var n=String(c.num).padStart(3,'0');var u=c.url.replace(/'/g,"\\'");return '<div class="item"><div><div>'+n+' '+c.name+'</div><div class="meta">'+c.group+(c.favorite?' · ★':'')+'</div></div><button onclick="play(\''+u+'\')">播放</button></div>';}).join('');
}
async function play(u){ const r=await fetch('/api/play',{method:'POST',body:u}); const j=await r.json(); st(j.msg); }
async function loadSources(){
  const r=await fetch('/api/sources'); const d=await r.json();
  const el=document.getElementById('srcList');
  if(!d.sources||!d.sources.length){ el.innerHTML='<p class="meta">暂无已保存的自定义订阅源</p>'; return; }
  el.innerHTML=d.sources.map(function(s){var u=s.url.replace(/'/g,"\\'");var lbl=(s.url===d.activeUrl?'使用中':'切换');return '<div class="item"><div style="min-width:0;flex:1"><div style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">'+s.name+'</div><div class="meta" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">'+s.url+'</div></div><button onclick="useSrc(\''+u+'\')">'+lbl+'</button><button class="danger" onclick="delSrc(\''+u+'\')">删</button></div>';}).join('');
}
async function useSrc(u){ const r=await fetch('/api/url',{method:'POST',body:u}); const j=await r.json(); st(j.msg); loadSources(); }
async function delSrc(u){ const r=await fetch('/api/sources/delete',{method:'POST',body:u}); const j=await r.json(); st(j.msg); loadSources(); }
async function sendUrl(){ const u=document.getElementById('url').value.trim(); if(!u){st('请先输入订阅链接');return;} await useSrc(u); document.getElementById('url').value=''; }
async function sendFile(){ const f=document.getElementById('file').files[0]; if(!f){st('请先选择文件');return;} const t=await f.text(); const r=await fetch('/api/m3u',{method:'POST',body:t}); const j=await r.json(); st(j.msg); }
async function resetSrc(){ const r=await fetch('/api/reset',{method:'POST'}); const j=await r.json(); st(j.msg); loadSources(); }
async function downloadBackup(){ const r=await fetch('/api/backup'); const t=await r.text(); const a=document.createElement('a'); a.href=URL.createObjectURL(new Blob([t],{type:'application/json'})); a.download='btelly-live-backup.json'; a.click(); st('已导出配置文件'); }
async function restoreBackup(){ const f=document.getElementById('bakFile').files[0]; if(!f){st('请先选择备份 JSON 文件');return;} const t=await f.text(); const r=await fetch('/api/restore',{method:'POST',body:t}); const j=await r.json(); st(j.msg); loadSources(); }
searchCh(); loadSources();
</script>
</body>
</html>"""
    }
}
