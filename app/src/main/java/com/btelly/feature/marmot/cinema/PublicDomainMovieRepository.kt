// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.cinema

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * 「视界影院」官方免费与公版经典点播片库（v1.6.1）。
 *
 * - 国内直连优先：接入央视网（CNTV / CCTV）官方公开免费片库（纪录片、经典剧集、动画、搜索），
 *   通过 `vdn.apps.cntv.cn` 解析国内 CDN 高清 HLS（`.m3u8`），免登录、国内宽带秒播。
 * - 海外公版经典：保留 Internet Archive (`archive.org`) 官方公版电影片库（需可访问海外网络）。
 */
object PublicDomainMovieRepository {

    const val SOURCE_CNTV_GUID = "cntv_guid"
    const val SOURCE_CNTV_ALBUM = "cntv_album"
    const val SOURCE_CNTV_PAGE = "cntv_page"
    const val SOURCE_ARCHIVE = "archive"

    data class ClassicMovie(
        val identifier: String,
        val title: String,
        val year: String = "",
        val description: String = "",
        val runtime: String = "",
        val downloads: Long = 0L,
        val directMp4Url: String? = null,
        val sourceType: String = SOURCE_ARCHIVE,
        val pageUrl: String = ""
    )

    enum class CinemaCategory(val id: String, val label: String) {
        CN_CURATED("cn_curated", "国内精选"),
        CN_DRAMA("cn_drama", "央视热剧"),
        CN_DOC("cn_doc", "纪录片库"),
        CN_ANIM("cn_anim", "经典动画"),
        CN_MOVIE("cn_movie", "影视专题"),
        OVERSEAS_CURATED("overseas_curated", "海外公版")
    }

    /** 实测可播的 10 部央视网国内直连经典纪录片与名著剧集（0ms 秒开列表，免翻墙）。 */
    val CNTV_CURATED_CLASSICS: List<ClassicMovie> = listOf(
        ClassicMovie(
            identifier = "611dfd08172c4e3082289d6d33db4df4",
            title = "《航拍中国第一季》新疆",
            year = "纪录片",
            runtime = "49:59",
            description = "央视网官方高清纪录片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "ad1188bb9322445594882ec85b7f86a9",
            title = "《舌尖上的中国》第一集 自然的馈赠",
            year = "纪录片",
            runtime = "49:56",
            description = "央视网官方经典美食纪录片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "4a00ba020d5b49b1ad4dac242b1cdb85",
            title = "《河西走廊之嘉峪关》第一集 边关",
            year = "历史纪录片",
            runtime = "49:28",
            description = "央视网官方历史人文纪录片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "16771bf2daeb4ac5a91e4dba6b037335",
            title = "《大国重器（第二季）》第一集 构筑基石",
            year = "科技纪录片",
            runtime = "49:59",
            description = "央视网官方工业科技纪录片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "22d222b3d9364f5983ca3434e8b61d6e",
            title = "《如果国宝会说话 第四季》第1集",
            year = "文博纪录片",
            runtime = "24:39",
            description = "央视网官方文物纪录片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "ad5c82c4c5624e70aecff9bccc3def95",
            title = "老版《三国演义》第1集 桃园三结义",
            year = "经典名著",
            runtime = "43:25",
            description = "央视经典四大名著电视剧 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "20ebbf9f9ded46ad4c7bcb8745e82bd8",
            title = "《红楼梦》第1集 林黛玉别父进京都",
            year = "经典名著",
            runtime = "45:00",
            description = "央视经典四大名著电视剧 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "5a5fbd00faf44a10116b31b5a0f769e5",
            title = "《水浒传》第38集 招安",
            year = "经典名著",
            runtime = "46:57",
            description = "央视经典四大名著电视剧 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "3aa1a62da5e14adeabf1c997d30dd6ff",
            title = "《中国医生 急诊24小时 第一季》第1集",
            year = "医疗纪录片",
            runtime = "49:25",
            description = "央视网官方纪实片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        ),
        ClassicMovie(
            identifier = "75ff6bb46eea4ca98e6a18d5ca8c0348",
            title = "《老兵你好》英雄壮歌 第一集 亮剑冰雪长津湖",
            year = "历史纪实",
            runtime = "53:40",
            description = "央视网官方纪实片 · 国内 CDN 秒播",
            sourceType = SOURCE_CNTV_GUID
        )
    )

    /** 13 部海外公版经典电影（Internet Archive，需网络可访问 archive.org）。 */
    val CURATED_CLASSICS: List<ClassicMovie> = listOf(
        ClassicMovie("TheGeneral720p", "将军号 The General (720p)", "1926", "巴斯特·基顿默片动作喜剧巅峰"),
        ClassicMovie("charlie_chaplin_film_fest", "卓别林经典喜剧合集 Charlie Chaplin Festival", "1938", "查理·卓别林公版经典短片合集"),
        ClassicMovie("his_girl_friday", "女友礼拜五 His Girl Friday", "1940", "加里·格兰特经典神经喜剧"),
        ClassicMovie("sherlock_holmes_secret_weapon", "福尔摩斯与秘密武器 Sherlock Holmes", "1942", "巴兹尔·拉斯伯恩经典推理电影"),
        ClassicMovie("Charade1963", "谜中谜 Charade（奥黛丽·赫本）", "1963", "奥黛丽·赫本与加里·格兰特悬疑浪漫经典"),
        ClassicMovie("night_of_the_living_dead", "活死人之夜 Night of the Living Dead (1080p)", "1968", "乔治·罗梅罗影史里程碑公版电影"),
        ClassicMovie("house_on_haunted_hill_ipod", "猛鬼屋 House on Haunted Hill", "1959", "文森特·普莱斯经典悬疑惊悚片"),
        ClassicMovie("CarnivalofSouls", "灵魂狂欢节 Carnival of Souls", "1962", "独立悬疑心理经典"),
        ClassicMovie("Plan_9_from_Outer_Space_1959", "外太空九号计划 Plan 9 from Outer Space", "1959", "经典复古科幻 Cult 电影"),
        ClassicMovie("Nosferatu1922", "诺斯费拉图 Nosferatu", "1922", "德国表现主义影史经典"),
        ClassicMovie("ThePhantomOfTheOpera1925", "歌剧魅影 The Phantom of the Opera", "1925", "朗·钱尼经典默片"),
        ClassicMovie("TheCabinetOfDrCaligari1920", "卡里加里博士的小屋 Dr. Caligari", "1920", "表现主义悬疑开山之作"),
        ClassicMovie("Metropolis1927", "大都会 Metropolis", "1927", "弗里茨·朗科幻影史殿堂级经典")
    )

    private val ADULT_BLOCK_WORDS = listOf(
        "xxx", "porn", "erotic", "nudist", "nude", "playboy", "sex", "stripper", "adult", "hentai", "18+"
    )

    private val GUID_REGEX = Regex("""guid\s*=\s*["']([0-9a-fA-F]{32})["']""")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun isFamilySafe(title: String, desc: String): Boolean {
        val text = "${title.lowercase()} ${desc.lowercase()}"
        return ADULT_BLOCK_WORDS.none { text.contains(it) }
    }

    fun formatDurationSeconds(sec: Long): String {
        if (sec <= 0L) return ""
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return if (h > 0L) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }

    fun fetchCategoryMoviesSync(category: CinemaCategory, searchKeyword: String = ""): List<ClassicMovie> {
        if (searchKeyword.isNotBlank()) return searchMoviesSync(searchKeyword)
        return fetchCategorySync(category.id)
    }

    /** 按分类加载影片列表（国内分类直连央视网官方接口，海外分类返回公版经典）。 */
    fun fetchCategorySync(categoryId: String, page: Int = 1, rows: Int = 24): List<ClassicMovie> {
        return when (categoryId) {
            "cn_curated" -> CNTV_CURATED_CLASSICS
            "overseas_curated" -> CURATED_CLASSICS
            "cn_drama" -> fetchCntvAlbumsSync("CHAL1460955853485115", "电视剧", page, rows)
            "cn_anim" -> fetchCntvAlbumsSync("CHAL1460955899450127", "动画片", page, rows)
            "cn_doc" -> searchCntvVideosSync("纪录片 第一集", page, rows)
            "cn_movie" -> searchCntvVideosSync("经典电影 完整版", page, rows)
            else -> CNTV_CURATED_CLASSICS
        }
    }

    /** 在线搜索（优先搜索央视网国内直连片库，保证国内宽带可播）。 */
    fun searchMoviesSync(keyword: String, rows: Int = 24): List<ClassicMovie> {
        val clean = keyword.trim()
        if (clean.isEmpty()) return CNTV_CURATED_CLASSICS
        val cntv = searchCntvVideosSync(clean, 1, rows)
        if (cntv.isNotEmpty()) return cntv
        val safeKw = clean.replace("\"", " ")
        val query = "collection:(feature_films OR classic_tv OR animationandcartoons) AND mediatype:movies AND (title:($safeKw) OR description:($safeKw))"
        return fetchArchiveSearchSync(query, 1, rows)
    }

    /** 拉取央视网官方专辑列表（电视剧 / 动画片等）。 */
    fun fetchCntvAlbumsSync(channelId: String, fc: String, page: Int = 1, rows: Int = 24): List<ClassicMovie> {
        val encodedFc = URLEncoder.encode(fc, "UTF-8")
        val url = "https://api.cntv.cn/list/getVideoAlbumList?channelid=$channelId&fc=$encodedFc&p=$page&n=$rows&serviceId=tvcctv&t=json"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseCntvAlbumsJson(resp.body?.string().orEmpty(), fc)
            }
        }.getOrDefault(emptyList())
    }

    fun parseCntvAlbumsJson(rawJson: String, categoryLabel: String): List<ClassicMovie> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val data = JSONObject(rawJson).optJSONObject("data") ?: return emptyList()
            val arr = data.optJSONArray("list") ?: return emptyList()
            val out = mutableListOf<ClassicMovie>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isEmpty() || title.isEmpty()) continue
                val brief = obj.optString("brief").trim()
                val year = obj.optString("year").trim().ifBlank { categoryLabel }
                out.add(
                    ClassicMovie(
                        identifier = id,
                        title = title,
                        year = year,
                        description = brief,
                        sourceType = SOURCE_CNTV_ALBUM
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /** 拉取央视网某个剧集/动画专辑下的分集列表（每集自带可直接播放的 guid）。 */
    fun fetchCntvAlbumEpisodesSync(albumId: String, page: Int = 1, rows: Int = 40): List<ClassicMovie> {
        val url = "https://api.cntv.cn/NewVideo/getVideoListByAlbumIdNew?id=$albumId&serviceId=tvcctv&p=$page&n=$rows&mode=0&pub=1"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseCntvEpisodesJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    fun parseCntvEpisodesJson(rawJson: String): List<ClassicMovie> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val data = JSONObject(rawJson).optJSONObject("data") ?: return emptyList()
            val arr = data.optJSONArray("list") ?: return emptyList()
            val out = mutableListOf<ClassicMovie>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val guid = obj.optString("guid").trim()
                val title = obj.optString("title").trim()
                if (guid.isEmpty() || title.isEmpty()) continue
                val len = obj.optString("length").trim()
                out.add(
                    ClassicMovie(
                        identifier = guid,
                        title = title,
                        year = "央视网",
                        runtime = len,
                        description = obj.optString("brief").trim(),
                        sourceType = SOURCE_CNTV_GUID
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /** 搜索央视网官方视频库（纪录片、经典电影、剧集、戏曲等）。 */
    fun searchCntvVideosSync(keyword: String, page: Int = 1, rows: Int = 20): List<ClassicMovie> {
        val encoded = URLEncoder.encode(keyword.trim(), "UTF-8")
        val url = "https://search.cctv.com/ifsearch.php?page=$page&pageSize=$rows&qtext=$encoded&type=video&sort=relevance"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseCntvSearchJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    fun parseCntvSearchJson(rawJson: String): List<ClassicMovie> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONObject(rawJson).optJSONArray("list") ?: return emptyList()
            val out = mutableListOf<ClassicMovie>()
            val seen = HashSet<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawTitle = obj.optString("all_title").ifBlank { obj.optString("title") }
                    .replace(Regex("<[^>]+>"), "").trim()
                val pageUrl = obj.optString("urllink").trim()
                if (rawTitle.isEmpty() || !pageUrl.startsWith("http") || !seen.add(pageUrl)) continue
                val durSec = obj.optString("durations").trim().toLongOrNull() ?: 0L
                val channel = obj.optString("channel").trim().ifBlank { "央视网" }
                out.add(
                    ClassicMovie(
                        identifier = "cntv_${obj.optString("id").ifBlank { i.toString() }}",
                        title = rawTitle,
                        year = channel,
                        runtime = formatDurationSeconds(durSec),
                        sourceType = SOURCE_CNTV_PAGE,
                        pageUrl = pageUrl
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /** 从央视网视频详情页 HTML 中提取 32 位十六进制 guid。 */
    fun extractCntvGuidFromHtml(html: String): String? {
        return GUID_REGEX.find(html)?.groupValues?.getOrNull(1)
    }

    /** 通过央视网官方 `vdn.apps.cntv.cn` 接口解析可直连的高清 HLS 地址。 */
    fun resolveCntvHlsByGuidSync(guid: String): String? {
        val clean = guid.trim()
        if (clean.isEmpty()) return null
        val url = "https://vdn.apps.cntv.cn/api/getHttpVideoInfo.do?pid=$clean"
        val resolved = runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                parseCntvVideoInfoHls(resp.body?.string().orEmpty())
            }
        }.getOrNull()
        return resolved ?: "https://dh5.cntv.cdn20.com/asp/h5e/hls/main/0303000a/3/default/$clean/main.m3u8"
    }

    fun parseCntvVideoInfoHls(rawJson: String): String? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val h5e = obj.optJSONObject("manifest")?.optString("hls_h5e_url").orEmpty().trim()
            if (h5e.startsWith("http")) return@runCatching h5e
            val hls = obj.optString("hls_url").trim()
            if (hls.startsWith("http")) hls else null
        }.getOrNull()
    }

    /** 统一解析任意影片的可播放流地址（CNTV HLS 或 Internet Archive MP4）。 */
    fun resolvePlayableMp4UrlSync(movie: ClassicMovie): String? {
        if (!movie.directMp4Url.isNullOrBlank()) return movie.directMp4Url
        return when (movie.sourceType) {
            SOURCE_CNTV_GUID -> resolveCntvHlsByGuidSync(movie.identifier)
            SOURCE_CNTV_PAGE -> {
                val pageUrl = movie.pageUrl
                if (pageUrl.isBlank()) return null
                val guid = runCatching {
                    val req = Request.Builder().url(pageUrl).header("User-Agent", "Mozilla/5.0").build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching null
                        extractCntvGuidFromHtml(resp.body?.string().orEmpty())
                    }
                }.getOrNull() ?: return null
                resolveCntvHlsByGuidSync(guid)
            }
            else -> resolveArchiveMp4UrlSync(movie.identifier)
        }
    }

    private fun resolveArchiveMp4UrlSync(identifier: String): String? {
        val metaUrl = "https://archive.org/metadata/$identifier/files"
        return runCatching {
            val req = Request.Builder().url(metaUrl).header("User-Agent", "BTelly/4.0.28").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                val bestName = pickBestMp4File(body) ?: return null
                val encodedPath = bestName.split("/").joinToString("/") { seg ->
                    URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                }
                "https://archive.org/download/$identifier/$encodedPath"
            }
        }.getOrNull()
    }

    fun fetchArchiveSearchSync(query: String, page: Int = 1, rows: Int = 24): List<ClassicMovie> {
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val url = "https://archive.org/advancedsearch.php?q=$encodedQ" +
            "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=downloads&fl[]=description&fl[]=runtime" +
            "&sort[]=downloads+desc&rows=$rows&page=$page&output=json"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "BTelly/4.0.28").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseSearchResponseJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    fun parseSearchResponseJson(rawJson: String): List<ClassicMovie> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
            val out = mutableListOf<ClassicMovie>()
            for (i in 0 until docs.length()) {
                val obj = docs.optJSONObject(i) ?: continue
                val id = obj.optString("identifier").trim()
                val title = obj.optString("title").trim().ifEmpty { id }
                if (id.isEmpty() || title.isEmpty()) continue
                val desc = obj.optString("description").replace(Regex("<[^>]+>"), " ").trim()
                if (!isFamilySafe(title, desc)) continue
                val year = obj.optString("year").trim()
                val runtime = obj.optString("runtime").trim()
                val downloads = obj.optLong("downloads", 0L)
                out.add(
                    ClassicMovie(
                        identifier = id,
                        title = title,
                        year = year,
                        description = desc.take(180),
                        runtime = runtime,
                        downloads = downloads,
                        sourceType = SOURCE_ARCHIVE
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun pickBestMp4File(filesJson: String): String? {
        if (filesJson.isBlank()) return null
        return runCatching {
            val root = JSONObject(filesJson)
            val arr = root.optJSONArray("result") ?: return null
            var bestName: String? = null
            var bestScore = Int.MIN_VALUE
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val name = f.optString("name").trim()
                val lower = name.lowercase()
                if (!lower.endsWith(".mp4")) continue
                if (lower.contains("_512kb") && bestName != null) continue
                val size = f.optString("size").toLongOrNull() ?: 0L
                if (size in 1 until 5_000_000L) continue
                val format = f.optString("format").lowercase()
                var score = 0
                if (format.contains("mpeg4") || format.contains("h.264")) score += 50
                if (lower.contains("720p") || lower.contains("1080p") || lower.contains("hd")) score += 30
                if (lower.contains("_512kb")) score -= 20
                if (size in 50_000_000L..2_500_000_000L) score += 25
                if (score > bestScore) {
                    bestScore = score
                    bestName = name
                }
            }
            bestName
        }.getOrNull()
    }
}
