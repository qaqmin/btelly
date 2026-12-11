package com.btelly.feature.marmot.domain

import com.google.gson.annotations.SerializedName
import java.io.Serializable

object MarmotModels {

    data class DataWrapper<T>(
        @SerializedName("data") val data: List<T>? = null
    )

    data class Live(
        @SerializedName("tag") val tag: String = "",
        @SerializedName("name") val name: String = "",
        @SerializedName("index") var index: Int = 0,
        @SerializedName("vods") val vods: MutableList<Vod> = mutableListOf()
    ) : Serializable

    data class Vod(
        @SerializedName("name") var name: String = "",
        @SerializedName("url") var url: String = ""
    ) : Serializable {
        @Transient var tagIndex: Int = 0
        @Transient var detailIndex: Int = 0
        @Transient var key: String = ""
        @Transient var favorite: Boolean = false
        @Transient var backupUrls: MutableList<String> = mutableListOf()
        @Transient var isDirectStream: Boolean = false
        @Transient var urlUserAgents: MutableMap<String, String> = mutableMapOf()
        @Transient var urlReferers: MutableMap<String, String> = mutableMapOf()
        @Transient var catchupMode: String = ""
        @Transient var catchupSource: String = ""
    }
}
