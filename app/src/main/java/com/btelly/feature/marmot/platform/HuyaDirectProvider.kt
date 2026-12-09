// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.platform

import android.content.Context
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * 虎牙直播官方直连提供者（v4.0.17）：
 * - 直接请求虎牙公开分类接口实时拉取正在开播的「一起看」（动漫/电影/剧集 24 小时轮播）、「二次元」、「热门」房间
 * - 通过官方 WUP `getCdnTokenInfoEx` 获取 PC 客户端长连接令牌（`ctype=huya_pc_exe` + `rotl64(uid)` + `HYSDK` UA + `codec=264`），
 *   彻底规避小程序 `tars_mp` 匿名流每 ~120 秒被 CDN 主动断流的问题，同时保留多 CDN FLV/HLS 兜底
 */
object HuyaDirectProvider : LivePlatformProvider {

    private const val TAG = "HuyaDirectProvider"
    private const val URL_SCHEME = "huya://"
    private val HUYA_WEB_OR_PROXY_REGEX = Regex("""(?:/huya/|huya\.com/)(\d+)(?:[/?#]|$)""", RegexOption.IGNORE_CASE)
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    internal const val HYSDK_USER_AGENT =
        "HYSDK(Windows, 30000002)_APP(pc_exe&7060000&official)_SDK(trans&2.32.3.5646)"
    private const val HUYA_PC_EXE_UA = "pc_exe&7060000&official"
    private const val WUP_ENDPOINT = "https://wup.huya.com"
    private const val CACHE_TTL_MS = 3L * 60L * 1000L

    private data class CategorySpec(
        val tag: String,
        val displayName: String,
        val gameId: String?,
        val limit: Int
    )

    private val CATEGORIES = listOf(
        CategorySpec("platform_huya_together", "虎牙·一起看", "2135", 60),
        CategorySpec("platform_huya_acg", "虎牙·二次元", "2633", 40),
        CategorySpec("platform_huya_hot", "虎牙·热门", null, 40)
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Volatile
    private var cachedGroups: List<Live> = emptyList()

    @Volatile
    private var cachedAtMs: Long = 0L

    override val id: String = "huya"
    override val displayName: String = "虎牙官方直连"

    override fun supportsUrl(url: String): Boolean = extractRoomId(url) != null

    fun extractRoomId(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.startsWith(URL_SCHEME, ignoreCase = true)) {
            val rid = trimmed.substring(URL_SCHEME.length).trim().substringBefore('?').substringBefore('/')
            return rid.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
        }
        val match = HUYA_WEB_OR_PROXY_REGEX.find(trimmed) ?: return null
        return match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
    }

    override fun loadGroups(context: Context, forceRefresh: Boolean): List<Live> {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedGroups.isNotEmpty() && now - cachedAtMs < CACHE_TTL_MS) {
            return cachedGroups
        }
        val result = mutableListOf<Live>()
        for (cat in CATEGORIES) {
            val apiUrl = buildString {
                append("https://www.huya.com/cache.php?m=LiveList&do=getLiveListByPage&tagAll=0&page=1")
                if (!cat.gameId.isNullOrBlank()) {
                    append("&gameId=").append(cat.gameId)
                }
            }
            val body = fetchText(apiUrl) ?: continue
            val vods = parseLiveList(body, cat.limit)
            if (vods.isNotEmpty()) {
                result.add(Live(tag = cat.tag, name = cat.displayName, vods = vods.toMutableList()))
                AppLog.i(TAG, "虎牙直连 [${cat.displayName}] 拉取成功: ${vods.size} 个正在开播房间")
            }
        }
        if (result.isNotEmpty()) {
            cachedGroups = result
            cachedAtMs = now
        }
        return if (result.isNotEmpty()) result else cachedGroups
    }

    override fun resolveStream(url: String): ResolvedStream? {
        val roomId = extractRoomId(url) ?: return null
        val apiUrl = "https://mp.huya.com/cache.php?m=Live&do=profileRoom&roomid=$roomId"
        val body = fetchText(apiUrl) ?: return null
        val urls = parseProfileRoomStreams(
            jsonText = body,
            wupTokenProvider = { streamName -> fetchWupFlvToken(streamName) }
        )
        if (urls.isEmpty()) return null
        return ResolvedStream(
            urls = urls,
            referer = "https://m.huya.com/",
            origin = "https://m.huya.com/",
            userAgent = HYSDK_USER_AGENT
        )
    }

    private fun JsonObject.str(key: String, default: String = ""): String {
        val el = get(key) ?: return default
        if (el.isJsonNull) return default
        return runCatching { el.asString }.getOrDefault(default)
    }

    private fun JsonObject.obj(key: String): JsonObject? {
        val el = get(key) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    internal fun parseLiveList(jsonText: String, limit: Int = 60): List<Vod> {
        return runCatching {
            val root = JsonParser.parseString(jsonText).asJsonObject
            val datasEl = root.obj("data")?.get("datas") ?: return emptyList()
            if (!datasEl.isJsonArray) return emptyList()
            val datas = datasEl.asJsonArray
            val seen = HashSet<String>()
            val out = mutableListOf<Vod>()
            for (i in 0 until datas.size()) {
                if (out.size >= limit) break
                val el = datas.get(i)
                if (!el.isJsonObject) continue
                val item = el.asJsonObject
                val roomId = item.str("profileRoom").trim()
                if (roomId.isBlank() || !roomId.all(Char::isDigit) || !seen.add(roomId)) continue
                val intro = item.str("introduction").trim()
                val roomName = item.str("roomName").trim()
                val nick = item.str("nick").trim()
                val title = when {
                    intro.isNotBlank() -> intro
                    roomName.isNotBlank() -> roomName
                    nick.isNotBlank() -> nick
                    else -> "虎牙 $roomId"
                }.replace(Regex("\\s+"), " ").take(28)
                out.add(
                    Vod(name = title, url = "$URL_SCHEME$roomId").apply {
                        isDirectStream = true
                    }
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    internal fun parseProfileRoomStreams(
        jsonText: String,
        nowMs: Long = System.currentTimeMillis(),
        uidOverride: Long? = null,
        wupTokenProvider: ((String) -> String?)? = null
    ): List<String> {
        return runCatching {
            val root = JsonParser.parseString(jsonText).asJsonObject
            val data = root.obj("data") ?: return emptyList()
            val liveStatus = data.str("liveStatus")
            if (liveStatus.isNotBlank() && !liveStatus.equals("ON", ignoreCase = true)) {
                return emptyList()
            }
            val baseEl = data.obj("stream")?.get("baseSteamInfoList") ?: return emptyList()
            if (!baseEl.isJsonArray) return emptyList()
            val baseList = baseEl.asJsonArray

            val presenterUid = uidOverride
                ?: data.obj("profileInfo")?.str("uid")?.trim()?.toLongOrNull()
                ?: Random.nextLong(1460000000000L, 1469999999999L)

            val flvUrls = mutableListOf<String>()
            val hlsUrls = mutableListOf<String>()
            val wupTokenCache = HashMap<String, String?>()

            for (i in 0 until baseList.size()) {
                val el = baseList.get(i)
                if (!el.isJsonObject) continue
                val info = el.asJsonObject
                val streamName = info.str("sStreamName").trim()
                if (streamName.isBlank()) continue

                val flvBase = info.str("sFlvUrl").trim().replace("http://", "https://")
                val flvSuffix = info.str("sFlvUrlSuffix", "flv").trim().ifBlank { "flv" }
                val fallbackFlvAnti = info.str("sFlvAntiCode").trim()
                val wupAnti = if (wupTokenProvider != null) {
                    wupTokenCache.getOrPut(streamName) {
                        runCatching { wupTokenProvider(streamName) }.getOrNull()
                    }
                } else {
                    null
                }
                val effectiveFlvAnti = wupAnti?.takeIf { it.isNotBlank() } ?: fallbackFlvAnti
                if (flvBase.isNotBlank() && effectiveFlvAnti.isNotBlank()) {
                    val signed = buildAntiCode(streamName, effectiveFlvAnti, presenterUid, nowMs)
                    if (!signed.isNullOrBlank()) {
                        flvUrls.add("$flvBase/$streamName.$flvSuffix?$signed&codec=264")
                    }
                }

                val hlsBase = info.str("sHlsUrl").trim().replace("http://", "https://")
                val hlsSuffix = info.str("sHlsUrlSuffix", "m3u8").trim().ifBlank { "m3u8" }
                val hlsAnti = info.str("sHlsAntiCode").trim()
                if (hlsBase.isNotBlank() && hlsAnti.isNotBlank()) {
                    val signed = buildAntiCode(streamName, hlsAnti, presenterUid, nowMs)
                    if (!signed.isNullOrBlank()) {
                        hlsUrls.add("$hlsBase/$streamName.$hlsSuffix?$signed&codec=264")
                    }
                }
            }
            (flvUrls + hlsUrls).distinct()
        }.getOrDefault(emptyList())
    }

    internal fun rotl64(uid: Long): Long {
        val low = uid and 0xFFFFFFFFL
        val rotatedLow = ((low shl 8) or (low ushr 24)) and 0xFFFFFFFFL
        val high = uid and 0xFFFFFFFFL.inv()
        return high or rotatedLow
    }

    internal fun buildAntiCode(
        streamName: String,
        rawAntiCode: String,
        uid: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        return runCatching {
            val params = parseQueryParams(rawAntiCode)
            val fmEncoded = params["fm"] ?: return null
            val ctype = params["ctype"].orEmpty().ifBlank { "huya_pc_exe" }
            val fs = params["fs"].orEmpty().ifBlank { "gctex" }
            val platformId = params["t"].orEmpty().toIntOrNull() ?: 100
            val isWap = platformId == 103

            val fmRaw = URLDecoder.decode(fmEncoded, "UTF-8")
            val fmDecoded = decodeBase64Utf8(fmRaw)
            val secretPrefix = fmDecoded.substringBefore('_')
            if (secretPrefix.isBlank()) return null

            val seqid = (uid + nowMs).toString()
            val wsTime = params["wsTime"].orEmpty().ifBlank {
                ((nowMs / 1000L) + 21600L).toString(16)
            }
            val convertUid = rotl64(uid)
            val calcUid = if (isWap) uid else convertUid
            val secretHash = md5Hex("$seqid|$ctype|$platformId")
            val wsSecret = md5Hex("${secretPrefix}_${calcUid}_${streamName}_${secretHash}_${wsTime}")

            val out = mutableListOf(
                "wsSecret" to wsSecret,
                "wsTime" to wsTime,
                "seqid" to seqid,
                "ctype" to ctype,
                "ver" to "1",
                "fs" to fs,
                "fm" to fmRaw,
                "t" to platformId.toString()
            )
            if (isWap) {
                out.add("uid" to uid.toString())
            } else {
                out.add("u" to convertUid.toString())
            }
            out.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            }
        }.getOrNull()
    }

    internal fun fetchWupFlvToken(streamName: String): String? {
        return runCatching {
            val payload = encodeGetCdnTokenExPacket(streamName)
            val req = Request.Builder()
                .url(WUP_ENDPOINT)
                .header("Origin", "https://m.huya.com/")
                .header("Referer", "https://m.huya.com/")
                .header("User-Agent", HYSDK_USER_AGENT)
                .post(payload.toRequestBody("application/octet-stream".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                extractWupFlvToken(bytes)
            }
        }.onFailure {
            AppLog.w(TAG, "虎牙 WUP 令牌获取失败，回退常规签名: ${it.message}")
        }.getOrNull()
    }

    internal fun encodeGetCdnTokenExPacket(streamName: String): ByteArray {
        val userId = ByteArrayOutputStream().apply {
            tarsWriteInt(0, 0L)
            tarsWriteString(1, "")
            tarsWriteString(2, "")
            tarsWriteString(3, HUYA_PC_EXE_UA)
            tarsWriteString(4, "")
            tarsWriteInt(5, 0L)
            tarsWriteString(6, "")
            tarsWriteString(7, "")
        }.toByteArray()

        val reqStruct = ByteArrayOutputStream().apply {
            tarsWriteString(0, "")
            tarsWriteString(1, streamName)
            tarsWriteInt(2, 0L)
            tarsWriteStruct(3, userId)
            tarsWriteInt(4, 66L)
        }.toByteArray()

        val wrappedReq = ByteArrayOutputStream().apply {
            tarsWriteStruct(0, reqStruct)
        }.toByteArray()

        val sBuffer = ByteArrayOutputStream().apply {
            tarsWriteMapStringBytes(0, mapOf("tReq" to wrappedReq))
        }.toByteArray()

        val pkt = ByteArrayOutputStream().apply {
            tarsWriteInt(1, 3L)
            tarsWriteInt(2, 0L)
            tarsWriteInt(3, 0L)
            tarsWriteInt(4, 1L)
            tarsWriteString(5, "liveui")
            tarsWriteString(6, "getCdnTokenInfoEx")
            tarsWriteBytes(7, sBuffer)
            tarsWriteInt(8, 0L)
            tarsWriteMapStringBytes(9, emptyMap())
            tarsWriteMapStringBytes(10, emptyMap())
        }.toByteArray()

        val totalLen = pkt.size + 4
        return ByteArrayOutputStream(totalLen).apply {
            write((totalLen ushr 24) and 0xFF)
            write((totalLen ushr 16) and 0xFF)
            write((totalLen ushr 8) and 0xFF)
            write(totalLen and 0xFF)
            write(pkt)
        }.toByteArray()
    }

    internal fun extractWupFlvToken(responseBytes: ByteArray): String? {
        val marker = "wsSecret=".toByteArray(Charsets.US_ASCII)
        var start = -1
        outer@ for (i in 0..(responseBytes.size - marker.size)) {
            for (j in marker.indices) {
                if (responseBytes[i + j] != marker[j]) continue@outer
            }
            start = i
            break
        }
        if (start < 0) return null
        val sb = StringBuilder()
        for (i in start until responseBytes.size) {
            val b = responseBytes[i].toInt() and 0xFF
            val c = b.toChar()
            if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "%&=_-.+") {
                sb.append(c)
            } else {
                break
            }
        }
        val token = sb.toString()
        return token.takeIf { it.contains("fm=") && it.contains("wsSecret=") }
    }

    private fun ByteArrayOutputStream.tarsWriteHead(tag: Int, type: Int) {
        if (tag < 15) {
            write((tag shl 4) or (type and 0x0F))
        } else {
            write(0xF0 or (type and 0x0F))
            write(tag and 0xFF)
        }
    }

    private fun ByteArrayOutputStream.tarsWriteInt(tag: Int, value: Long) {
        when {
            value == 0L -> tarsWriteHead(tag, 12)
            value in Byte.MIN_VALUE..Byte.MAX_VALUE -> {
                tarsWriteHead(tag, 0)
                write(value.toInt() and 0xFF)
            }
            value in Short.MIN_VALUE..Short.MAX_VALUE -> {
                tarsWriteHead(tag, 1)
                write(((value.toInt() ushr 8) and 0xFF))
                write(value.toInt() and 0xFF)
            }
            value in Int.MIN_VALUE..Int.MAX_VALUE -> {
                tarsWriteHead(tag, 2)
                val v = value.toInt()
                write((v ushr 24) and 0xFF)
                write((v ushr 16) and 0xFF)
                write((v ushr 8) and 0xFF)
                write(v and 0xFF)
            }
            else -> {
                tarsWriteHead(tag, 3)
                for (shift in 56 downTo 0 step 8) {
                    write(((value ushr shift) and 0xFFL).toInt())
                }
            }
        }
    }

    private fun ByteArrayOutputStream.tarsWriteString(tag: Int, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        if (bytes.size <= 255) {
            tarsWriteHead(tag, 6)
            write(bytes.size)
        } else {
            tarsWriteHead(tag, 7)
            val len = bytes.size
            write((len ushr 24) and 0xFF)
            write((len ushr 16) and 0xFF)
            write((len ushr 8) and 0xFF)
            write(len and 0xFF)
        }
        write(bytes)
    }

    private fun ByteArrayOutputStream.tarsWriteBytes(tag: Int, bytes: ByteArray) {
        tarsWriteHead(tag, 13)
        tarsWriteHead(0, 0)
        tarsWriteInt(0, bytes.size.toLong())
        write(bytes)
    }

    private fun ByteArrayOutputStream.tarsWriteStruct(tag: Int, body: ByteArray) {
        tarsWriteHead(tag, 10)
        write(body)
        tarsWriteHead(0, 11)
    }

    private fun ByteArrayOutputStream.tarsWriteMapStringBytes(tag: Int, map: Map<String, ByteArray>) {
        tarsWriteHead(tag, 8)
        tarsWriteInt(0, map.size.toLong())
        for ((k, v) in map) {
            tarsWriteString(0, k)
            tarsWriteBytes(1, v)
        }
    }

    private fun decodeBase64Utf8(input: String): String {
        val table = IntArray(128) { -1 }
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        for (i in chars.indices) table[chars[i].code] = i
        val out = ByteArrayOutputStream()
        var buf = 0
        var bits = 0
        for (ch in input) {
            if (ch == '=') break
            val code = ch.code
            val v = when {
                code < 128 && table[code] >= 0 -> table[code]
                ch == '-' -> 62
                ch == '_' -> 63
                else -> continue
            }
            buf = (buf shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buf ushr bits) and 0xFF)
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            if (idx > 0) {
                map[pair.substring(0, idx)] = pair.substring(idx + 1)
            }
        }
        return map
    }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun fetchText(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Referer", "https://www.huya.com/")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        }.getOrNull()
    }
}
