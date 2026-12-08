package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.R
import com.mohmed.chat.Layout
import com.mohmed.chat.Theme

/**
 * شاشة قائمة المحادثات native — منقوله من الصفحه القديمه:
 * .hdr / شريط الحالات / .searchwrap / .chat-row-inner / زرار + العائم.
 * كل مقاس هنا من الـCSS نفسه (dp = CSS px).
 */
object ChatListScreen {

    val BG: Int get() = Theme.color("bg", 0xFF030712.toInt())
    val HDR_BG: Int get() = Theme.color("hdr_bg", 0xEB030712.toInt())
    const val HDR_LINE = 0x0FFFFFFF.toInt()        // rgba(255,255,255,.06)
    val GREEN: Int get() = Theme.color("green", 0xFF34D399.toInt())
    const val GREEN_DOT = 0xFF10B981.toInt()
    const val HEAD_BTN_BG = 0xE60F172A.toInt()     // rgba(15,23,42,.9)
    const val HEAD_BTN_LINE = 0x12FFFFFF.toInt()   // rgba(255,255,255,.07)
    val HEAD_BTN_ICON: Int get() = Theme.color("head_btn_icon", 0xFFC4B5FD.toInt())
    const val STORIES_BG = 0x66020617.toInt()      // slate-950/40
    const val STORIES_LINE = 0x801E293B.toInt()    // slate-800/50
    val STORY_RING: Int get() = Theme.color("story_ring", 0xFF8B5CF6.toInt())
    val STORY_BG: Int get() = Theme.color("story_bg", 0xFF0F172A.toInt())
    val PEER_RING: Int get() = Theme.color("peer_ring", 0xFFEC4899.toInt())
    const val STORY_LABEL = 0xFFCBD5E1.toInt()
    const val SEARCH_BG = 0xD90F172A.toInt()       // rgba(15,23,42,.85)
    const val SEARCH_LINE = 0x12FFFFFF.toInt()
    const val SEARCH_HINT = 0xFF64748B.toInt()
    val ROW_TOP: Int get() = Theme.color("row_top", 0xFA111827.toInt())
    val ROW_BOTTOM: Int get() = Theme.color("row_bottom", 0xFA0F172A.toInt())
    val ROW_LINE: Int get() = Theme.color("row_line", 0x14FFFFFF.toInt())
    val ROW_AV_LINE: Int get() = Theme.color("row_avatar_line", 0x4DA78BFA.toInt())
    val MUTED: Int get() = Theme.color("muted", 0xFF94A3B8.toInt())
    val TIME: Int get() = Theme.color("time", 0xFF64748B.toInt())
    val RED: Int get() = Theme.color("red", 0xFFEF4444.toInt())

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
        val emptyTitle: String = "لا توجد محادثات بعد",
        val emptySub: String = "ابحث باسم المستخدم من فوق وابدأ أول محادثة، وكل رسايلك هتظهر هنا.",
        val meAvatar: android.graphics.Bitmap? = null,
        val meVerified: Boolean = false,
        val emptyText: String = "",
        val notifBlocked: Boolean = false,
        val notifBlockedText: String = "الإشعارات مقفولة — اضغط هنا لتفعيلها عشان توصلك الرسايل وانت برّه التطبيق",
    )

    /** أفعال الشاشه — الشاشه بترسم، واللى بيستخدمها هو اللى بيحدد يعمل إيه. */
    class Handlers(
        val onRow: (Int) -> Unit = {},
        val onDelete: (String) -> Unit = {},
        val onNewChat: () -> Unit = {},
        val onProfile: () -> Unit = {},
        val onSearch: () -> Unit = {},
        val onMyStory: () -> Unit = {},
        val onPeerStory: (String) -> Unit = {},
        val onNotifFix: () -> Unit = {}
    )

    /** علامة التوثيق: دايره مسننه بلون الأكسنت وجواها صح أبيض — مرسومه بالكود مش من فونت. */
    private class VerifiedBadge(ctx: Context, private val side: Int, private val tint: Int) : View(ctx) {
        private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        private val star = android.graphics.Path()
        private val check = android.graphics.Path()

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(side, side)
        }

        override fun onDraw(c: android.graphics.Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w / 2f
            val cy = h / 2f
            val r = Math.min(w, h) / 2f
            val teeth = 11
            star.reset()
            for (i in 0 until teeth * 2) {
                val ang = Math.toRadians(i * 180.0 / teeth - 90.0)
                val rr = if (i % 2 == 0) r else r * 0.82f
                val x = cx + (Math.cos(ang) * rr).toFloat()
                val y = cy + (Math.sin(ang) * rr).toFloat()
                if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            p.style = android.graphics.Paint.Style.FILL
            p.color = tint
            c.drawPath(star, p)

            check.reset()
            check.moveTo(cx - r * 0.44f, cy + r * 0.04f)
            check.lineTo(cx - r * 0.10f, cy + r * 0.36f)
            check.lineTo(cx + r * 0.46f, cy - r * 0.34f)
            p.style = android.graphics.Paint.Style.STROKE
            p.strokeWidth = Math.max(1.6f, r * 0.26f)
            p.strokeCap = android.graphics.Paint.Cap.ROUND
            p.strokeJoin = android.graphics.Paint.Join.ROUND
            p.color = 0xFFFFFFFF.toInt()
            c.drawPath(check, p)
        }
    }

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
        hdr.setPadding(s.dpi(ctx, Layout.num("chat_list.header.pad_x_dp", 16f)), s.dpi(ctx, Layout.num("chat_list.header.pad_y_dp", 9f)), s.dpi(ctx, Layout.num("chat_list.header.pad_x_dp", 16f)), s.dpi(ctx, Layout.num("chat_list.header.pad_y_dp", 9f)))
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
        col.addView(hdr, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, Layout.num("chat_list.header.height_dp", 64f))))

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
            val av = s.text(ctx, m.meInitial, 18f, 0xFFFFFFFF.toInt(), 900)
            av.gravity = Gravity.CENTER
            av.background = NativeStyle.DiagGradient(
                intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), s.dp(ctx, 16f),
                glowColor = 0x59A78BFA, glowDy = s.dp(ctx, 8f), glowBlur = s.dp(ctx, 20f), glowSpread = 0f
            )
            avFrame.addView(av, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        avFrame.background = NativeStyle.Box(
            ctx, s.dp(ctx, 16f), strokeColor = 0x59C4B5FD, strokeWidthPx = s.dp(ctx, 1f)
        )
        val avSize = Layout.num("chat_list.header.avatar_dp", 46f)
        val avLp = LinearLayout.LayoutParams(s.dpi(ctx, avSize), s.dpi(ctx, avSize))

        val mid = LinearLayout(ctx)
        mid.orientation = LinearLayout.VERTICAL
        mid.gravity = Gravity.CENTER_VERTICAL
        val midLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        midLp.marginStart = s.dpi(ctx, 12f)
        midLp.marginEnd = s.dpi(ctx, 12f)

        // الاسم وعلامة التوثيق جنبه، وارتفاع يكفي الخط من غير قص
        val nameRow = LinearLayout(ctx)
        nameRow.orientation = LinearLayout.HORIZONTAL
        nameRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        nameRow.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        // العلامه جلايف من فونت الأيقونات، وكل حاجه فيها من مستند الشكل
        var bBadge: android.view.View? = null
        var bLp: LinearLayout.LayoutParams? = null
        if (m.meVerified && Layout.flag("chat_list.header.show_badge", true)) {
            val bSize = Layout.num("chat_list.header.badge.size_sp", 15f)
            bBadge = s.iconView(
                ctx,
                Layout.text("chat_list.header.badge.icon", "\uF058"),
                bSize,
                Layout.color("chat_list.header.badge.color", ChatScreen.BADGE)
            )
            val bBox = bSize + 4f
            bLp = LinearLayout.LayoutParams(s.dpi(ctx, bBox), s.dpi(ctx, bBox))
            bLp.marginStart = s.dpi(ctx, Layout.num("chat_list.header.badge.gap_dp", 6f))
            bLp.gravity = when (Layout.text("chat_list.header.badge.vertical_align", "center")) {
                "top" -> Gravity.TOP
                "bottom" -> Gravity.BOTTOM
                else -> Gravity.CENTER_VERTICAL
            }
        }
        val name = s.text(ctx, m.meName, Layout.num("chat_list.header.name_sp", 18f), 0xFFFFFFFF.toInt(), 900)
        name.letterSpacing = 0.2f / 15f
        name.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        name.includeFontPadding = false
        // العلامه على شمال الاسم: في صف RTL اللي بيتضاف بعد الاسم بيقع على شماله
        val nameLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dpi(ctx, 26f))
        val badgeFirst = Layout.text("chat_list.header.badge.side", "left") == "right"
        val showName = Layout.flag("chat_list.header.show_name", true)
        if (badgeFirst && bBadge != null && bLp != null) nameRow.addView(bBadge, bLp)
        if (showName) nameRow.addView(name, nameLp)
        if (!badgeFirst && bBadge != null && bLp != null) nameRow.addView(bBadge, bLp)
        // حمايه: الاسم الطويل بيتقص بنقط بدل ما يزق العلامه بره الصف
        name.ellipsize = android.text.TextUtils.TruncateAt.END
        name.maxLines = 1
        val badgeView = bBadge
        val badgeParams = bLp
        if (badgeView != null && badgeParams != null) {
            nameRow.post {
                val avail = nameRow.width
                if (avail > 0) {
                    val reserve = badgeParams.width + badgeParams.marginStart
                    name.maxWidth = maxOf(s.dpi(ctx, 48f), avail - reserve)
                }
            }
        }
        mid.addView(nameRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 26f)))

        val subRow = LinearLayout(ctx)
        subRow.orientation = LinearLayout.HORIZONTAL
        subRow.gravity = Gravity.CENTER_VERTICAL
        val subLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dpi(ctx, 16f))
        subLp.topMargin = s.dpi(ctx, 3f)
        subLp.gravity = Gravity.RIGHT
        if (Layout.flag("chat_list.header.show_status", true)) mid.addView(subRow, subLp)

        // .hdr-dot: 7×7 + box-shadow:0 0 0 3px rgba(16,185,129,.15)
        val dotRing = FrameLayout(ctx)
        dotRing.background = NativeStyle.Box(ctx, s.dp(ctx, 7f), fillSolid = 0x2610B981)
        val dot = View(ctx)
        dot.background = NativeStyle.Box(ctx, s.dp(ctx, 4f), fillSolid = GREEN_DOT)
        val dotInner = FrameLayout.LayoutParams(s.dpi(ctx, 7f), s.dpi(ctx, 7f))
        dotInner.gravity = Gravity.CENTER
        dotRing.addView(dot, dotInner)
        val status = s.text(ctx, m.status, Layout.num("chat_list.header.status_sp", 12f), GREEN, 700)
        val stLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        stLp.marginEnd = s.dpi(ctx, 6f)
        subRow.addView(status, stLp)
        subRow.addView(dotRing, LinearLayout.LayoutParams(s.dpi(ctx, 13f), s.dpi(ctx, 13f)))

        val newBtn = s.iconView(ctx, "\uF044", 14f, HEAD_BTN_ICON)
        newBtn.background = NativeStyle.Box(ctx, s.dp(ctx, 14f), fillSolid = HEAD_BTN_BG, strokeColor = HEAD_BTN_LINE)
        newBtn.setOnClickListener { h.onNewChat() }
        // الترتيب والجهات من مستند الشكل، والافتراضي زي الحالي بالحرف
        hdr.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        avFrame.setOnClickListener { h.onProfile() }
        val avatarSide = Layout.text("chat_list.header.avatar_side", "right")
        val order = if (avatarSide == "left")
            Layout.list("chat_list.header.order_left", listOf("new_button", "middle", "avatar"))
        else Layout.list("chat_list.header.order", listOf("avatar", "middle", "new_button"))
        for (part in order) {
            when (part) {
                "avatar" -> if (Layout.flag("chat_list.header.show_avatar", true)) hdr.addView(avFrame, avLp)
                "middle" -> hdr.addView(mid, midLp)
                "new_button" -> if (Layout.flag("chat_list.header.show_new_button", true))
                    hdr.addView(newBtn, LinearLayout.LayoutParams(s.dpi(ctx, 42f), s.dpi(ctx, 42f)))
            }
        }
        // أزرار من مستند الشاشات: مكانها وأيقونتها وشاشتها من السيرفر، من غير بيلد
        val hostAct = ctx as? android.app.Activity
        if (hostAct != null) {
            for (sb in com.mohmed.chat.Screens.buttons("chat_list.header")) {
                val sbView = s.iconView(
                    ctx,
                    sb.icon.ifBlank { "\uF013" },
                    Layout.num("chat_list.header.server_icon_sp", 15f),
                    HEAD_BTN_ICON
                )
                sbView.background = NativeStyle.Box(ctx, s.dp(ctx, 14f), fillSolid = HEAD_BTN_BG, strokeColor = HEAD_BTN_LINE)
                sbView.setOnClickListener { com.mohmed.chat.Screens.run(hostAct, sb) }
                val sbLp = LinearLayout.LayoutParams(s.dpi(ctx, 42f), s.dpi(ctx, 42f))
                sbLp.marginStart = s.dpi(ctx, 8f)
                hdr.addView(sbView, sbLp)
            }
        }
        // الأدمن: صندوق الرسائل جوه التطبيق على طول
        if (hostAct != null && com.mohmed.chat.Store.meName.trim().removePrefix("@").equals("admin", true)) {
            val inb = s.iconView(ctx, "\uF0E0", Layout.num("chat_list.header.inbox_icon_sp", 15f), HEAD_BTN_ICON)
            inb.background = NativeStyle.Box(ctx, s.dp(ctx, 14f), fillSolid = HEAD_BTN_BG, strokeColor = HEAD_BTN_LINE)
            inb.setOnClickListener { com.mohmed.chat.Screens.inbox(hostAct) }
            val inbLp = LinearLayout.LayoutParams(s.dpi(ctx, 42f), s.dpi(ctx, 42f))
            inbLp.marginStart = s.dpi(ctx, 8f)
            hdr.addView(inb, inbLp)
        }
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
        col.addView(storiesWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, Layout.num("chat_list.stories.height_dp", 104f))))

        val storiesRow = LinearLayout(ctx)
        storiesRow.orientation = LinearLayout.HORIZONTAL
        // الحالات تبدأ من الشمال خالص، وزرار "حالة +" آخر واحد على اليمين
        val storiesLeft = Layout.text("chat_list.stories.side", "right") == "left"
        storiesRow.layoutDirection = if (storiesLeft) android.view.View.LAYOUT_DIRECTION_LTR else android.view.View.LAYOUT_DIRECTION_RTL
        storiesRow.gravity = Gravity.CENTER_VERTICAL or (if (storiesLeft) Gravity.LEFT else Gravity.RIGHT)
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
        val storyCircle = Layout.num("chat_list.stories.circle_dp", 56f)
        mine.addView(circle, LinearLayout.LayoutParams(s.dpi(ctx, storyCircle), s.dpi(ctx, storyCircle)))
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
        // RTL طبيعي: حالتي الأول على اليمين، بعده الفاصل، وبعدهم حالات الناس ناحية الشمال
        val showMine = Layout.flag("chat_list.stories.show_mine", true)
        if (showMine) storiesRow.addView(mine, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (Layout.flag("chat_list.stories.show_separator", true)) {
            val at = if (showMine) 1 else 0
            storiesRow.addView(sep, at, sepLp)
        }

        // ===== تنبيه إن الإشعارات مقفوله =====
        if (m.notifBlocked) {
            val warn = LinearLayout(ctx)
            warn.orientation = LinearLayout.HORIZONTAL
            warn.gravity = Gravity.CENTER_VERTICAL
            warn.setPadding(s.dpi(ctx, 14f), s.dpi(ctx, 11f), s.dpi(ctx, 14f), s.dpi(ctx, 11f))
            warn.background = NativeStyle.Box(
                ctx, s.dp(ctx, 14f),
                fillSolid = 0xFF2A1B0C.toInt(),
                strokeColor = 0x66F59E0B,
                strokeWidthPx = s.dp(ctx, 1f)
            )
            val dot = TextView(ctx)
            dot.text = "!"
            dot.typeface = NativeStyle.cairo(ctx, 900)
            dot.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11f)
            dot.setTextColor(0xFF1A1206.toInt())
            dot.gravity = Gravity.CENTER
            dot.background = NativeStyle.Box(ctx, s.dp(ctx, 8f), fillSolid = 0xFFFBBF24.toInt())
            warn.addView(dot, LinearLayout.LayoutParams(s.dpi(ctx, 16f), s.dpi(ctx, 16f)))
            val wt = s.text(ctx, m.notifBlockedText, 11f, 0xFFFDE68A.toInt(), 700)
            wt.gravity = Gravity.CENTER_VERTICAL or Gravity.START
            val wtLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            wtLp.marginStart = s.dpi(ctx, 9f)
            warn.addView(wt, wtLp)
            warn.setOnClickListener { h.onNotifFix() }
            val wLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            wLp.leftMargin = s.dpi(ctx, 16f)
            wLp.rightMargin = s.dpi(ctx, 16f)
            wLp.topMargin = s.dpi(ctx, 8f)
            col.addView(warn, wLp)
        }

        // ===== البحث =====
        val searchWrap = LinearLayout(ctx)
        searchWrap.orientation = LinearLayout.HORIZONTAL
        // زي الويب بالحرف: dir=rtl، الصندوق يمين وزرار البحث شماله
        searchWrap.layoutDirection = View.LAYOUT_DIRECTION_RTL
        searchWrap.gravity = Gravity.CENTER_VERTICAL
        searchWrap.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 14f), s.dpi(ctx, 16f), s.dpi(ctx, 6f))
        searchWrap.setOnClickListener { h.onSearch() }
        col.addView(searchWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 68f)))

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(s.dpi(ctx, 14f), 0, s.dpi(ctx, 14f), 0)
        box.background = NativeStyle.Box(ctx, s.dp(ctx, 18f), fillSolid = SEARCH_BG, strokeColor = SEARCH_LINE)
        // الشكل المطلوب: خانة بحث واحده بعرض الشاشه والمكبّر جوّاها، مفيش زرار مربع جنبها
        val boxLp = LinearLayout.LayoutParams(0, s.dpi(ctx, 48f), 1f)
        searchWrap.addView(box, boxLp)

        val mag = s.iconView(ctx, "\uF002", 12f, SEARCH_HINT)
        box.addView(mag, LinearLayout.LayoutParams(s.dpi(ctx, 14f), s.dpi(ctx, 14f)))
        val hint = s.text(ctx, m.searchHint, 13f, SEARCH_HINT, 600)
        hint.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        val hintLp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        hintLp.marginStart = s.dpi(ctx, 10f)
        box.addView(hint, hintLp)

        // زرار البحث المربع اتشال: الخانه نفسها بتفتح البحث

        // ===== القايمة =====
        val list = LinearLayout(ctx)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(s.dpi(ctx, 16f), s.dpi(ctx, 8f), s.dpi(ctx, 16f), s.dpi(ctx, 96f))
        col.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        m.rows.forEachIndexed { i, row ->
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 72f))
            val rv = rowView(ctx, row)
            rv.setOnClickListener { h.onRow(i) }
            rv.setOnLongClickListener {
                Confirm.ask(
                    ctx, "حذف المحادثة",
                    "هتتشال من قايمتك انت بس، والرسايل بتفضل زي ما هي.",
                    "حذف", true
                ) { h.onDelete(row.peer) }
                true
            }
            list.addView(rv, lp)
            if (i < m.rows.size - 1) {
                // فاصل 1dp بيبدأ من حد النص ويسيب الأفاتار (52 + 14)
                val dv = View(ctx)
                dv.background = NativeStyle.Box(ctx, 0f, fillSolid = 0x14FFFFFF)
                val dlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 1f))
                dlp.rightMargin = s.dpi(ctx, 66f)
                list.addView(dv, dlp)
            }
        }
        if (m.rows.isEmpty() && m.emptyText.isNotBlank()) {
            val et = s.text(ctx, m.emptyText, 11.5f, MUTED, 600)
            et.gravity = Gravity.RIGHT
            et.setPadding(0, s.dpi(ctx, 18f), 0, 0)
            list.addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        } else if (m.rows.isEmpty()) {
            val empty = LinearLayout(ctx)
            empty.orientation = LinearLayout.VERTICAL
            empty.gravity = Gravity.CENTER
            empty.setPadding(s.dpi(ctx, 24f), s.dpi(ctx, 40f), s.dpi(ctx, 24f), s.dpi(ctx, 40f))
            empty.addView(EmptyArt.view(ctx), LinearLayout.LayoutParams(s.dpi(ctx, 186f), s.dpi(ctx, 144f)))
            val t1 = s.text(ctx, m.emptyTitle, 14f, 0xFFE2E8F0.toInt(), 900)
            t1.gravity = Gravity.CENTER
            val t1Lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            t1Lp.topMargin = s.dpi(ctx, 14f)
            empty.addView(t1, t1Lp)
            val t2 = s.text(ctx, m.emptySub, 11.5f, 0xFF64748B.toInt(), 600)
            t2.gravity = Gravity.CENTER
            t2.setLineSpacing(0f, 1.8f)
            val t2Lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            t2Lp.topMargin = s.dpi(ctx, 9f)
            empty.addView(t2, t2Lp)
            val newBtn = s.text(ctx, "محادثة جديدة", 11.5f, 0xFFFFFFFF.toInt(), 800)
            newBtn.gravity = Gravity.CENTER
            newBtn.setPadding(s.dpi(ctx, 22f), s.dpi(ctx, 12f), s.dpi(ctx, 22f), s.dpi(ctx, 12f))
            newBtn.background = NativeStyle.DiagGradient(
                intArrayOf(0xFF8B5CF6.toInt(), 0xFF7C3AED.toInt()), s.dp(ctx, 16f)
            )
            newBtn.setOnClickListener { h.onNewChat() }
            val btnLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            btnLp.topMargin = s.dpi(ctx, 12f)
            empty.addView(newBtn, btnLp)
            list.addView(empty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }

        // ===== زرار + العائم =====
        val fab = s.iconView(ctx, "\u002B", Layout.num("chat_list.fab.icon_sp", 20f), 0xFFFFFFFF.toInt())
        fab.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), s.dp(ctx, 16f),
            glowColor = 0x598B5CF6, glowDy = 0f, glowBlur = s.dp(ctx, 20f), glowSpread = 0f
        )
        val fabSize = Layout.num("chat_list.fab.size_dp", 56f)
        val fabRight = Layout.text("chat_list.fab.side", "left") == "right"
        val fabMargin = Layout.num("chat_list.fab.margin_dp", 16f)
        val fabLp = FrameLayout.LayoutParams(s.dpi(ctx, fabSize), s.dpi(ctx, fabSize))
        fabLp.gravity = Gravity.BOTTOM or (if (fabRight) Gravity.RIGHT else Gravity.LEFT)
        if (fabRight) fabLp.rightMargin = s.dpi(ctx, fabMargin) else fabLp.leftMargin = s.dpi(ctx, fabMargin)
        fabLp.bottomMargin = s.dpi(ctx, Layout.num("chat_list.fab.bottom_dp", 16f))
        fab.setOnClickListener { h.onNewChat() }
        if (Layout.flag("chat_list.fab.show", true)) root.addView(fab, fabLp)

        return root
    }

    private fun rowView(ctx: Context, r: Row): View {
        val s = NativeStyle
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        // 72 - (10+10) = 52 = ارتفاع الأفاتار بالظبط، فمفيش قص ولا تزحلق
        card.setPadding(s.dpi(ctx, Layout.num("chat_list.row.pad_x_dp", 14f)), s.dpi(ctx, Layout.num("chat_list.row.pad_y_dp", 10f)), s.dpi(ctx, Layout.num("chat_list.row.pad_x_dp", 14f)), s.dpi(ctx, Layout.num("chat_list.row.pad_y_dp", 10f)))
        // صف مسطح زي واتساب: من غير كارت ولا وميض أبيض، ريبـل بس
        card.background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x24FFFFFF), null, null
        )

        // الأفاتار على اليمين (RTL): بنضيفه الأول في تخطيط LTR ونظبط الأوزان
        val av = FrameLayout(ctx)
        av.background = NativeStyle.Box(ctx, s.dp(ctx, Layout.num("chat_list.row.avatar_radius_dp", 16f)), fillSolid = 0xFF7C3AED.toInt(), strokeColor = ROW_AV_LINE)
        val avBitmap = r.avatar
        if (avBitmap != null) {
            val iv = LoginScreen.RoundLogoView(ctx, avBitmap, s.dp(ctx, Layout.num("chat_list.row.avatar_radius_dp", 16f)))
            av.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            // مفيش صوره: الحرف الأول زي الويب، مش أيقونة التطبيق
            val ini = s.text(ctx, (r.name.replace("@", "").firstOrNull() ?: 'U').toString().uppercase(), Layout.num("chat_list.row.avatar_initial_sp", 15f), 0xFFFFFFFF.toInt(), 900)
            ini.gravity = Gravity.CENTER
            av.addView(ini, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val avLp2 = LinearLayout.LayoutParams(s.dpi(ctx, Layout.num("chat_list.row.avatar_dp", 52f)), s.dpi(ctx, Layout.num("chat_list.row.avatar_dp", 52f)))
        avLp2.marginEnd = s.dpi(ctx, Layout.num("chat_list.row.avatar_gap_dp", 14f))

        val texts = LinearLayout(ctx)
        texts.orientation = LinearLayout.VERTICAL
        // الصفحه: عامود النص قاعد على أرضية الكارت (مقيس من الاسكرين شوت)
        texts.gravity = Gravity.BOTTOM
        val textsLp = LinearLayout.LayoutParams(0, s.dpi(ctx, Layout.num("chat_list.row.texts_h_dp", 52f)), 1f)
        textsLp.marginEnd = s.dpi(ctx, Layout.num("chat_list.row.texts_gap_dp", 12f))

        // DOM: [.pres-dot, h4.chat-name] بفاصل gap-1، والدوت عليه margin-right:6px
        val nameRow = LinearLayout(ctx)
        nameRow.orientation = LinearLayout.HORIZONTAL
        nameRow.gravity = Gravity.CENTER_VERTICAL
        val pdot = View(ctx)
        pdot.background = NativeStyle.Box(ctx, s.dp(ctx, 4f), fillSolid = if (r.online) GREEN_DOT else RED)
        val pdotLp = LinearLayout.LayoutParams(s.dpi(ctx, Layout.num("chat_list.row.dot_dp", 7f)), s.dpi(ctx, Layout.num("chat_list.row.dot_dp", 7f)))
        pdotLp.rightMargin = s.dpi(ctx, Layout.num("chat_list.row.dot_gap_dp", 6f))
        nameRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val nm = s.text(ctx, r.name, Layout.num("chat_list.row.name_sp", 16f), 0xFFFFFFFF.toInt(), 900)
        nm.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val nmLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dpi(ctx, Layout.num("chat_list.row.name_row_h_dp", 22f)))
        nmLp.marginEnd = s.dpi(ctx, 4f)
        nameRow.addView(nm, nmLp)
        if (r.verified && Layout.flag("chat_list.row.show_verified", true)) {
            val vb = s.text(ctx, "\u2713", Layout.num("chat_list.row.verified_sp", 10f), 0xFFA78BFA.toInt(), 900)
            vb.gravity = Gravity.CENTER
            nameRow.addView(vb, LinearLayout.LayoutParams(s.dpi(ctx, Layout.num("chat_list.row.verified_dp", 14f)), s.dpi(ctx, Layout.num("chat_list.row.verified_dp", 14f))))
        }
        nameRow.addView(pdot, pdotLp)
        texts.addView(nameRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, Layout.num("chat_list.row.name_row_h_dp", 22f))))

        val last = s.text(ctx, r.last, Layout.num("chat_list.row.preview_sp", 14f), MUTED, 500)
        last.isSingleLine = true
        last.ellipsize = android.text.TextUtils.TruncateAt.END
        last.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val lastLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, Layout.num("chat_list.row.preview_h_dp", 20f)))
        lastLp.topMargin = s.dpi(ctx, Layout.num("chat_list.row.preview_gap_dp", 4f))
        last.visibility = if (Layout.flag("chat_list.row.show_preview", true)) View.VISIBLE else View.GONE
        texts.addView(last, lastLp)

        // الصفحه RTL: الوقت في أقصى الشمال، وبعده شارة غير المقروء، وبعدين النص، والأفاتار يمين
        card.addView(av, avLp2)
        card.addView(texts, textsLp)
        if (r.unread > 0 && Layout.flag("chat_list.row.show_unread", true)) {
            val b = s.text(ctx, r.unread.toString(), Layout.num("chat_list.row.unread_sp", 10f), 0xFFFFFFFF.toInt(), 900)
            b.background = NativeStyle.Box(ctx, s.dp(ctx, Layout.num("chat_list.row.unread_radius_dp", 10f)), fillSolid = 0xFF8B5CF6.toInt())
            val bLp = LinearLayout.LayoutParams(s.dpi(ctx, Layout.num("chat_list.row.unread_dp", 20f)), s.dpi(ctx, Layout.num("chat_list.row.unread_dp", 20f)))
            bLp.marginStart = s.dpi(ctx, Layout.num("chat_list.row.unread_gap_dp", 12f))
            card.addView(b, bLp)
        }
        if (r.time.isNotEmpty() && Layout.flag("chat_list.row.show_time", true)) {
            val t = s.text(ctx, r.time, Layout.num("chat_list.row.time_sp", 12f), TIME, 700)
            val tLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            tLp.marginStart = s.dpi(ctx, Layout.num("chat_list.row.time_gap_dp", 12f))
            card.addView(t, tLp)
        }
        return card
    }
}



/** رسمة الحاله الفاضيه والسبلاش: فقاعتين كلام بتدرج البراند + شراره. مرسومه، مش أيقونه جاهزه. */
object EmptyArt {

    fun view(ctx: Context): View = Art(ctx)

    private class Art(ctx: Context) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val r = RectF()

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val u = w / 190f

            p.style = Paint.Style.FILL
            p.shader = RadialGradient(
                w * 0.52f, h * 0.44f, w * 0.5f,
                intArrayOf(0x3D8B5CF6, 0x00000000), null, Shader.TileMode.CLAMP
            )
            c.drawCircle(w * 0.52f, h * 0.44f, w * 0.5f, p)

            p.shader = LinearGradient(
                w * 0.30f, h * 0.18f, w * 0.86f, h * 0.62f,
                intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), null, Shader.TileMode.CLAMP
            )
            bubble(c, w * 0.30f, h * 0.18f, w * 0.90f, h * 0.48f, 17f * u, false)

            p.shader = null
            p.color = 0xE6FFFFFF.toInt()
            val cy = h * 0.33f
            for (i in 0 until 3) c.drawCircle(w * (0.45f + i * 0.10f), cy, 2.7f * u, p)

            p.color = 0xFF1B2230.toInt()
            bubble(c, w * 0.08f, h * 0.56f, w * 0.60f, h * 0.82f, 15f * u, true)

            p.color = 0x80A78BFA.toInt()
            val cy2 = h * 0.69f
            for (i in 0 until 2) c.drawCircle(w * (0.20f + i * 0.11f), cy2, 2.3f * u, p)

            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f * u
            p.strokeCap = Paint.Cap.ROUND
            p.color = 0xFFC4B5FD.toInt()
            val sx = w * 0.84f
            val sy = h * 0.12f
            val sl = 6f * u
            c.drawLine(sx - sl, sy, sx + sl, sy, p)
            c.drawLine(sx, sy - sl, sx, sy + sl, p)
            p.style = Paint.Style.FILL
        }

        private fun bubble(c: Canvas, l: Float, t: Float, rr: Float, b: Float, radius: Float, tailLeft: Boolean) {
            r.set(l, t, rr, b)
            path.reset()
            path.addRoundRect(r, radius, radius, Path.Direction.CW)
            c.drawPath(path, p)
            val tw = 8f
            path.reset()
            if (tailLeft) {
                path.moveTo(l + tw * 1.8f, b - 1f)
                path.lineTo(l + tw * 0.3f, b + tw * 1.9f)
                path.lineTo(l + tw * 3.4f, b - 1f)
            } else {
                path.moveTo(rr - tw * 3.4f, b - 1f)
                path.lineTo(rr - tw * 0.3f, b + tw * 1.9f)
                path.lineTo(rr - tw * 1.8f, b - 1f)
            }
            path.close()
            c.drawPath(path, p)
        }
    }
}
