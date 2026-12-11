package com.btelly.feature.marmot.cinema

import android.content.Context

/**
 * 视界影院影片断点续播记录（SharedPreferences 轻量持久化）。
 */
object VodProgressStore {
    private const val PREFS_NAME = "livetelly_vod_progress"
    private const val MIN_RESUME_MS = 10_000L

    fun save(context: Context, identifier: String, positionMs: Long, durationMs: Long) {
        if (identifier.isBlank() || positionMs < MIN_RESUME_MS) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (durationMs > 0L && positionMs >= (durationMs * 0.95).toLong()) {
            prefs.edit().remove(identifier).apply()
            return
        }
        prefs.edit().putLong(identifier, positionMs).apply()
    }

    fun load(context: Context, identifier: String): Long {
        if (identifier.isBlank()) return 0L
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(identifier, 0L)
            .coerceAtLeast(0L)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }
}
