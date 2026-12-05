// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.platform

import android.content.Context
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * 虎牙直播官方直连提供者（v4.0.15）：
 * - 直接请求虎牙公开分类接口实时拉取正在开播的「一起看」（动漫/电影/剧集 24 小时轮播）、「二次元」、「热门」房间
 * - 点播时按需实时签发官方 AL/TX/HS 多 CDN 的 HLS/FLV 播放地址，不依赖任何第三方 M3U 反代
 */
object HuyaDirectProvider : LivePlatformProvider {

    private const val TAG = "HuyaDirectProvider"
    private const val URL_SCHEME = "huya://"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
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

    override fun supportsUrl(url: String): Boolean = url.startsWith(URL_SCHEME, ignoreCase = true)

    fun extractRoomId(url: String): String? {
        if (!supportsUrl(url)) return null
        val rid = url.substring(URL_SCHEME.length).trim().substringBefore('?').substringBefore('/')
        return rid.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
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
        val urls = parseProfileRoomStreams(body)
        if (urls.isEmpty()) return null
        return ResolvedStream(
            urls = urls,
            referer = "https://www.huya.com/$roomId",
            origin = "https://www.huya.com"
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
        uidOverride: Long? = null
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

            val hlsUrls = mutableListOf<String>()
            val flvUrls = mutableListOf<String>()
            val uid = uidOverride ?: Random.nextLong(1460000000000L, 1469999999999L)

            for (i in 0 until baseList.size()) {
                val el = baseList.get(i)
                if (!el.isJsonObject) continue
                val info = el.asJsonObject
                val streamName = info.str("sStreamName").trim()
                if (streamName.isBlank()) continue

                val hlsBase = info.str("sHlsUrl").trim().replace("http://", "https://")
                val hlsSuffix = info.str("sHlsUrlSuffix", "m3u8").trim().ifBlank { "m3u8" }
                val hlsAnti = info.str("sHlsAntiCode").trim()
                if (hlsBase.isNotBlank() && hlsAnti.isNotBlank()) {
                    val signed = buildAntiCode(streamName, hlsAnti, uid, nowMs)
                    if (!signed.isNullOrBlank()) {
                        hlsUrls.add("$hlsBase/$streamName.$hlsSuffix?$signed")
                    }
                }

                val flvBase = info.str("sFlvUrl").trim().replace("http://", "https://")
                val flvSuffix = info.str("sFlvUrlSuffix", "flv").trim().ifBlank { "flv" }
                val flvAnti = info.str("sFlvAntiCode").trim()
                if (flvBase.isNotBlank() && flvAnti.isNotBlank()) {
                    val signed = buildAntiCode(streamName, flvAnti, uid, nowMs)
                    if (!signed.isNullOrBlank()) {
                        flvUrls.add("$flvBase/$streamName.$flvSuffix?$signed")
                    }
                }
            }
            (hlsUrls + flvUrls).distinct()
        }.getOrDefault(emptyList())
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
            val ctype = params["ctype"].orEmpty().ifBlank { "huya_live" }
            val fs = params["fs"].orEmpty().ifBlank { "bgct" }
            val t = params["t"].orEmpty().ifBlank { "100" }

            val fmRaw = URLDecoder.decode(fmEncoded, "UTF-8")
            val fmDecoded = decodeBase64Utf8(fmRaw)
            val secretPrefix = fmDecoded.substringBefore('_')
            if (secretPrefix.isBlank()) return null

            val seqid = (uid + nowMs).toString()
            val wsTime = ((nowMs / 1000L) + 21600L).toString(16)
            val secretHash = md5Hex("$seqid|$ctype|$t")
            val wsSecret = md5Hex("${secretPrefix}_${uid}_${streamName}_${secretHash}_${wsTime}")

            listOf(
                "wsSecret" to wsSecret,
                "wsTime" to wsTime,
                "seqid" to seqid,
                "ctype" to ctype,
                "ver" to "1",
                "fs" to fs,
                "t" to t,
                "u" to uid.toString(),
                "ratio" to "0"
            ).joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            }
        }.getOrNull()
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
                .header("User-Agent", USER_AGENT)
                .header("Referer", "https://www.huya.com/")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        }.getOrNull()
    }
}
