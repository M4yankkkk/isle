package dev.isle.isle

import android.content.Context

/** Native storage is the single source of truth; Flutter does not need to stay alive. */
data class IslandSettings(
    val width: Int = 110,
    val height: Int = 34,
    val offset: Int = 0,
    val horizontal: Int = 0,
    val touchExtension: Int = 30,
    val pillMode: String = "hidden",
    val charging: Boolean = true,
    val media: Boolean = true,
    val notifications: Boolean = false,
    val haptics: Boolean = true,
    val outline: Boolean = false,
    val autoHide: Boolean = false,
    val hideApps: String = "com.google.android.apps.nbu.paisa.user,com.phonepe.app,net.one97.paytm",
    val mutedApps: String = "",
    val timeout: Int = 5,
    val fontStyle: String = "instrument",
    val dynamicAlbumColor: Boolean = true,
    val keepLyricsOpen: Boolean = true,
    val luminousSpeed: Int = 4,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "width" to width, "height" to height, "offset" to offset, "horizontal" to horizontal,
        "touchExtension" to touchExtension, "pillMode" to pillMode, "charging" to charging,
        "media" to media, "notifications" to notifications,
        "haptics" to haptics, "outline" to outline, "autoHide" to autoHide, "hideApps" to hideApps,
        "mutedApps" to mutedApps, "timeout" to timeout, "fontStyle" to fontStyle,
        "dynamicAlbumColor" to dynamicAlbumColor,
        "keepLyricsOpen" to keepLyricsOpen,
        "luminousSpeed" to luminousSpeed,
    )
    companion object {
        fun fromMap(m: Map<*, *>): IslandSettings {
            val d = IslandSettings()
            fun int(k: String, v: Int, lo: Int, hi: Int) = ((m[k] as? Number)?.toInt() ?: v).coerceIn(lo, hi)
            fun bool(k: String, v: Boolean) = m[k] as? Boolean ?: v
            val resolvedPillMode = (m["pillMode"] as? String)?.let {
                if (it in setOf("active", "hidden", "always")) it else null
            } ?: when (m["alwaysVisible"] as? Boolean) {
                false -> "hidden"
                else -> d.pillMode
            }
            return IslandSettings(
                int("width", d.width, 16, 220), int("height", d.height, 8, 80),
                int("offset", d.offset, -40, 160), int("horizontal", d.horizontal, -160, 160),
                int("touchExtension", d.touchExtension, 0, 80), resolvedPillMode,
                bool("charging", d.charging), bool("media", d.media), bool("notifications", d.notifications),
                bool("haptics", d.haptics), bool("outline", d.outline),
                bool("autoHide", d.autoHide), (m["hideApps"] as? String ?: d.hideApps).take(10000),
                (m["mutedApps"] as? String ?: d.mutedApps).take(10000), int("timeout", d.timeout, 3, 15),
                (m["fontStyle"] as? String ?: d.fontStyle),
                bool("dynamicAlbumColor", d.dynamicAlbumColor),
                bool("keepLyricsOpen", d.keepLyricsOpen),
                int("luminousSpeed", d.luminousSpeed, 1, 8),
            )
        }
        fun load(context: Context): IslandSettings {
            val prefs = context.getSharedPreferences("isle", Context.MODE_PRIVATE)
            return fromMap(prefs.all)
        }
        fun save(context: Context, updates: Map<*, *>): IslandSettings {
            val merged = load(context).toMap().toMutableMap()
            updates.forEach { (k, v) -> if (k is String && v != null && k in merged) merged[k] = v }
            val value = fromMap(merged)
            context.getSharedPreferences("isle", Context.MODE_PRIVATE).edit().apply {
                value.toMap().forEach { (k, v) -> when (v) {
                    is Int -> putInt(k, v)
                    is Boolean -> putBoolean(k, v)
                    is String -> putString(k, v)
                } }
            }.apply()
            return value
        }
    }
}

fun packageSet(value: String): Set<String> = value.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
