package com.mohmed.chat

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle

/**
 * شاشة المكالمه بشكل واتساب: صوره كبيره مدوره في النص فوق، الاسم تحتها، سطر الحاله،
 * صف أزرار صغيره مدوره (كتم / سماعه / رساله) وفوقها ليبل صغير، وزر إنهاء واحد مدور في النص تحت.
 * كل المقاسات بالـdp وبتتحول لـpx بالكثافه الحقيقيه.
 */
object CallScreenUi {

    private const val ICON_PHONE = "\uF095"
    private const val ICON_MIC = "\uF130"
    private const val ICON_SPEAKER = "\uF028"
    private const val ICON_MESSAGE = "\uF075"

    /** أرقام عربيه زي باقي التطبيق */
    fun digits(s: String): String {
        val map = "\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669"
        val b = StringBuilder()
        for (c in s) b.append(if (c in '0'..'9') map[c - '0'] else c)
        return b.toString()
    }

    /** مدة المكالمه م:ث */
    fun clock(secs: Int): String {
        val m = secs / 60
        val s = secs % 60
        return digits(String.format(java.util.Locale.US, "%02d:%02d", m, s))
    }

    private fun decode(raw: String?): Bitmap? {
        if (raw.isNullOrBlank()) return null
        return try {
            val b64 = if (raw.contains(",")) raw.substringAfter(",") else raw
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) { null }
    }

    /** الصوره المدوره: صوره الحساب الحقيقيه، ولو مفيش صوره دايره غامقه بحرف زي قايمة المحادثات. */
    private fun avatarView(ctx: Activity, name: String, sizeDp: Float): FrameLayout {
        val f = FrameLayout(ctx)
        // دايره بنفسجيه كبيره والصوره جواها، ولو مفيش صوره الحرف على نفس الدايره
        f.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, sizeDp / 2f), fillSolid = 0xFF8B5CF6.toInt())
        val inner = FrameLayout(ctx)
        inner.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, (sizeDp - 10f) / 2f), fillSolid = 0xFF2A1650.toInt())
        val ringPx = NativeStyle.dpi(ctx, 5f)
        f.addView(inner, FrameLayout.LayoutParams(-1, -1).apply { setMargins(ringPx, ringPx, ringPx, ringPx) })
        val init = TextView(ctx)
        init.text = name.removePrefix("@").take(1).uppercase()
        init.typeface = NativeStyle.cairo(ctx, 800)
        init.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp * 0.34f)
        init.setTextColor(Color.WHITE)
        init.gravity = Gravity.CENTER
        inner.addView(init, FrameLayout.LayoutParams(-1, -1))
        try {
            Store.readChatUser(Store.canon(name)) { raw, _ ->
                val bmp = decode(raw)
                if (bmp != null) ctx.runOnUiThread {
                    val rd = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(ctx.resources, bmp)
                    rd.isCircular = true
                    inner.background = rd
                    init.visibility = View.GONE
                }
            }
        } catch (ignored: Exception) {
        }
        return f
    }

    /** زر مدور بأيقونه وليبل صغير تحته. */
    private fun circleButton(
        ctx: Activity,
        icon: String,
        sizeDp: Float,
        bg: Int,
        iconColor: Int,
        label: String,
        rotate: Float = 0f,
        onTap: () -> Unit
    ): LinearLayout {
        val wrap = LinearLayout(ctx)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.gravity = Gravity.CENTER_HORIZONTAL
        val circle = FrameLayout(ctx)
        circle.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, sizeDp / 2f), fillSolid = bg)
        val ic = NativeStyle.iconView(ctx, icon, NativeStyle.dp(ctx, sizeDp * 0.40f), iconColor)
        ic.gravity = Gravity.CENTER
        if (rotate != 0f) ic.rotation = rotate
        circle.addView(ic, FrameLayout.LayoutParams(-1, -1))
        wrap.addView(circle, LinearLayout.LayoutParams(NativeStyle.dpi(ctx, sizeDp), NativeStyle.dpi(ctx, sizeDp)))
        if (label.isNotBlank()) {
            val t = NativeStyle.text(ctx, label, 11f, 0xFFCBD5E1.toInt(), 700)
            t.gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(-2, -2)
            lp.topMargin = NativeStyle.dpi(ctx, 8f)
            wrap.addView(t, lp)
        }
        val tap = View.OnClickListener { onTap() }
        circle.setOnClickListener(tap)
        wrap.setOnClickListener(tap)
        return wrap
    }

    /**
     * بيبني الشاشه كلها ويرجّع سطر الحاله عشان النشاط يحدّثه.
     * incoming = true يعني شاشة مكالمه جايه (رد / رفض).
     */
    fun build(
        ctx: Activity,
        peerName: String,
        state: String,
        incoming: Boolean,
        onAccept: () -> Unit = {},
        onReject: () -> Unit = {},
        onMute: (Boolean) -> Unit = {},
        onSpeaker: (Boolean) -> Unit = {},
        onMessage: () -> Unit = {},
        onEnd: () -> Unit = {}
    ): TextView {
        val root = FrameLayout(ctx)
        root.background = NativeStyle.Box(ctx, 0f, fillTop = 0xFF4C1D95.toInt(), fillBottom = 0xFF0B0614.toInt())
        ctx.setContentView(root)

        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(
            NativeStyle.dpi(ctx, 24f), NativeStyle.dpi(ctx, 72f),
            NativeStyle.dpi(ctx, 24f), NativeStyle.dpi(ctx, 36f)
        )
        root.addView(col, FrameLayout.LayoutParams(-1, -1))

        val av = avatarView(ctx, peerName, 128f)
        col.addView(av, LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 128f), NativeStyle.dpi(ctx, 128f)))

        val name = NativeStyle.text(ctx, peerName, 22f, Color.WHITE, 900)
        name.gravity = Gravity.CENTER
        val nLp = LinearLayout.LayoutParams(-1, -2)
        nLp.topMargin = NativeStyle.dpi(ctx, 20f)
        col.addView(name, nLp)

        val st = NativeStyle.text(ctx, state, 14f, 0xFFD8CCFF.toInt(), 600)
        st.gravity = Gravity.CENTER
        val sLp = LinearLayout.LayoutParams(-1, -2)
        sLp.topMargin = NativeStyle.dpi(ctx, 8f)
        col.addView(st, sLp)

        val spacer = View(ctx)
        col.addView(spacer, LinearLayout.LayoutParams(-1, 0, 1f))

        if (incoming) {
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            row.layoutDirection = View.LAYOUT_DIRECTION_RTL
            val answer = circleButton(ctx, ICON_PHONE, 64f, 0xFF1FA855.toInt(), Color.WHITE, "رد", 0f) { onAccept() }
            val reject = circleButton(ctx, ICON_PHONE, 64f, 0xFFE11D48.toInt(), Color.WHITE, "رفض", 135f) { onReject() }
            val aLp = LinearLayout.LayoutParams(-2, -2)
            val rLp = LinearLayout.LayoutParams(-2, -2)
            rLp.marginStart = NativeStyle.dpi(ctx, 64f)
            row.addView(answer, aLp)
            row.addView(reject, rLp)
            col.addView(row, LinearLayout.LayoutParams(-1, -2))
        } else {
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            row.layoutDirection = View.LAYOUT_DIRECTION_RTL
            var muted = false
            var speaker = false
            val mute = circleButton(ctx, ICON_MIC, 56f, 0x33FFFFFF, Color.WHITE, "كتم", 0f) {
                muted = !muted
                onMute(muted)
            }
            val spk = circleButton(ctx, ICON_SPEAKER, 56f, 0x33FFFFFF, Color.WHITE, "سماعة", 0f) {
                speaker = !speaker
                onSpeaker(speaker)
            }
            val msg = circleButton(ctx, ICON_MESSAGE, 56f, 0x33FFFFFF, Color.WHITE, "رسالة", 0f) { onMessage() }
            val lp1 = LinearLayout.LayoutParams(-2, -2)
            val lp2 = LinearLayout.LayoutParams(-2, -2)
            val lp3 = LinearLayout.LayoutParams(-2, -2)
            lp2.marginStart = NativeStyle.dpi(ctx, 28f)
            lp3.marginStart = NativeStyle.dpi(ctx, 28f)
            row.addView(mute, lp1)
            row.addView(spk, lp2)
            row.addView(msg, lp3)
            col.addView(row, LinearLayout.LayoutParams(-1, -2))

            val end = circleButton(ctx, ICON_PHONE, 64f, 0xFFE11D48.toInt(), Color.WHITE, "", 135f) { onEnd() }
            val eLp = LinearLayout.LayoutParams(-2, -2)
            eLp.topMargin = NativeStyle.dpi(ctx, 32f)
            col.addView(end, eLp)
        }
        return st
    }
}
