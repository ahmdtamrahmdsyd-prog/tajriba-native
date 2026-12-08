package com.mohmed.chat

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * محرك الشاشات من السيرفر: app_screens.json
 * buttons: [{"id","place","label","icon","order","action","screen","url"}]
 * screens: {"id": {"title","text","field","submit","action","path","screen"}}
 * الأفعال: write / close / open_url / open_screen / inbox
 * كل حاجه فيه من المستند: مفيش أي نص أو مقاس ثابت في الكود.
 */
object Screens {

    const val DOC_URL = "https://mohmed-e9bc6-default-rtdb.firebaseio.com/app_screens.json"
    private const val RTDB = "https://mohmed-e9bc6-default-rtdb.firebaseio.com"
    private const val PREFS = "app_screens"
    private const val KEY_DOC = "doc"
    private const val KEY_VER = "version"

    private val pool = Executors.newSingleThreadExecutor()

    @Volatile private var doc: JSONObject? = null

    data class Btn(
        val id: String,
        val label: String,
        val icon: String,
        val order: Int,
        val action: String,
        val screen: String,
        val url: String
    )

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

    fun buttons(place: String): List<Btn> {
        val arr = doc?.optJSONArray("buttons") ?: return emptyList()
        val out = ArrayList<Btn>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("place") != place) continue
            out.add(
                Btn(
                    o.optString("id"), o.optString("label"), o.optString("icon"),
                    o.optInt("order", 0), o.optString("action", "open_screen"),
                    o.optString("screen"), o.optString("url")
                )
            )
        }
        return out.sortedBy { it.order }
    }

    fun screen(id: String): JSONObject? {
        val sc = doc?.optJSONObject("screens") ?: return null
        return sc.optJSONObject(id)
    }

    fun run(act: Activity, b: Btn) {
        when (b.action) {
            "open_url" -> if (b.url.isNotBlank())
                runCatching { act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(b.url))) }
            "inbox" -> inbox(act)
            "close" -> {}
            else -> open(act, if (b.screen.isNotBlank()) b.screen else b.id)
        }
    }

    /** شاشه من المستند: عنوان، نص، خانة كتابه، وزرار. */
    fun open(act: Activity, id: String) {
        val s = screen(id) ?: return
        val dlg = Dialog(act)
        val card = cardView(act)
        val title = s.optString("title")
        if (title.isNotBlank()) card.addView(headText(act, title, 15f, 0xFFFFFFFF.toInt(), 900))
        val body = s.optString("text")
        if (body.isNotBlank()) {
            val t = headText(act, body, 12f, 0xFF94A3B8.toInt(), 600)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = NativeStyle.dpi(act, 10f)
            card.addView(t, lp)
        }
        var field: EditText? = null
        if (s.optBoolean("field", false)) {
            val ed = EditText(act)
            ed.background = NativeStyle.Box(
                act, NativeStyle.dp(act, 14f), fillSolid = 0xFF0F172A.toInt(),
                strokeColor = 0xFF1E293B.toInt(), strokeWidthPx = NativeStyle.dp(act, 1f)
            )
            ed.setTextColor(0xFFFFFFFF.toInt())
            ed.setHintTextColor(0xFF94A3B8.toInt())
            ed.hint = s.optString("placeholder")
            ed.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            ed.typeface = NativeStyle.cairo(act, 700)
            ed.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            ed.setPadding(NativeStyle.dpi(act, 14f), 0, NativeStyle.dpi(act, 14f), 0)
            ed.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(act, 48f))
            lp.topMargin = NativeStyle.dpi(act, 14f)
            card.addView(ed, lp)
            field = ed
        }
        val submit = s.optString("submit", "تم")
        val btn = NativeStyle.text(act, submit, 12.5f, 0xFFFFFFFF.toInt(), 900)
        btn.gravity = Gravity.CENTER
        btn.background = NativeStyle.Box(
            act, NativeStyle.dp(act, 14f),
            fillTop = 0xFF8B5CF6.toInt(), fillBottom = 0xFF7C3AED.toInt()
        )
        val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(act, 48f))
        blp.topMargin = NativeStyle.dpi(act, 14f)
        card.addView(btn, blp)
        btn.setOnClickListener {
            val action = s.optString("action", "close")
            when (action) {
                "write" -> {
                    val path = s.optString("path", "app_feedback")
                    write(path, field?.text?.toString().orEmpty(), s.optString("screen"))
                    dlg.dismiss()
                }
                "open_url" -> {
                    val u = s.optString("url")
                    if (u.isNotBlank()) runCatching { act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
                    dlg.dismiss()
                }
                "open_screen" -> {
                    dlg.dismiss()
                    open(act, s.optString("screen"))
                }
                else -> dlg.dismiss()
            }
        }
        dlg.setContentView(card)
        dlg.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dlg.window?.setLayout(
            (act.resources.displayMetrics.widthPixels * 0.9f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dlg.show()
    }

    /** صندوق الأدمن: آخر app_feedback من الأحدث للأقدم. */
    fun inbox(act: Activity) {
        val dlg = Dialog(act)
        val card = cardView(act)
        card.addView(headText(act, "صندوق الرسائل", 15f, 0xFFFFFFFF.toInt(), 900))
        val scroll = ScrollView(act)
        val col = LinearLayout(act)
        col.orientation = LinearLayout.VERTICAL
        scroll.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(act, 380f))
        lp.topMargin = NativeStyle.dpi(act, 12f)
        card.addView(scroll, lp)
        val loading = headText(act, "بنجيب الرسائل…", 12f, 0xFF94A3B8.toInt(), 600)
        col.addView(loading)
        val db = com.google.firebase.database.FirebaseDatabase.getInstance(RTDB).getReference("app_feedback")
        db.limitToLast(60).addListenerForSingleValueEvent(
            object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                    col.removeAllViews()
                    val rows = ArrayList<com.google.firebase.database.DataSnapshot>()
                    for (c in snap.children) rows.add(c)
                    rows.reverse()
                    if (rows.isEmpty()) {
                        col.addView(headText(act, "مفيش رسائل لسه", 12f, 0xFF94A3B8.toInt(), 600))
                        return
                    }
                    for (c in rows) {
                        val who = c.child("from").getValue(String::class.java)
                            ?: c.child("username").getValue(String::class.java) ?: ""
                        val text = c.child("text").getValue(String::class.java)
                            ?: c.child("message").getValue(String::class.java) ?: ""
                        if (text.isBlank()) continue
                        val row = LinearLayout(act)
                        row.orientation = LinearLayout.VERTICAL
                        row.setPadding(0, NativeStyle.dpi(act, 10f), 0, NativeStyle.dpi(act, 10f))
                        if (who.isNotBlank()) {
                            val w = headText(act, who, 11f, 0xFFA78BFA.toInt(), 800)
                            row.addView(w)
                        }
                        row.addView(headText(act, text, 12f, 0xFFE2E8F0.toInt(), 600))
                        col.addView(row)
                    }
                }

                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {
                    col.removeAllViews()
                    col.addView(headText(act, "مش قادرين نقرا الرسائل دلوقتي", 12f, 0xFFF87171.toInt(), 600))
                }
            })
        dlg.setContentView(card)
        dlg.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dlg.window?.setLayout(
            (act.resources.displayMetrics.widthPixels * 0.92f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dlg.show()
    }

    private fun write(path: String, text: String, thenScreen: String) {
        if (text.isBlank()) return
        val row = HashMap<String, Any>()
        row["text"] = text
        row["ts"] = System.currentTimeMillis()
        val me = Store.meName
        if (me.isNotBlank()) row["from"] = if (me.startsWith("@")) me else "@" + me
        com.google.firebase.database.FirebaseDatabase.getInstance(RTDB)
            .getReference(path).push().setValue(row)
    }

    private fun cardView(act: Activity): LinearLayout {
        val card = LinearLayout(act)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(
            NativeStyle.dpi(act, 18f), NativeStyle.dpi(act, 18f),
            NativeStyle.dpi(act, 18f), NativeStyle.dpi(act, 18f)
        )
        card.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        card.background = NativeStyle.Box(
            act, NativeStyle.dp(act, 22f), fillSolid = 0xFF141026.toInt(),
            strokeColor = 0xFF2A2440.toInt(), strokeWidthPx = NativeStyle.dp(act, 1f)
        )
        return card
    }

    private fun headText(act: Activity, s: String, size: Float, color: Int, weight: Int): TextView {
        val t = NativeStyle.text(act, s, size, color, weight)
        t.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        return t
    }

    private fun parse(raw: String?): JSONObject? {
        if (raw.isNullOrBlank()) return null
        return try { JSONObject(raw) } catch (e: Exception) { null }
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
