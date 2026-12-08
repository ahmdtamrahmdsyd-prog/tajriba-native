package com.mohmed.chat

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.database.FirebaseDatabase

/** حالات المستخدم: نفس عقد الويب — chat_stories/<@name> = {mediaUrl, time, views}. */
object StoryStore {
    const val RTDB = "https://mohmed-e9bc6-default-rtdb.firebaseio.com"

    fun ref(name: String) =
        FirebaseDatabase.getInstance(RTDB).getReference("chat_stories/" + Store.canon(name))

    fun decode(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val b64 = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun publish(name: String, dataUrl: String) {
        val node = HashMap<String, Any>()
        node["mediaUrl"] = dataUrl
        node["time"] = System.currentTimeMillis()
        node["views"] = HashMap<String, Any>()
        ref(name).setValue(node)
    }

    fun remove(name: String) {
        ref(name).removeValue()
    }
}

/** معاينة الحالة قبل النشر: صوره + زرار "نشر الحالة الآن". */
class StoryComposerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("data_url")
        if (url.isNullOrBlank()) { finish(); return }

        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF000000.toInt())

        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        img.setImageBitmap(StoryStore.decode(url))
        root.addView(img, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val close = TextView(this)
        close.text = "\u00D7"
        close.textSize = 26f
        close.setTextColor(0xFFFFFFFF.toInt())
        close.gravity = Gravity.CENTER
        val closeLp = FrameLayout.LayoutParams(dpi(44), dpi(44))
        closeLp.gravity = Gravity.TOP or Gravity.LEFT
        closeLp.leftMargin = dpi(12)
        closeLp.topMargin = dpi(28)
        close.setOnClickListener { finish() }
        root.addView(close, closeLp)

        val publish = TextView(this)
        publish.text = "نشر الحالة الآن"
        publish.textSize = 13f
        publish.setTextColor(0xFFFFFFFF.toInt())
        publish.gravity = Gravity.CENTER
        publish.setPadding(dpi(22), dpi(12), dpi(22), dpi(12))
        publish.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), dpi(16).toFloat())
        val pLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        pLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        pLp.bottomMargin = dpi(36)
        publish.setOnClickListener {
            publish.isEnabled = false
            publish.text = "جاري النشر..."
            val me = Store.meName
            if (me.isBlank()) {
                Toast.makeText(this, "فشل نشر الحالة، تأكد من اتصال الإنترنت.", Toast.LENGTH_SHORT).show()
                publish.isEnabled = true
                publish.text = "نشر الحالة الآن"
                return@setOnClickListener
            }
            runCatching { StoryStore.publish(me, url) }
                .onSuccess {
                    Toast.makeText(this, "تم نشر حالتك", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .onFailure {
                    Toast.makeText(this, "فشل نشر الحالة، تأكد من اتصال الإنترنت.", Toast.LENGTH_SHORT).show()
                    publish.isEnabled = true
                    publish.text = "نشر الحالة الآن"
                }
        }
        root.addView(publish, pLp)

        setContentView(root)
    }

    private fun dpi(v: Int) = (v * resources.displayMetrics.density).toInt()
}

/** عارض الحاله: الصوره كامل الشاشه + قلب لغيري، وشريط و"مين عمل قلب" لصاحب الحاله — زي الصفحه. */
class StoryViewerActivity : Activity() {

    private var peer = ""
    private var mine = false
    private var avatarData = ""
    private var mediaUrl = ""
    private var liked = false
    private var reactions: List<Pair<String, String>> = emptyList()
    private var viewsCount = 0
    private var sheetOpen = false
    private var seenMarked = false
    private var alive = true
    private lateinit var root: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        peer = intent.getStringExtra("peer").orEmpty().ifBlank { Store.meName }
        mediaUrl = intent.getStringExtra("data_url").orEmpty()
        mine = Store.canon(peer) == Store.canon(Store.meName)
        root = FrameLayout(this)
        root.setBackgroundColor(0xFF000000.toInt())
        setContentView(root)
        Store.readChatUser(Store.canon(Store.meName)) { av, _ -> avatarData = av ?: "" }
        StoryLive.watch(peer) { s -> onStory(s) }
        render()
    }

    override fun onDestroy() {
        alive = false
        super.onDestroy()
    }

    /** نفس قراءة الويب: mediaUrl + reactions + views. */
    private fun onStory(s: com.google.firebase.database.DataSnapshot) {
        val url = s.child("mediaUrl").getValue(String::class.java).orEmpty()
        if (url.isNotBlank()) mediaUrl = url
        val myKey = StoryLive.key(Store.canon(Store.meName))
        liked = s.child("reactions").hasChild(myKey)
        val list = ArrayList<Pair<String, String>>()
        for (c in s.child("reactions").children) {
            val nm = c.child("username").getValue(String::class.java)
                ?: ("@" + (c.key ?: "").replace("_", ""))
            list.add(nm to "")
        }
        reactions = list
        viewsCount = s.child("views").childrenCount.toInt()
        if (!mine && !seenMarked && s.exists()) {
            seenMarked = true
            StoryLive.markSeen(peer, Store.meName, avatarData)
        }
        render()
    }

    private fun toggleLike() {
        if (mine) return
        val on = !liked
        liked = on
        render()
        StoryLive.setLiked(peer, Store.meName, avatarData, on)
    }

    private fun render() {
        if (!alive) return
        root.removeAllViews()

        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        img.setImageBitmap(StoryLive.decode(mediaUrl))
        root.addView(img, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val close = TextView(this)
        close.text = "\u00D7"
        close.textSize = 26f
        close.setTextColor(0xFFFFFFFF.toInt())
        close.gravity = Gravity.CENTER
        val closeLp = FrameLayout.LayoutParams(dpi(44), dpi(44))
        closeLp.gravity = Gravity.TOP or Gravity.LEFT
        closeLp.leftMargin = dpi(12)
        closeLp.topMargin = dpi(28)
        close.setOnClickListener { finish() }
        root.addView(close, closeLp)

        if (mine) {
            val del = pill("حذف حالتي", 0xFFDC2626.toInt(), 0xFF9F1239.toInt())
            val dLp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            dLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            dLp.bottomMargin = dpi(36)
            del.setOnClickListener { confirmDelete() }
            root.addView(del, dLp)

            val chip = chipView()
            val cLp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dpi(46))
            cLp.gravity = Gravity.BOTTOM or Gravity.END
            cLp.rightMargin = dpi(16)
            cLp.bottomMargin = dpi(36)
            chip.setOnClickListener { sheetOpen = true; render() }
            root.addView(chip, cLp)
        } else {
            val heart = heartView()
            val hLp = FrameLayout.LayoutParams(dpi(84), dpi(50))
            hLp.gravity = Gravity.BOTTOM or Gravity.END
            hLp.rightMargin = dpi(18)
            hLp.bottomMargin = dpi(58)
            heart.setOnClickListener { toggleLike() }
            root.addView(heart, hLp)
        }

        if (sheetOpen) {
            root.addView(sheetView(), FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
    }

    private fun heartView(): TextView {
        val t = TextView(this)
        t.typeface = com.mohmed.chat.nativeui.NativeStyle.fa(this)
        t.text = "\uF004"
        t.textSize = 20f
        t.gravity = Gravity.CENTER
        t.setTextColor(if (liked) 0xFFFB7185.toInt() else 0xE6FFFFFF.toInt())
        t.background = com.mohmed.chat.nativeui.NativeStyle.Box(
            this, dpi(999).toFloat(),
            fillSolid = if (liked) 0x4DFB7185 else 0x3DFFFFFF,
            strokeColor = if (liked) 0xB3FB7185.toInt() else 0x66FFFFFF,
            strokeWidthPx = dpi(1).toFloat()
        )
        return t
    }

    /** شريط صاحب الحاله: عدد القلوب + أول ٣ + عدد المشاهدات، وبيفتح الشيت. */
    private fun chipView(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.HORIZONTAL
        c.gravity = Gravity.CENTER_VERTICAL
        c.setPadding(dpi(12), 0, dpi(12), 0)
        c.background = com.mohmed.chat.nativeui.NativeStyle.Box(
            this, dpi(999).toFloat(), fillSolid = 0xCC0B0912.toInt(),
            strokeColor = 0x33FFFFFF, strokeWidthPx = dpi(1).toFloat()
        )
        val h = TextView(this)
        h.typeface = com.mohmed.chat.nativeui.NativeStyle.fa(this)
        h.text = "\uF004"
        h.textSize = 12f
        h.setTextColor(0xFFFB7185.toInt())
        h.gravity = Gravity.CENTER
        c.addView(h, LinearLayout.LayoutParams(dpi(16), dpi(16)))

        val n = TextView(this)
        n.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 900)
        n.text = "" + reactions.size
        n.textSize = 11f
        n.setTextColor(0xFFFFFFFF.toInt())
        n.includeFontPadding = false
        val nLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        nLp.marginStart = dpi(6)
        c.addView(n, nLp)

        reactions.take(3).forEach { p ->
            val ini = TextView(this)
            ini.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 900)
            ini.text = initialOf(p.first)
            ini.textSize = 9f
            ini.setTextColor(0xFFFFFFFF.toInt())
            ini.gravity = Gravity.CENTER
            ini.includeFontPadding = false
            ini.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
                intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), dpi(999).toFloat())
            val lp = LinearLayout.LayoutParams(dpi(22), dpi(22))
            lp.marginStart = dpi(5)
            c.addView(ini, lp)
        }

        val v = TextView(this)
        v.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 700)
        v.text = "" + viewsCount + " مشاهدة"
        v.textSize = 10f
        v.setTextColor(0xB3FFFFFF.toInt())
        v.includeFontPadding = false
        val vLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        vLp.marginStart = dpi(8)
        c.addView(v, vLp)
        return c
    }

    /** شيت "مين عمل قلب" — بيتقفل باللمس بره. */
    private fun sheetView(): View {
        val wrap = FrameLayout(this)
        val scrim = View(this)
        scrim.setBackgroundColor(0x99000000.toInt())
        scrim.setOnClickListener { sheetOpen = false; render() }
        wrap.addView(scrim, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dpi(16), dpi(14), dpi(16), dpi(18))
        card.background = com.mohmed.chat.nativeui.NativeStyle.Box(
            this, dpi(22).toFloat(),
            fillTop = 0xFF1A1430.toInt(), fillBottom = 0xFF0B0912.toInt(),
            strokeColor = 0x33FFFFFF, strokeWidthPx = dpi(1).toFloat()
        )

        val t = TextView(this)
        t.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 900)
        t.text = "اللي عملوا قلب"
        t.textSize = 13f
        t.setTextColor(0xFFFFFFFF.toInt())
        t.includeFontPadding = false
        t.gravity = Gravity.RIGHT
        card.addView(t, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        if (reactions.isEmpty()) {
            val e = TextView(this)
            e.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 600)
            e.text = "لسه محدش عمل قلب على حالتك"
            e.textSize = 11.5f
            e.setTextColor(0xB3FFFFFF.toInt())
            e.includeFontPadding = false
            e.gravity = Gravity.CENTER
            val eLp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            eLp.topMargin = dpi(16)
            card.addView(e, eLp)
        }

        reactions.take(12).forEach { p ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.layoutDirection = View.LAYOUT_DIRECTION_RTL
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpi(44))
            lp.topMargin = dpi(6)

            val ini = TextView(this)
            ini.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 900)
            ini.text = initialOf(p.first)
            ini.textSize = 11f
            ini.setTextColor(0xFFFFFFFF.toInt())
            ini.gravity = Gravity.CENTER
            ini.includeFontPadding = false
            ini.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
                intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), dpi(999).toFloat())
            row.addView(ini, LinearLayout.LayoutParams(dpi(30), dpi(30)))

            val nm = TextView(this)
            nm.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 700)
            nm.text = p.first
            nm.textSize = 12f
            nm.setTextColor(0xFFFFFFFF.toInt())
            nm.includeFontPadding = false
            nm.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            val nLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            nLp.marginStart = dpi(10)
            row.addView(nm, nLp)

            val h = TextView(this)
            h.typeface = com.mohmed.chat.nativeui.NativeStyle.fa(this)
            h.text = "\uF004"
            h.textSize = 12f
            h.setTextColor(0xFFFB7185.toInt())
            h.gravity = Gravity.CENTER
            row.addView(h, LinearLayout.LayoutParams(dpi(18), dpi(18)))
            card.addView(row, lp)
        }

        val cardLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        cardLp.gravity = Gravity.BOTTOM
        cardLp.leftMargin = dpi(10)
        cardLp.rightMargin = dpi(10)
        cardLp.bottomMargin = dpi(14)
        wrap.addView(card, cardLp)
        return wrap
    }

    private fun initialOf(name: String): String {
        val c = name.replace("@", "").take(1).uppercase()
        return if (c.isBlank()) "U" else c
    }

    private fun pill(text: String, top: Int, bottom: Int): TextView {
        val t = TextView(this)
        t.typeface = com.mohmed.chat.nativeui.NativeStyle.cairo(this, 900)
        t.text = text
        t.textSize = 12f
        t.setTextColor(0xFFFFFFFF.toInt())
        t.gravity = Gravity.CENTER
        t.includeFontPadding = false
        t.setPadding(dpi(18), dpi(10), dpi(18), dpi(10))
        t.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
            intArrayOf(top, bottom), dpi(14).toFloat())
        return t
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setMessage("هل تريد حذف حالتك؟")
            .setPositiveButton("حذف") { _, _ ->
                runCatching { StoryStore.remove(Store.meName) }
                Toast.makeText(this, "تم حذف حالتك", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun dpi(v: Int) = (v * resources.displayMetrics.density).toInt()
}
