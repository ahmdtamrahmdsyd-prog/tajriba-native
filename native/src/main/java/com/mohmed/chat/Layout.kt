package com.mohmed.chat

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * مستند الشكل الثاني: النصوص والأماكن والمقاسات.
 * app_layout.json — مفاتيح مسطّحه بنقط زي {"version":1,"splash.name":"دردشة"}
 * نفس قواعد الثيم: نسخه أعلى بس، كاش، وآخر نسخه شغاله لو النت واقع، والقيم الافتراضيه في الكود.
 */
object Layout {

    const val DOC_URL = "https://mohmed-e9bc6-default-rtdb.firebaseio.com/app_layout.json"

    private const val PREFS = "app_layout"
    private const val KEY_DOC = "doc"
    private const val KEY_VER = "version"

    private val pool = Executors.newSingleThreadExecutor()

    @Volatile private var doc: JSONObject? = null

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        doc = parse(p.getString(KEY_DOC, null))
        val cachedVer = p.getInt(KEY_VER, 0)
        pool.execute {
            val d = fetch() ?: return@execute
            val ver = d.optInt("version", 0)
            if (ver <= cachedVer) return@execute
            p.edit().putString(KEY_DOC, d.toString()).putInt(KEY_VER, ver).apply()
            doc = d
        }
    }

    fun text(key: String, fallback: String): String {
        val v = doc?.optString(key, "") ?: ""
        return if (v.isBlank()) fallback else v
    }

    fun num(key: String, fallback: Float): Float {
        val d = doc ?: return fallback
        if (!d.has(key)) return fallback
        return d.optDouble(key, fallback.toDouble()).toFloat()
    }

    fun flag(key: String, fallback: Boolean): Boolean {
        val d = doc ?: return fallback
        if (!d.has(key)) return fallback
        return d.optBoolean(key, fallback)
    }

    fun list(key: String, fallback: List<String>): List<String> {
        val d = doc ?: return fallback
        val arr = d.optJSONArray(key) ?: return fallback
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "")
            if (s.isNotBlank()) out.add(s)
        }
        return if (out.isEmpty()) fallback else out
    }

    private fun parse(raw: String?): JSONObject? {
        if (raw.isNullOrBlank()) return null
        return try {
            JSONObject(raw)
        } catch (e: Exception) {
            null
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
