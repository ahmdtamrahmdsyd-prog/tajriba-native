package com.mohmed.chat

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * الشكل بيجي من مستند واحد على قاعدة بيانات التطبيق.
 * المستند: app_theme.json — { "version": 1, "tokens": { "bg": "#030712", ... } }
 * لو المستند مش موجود أو النت واقع: آخر نسخة محفوظة، وإلا الألوان الافتراضية.
 */
object Theme {

    const val DOC_URL = "https://mohmed-e9bc6-default-rtdb.firebaseio.com/app_theme.json"

    private const val PREFS = "app_theme"
    private const val KEY_DOC = "doc"
    private const val KEY_VER = "version"

    private val pool = Executors.newSingleThreadExecutor()

    @Volatile private var tokens: Map<String, String> = emptyMap()

    /** نفس ألوان التطبيق الحالية، لو مفيش مستند محفوظ */
    private val builtIn = mapOf(
        "bg" to "030712",
        "hdr_bg" to "EB030712",
        "hdr_line" to "0FFFFFFF",
        "accent" to "A78BFA",
        "accent_dark" to "7C3AED",
        "accent_deep" to "5B21B6",
        "title" to "FFFFFF",
        "sub" to "8794AB",
        "sub_accent" to "A78BFA",
        "muted" to "94A3B8",
        "time" to "64748B",
        "green" to "34D399",
        "green_dot" to "10B981",
        "red" to "EF4444",
        "story_ring" to "8B5CF6",
        "peer_ring" to "EC4899",
        "story_bg" to "0F172A",
        "row_top" to "FA111827",
        "row_bottom" to "FA0F172A",
        "row_line" to "14FFFFFF",
        "row_avatar_line" to "4DA78BFA",
        "head_btn_bg" to "E60F172A",
        "head_btn_icon" to "C4B5FD",
        "card_top" to "F0151C2F",
        "card_bottom" to "F5090D1A",
        "card_line" to "2494A3B8",
        "field_bg" to "B8020617",
        "field_line" to "2994A3B8"
    )

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        tokens = parse(p.getString(KEY_DOC, null))
        val cachedVer = p.getInt(KEY_VER, 0)
        pool.execute {
            val doc = fetch() ?: return@execute
            val ver = doc.optInt("version", 0)
            if (ver <= cachedVer) return@execute
            p.edit().putString(KEY_DOC, doc.toString()).putInt(KEY_VER, ver).apply()
            // نطبّق النسخه الجديده على طول، من غير ما نستنى إعادة تشغيل تانيه
            tokens = parse(doc.toString())
        }
    }

    /** لون من المستند، ولو مفيش بيرجع الافتراضي اللي في الكود */
    fun color(key: String, fallback: Int): Int {
        val raw = tokens[key] ?: builtIn[key] ?: return fallback
        val s = raw.trim().removePrefix("#")
        val hex = when (s.length) {
            6 -> "FF" + s
            8 -> s
            else -> return fallback
        }
        return try {
            java.lang.Long.parseLong(hex, 16).toInt()
        } catch (e: Exception) {
            fallback
        }
    }

    private fun parse(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val t = JSONObject(raw).optJSONObject("tokens") ?: return emptyMap()
            val m = HashMap<String, String>()
            val it = t.keys()
            while (it.hasNext()) {
                val k = it.next()
                m[k] = t.optString(k, "")
            }
            m
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun fetch(): JSONObject? {
        var c: HttpURLConnection? = null
        try {
            c = URL(DOC_URL).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.requestMethod = "GET"
            if (c.responseCode != 200) return null
            val body = c.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank() || body.trim() == "null") return null
            return JSONObject(body)
        } catch (e: Exception) {
            return null
        } finally {
            try { c?.disconnect() } catch (ignored: Exception) {}
        }
    }
}
