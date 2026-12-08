package com.mohmed.chat.nativeui

import com.mohmed.chat.Layout
import com.mohmed.chat.Theme

import android.content.Context
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.ChatMedia

/**
 * شاشة المحادثة native — منقوله من الصفحه القديمه (#chat-room-screen).
 * كل مقاس من الـCSS نفسه: header 57، فقاعات 13.5/500 بارتفاع سطر 1.625،
 * meta 9.5/800، composer 67. الاتجاه rtl في الصفحه، فبنرتب العناصر بصرياً
 * بنفس الترتيب بدل الاعتماد على layoutDirection.
 */
object ChatScreen {

    val BG: Int get() = Theme.color("bg", 0xFF030712.toInt())
    val HDR_BG: Int get() = Theme.color("hdr_bg", 0xF2030712.toInt())   // rgba(3,7,18,.95)
    const val HDR_LINE = 0xCC1E293B.toInt()        // slate-800/80
    const val BACK_BG = 0xCC0F172A.toInt()         // slate-900/80
    val AV_LINE: Int get() = Theme.color("row_avatar_line", 0x4DA78BFA.toInt())   // brand purple
    val AV_BG: Int get() = Theme.color("story_ring", 0xFF8B5CF6.toInt())   // bg-blue-600 fallback
    const val STATUS = 0xFFCBD5E1.toInt()          // slate-300
    val ONLINE: Int get() = Theme.color("green", 0xFF34D399.toInt())
    val OFFLINE: Int get() = Theme.color("red", 0xFFEF4444.toInt())
    val BADGE: Int get() = Theme.color("accent", 0xFFA78BFA.toInt())   // brand-purple: .text-sky-400→#a78bfa!important
    const val PHONE_TXT = 0xFF34D399.toInt()
    const val PHONE_BG = 0x99022C22.toInt()        // emerald-950/60
    const val PHONE_LINE = 0x99065F46.toInt()
    val PALETTE_TXT: Int get() = Theme.color("accent", 0xFFA78BFA.toInt())   // brand-purple: .text-blue-400→#a78bfa!important
    const val PALETTE_BG = 0xCC0F172A.toInt()
    const val PALETTE_LINE = 0xFF334155.toInt()    // slate-700
    const val BLOCK_TXT = 0xFFFB7185.toInt()       // rose-400
    const val BLOCK_BG = 0x994C0519.toInt()        // rose-950/60
    const val BLOCK_LINE = 0x99881D2C.toInt()   // rose-900/60

    val PEER_TXT: Int get() = Theme.color("title", 0xFFE9EEF7.toInt())
    val PEER_META: Int get() = Theme.color("muted", 0xEB94A3B8.toInt())   // rgba(148,163,184,.92)
    const val PEER_LINE = 0x2994A3B8.toInt()       // rgba(148,163,184,.16)
    const val ME_META = 0xE6F5F3FF.toInt()         // rgba(245,243,255,.9)
    const val ME_LINE = 0x57D8B4FE.toInt()         // rgba(216,180,254,.34)
    val SEEN_TICK: Int get() = Theme.color("seen_tick", 0xFF53BDEB.toInt())
    val DAY_TXT: Int get() = Theme.color("muted", 0xFF94A3B8.toInt())
    val DAY_BG: Int get() = Theme.color("row_bottom", 0xEB0F172A.toInt())   // rgba(15,23,42,.92)
    const val DAY_LINE = 0x12FFFFFF.toInt()
    val FIELD_BG: Int get() = Theme.color("field_bg", 0xE60F172A.toInt())   // rgba(15,23,42,.9)
    const val FIELD_LINE = 0x12FFFFFF.toInt()
    const val FIELD_HINT = 0xFF64748B.toInt()
    const val ATT_TXT = 0xFF94A3B8.toInt()
    const val COMP_BG = 0xF5030712.toInt()         // rgba(3,7,18,.96)
    const val COMP_LINE = 0x0FFFFFFF.toInt()

    const val ICON_BACK = "\uF061"      // arrow-right
    const val ICON_PHONE = "\uF095"
    const val ICON_PALETTE = "\uF53F"
    const val ICON_BAN = "\uF05E"
    const val ICON_CLIP = "\uF0C6"      // paperclip
    const val ICON_SMILE = "\uF118"     // face-smile (regular)
    const val ICON_MIC = "\uF130"
    const val ICON_SEND = "\uF1D8"
    const val ICON_CHECK = "\uF00C"
    const val ICON_CHECKS = "\uF560"
    const val ICON_AWARD = "\uF559"

    data class Msg(
        val text: String,
        val time: String,
        val me: Boolean,
        val groupStart: Boolean = true,
        val seen: Boolean = false,
        val mediaType: String? = null,
        val media: String? = null,
        val dur: Int = 0,
        val callStatus: String = ""
    )

    data class Model(
        val peerName: String = "المستخدم",
        val status: String = "غير متصل",
        val online: Boolean = false,
        val verified: Boolean = false,
        val blocked: Boolean = false,
        val blockedNotice: String = "تم حظر هذا المستخدم. لا يمكنك التواصل معه.",
        val avatar: Bitmap? = null,
        val initial: String = "U",
        val dayLabel: String = "النهاردة",
        val hint: String = "اكتب رسالة...",
        val msgs: List<Msg> = emptyList()
    )

    private fun dp(ctx: Context, v: Float): Int = NativeStyle.dpi(ctx, v)

    private class LhText(ctx: Context, private val lh: Float, private val nudge: Float = 0f) : TextView(ctx) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            val lines = Math.max(1, layout?.lineCount ?: 1)
            setMeasuredDimension(measuredWidth, Math.round(lh * lines) + paddingTop + paddingBottom)
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val natural = layout?.height ?: 0
            val box = height - paddingTop - paddingBottom
            val shift = (box - natural) / 2f + nudge
            val save = canvas.save()
            canvas.translate(0f, shift)
            super.onDraw(canvas)
            canvas.restoreToCount(save)
        }
    }

    private fun line(
        ctx: Context,
        text: CharSequence,
        size: Float,
        color: Int,
        weight: Int,
        lineHeight: Float,
        nudge: Float = 0f
    ): TextView {
        val t = LhText(ctx, NativeStyle.dp(ctx, lineHeight), NativeStyle.dp(ctx, nudge))
        t.typeface = NativeStyle.cairo(ctx, weight)
        t.text = text
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size)
        t.setTextColor(color)
        t.includeFontPadding = false
        t.gravity = Gravity.TOP
        return t
    }

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        // شفاف: الصفحه اللي حوالين الشاشه هي اللي بترسم الباترن (ChatPatternBg)، والخلفيه المصمتة كانت بتغطيه
        root.setBackgroundColor(0x00000000)

        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // ===== الهيدر =====
        val hdr = LinearLayout(ctx)
        hdr.orientation = LinearLayout.HORIZONTAL
        hdr.gravity = Gravity.CENTER_VERTICAL
        hdr.setPadding(dp(ctx, Layout.num("chat.header.pad_x_dp", 12f)), dp(ctx, Layout.num("chat.header.pad_y_dp", 8f)), dp(ctx, Layout.num("chat.header.pad_x_dp", 12f)), dp(ctx, Layout.num("chat.header.pad_y_dp", 8f)))
        // ترتيب واتساب العربي: الأزرار (حظر/سمات/مكالمة) على الشمال، والاسم+الصوره+الرجوع على اليمين
        hdr.layoutDirection = View.LAYOUT_DIRECTION_LTR
        hdr.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: android.graphics.Canvas) {
                p.color = HDR_BG
                c.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
                p.color = HDR_LINE
                c.drawRect(bounds.left.toFloat(), (bounds.bottom - dp(ctx, 1f)).toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        col.addView(hdr, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, Layout.num("chat.header.height_dp", 60f))))

        // شمال الهيدر: حظر / سمات / مكالمة (32×32، فاصل 6)
        fun hdrBtn(icon: String, txt: Int, bg: Int, stroke: Int): TextView {
            val b = NativeStyle.iconView(ctx, icon, 11f, txt)
            b.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 12f), fillSolid = bg, strokeColor = stroke, strokeWidthPx = NativeStyle.dp(ctx, 1f))
            return b
        }
        // الصفحه: block-btn.textContent = 'حظر' — نص مش أيقونه (والأيقونه بتتشال)
        val blockBtn = TextView(ctx)
        blockBtn.text = if (m.blocked) "إلغاء الحظر" else "حظر"
        blockBtn.typeface = NativeStyle.cairo(ctx, 700)
        blockBtn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11f)
        blockBtn.setTextColor(BLOCK_TXT)
        blockBtn.includeFontPadding = false
        blockBtn.isSingleLine = true
        blockBtn.gravity = Gravity.CENTER
        blockBtn.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 12f), fillSolid = BLOCK_BG, strokeColor = BLOCK_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        hdr.addView(blockBtn, LinearLayout.LayoutParams(dp(ctx, Layout.num("chat.header.btn_dp", 32f)), dp(ctx, Layout.num("chat.header.btn_dp", 32f))))
        val palLp = LinearLayout.LayoutParams(dp(ctx, Layout.num("chat.header.btn_dp", 32f)), dp(ctx, Layout.num("chat.header.btn_dp", 32f)))
        palLp.marginStart = dp(ctx, Layout.num("chat.header.btn_gap_dp", 6f))
        hdr.addView(hdrBtn(ICON_PALETTE, PALETTE_TXT, PALETTE_BG, PALETTE_LINE), palLp)
        val phLp = LinearLayout.LayoutParams(dp(ctx, Layout.num("chat.header.btn_dp", 32f)), dp(ctx, Layout.num("chat.header.btn_dp", 32f)))
        phLp.marginStart = dp(ctx, Layout.num("chat.header.btn_gap_dp", 6f))
        hdr.addView(hdrBtn(ICON_PHONE, PHONE_TXT, PHONE_BG, PHONE_LINE), phLp)

        // فراغ مرن
        hdr.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))

        // الاسم + الحاله (محاذاه يمين)
        val nameCol = LinearLayout(ctx)
        nameCol.orientation = LinearLayout.VERTICAL
        nameCol.gravity = Gravity.RIGHT
        hdr.addView(nameCol, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val nameRow = LinearLayout(ctx)
        nameRow.orientation = LinearLayout.HORIZONTAL
        nameRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        nameCol.addView(nameRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, Layout.num("chat.header.name_row_h_dp", 24f))))

        if (m.verified) {
            // fa-award + علامه صح صغيره جواها (زي الصفحه)
            val badgeBox = FrameLayout(ctx)
            val award = NativeStyle.iconView(ctx, ICON_AWARD, 14f, BADGE)
            badgeBox.addView(award, FrameLayout.LayoutParams(dp(ctx, 16f), dp(ctx, 16f), Gravity.CENTER))
            val tick = NativeStyle.iconView(ctx, ICON_CHECK, 8f, 0xFFFFFFFF.toInt())
            badgeBox.addView(tick, FrameLayout.LayoutParams(dp(ctx, 10f), dp(ctx, 10f), Gravity.CENTER))
            val bLp = LinearLayout.LayoutParams(dp(ctx, 15f), dp(ctx, 16f))
            bLp.marginEnd = dp(ctx, 6f)
            nameRow.addView(badgeBox, bLp)
        }
        val name = line(ctx, m.peerName, Layout.num("chat.header.name_sp", 17f), 0xFFFFFFFF.toInt(), 900, Layout.num("chat.header.name_line_h_dp", 25f), nudge = -2f)
        name.gravity = Gravity.RIGHT
        nameRow.addView(name, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 20f)))

        val statusRow = LinearLayout(ctx)
        statusRow.orientation = LinearLayout.HORIZONTAL
        statusRow.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        val sLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, Layout.num("chat.header.status_row_h_dp", 18f)))
        nameCol.addView(statusRow, sLp)
        // الصفحه: النقطه الأولي في الـRTL يعني على اليمين، والنص على شمالها
        statusRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val dot = View(ctx)
        dot.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 4f), fillSolid = if (m.online) ONLINE else OFFLINE)
        val dLp = LinearLayout.LayoutParams(dp(ctx, Layout.num("chat.header.dot_dp", 8f)), dp(ctx, Layout.num("chat.header.dot_dp", 8f)))
        dLp.marginEnd = dp(ctx, Layout.num("chat.header.dot_gap_dp", 4f))
        statusRow.addView(dot, dLp)
        val st = line(ctx, m.status, 12f, if (m.online) ONLINE else OFFLINE, 400, 18f)
        statusRow.addView(st, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // الأفاتار 40×40 (صوره المستخدم الحقيقيه)
        val avFrame = FrameLayout(ctx)
        avFrame.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 12f), fillSolid = AV_BG)
        if (m.avatar != null) {
            avFrame.addView(
                LoginScreen.RoundLogoView(ctx, m.avatar, NativeStyle.dp(ctx, 12f)),
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        } else {
            val ini = NativeStyle.text(ctx, m.initial, 12f, 0xFFFFFFFF.toInt(), 700)
            avFrame.addView(ini, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val avBorder = View(ctx)
        avBorder.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 12f), fillSolid = 0x00000000, strokeColor = AV_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        avFrame.addView(avBorder, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val avLp = LinearLayout.LayoutParams(dp(ctx, 44f), dp(ctx, 44f))
        avLp.marginStart = dp(ctx, 8f)
        hdr.addView(avFrame, avLp)

        // زرار الرجوع
        val back = NativeStyle.iconView(ctx, ICON_BACK, 12f, 0xFFFFFFFF.toInt())
        back.setPadding(dp(ctx, 10f), dp(ctx, 10f), dp(ctx, 10f), dp(ctx, 10f))
        back.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 12f), fillSolid = BACK_BG)
        val backLp = LinearLayout.LayoutParams(dp(ctx, 31f), dp(ctx, 38f))
        backLp.marginStart = dp(ctx, 8f)
        hdr.addView(back, backLp)

        // ===== الرسايل =====
        val msgs = LinearLayout(ctx)
        msgs.orientation = LinearLayout.VERTICAL
        msgs.gravity = Gravity.TOP
        msgs.setPadding(dp(ctx, 12f), dp(ctx, 14f), dp(ctx, 12f), dp(ctx, 16f))
        msgs.clipChildren = false
        msgs.clipToPadding = false
        // الرسايل جوه سكرول حقيقي واخد باقي الشاشه بين الهيدر وصندوق الكتابه
        val scroller = android.widget.ScrollView(ctx)
        scroller.isFillViewport = true
        scroller.isVerticalScrollBarEnabled = false
        scroller.addView(msgs, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(scroller, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        if (m.dayLabel.isNotEmpty()) {
            val sepRow = LinearLayout(ctx)
            sepRow.orientation = LinearLayout.HORIZONTAL
            sepRow.gravity = Gravity.CENTER
            val sepLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 27f))
            sepLp.topMargin = dp(ctx, 14f)
            sepLp.bottomMargin = dp(ctx, 10f)
            msgs.addView(sepRow, sepLp)
            val pill = line(ctx, m.dayLabel, 10f, DAY_TXT, 800, 15f)
            pill.gravity = Gravity.CENTER_HORIZONTAL
            pill.setPadding(dp(ctx, 14f), dp(ctx, 5f), dp(ctx, 14f), dp(ctx, 5f))
            pill.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 14f), fillSolid = DAY_BG, strokeColor = DAY_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
            sepRow.addView(pill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        m.msgs.forEachIndexed { i, msg ->
            val rowLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            // ٢dp بين رسايل نفس الشخص و١٠dp لما المتكلم يتغير
            val newSender = i == 0 || m.msgs[i - 1].me != msg.me
            // ٤dp بين رسايل نفس الشخص و١٠dp لما المتكلم يتغير
            rowLp.topMargin = dp(ctx, if (i == 0) 0f else if (newSender) 10f else 4f)
            msgs.addView(rowView(ctx, msg, newSender), rowLp)
        }

        // ===== صندوق الكتابه =====
        val comp = LinearLayout(ctx)
        comp.clipChildren = false
        comp.orientation = LinearLayout.HORIZONTAL
        comp.gravity = Gravity.CENTER_VERTICAL
        comp.setPadding(dp(ctx, 16f), dp(ctx, 10f), dp(ctx, 16f), dp(ctx, 10f))
        comp.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: android.graphics.Canvas) {
                p.color = COMP_BG
                c.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), p)
                p.color = COMP_LINE
                c.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), (bounds.top + dp(ctx, 1f)).toFloat(), p)
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        col.addView(comp, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 67f)))
        if (m.blocked) {
            comp.visibility = View.GONE
            val notice = NativeStyle.text(ctx, m.blockedNotice, 11.5f, 0xFFFCA5A5.toInt(), 700)
            notice.gravity = Gravity.CENTER
            notice.background = NativeStyle.Box(ctx, 0f, fillSolid = 0xFF2A1216.toInt(),
                strokeColor = 0x66F87171, strokeWidthPx = NativeStyle.dp(ctx, 1f))
            col.addView(notice, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 58f)))
        }

        // ترتيب الويب: إرفاق يمين، إيموجي، مايك شمال — بنرسم LTR عشان المايك يقف شمال
        comp.layoutDirection = View.LAYOUT_DIRECTION_LTR

        // المايك (شمال خالص)
        val mic = NativeStyle.iconView(ctx, ICON_MIC, 14f, 0xFFFFFFFF.toInt())
        mic.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), NativeStyle.dp(ctx, 16f),
            glowColor = 0x598B5CF6, glowDy = NativeStyle.dp(ctx, 10f), glowBlur = NativeStyle.dp(ctx, 24f), glowSpread = -NativeStyle.dp(ctx, 8f)
        )
        comp.addView(mic, LinearLayout.LayoutParams(dp(ctx, 48f), dp(ctx, 48f)))

        val smile = NativeStyle.iconView(ctx, ICON_SMILE, 14f, 0xFFFFFFFF.toInt())
        smile.typeface = NativeStyle.faRegular(ctx)
        smile.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), NativeStyle.dp(ctx, 16f),
            glowColor = 0x598B5CF6, glowDy = NativeStyle.dp(ctx, 10f), glowBlur = NativeStyle.dp(ctx, 24f), glowSpread = -NativeStyle.dp(ctx, 8f)
        )
        val smLp = LinearLayout.LayoutParams(dp(ctx, 46f), dp(ctx, 46f))
        smLp.marginStart = dp(ctx, 9f)
        comp.addView(smile, smLp)

        val field = TextView(ctx)
        field.typeface = NativeStyle.cairo(ctx, 600)
        field.text = m.hint
        field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        field.setTextColor(FIELD_HINT)
        field.includeFontPadding = false
        field.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        field.setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
        field.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 22f), fillSolid = FIELD_BG, strokeColor = FIELD_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        val fLp = LinearLayout.LayoutParams(0, dp(ctx, 46f), 1f)
        fLp.marginStart = dp(ctx, 9f)
        comp.addView(field, fLp)

        val att = NativeStyle.iconView(ctx, ICON_CLIP, 15f, ATT_TXT)
        att.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 14f), fillSolid = FIELD_BG, strokeColor = FIELD_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        val aLp = LinearLayout.LayoutParams(dp(ctx, 42f), dp(ctx, 42f))
        aLp.marginStart = dp(ctx, 9f)
        comp.addView(att, aLp)

        // أول ما تفتح وكل ما تتبعت رساله: انزل على آخر رساله
        scroller.post { scroller.fullScroll(android.view.View.FOCUS_DOWN) }
        // لما الكيبورد يفتح أو يقفل الشاشه بتتغير: انزل على آخر رساله زي واتساب
        scroller.addOnLayoutChangeListener { _, _, t, _, b, _, ot, _, ob ->
            if (b - t != ob - ot) scroller.post { scroller.fullScroll(android.view.View.FOCUS_DOWN) }
        }
        return root
    }

    /** صف رساله: peer على الشمال، me على اليمين. */
    private fun rowView(ctx: Context, m: Msg, first: Boolean): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        // واتساب عربي: رسايلي على الشمال، والجايه على اليمين
        row.gravity = if (m.me) Gravity.LEFT else Gravity.RIGHT
        row.setPadding(dp(ctx, Layout.num("chat.bubble.row_pad_x_dp", 2f)), 0, dp(ctx, Layout.num("chat.bubble.row_pad_x_dp", 2f)), 0)
        row.clipChildren = false

        val bub = LinearLayout(ctx)
        bub.orientation = LinearLayout.VERTICAL
        bub.setPadding(dp(ctx, Layout.num("chat.bubble.pad_x_dp", 12f)), dp(ctx, Layout.num("chat.bubble.pad_top_dp", 12f)), dp(ctx, Layout.num("chat.bubble.pad_x_dp", 12f)), dp(ctx, Layout.num("chat.bubble.pad_bottom_dp", 8f)))
        // .bub.peer: 20/20/20/6 — .bub.me: 20/20/6/20، ولما الرساله مكمّله للي قبلها الزاويه العلويه 8
        val rBig = Layout.num("chat.bubble.radius_dp", 18f)
        val rJoin = Layout.num("chat.bubble.radius_join_dp", 8f)
        val rTail = Layout.num("chat.bubble.radius_tail_dp", 4f)
        val rTL = if (!m.me && !m.groupStart) rJoin else rBig
        val rTR = if (m.me && !m.groupStart) rJoin else rBig
        val rBR = if (m.me) rTail else rBig
        val rBL = if (m.me) rBig else rTail
        bub.background = BubbleBg(
            colors = if (m.me) intArrayOf(0xFF9B6BFB.toInt(), 0xFF8B5CF6.toInt(), 0xFF5B21B6.toInt())
                     else intArrayOf(0xFF1B1E24.toInt(), 0xFF14171B.toInt()),
            positions = if (m.me) floatArrayOf(0f, 0.48f, 1f) else null,
            rTL = NativeStyle.dp(ctx, rTL), rTR = NativeStyle.dp(ctx, rTR),
            rBR = NativeStyle.dp(ctx, rBR), rBL = NativeStyle.dp(ctx, rBL),
            strokeColor = if (m.me) ME_LINE else PEER_LINE,
            strokeWidth = NativeStyle.dp(ctx, 1f),
            diag = m.me,
            shadowColor = if (m.me) 0xF28B5CF6.toInt() else 0xF2000000.toInt(),
            shadowDy = NativeStyle.dp(ctx, 10f),
            shadowBlur = NativeStyle.dp(ctx, 24f),
            shadowSpread = -NativeStyle.dp(ctx, if (m.me) 12f else 14f),
            topHighlight = if (m.me) 0x33FFFFFF else 0x0DFFFFFF
        )
        row.addView(bub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // صوره أو فيديو: الويب بيعرض الصوره جوّه الفقاعه (img داخل .bub) مش كمستند.
        val media = m.media.orEmpty()
        val isVoice = media.isNotBlank() && m.mediaType == "audio"
        val isImg = media.isNotBlank() && (m.mediaType == null || m.mediaType == "image")
        val isVid = media.isNotBlank() && m.mediaType == "video"
        if (isVoice) {
            val v = ChatMedia.voiceView(ctx, media, m.dur, m.me)
            val vLp = LinearLayout.LayoutParams(dp(ctx, 198f), dp(ctx, 38f))
            vLp.bottomMargin = dp(ctx, 2f)
            bub.addView(v, vLp)
        } else if (isImg) {
            bub.setPadding(0, 0, 0, 0)
            bub.background = null
            val holder = ChatMedia.bubbleView(ctx, media, dp(ctx, 240f), dp(ctx, 320f))
            holder.setOnClickListener { ChatMedia.open(ctx, media) }
            val hLp = LinearLayout.LayoutParams(dp(ctx, 240f), dp(ctx, 172f))
            hLp.bottomMargin = dp(ctx, 2f)
            bub.addView(holder, hLp)
        } else if (isVid) {
            val tile = LinearLayout(ctx)
            tile.orientation = LinearLayout.VERTICAL
            tile.gravity = Gravity.CENTER
            tile.background = NativeStyle.Box(
                ctx, NativeStyle.dp(ctx, 14f),
                fillSolid = if (m.me) 0x33FFFFFF else 0x1FFFFFFF,
                strokeColor = if (m.me) ME_LINE else PEER_LINE,
                strokeWidthPx = NativeStyle.dp(ctx, 1f)
            )
            val play = NativeStyle.iconView(ctx, "\uF04B", 17f, 0xFFFFFFFF.toInt())
            tile.addView(play, LinearLayout.LayoutParams(dp(ctx, 34f), dp(ctx, 34f)))
            val lbl = line(ctx, "فيديو", 10.5f, if (m.me) ME_META else PEER_META, 700, 18f)
            lbl.gravity = Gravity.CENTER
            tile.addView(lbl, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            tile.setOnClickListener {
                android.widget.Toast.makeText(ctx, "الفيديو لسه بيتفرج عليه من نسخة الويب", android.widget.Toast.LENGTH_SHORT).show()
            }
            val tLp = LinearLayout.LayoutParams(dp(ctx, 180f), dp(ctx, 96f))
            tLp.bottomMargin = dp(ctx, 2f)
            bub.addView(tile, tLp)
        }
        if (m.text.isNotBlank()) {
            // سطر مكالمه فايتة أو مرفوضه يبقى أحمر زي واتساب
            val callBad = m.callStatus == "missed" || m.callStatus == "rejected" || m.callStatus == "noanswer"
            val txtCol = if (callBad) 0xFFF15C6D.toInt() else if (m.me) 0xFFFFFFFF.toInt() else PEER_TXT
            val txt = line(ctx, m.text, Layout.num("chat.bubble.text_sp", 13.5f), txtCol, 500, Layout.num("chat.bubble.line_sp", 21.94f))
            txt.maxWidth = (ctx.resources.displayMetrics.widthPixels * Layout.num("chat.bubble.max_w", 0.78f)).toInt() - dp(ctx, 24f)
            // العربي بيتشكّل ويتقري من اليمين: اتجاه فقره RTL ومحاذاه يمين،
            // ومن غير قطع كلمات ولا هيفن ولا ضغط سطور (ده اللي كان بيلخبط الوقف والمسافات)
            txt.gravity = Gravity.RIGHT or Gravity.TOP
            txt.textDirection = View.TEXT_DIRECTION_RTL
            txt.breakStrategy = android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY
            txt.hyphenationFrequency = android.text.Layout.HYPHENATION_FREQUENCY_NONE
            txt.setLineSpacing(0f, 1f)
            bub.addView(txt, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        val meta = LinearLayout(ctx)
        meta.orientation = LinearLayout.HORIZONTAL
        meta.gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
        val mLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        mLp.topMargin = dp(ctx, Layout.num("chat.bubble.meta_gap_dp", 5f))
        bub.addView(meta, mLp)

        if (m.me) {
            val tickColor = if (m.seen) SEEN_TICK else 0xC6FFFFFF.toInt()
            val tick = NativeStyle.iconView(ctx, if (m.seen) ICON_CHECKS else ICON_CHECK, if (m.seen) 11f else 10f, tickColor)
            val tLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            tLp.marginEnd = dp(ctx, 5f)
            meta.addView(tick, tLp)
        }
        val time = line(ctx, m.time, Layout.num("chat.bubble.time_sp", 11f), if (m.me) ME_META else PEER_META, 800, Layout.num("chat.bubble.time_h_dp", 18f))
        time.visibility = if (Layout.flag("chat.bubble.show_time", true)) View.VISIBLE else View.GONE
        time.letterSpacing = 0.2f / 9.5f
        time.gravity = Gravity.RIGHT
        meta.addView(time, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return row
    }

    /** خلفية الفقاعه: تدرّج + حدود + أربع زوايا مختلفه زي CSS. */
    private class BubbleBg(
        private val colors: IntArray,
        private val positions: FloatArray?,
        private val rTL: Float,
        private val rTR: Float,
        private val rBR: Float,
        private val rBL: Float,
        private val strokeColor: Int?,
        private val strokeWidth: Float,
        private val diag: Boolean,
        private val shadowColor: Int? = null,
        private val shadowDy: Float = 0f,
        private val shadowBlur: Float = 0f,
        private val shadowSpread: Float = 0f,
        private val topHighlight: Int? = null
    ) : android.graphics.drawable.Drawable() {
        private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        private val path = android.graphics.Path()
        private val rr = android.graphics.RectF()

        override fun draw(canvas: android.graphics.Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val ins = strokeWidth / 2f
            val l = b.left + ins
            val t = b.top + ins
            val r = b.right - ins
            val bt = b.bottom - ins

            fun shape(left: Float, top: Float, right: Float, bottom: Float, grow: Float) {
                path.reset()
                path.addRoundRect(
                    rr.apply { set(left, top, right, bottom) },
                    floatArrayOf(
                        Math.max(0f, rTL + grow), Math.max(0f, rTL + grow),
                        Math.max(0f, rTR + grow), Math.max(0f, rTR + grow),
                        Math.max(0f, rBR + grow), Math.max(0f, rBR + grow),
                        Math.max(0f, rBL + grow), Math.max(0f, rBL + grow)
                    ),
                    android.graphics.Path.Direction.CW
                )
            }
            shape(l, t, r, bt, 0f)

            // box-shadow: طبقات ببروفايل مثلثي حوالين حافة الظل (بديل بلور CSS)
            shadowColor?.let { sc ->
                if (shadowBlur > 0f) {
                    val steps = 16
                    val ws = FloatArray(steps) { i ->
                        val tt = (i + 0.5f) / steps
                        2f * Math.min(tt, 1f - tt)
                    }
                    val sw = ws.sum()
                    val a0 = android.graphics.Color.alpha(sc)
                    for (i in 0 until steps) {
                        val a = (a0 * ws[i] / sw).toInt()
                        if (a <= 0) continue
                        val t1 = (i + 1f) / steps
                        p.style = android.graphics.Paint.Style.FILL
                        p.shader = null
                        p.color = (sc and 0x00FFFFFF) or (a shl 24)
                        val grow = shadowSpread - shadowBlur * 0.5f + shadowBlur * t1
                        shape(l - grow, t - grow + shadowDy, r + grow, bt + grow + shadowDy, grow)
                        canvas.drawPath(path, p)
                    }
                    shape(l, t, r, bt, 0f)
                }
            }

            // لازم نصفّر لون/الفا الـpaint: Skia بتضرب شفافية اللون في الشيدر
            p.color = 0xFFFFFFFF.toInt()
            p.alpha = 255
            p.style = android.graphics.Paint.Style.FILL
            p.shader = if (diag) {
                android.graphics.LinearGradient(l, t, r, bt, colors, positions, android.graphics.Shader.TileMode.CLAMP)
            } else {
                android.graphics.LinearGradient(l, t, l, bt, colors, positions, android.graphics.Shader.TileMode.CLAMP)
            }
            // drawPath بالـshader مش بيطلع في الرندر، فبنقصّ الـpath ونرسم مستطيل
            val sv = canvas.save()
            canvas.clipPath(path)
            canvas.drawRect(l, t, r, bt, p)
            canvas.restoreToCount(sv)

            // inset 0 1px 0 rgba(255,255,255,..)
            topHighlight?.let { hc ->
                val save = canvas.save()
                canvas.clipPath(path)
                p.shader = null
                p.style = android.graphics.Paint.Style.FILL
                p.color = hc
                canvas.drawRect(l, t, r, t + strokeWidth, p)
                canvas.restoreToCount(save)
            }
            if (strokeColor != null) {
                p.shader = null
                p.color = strokeColor
                p.style = android.graphics.Paint.Style.STROKE
                p.strokeWidth = strokeWidth
                canvas.drawPath(path, p)
            }
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }
}

