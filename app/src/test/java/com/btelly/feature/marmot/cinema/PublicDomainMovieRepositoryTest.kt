package com.btelly.feature.marmot.cinema

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicDomainMovieRepositoryTest {

    @Test
    fun parseSearchResponseJson_filtersAdultContent() {
        val sample = """
            {"response":{"docs":[
              {"identifier":"TheGeneral720p","title":"The General","year":"1926","downloads":99999,"description":"Classic silent comedy"},
              {"identifier":"bad_item","title":"Adult XXX Sample","year":"1970","downloads":100,"description":"nsfw"}
            ]}}
        """.trimIndent()
        val list = PublicDomainMovieRepository.parseSearchResponseJson(sample)
        assertEquals(1, list.size)
        assertEquals("TheGeneral720p", list[0].identifier)
    }

    @Test
    fun pickBestMp4File_prefersHdOver512kb() {
        val files = """
            {"result":[
              {"name":"movie_512kb.mp4","format":"512Kb MPEG4","size":"120000000"},
              {"name":"movie_720p.mp4","format":"MPEG4","size":"680000000"},
              {"name":"thumb.jpg","format":"JPEG","size":"12000"}
            ]}
        """.trimIndent()
        assertEquals("movie_720p.mp4", PublicDomainMovieRepository.pickBestMp4File(files))
    }

    @Test
    fun extractCntvGuidAndParseHls_workCorrectly() {
        val html = """<script>var guid = "611dfd08172c4e3082289d6d33db4df4";</script>"""
        assertEquals("611dfd08172c4e3082289d6d33db4df4", PublicDomainMovieRepository.extractCntvGuidFromHtml(html))
        val vdn = """{"hls_url":"https://hls.cntv.cdn20.com/old.m3u8","manifest":{"hls_h5e_url":"https://dh5.cntv.cdn20.com/asp/h5e/hls/main/0303000a/3/default/611dfd08172c4e3082289d6d33db4df4/main.m3u8"}}"""
        val hls = PublicDomainMovieRepository.parseCntvVideoInfoHls(vdn)
        assertNotNull(hls)
        assertTrue(hls!!.contains("/asp/h5e/hls/main/"))
        assertNull(PublicDomainMovieRepository.parseCntvVideoInfoHls("{}"))
    }

    @Test
    fun parseCntvAlbumsAndEpisodes_workCorrectly() {
        val albums = """{"data":{"list":[{"id":"VIDA123","title":"《爱在山海间》","year":"2026","brief":"简介"}]}}"""
        val parsedAlbums = PublicDomainMovieRepository.parseCntvAlbumsJson(albums, "电视剧")
        assertEquals(1, parsedAlbums.size)
        assertEquals(PublicDomainMovieRepository.SOURCE_CNTV_ALBUM, parsedAlbums[0].sourceType)

        val eps = """{"data":{"list":[{"guid":"d2288f0c3c154f62988805fb8db5ff8c","title":"第1集","length":"00:45:25"}]}}"""
        val parsedEps = PublicDomainMovieRepository.parseCntvEpisodesJson(eps)
        assertEquals(1, parsedEps.size)
        assertEquals(PublicDomainMovieRepository.SOURCE_CNTV_GUID, parsedEps[0].sourceType)
    }

    @Test
    fun curatedDomesticClassics_areNonEmpty() {
        assertTrue(PublicDomainMovieRepository.CNTV_CURATED_CLASSICS.size >= 10)
        assertEquals("00:15", VodProgressStore.formatDurationMs(15_000L))
    }
}
