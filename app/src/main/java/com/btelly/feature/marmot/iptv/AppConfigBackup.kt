// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.iptv

import android.content.Context
import com.btelly.core.common.json.GsonHolder

/**
 * 视界频道全量个人配置 JSON 备份与恢复（v1.5.0）。
 * 覆盖收藏夹、自定义多订阅源、分组隐藏/置顶偏好及核心遥控/解码设置。
 */
object AppConfigBackup {

    data class BackupPayload(
        val schemaVersion: Int = 1,
        val activeCustomM3uUrl: String = "",
        val savedSources: List<IptvSourceRepository.SavedM3uSource> = emptyList(),
        val hiddenGroups: List<String> = emptyList(),
        val pinnedGroups: List<String> = emptyList(),
        val invertUpDown: Boolean = false,
        val autoSwitchLine: Boolean = true,
        val decoderSoftPreferred: Boolean = false,
        val bootAutoStart: Boolean = false
    )

    fun exportJson(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences("livetelly_prefs", Context.MODE_PRIVATE)
        val payload = BackupPayload(
            schemaVersion = 1,
            activeCustomM3uUrl = IptvSourceRepository.getCustomM3uUrl(context),
            savedSources = IptvSourceRepository.listSavedSources(context),
            hiddenGroups = GroupPreferenceStore.getHiddenGroups(context).toList(),
            pinnedGroups = GroupPreferenceStore.getPinnedGroups(context),
            invertUpDown = prefs.getBoolean("invert_up_down", false),
            autoSwitchLine = prefs.getBoolean("auto_switch_line", true),
            decoderSoftPreferred = prefs.getBoolean("decoder_soft_preferred", false),
            bootAutoStart = false
        )
        return GsonHolder.DEFAULT.toJson(payload)
    }

    fun parsePayload(json: String): BackupPayload? {
        if (json.isBlank()) return null
        return runCatching {
            val p = GsonHolder.DEFAULT.fromJson(json, BackupPayload::class.java)
            if (p != null && p.schemaVersion >= 1) p else null
        }.getOrNull()
    }

    fun importJson(context: Context, json: String): Boolean {
        val payload = parsePayload(json) ?: return false
        payload.savedSources.reversed().forEach { s ->
            IptvSourceRepository.addOrUpdateSavedSource(context, s.name, s.url)
        }
        IptvSourceRepository.setCustomM3uUrl(context, payload.activeCustomM3uUrl)
        GroupPreferenceStore.setHiddenGroups(context, payload.hiddenGroups.toSet())
        GroupPreferenceStore.setPinnedGroups(context, payload.pinnedGroups)
        context.applicationContext.getSharedPreferences("livetelly_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("invert_up_down", payload.invertUpDown)
            .putBoolean("auto_switch_line", payload.autoSwitchLine)
            .putBoolean("decoder_soft_preferred", payload.decoderSoftPreferred)
            .apply()
        return true
    }
}
