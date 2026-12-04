package dev.isle.isle

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricLine(val timeMs: Long, val text: String)

data class LyricsResult(
    val synced: List<LyricLine> = emptyList(),
    val plain: List<String> = emptyList(),
    val instrumental: Boolean = false
)

object LyricsRepository {
    private val cache = LruCache<String, LyricsResult>(24)

    fun cleanTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*[\(\[](?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer)|lyrics?|hd|4k|full\s*song|audio|video)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|.*$"""), "")
            .trim()
            .ifEmpty { raw.trim() }
    }

    fun cleanArtist(raw: String): String {
        return raw
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .split(",", "&", "feat.", "ft.", "Feat.", "Ft.")
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .ifEmpty { raw.trim() }
    }

    suspend fun fetchLyrics(title: String, artist: String, durationMs: Long): LyricsResult? {
        val cTitle = cleanTitle(title)
        val cArtist = cleanArtist(artist)
        if (cTitle.isBlank()) return null

        val cacheKey = "${cTitle.lowercase()}|${cArtist.lowercase()}"
        cache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            val durationSec = (durationMs / 1000L).coerceAtLeast(0L)
            var result = tryGetDirect(cTitle, cArtist, durationSec)
            if (result == null) {
                result = trySearch(cTitle, cArtist)
            }
            if (result != null) {
                cache.put(cacheKey, result)
            }
            result
        }
    }

    private fun tryGetDirect(title: String, artist: String, durationSec: Long): LyricsResult? {
        val qTitle = URLEncoder.encode(title, "UTF-8")
        val qArtist = URLEncoder.encode(artist, "UTF-8")
        val durPart = if (durationSec > 0L) "&duration=$durationSec" else ""
        val url = "https://lrclib.net/api/get?track_name=$qTitle&artist_name=$qArtist$durPart"
        val body = httpGet(url) ?: return null
        return parseJsonObject(JSONObject(body))
    }

    private fun trySearch(title: String, artist: String): LyricsResult? {
        val query = if (artist.isNotBlank() && !artist.equals("Unknown", ignoreCase = true)) {
            "$title $artist"
        } else {
            title
        }
        val q = URLEncoder.encode(query, "UTF-8")
        val body = httpGet("https://lrclib.net/api/search?q=$q") ?: return null
        val arr = JSONArray(body)
        if (arr.length() == 0) return null

        // Prefer first item with syncedLyrics, otherwise first with plainLyrics
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsed = parseJsonObject(obj)
            if (parsed != null && parsed.synced.isNotEmpty()) return parsed
        }
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsed = parseJsonObject(obj)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseJsonObject(obj: JSONObject): LyricsResult? {
        val instrumental = obj.optBoolean("instrumental", false)
        val syncedRaw = obj.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val plainRaw = obj.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }

        val synced = if (syncedRaw != null) parseLrc(syncedRaw) else emptyList()
        val plain = if (plainRaw != null) {
            plainRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        } else emptyList()

        if (!instrumental && synced.isEmpty() && plain.isEmpty()) return null
        return LyricsResult(synced = synced, plain = plain, instrumental = instrumental)
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val lines = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val matches = regex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(regex, "").trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = m.groupValues[3]
                val fracMs = when (fracStr.length) {
                    0 -> 0L
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    else -> fracStr.take(3).toLongOrNull() ?: 0L
                }
                val timeMs = min * 60_000L + sec * 1000L + fracMs
                lines.add(LyricLine(timeMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("User-Agent", "Isle-Android/0.1.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

