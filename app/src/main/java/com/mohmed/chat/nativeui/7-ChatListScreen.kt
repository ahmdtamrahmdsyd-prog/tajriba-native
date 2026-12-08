package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.R

/**
 * شاشة قائمة المحادثات native — منقوله من الصفحه القديمه:
 * .hdr / شريط الحالات / .searchwrap / .chat-row-inner / زرار + العائم.
 * كل مقاس هنا من الـCSS نفسه (dp = CSS px).
 */
object ChatListScreen {

    const val BG = 0xFF030712.toInt()
    const val HDR_BG = 0xEB030712.toInt()          // rgba(3,7,18,.92)
    const val HDR_LINE = 0x0FFFFFFF.toInt()        // rgba(255,255,255,.06)
    const val GREEN = 0xFF34D399.toInt()
    const val GREEN_DOT = 0xFF10B981.toInt()
    const val HEAD_BTN_BG = 0xE60F172A.toInt()     // rgba(15,23,42,.9)
    const val HEAD_BTN_LINE = 0x12FFFFFF.toInt()   // rgba(255,255,255,.07)
    const val HEAD_BTN_ICON = 0xFFC4B5FD.toInt()
    const val STORIES_BG = 0x66020617.toInt()      // slate-950/40
    const val STORIES_LINE = 0x801E293B.toInt()    // slate-800/50
    const val STORY_RING = 0xFF8B5CF6.toInt()
    const val STORY_BG = 0xFF0F172A.toInt()
    const val PEER_RING = 0xFFEC4899.toInt()   // border-pink-500
    const val STORY_LABEL = 0xFFCBD5E1.toInt()
    const val SEARCH_BG = 0xD90F172A.toInt()       // rgba(15,23,42,.85)
    const val SEARCH_LINE = 0x12FFFFFF.toInt()
    const val SEARCH_HINT = 0xFF64748B.toInt()
    const val ROW_TOP = 0xFA111827.toInt()         // rgba(17,24,39,.98)
    const val ROW_BOTTOM = 0xFA0F172A.toInt()      // rgba(15,23,42,.98)
    const val ROW_LINE = 0x14FFFFFF.toInt()        // rgba(255,255,255,.08)
    const val ROW_AV_LINE = 0x4D60A5FA.toInt()     // rgba(96,165,250,.3)
    const val MUTED = 0xFF94A3B8.toInt()
    const val TIME = 0xFF64748B.toInt()
    const val RED = 0xFFEF4444.toInt()

    data class Row(
        val name: String,
        val last: String = "",
        val time: String = "",
        val unread: Int = 0,
        val online: Boolean = false,
        val avatar: Bitmap? = null,
        val verified: Boolean = false,
        val peer: String = ""
    )

    data class Model(
        val meName: String = "المحادثات",
        val meInitial: String = "U",
        val status: String = "متصل الآن",
        val storyLabel: String = "حالتك",
        val storyPeers: List<String> = emptyList(),
        val storyPeersPhoto: android.graphics.Bitmap? = null,
        val searchHint: String = "ابحث باسم المستخدم (مثال: user@)...",
        val rows: List<Row> = emptyList(),
        val meAvatar: android.graphics.Bitmap? = null,
        val emptyText: String = ""
    )

    /** أفعال الشاشه — الشاشه بترسم، واللى بيستخدمها هو اللى بيحدد يعمل إيه. */
    class Handlers(
        val onRow: (Int) -> Unit = {},
        val onDelete: (String) -> Unit = {},
        val onNewChat: () -> Unit = {},
        val onProfile: () -> Unit = {},
        val onSearch: () -> Unit = {},
        val onMyStory: () -> Unit = {},
        val onPeerStory: (String) -> Unit = {}
    )

    fun build(ctx: Context, m: Model, h: Handlers = Handlers()): View {
        val s = NativeStyle
        val root = FrameLayout(ctx)
        root.setBackgroundColor(BG)

        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // ===== الهيدر =====
        val hdr = LinearLayout(ctx)
        hdr.orientation = LinearLayout.HORIZONTAL
        hdr.gravity = Gravity.CENTER_VERTICAL
        hdr.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 14f), s.dpi(ctx, 16f), s.dpi(ctx, 14f))
        hdr.background = NativeStyle.Box(
            ctx, 0f, fillSolid = HDR_BG, strokeColor = HDR_LINE, strokeWidthPx = s.dp(ctx, 1f)
        )
        // خط تحت الهيدر بس
        hdr.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: android.graphics.Canvas) {
                p.color = HDR_BG
                c.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
                p.color = HDR_LINE
                c.drawRect(bounds.left.toFloat(), (bounds.bottom - s.dp(ctx, 1f)), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        col.addView(hdr, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 75f)))

        // أفاتار حسابي 46×46 — box-shadow:0 8px 20px rgba(37,99,235,.35) + border:1px rgba(147,197,253,.35)
        val avFrame = FrameLayout(ctx)
        val meAv = m.meAvatar
        if (meAv != null) {
            // زي الويب: صورة الحساب لو موجوده، والحرف بس لما مفيش صوره
            avFrame.addView(
                LoginScreen.RoundLogoView(ctx, meAv, s.dp(ctx, 16f)),
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        } else {
            val av = s.text(ctx, m.meInitial, 16f, 0xFFFFFFFF.toInt(), 900)
            av.gravity = Gravity.CENTER
            av.background = NativeStyle.DiagGradient(
                intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), s.dp(ctx, 16f),
                glowColor = 0x592563EB, glowDy = s.dp(ctx, 8f), glowBlur = s.dp(ctx, 20f), glowSpread = 0f
            )
            avFrame.addView(av, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        avFrame.background = NativeStyle.Box(
            ctx, s.dp(ctx, 16f), strokeColor = 0x5993C5FD, strokeWidthPx = s.dp(ctx, 1f)
        )
        val avLp = LinearLayout.LayoutParams(s.dpi(ctx, 46f), s.dpi(ctx, 46f))

        val mid = LinearLayout(ctx)
        mid.orientation = LinearLayout.VERTICAL
        mid.gravity = Gravity.CENTER_VERTICAL
        val midLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        midLp.marginStart = s.dpi(ctx, 12f)
        midLp.marginEnd = s.dpi(ctx, 12f)

        val name = s.text(ctx, m.meName, 15f, 0xFFFFFFFF.toInt(), 900)
        name.letterSpacing = 0.2f / 15f
        name.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        mid.addView(name, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 19f)))

        val subRow = LinearLayout(ctx)
        subRow.orientation = LinearLayout.HORIZONTAL
        subRow.gravity = Gravity.CENTER_VERTICAL
        val subLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dpi(ctx, 16f))
        subLp.topMargin = s.dpi(ctx, 3f)
        subLp.gravity = Gravity.RIGHT
        mid.addView(subRow, subLp)

        // .hdr-dot: 7×7 + box-shadow:0 0 0 3px rgba(16,185,129,.15)
        val dotRing = FrameLayout(ctx)
        dotRing.background = NativeStyle.Box(ctx, s.dp(ctx, 7f), fillSolid = 0x2610B981)
        val dot = View(ctx)
        dot.background = NativeStyle.Box(ctx, s.dp(ctx, 4f), fillSolid = GREEN_DOT)
        val dotInner = FrameLayout.LayoutParams(s.dpi(ctx, 7f), s.dpi(ctx, 7f))
        dotInner.gravity = Gravity.CENTER
        dotRing.addView(dot, dotInner)
        val status = s.text(ctx, m.status, 10.5f, GREEN, 700)
        val stLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        stLp.marginEnd = s.dpi(ctx, 6f)
        subRow.addView(status, stLp)
        subRow.addView(dotRing, LinearLayout.LayoutParams(s.dpi(ctx, 13f), s.dpi(ctx, 13f)))

        val newBtn = s.iconView(ctx, "\uF044", 14f, HEAD_BTN_ICON)
        newBtn.background = NativeStyle.Box(ctx, s.dp(ctx, 14f), fillSolid = HEAD_BTN_BG, strokeColor = HEAD_BTN_LINE)
        newBtn.setOnClickListener { h.onNewChat() }
        hdr.addView(newBtn, LinearLayout.LayoutParams(s.dpi(ctx, 42f), s.dpi(ctx, 42f)))
        hdr.addView(mid, midLp)
        avFrame.setOnClickListener { h.onProfile() }
        hdr.addView(avFrame, avLp)
        // ترتيب بصري: الاسم في النص، الزرار شمال، الأفاتار يمين (زي الصفحه RTL)

        // ===== شريط الحالات =====
        val storiesWrap = LinearLayout(ctx)
        storiesWrap.orientation = LinearLayout.VERTICAL
        storiesWrap.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 12f), s.dpi(ctx, 16f), s.dpi(ctx, 8f))
        storiesWrap.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: android.graphics.Canvas) {
                p.color = STORIES_BG
                c.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
                p.color = STORIES_LINE
                c.drawRect(bounds.left.toFloat(), (bounds.bottom - s.dp(ctx, 1f)), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        col.addView(storiesWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 104f)))

        val storiesRow = LinearLayout(ctx)
        storiesRow.orientation = LinearLayout.HORIZONTAL
        storiesRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        storiesRow.setPadding(0, s.dpi(ctx, 4f), 0, s.dpi(ctx, 4f))
        storiesWrap.addView(storiesRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 83f)))

        val mine = LinearLayout(ctx)
        mine.orientation = LinearLayout.VERTICAL
        mine.gravity = Gravity.CENTER_HORIZONTAL
        val circle = FrameLayout(ctx)
        // w-14 h-14 rounded-full p-0.5 border-2 border-dashed border-blue-500 bg-slate-900
        circle.background = NativeStyle.Box(
            ctx, s.dp(ctx, 28f), fillSolid = STORY_BG, strokeColor = STORY_RING,
            strokeWidthPx = s.dp(ctx, 2f), dashOnPx = s.dp(ctx, 6f), dashOffPx = s.dp(ctx, 4f)
        )
        // <div class="absolute inset-0 bg-black/40"> + fa-plus
        val veil = FrameLayout(ctx)
        // bg-black/40 دايره كامله جوه الدايره
        veil.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: android.graphics.Canvas) {
                val b = bounds
                p.color = 0x66000000
                c.drawCircle(b.exactCenterX(), b.exactCenterY(), Math.min(b.width(), b.height()) / 2f, p)
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        val veilLp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        veilLp.setMargins(s.dpi(ctx, 2f), s.dpi(ctx, 2f), s.dpi(ctx, 2f), s.dpi(ctx, 2f))
        circle.addView(veil, veilLp)
        val plus = s.iconView(ctx, "\u002B", 10f, 0xFFFFFFFF.toInt())
        veil.addView(plus, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        mine.setOnClickListener { h.onMyStory() }
        mine.addView(circle, LinearLayout.LayoutParams(s.dpi(ctx, 56f), s.dpi(ctx, 56f)))
        val lbl = s.text(ctx, m.storyLabel, 10f, STORY_LABEL, 700)
        val lblLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lblLp.topMargin = s.dpi(ctx, 4f)
        mine.addView(lbl, lblLp)
        val sep = View(ctx)
        sep.setBackgroundColor(0xFF1E293B.toInt())
        val sepLp = LinearLayout.LayoutParams(s.dpi(ctx, 1f), s.dpi(ctx, 32f))
        sepLp.marginStart = s.dpi(ctx, 12f)
        sepLp.marginEnd = s.dpi(ctx, 12f)
        // حالات الأصدقاء — الصفحه بتبنيها وقت التشغيل من chat_stories
        m.storyPeers.forEach { peer ->
            val pCard = LinearLayout(ctx)
            pCard.orientation = LinearLayout.VERTICAL
            pCard.gravity = Gravity.CENTER_HORIZONTAL
            val ring = FrameLayout(ctx)
            // دايره مقصوصه بالكامل: خلفيه + صوره مقصوصه دايره + الحلقه — مفيش أي حافه مستقيمه
            ring.background = object : android.graphics.drawable.Drawable() {
                private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                private val st = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE }
                override fun draw(c: android.graphics.Canvas) {
                    val b = bounds
                    val cx = b.exactCenterX()
                    val cy = b.exactCenterY()
                    val r = Math.min(b.width(), b.height()) / 2f
                    p.shader = null
                    p.color = STORY_BG
                    c.drawCircle(cx, cy, r, p)
                    val bm = m.storyPeersPhoto
                    if (bm != null) {
                        val inner = r - s.dp(ctx, 4f)
                        val bs = android.graphics.BitmapShader(bm, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
                        val sc = Math.max(inner * 2f / bm.width, inner * 2f / bm.height)
                        val mat = android.graphics.Matrix()
                        mat.setScale(sc, sc)
                        mat.postTranslate(cx - bm.width * sc / 2f, cy - bm.height * sc / 2f)
                        bs.setLocalMatrix(mat)
                        p.shader = bs
                        c.drawCircle(cx, cy, inner, p)
                        p.shader = null
                    }
                    st.color = PEER_RING
                    st.strokeWidth = s.dp(ctx, 2f)
                    c.drawCircle(cx, cy, r - st.strokeWidth / 2f, st)
                }
                override fun setAlpha(a: Int) {}
                override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
                @Deprecated("Deprecated in Java")
                override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
            }
            ring.clipChildren = false
            pCard.addView(ring, LinearLayout.LayoutParams(s.dpi(ctx, 56f), s.dpi(ctx, 56f)))
            val pLbl = s.text(ctx, peer, 10f, STORY_LABEL, 700)
            val pLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            pLp.topMargin = s.dpi(ctx, 4f)
            pCard.addView(pLbl, pLp)
            pCard.setOnClickListener { h.onPeerStory(peer) }
            val cLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            cLp.marginEnd = s.dpi(ctx, 12f)
            storiesRow.addView(pCard, cLp)
        }
        sepLp.marginStart = 0
        storiesRow.addView(sep, sepLp)
        storiesRow.addView(mine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // ===== البحث =====
        val searchWrap = LinearLayout(ctx)
        searchWrap.orientation = LinearLayout.HORIZONTAL
        searchWrap.gravity = Gravity.CENTER_VERTICAL
        searchWrap.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 14f), s.dpi(ctx, 16f), s.dpi(ctx, 6f))
        searchWrap.setOnClickListener { h.onSearch() }
        col.addView(searchWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 68f)))

        val searchBtn = s.iconView(ctx, "\uF002", 13f, 0xFFFFFFFF.toInt())
        searchBtn.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), s.dp(ctx, 16f),
            glowColor = 0x593B82F6, glowDy = s.dp(ctx, 8f), glowBlur = s.dp(ctx, 20f), glowSpread = 0f
        )
        searchWrap.addView(searchBtn, LinearLayout.LayoutParams(s.dpi(ctx, 48f), s.dpi(ctx, 48f)))

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(s.dpi(ctx, 14f), 0, s.dpi(ctx, 14f), 0)
        box.background = NativeStyle.Box(ctx, s.dp(ctx, 18f), fillSolid = SEARCH_BG, strokeColor = SEARCH_LINE)
        val boxLp = LinearLayout.LayoutParams(0, s.dpi(ctx, 48f), 1f)
        boxLp.marginStart = s.dpi(ctx, 9f)
        searchWrap.addView(box, boxLp)

        val hint = s.text(ctx, m.searchHint, 12.5f, SEARCH_HINT, 600)
        hint.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val hintLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        hintLp.marginEnd = s.dpi(ctx, 10f)
        box.addView(hint, hintLp)
        val mag = s.iconView(ctx, "\uF002", 12f, SEARCH_HINT)
        box.addView(mag, LinearLayout.LayoutParams(s.dpi(ctx, 14f), s.dpi(ctx, 14f)))

        // ===== القايمة =====
        val list = LinearLayout(ctx)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 8f), s.dpi(ctx, 16f), 0)
        col.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        m.rows.forEachIndexed { i, row ->
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 84f))
            if (i > 0) lp.topMargin = s.dpi(ctx, 10f)
            val rv = rowView(ctx, row)
            rv.setOnClickListener { h.onRow(i) }
            rv.setOnLongClickListener {
                android.app.AlertDialog.Builder(ctx)
                    .setMessage("حذف المحادثة من القائمة؟")
                    .setPositiveButton("حذف") { _, _ -> h.onDelete(row.peer) }
                    .setNegativeButton("إلغاء", null)
                    .show()
                true
            }
            list.addView(rv, lp)
        }
        if (m.rows.isEmpty() && m.emptyText.isNotBlank()) {
            val et = s.text(ctx, m.emptyText, 11.5f, MUTED, 600)
            et.gravity = Gravity.RIGHT
            et.setPadding(0, s.dpi(ctx, 18f), 0, 0)
            list.addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        // ===== زرار + العائم =====
        val fab = s.iconView(ctx, "\u002B", 20f, 0xFFFFFFFF.toInt())
        fab.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), s.dp(ctx, 16f),
            glowColor = 0x593B82F6, glowDy = 0f, glowBlur = s.dp(ctx, 20f), glowSpread = 0f
        )
        val fabLp = FrameLayout.LayoutParams(s.dpi(ctx, 56f), s.dpi(ctx, 56f))
        fabLp.gravity = Gravity.BOTTOM or Gravity.LEFT
        fabLp.leftMargin = s.dpi(ctx, 24f)
        fabLp.bottomMargin = s.dpi(ctx, 24f)
        fab.setOnClickListener { h.onNewChat() }
        root.addView(fab, fabLp)

        return root
    }

    private fun rowView(ctx: Context, r: Row): View {
        val s = NativeStyle
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setPadding(s.dpi(ctx, 14f), s.dpi(ctx, 12f), s.dpi(ctx, 14f), s.dpi(ctx, 12f))
        card.clipToOutline = true
        card.background = NativeStyle.Box(
            ctx, s.dp(ctx, 22f),
            fillTop = ROW_TOP, fillBottom = ROW_BOTTOM, strokeColor = ROW_LINE,
            glowColor = 0xCC000000.toInt(), glowDy = s.dp(ctx, 20f), glowBlur = s.dp(ctx, 50f), glowSpread = -s.dp(ctx, 10f)
        )

        // الأفاتار على اليمين (RTL): بنضيفه الأول في تخطيط LTR ونظبط الأوزان
        val av = FrameLayout(ctx)
        av.background = NativeStyle.Box(ctx, s.dp(ctx, 16f), fillSolid = 0xFF7C3AED.toInt(), strokeColor = ROW_AV_LINE)
        val avBitmap = r.avatar
        if (avBitmap != null) {
            val iv = LoginScreen.RoundLogoView(ctx, avBitmap, s.dp(ctx, 16f))
            av.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            // مفيش صوره: الحرف الأول زي الويب، مش أيقونة التطبيق
            val ini = s.text(ctx, (r.name.replace("@", "").firstOrNull() ?: 'U').toString().uppercase(), 15f, 0xFFFFFFFF.toInt(), 900)
            ini.gravity = Gravity.CENTER
            av.addView(ini, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val avLp2 = LinearLayout.LayoutParams(s.dpi(ctx, 48f), s.dpi(ctx, 48f))
        avLp2.marginEnd = s.dpi(ctx, 14f)

        val texts = LinearLayout(ctx)
        texts.orientation = LinearLayout.VERTICAL
        // الصفحه: عامود النص قاعد على أرضية الكارت (مقيس من الاسكرين شوت)
        texts.gravity = Gravity.BOTTOM
        val textsLp = LinearLayout.LayoutParams(0, s.dpi(ctx, 48f), 1f)
        textsLp.marginEnd = s.dpi(ctx, 12f)

        // DOM: [.pres-dot, h4.chat-name] بفاصل gap-1، والدوت عليه margin-right:6px
        val nameRow = LinearLayout(ctx)
        nameRow.orientation = LinearLayout.HORIZONTAL
        nameRow.gravity = Gravity.CENTER_VERTICAL
        val pdot = View(ctx)
        pdot.background = NativeStyle.Box(ctx, s.dp(ctx, 4f), fillSolid = if (r.online) GREEN_DOT else RED)
        val pdotLp = LinearLayout.LayoutParams(s.dpi(ctx, 7f), s.dpi(ctx, 7f))
        pdotLp.rightMargin = s.dpi(ctx, 6f)
        nameRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val nm = s.text(ctx, r.name, 13f, 0xFFFFFFFF.toInt(), 900)
        nm.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val nmLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dpi(ctx, 18f))
        nmLp.marginEnd = s.dpi(ctx, 4f)
        nameRow.addView(nm, nmLp)
        if (r.verified) {
            val vb = s.text(ctx, "\u2713", 10f, 0xFF38BDF8.toInt(), 900)
            vb.gravity = Gravity.CENTER
            nameRow.addView(vb, LinearLayout.LayoutParams(s.dpi(ctx, 14f), s.dpi(ctx, 14f)))
        }
        nameRow.addView(pdot, pdotLp)
        texts.addView(nameRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 18f)))

        val last = s.text(ctx, r.last, 11.5f, MUTED, 500)
        last.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val lastLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 17f))
        lastLp.topMargin = s.dpi(ctx, 4f)
        texts.addView(last, lastLp)

        // الصفحه RTL: الوقت في أقصى الشمال، وبعده شارة غير المقروء، وبعدين النص، والأفاتار يمين
        card.addView(av, avLp2)
        card.addView(texts, textsLp)
        if (r.unread > 0) {
            val b = s.text(ctx, r.unread.toString(), 10f, 0xFFFFFFFF.toInt(), 900)
            b.background = NativeStyle.Box(ctx, s.dp(ctx, 10f), fillSolid = 0xFF2563EB.toInt())
            val bLp = LinearLayout.LayoutParams(s.dpi(ctx, 20f), s.dpi(ctx, 20f))
            bLp.marginStart = s.dpi(ctx, 12f)
            card.addView(b, bLp)
        }
        if (r.time.isNotEmpty()) {
            val t = s.text(ctx, r.time, 9f, TIME, 700)
            val tLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            tLp.marginStart = s.dpi(ctx, 12f)
            card.addView(t, tLp)
        }
        return card
    }
}

