package com.mohmed.chat

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * مستند الشكل الثاني: النصوص والأماكن والمقاسات.
 * app_layout.json — مفاتيح متداخله زي {"version":1,"splash":{"name":"دردشة"}}
 * (قاعدة البيانات بترفض النقط في اسم المفتاح، فالمسار "splash.name" معناه splash ثم name)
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

    /** يمشي في المسار "splash.name" جوّه المستند */
    private fun at(key: String): Any? {
        var cur: Any? = doc ?: return null
        for (part in key.split(".")) {
            val o = cur as? JSONObject ?: return null
            if (!o.has(part)) return null
            cur = o.opt(part)
        }
        return cur
    }

    fun text(key: String, fallback: String): String {
        val v = at(key)?.toString() ?: return fallback
        return if (v.isBlank() || v == "null") fallback else v
    }

    fun num(key: String, fallback: Float): Float {
        val v = at(key) as? Number ?: return fallback
        return v.toFloat()
    }

    /** لون من المستند بصيغة #RRGGBB أو #AARRGGBB */
    fun color(key: String, fallback: Int): Int {
        val raw = at(key)?.toString() ?: return fallback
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

    fun flag(key: String, fallback: Boolean): Boolean {
        val v = at(key) as? Boolean ?: return fallback
        return v
    }

    fun list(key: String, fallback: List<String>): List<String> {
        val arr = at(key) as? JSONArray ?: return fallback
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "")
            if (s.isNotBlank()) out.add(s)
        }
        return if (out.isEmpty()) fallback else out
    }

    fun json(key: String): JSONObject? = at(key) as? JSONObject

    fun array(key: String): JSONArray? = at(key) as? JSONArray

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
