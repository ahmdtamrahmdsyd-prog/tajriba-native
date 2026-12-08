package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * شاشة المكالمه الصوتيه — نسخه نيتف.
 * نفس روح باقى الشاشات: بنفسجى البراند، دايره أفاتار كبيره بحلقتين،
 * أزرار مدوّره زجاج + أزرار ملوّنه للرد والإنهاء، ولافتة البراند فوق.
 * كل المقاسات بالـdp على 390×844 زى باقى الشاشات.
 */
object CallsScreen {

    const val WHITE = 0xFFFFFFFF.toInt()
    const val INK = 0xFF0A0512.toInt()
    const val BRAND_TOP = 0xFF8B5CF6.toInt()
    const val BRAND_BOT = 0xFF6D28D9.toInt()
    const val LILAC = 0xFFD8B4FE.toInt()
    const val LILAC_SOFT = 0xFFE9D5FF.toInt()
    const val LILAC_TEXT = 0xFFEDE9FE.toInt()
    const val ROSE_TOP = 0xFFFB7185.toInt()
    const val ROSE_BOT = 0xFFBE123C.toInt()
    const val GREEN_TOP = 0xFF4ADE80.toInt()
    const val GREEN_BOT = 0xFF15803D.toInt()

    const val ICON_MIC = "\uF130"
    const val ICON_MIC_OFF = "\uF131"
    const val ICON_VOLUME = "\uF028"
    const val ICON_HANGUP = "\uF3DD"
    const val ICON_PHONE = "\uF095"

    data class Model(
        val name: String = "",
        /** الحرف اللي يظهر لو مفيش صوره */
        val initial: String = "؟",
        val status: String = "جاري الاتصال...",
        /** مكالمه جايه = زرارين (رفض / رد) بدل التلاته */
        val incoming: Boolean = false,
        val muted: Boolean = false,
        val speaker: Boolean = false
    )

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        root.setBackgroundColor(INK)
        // إحداثيات مطلقة بـleftMargin: لازم اتجاه LTR وإلا كل العناصر تتزق على اليمين
        root.layoutDirection = View.LAYOUT_DIRECTION_LTR
        root.clipChildren = false

        // ===== خلفيه: توهج بنفسجى فوق وتحت =====
        val bg = View(ctx)
        bg.background = GlowBackground(ctx)
        root.addView(bg, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // ===== لافتة البراند =====
        val chip = FrameLayout(ctx)
        chip.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
            fillSolid = 0x1F8B5CF6,
            strokeColor = 0x40A855F7,
            strokeWidthPx = NativeStyle.dp(ctx, 1f))
        val brand = NativeStyle.text(ctx, "دردشة", 12f, 0xBFD8B4FE.toInt(), 800)
        brand.letterSpacing = 0.18f
        chip.addView(brand, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        root.addView(chip, box(ctx, 84f, 26f, 153f, 44f, chip))

        // ===== الأفاتار + الحلقتين =====
        val ring2 = View(ctx)
        ring2.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
            strokeColor = 0x2EA855F7,
            strokeWidthPx = NativeStyle.dp(ctx, 1.5f))
        root.addView(ring2, box(ctx, 216f, 216f, 87f, 166f, ring2))

        val ring1 = View(ctx)
        ring1.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
            strokeColor = 0x59A855F7,
            strokeWidthPx = NativeStyle.dp(ctx, 2f))
        root.addView(ring1, box(ctx, 188f, 188f, 101f, 180f, ring1))

        val av = FrameLayout(ctx)
        av.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
            fillTop = BRAND_TOP, fillBottom = BRAND_BOT,
            strokeColor = 0x66A855F7, strokeWidthPx = NativeStyle.dp(ctx, 2f),
            glowColor = 0x8C8B5CF6.toInt(), glowDy = NativeStyle.dp(ctx, 18f),
            glowBlur = NativeStyle.dp(ctx, 48f), glowSpread = NativeStyle.dp(ctx, 4f))
        val initial = NativeStyle.text(ctx, m.initial, 56f, WHITE, 900)
        av.addView(initial, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        root.addView(av, box(ctx, 168f, 168f, 111f, 190f, av))

        // ===== الاسم والحاله =====
        val name = NativeStyle.text(ctx, m.name, 26f, WHITE, 800)
        name.setShadowLayer(dp(ctx, 8f), 0f, dp(ctx, 2f), 0x99000000.toInt())
        root.addView(name, box(ctx, 350f, 40f, 20f, 398f, name))

        val status = NativeStyle.text(ctx, m.status, 13f, LILAC_SOFT, 700)
        root.addView(status, box(ctx, 350f, 22f, 20f, 444f, status))

        // ===== الأزرار =====
        if (m.incoming) {
            root.addView(circleButton(ctx, ICON_HANGUP, "رفض", false, ROSE_TOP, ROSE_BOT, 0xD9E11D48.toInt()),
                box(ctx, 72f, 72f, 91f, 636f, null))
            root.addView(buttonLabel(ctx, "رفض"), box(ctx, 72f, 20f, 91f, 722f, null))
            root.addView(circleButton(ctx, ICON_PHONE, "رد", false, GREEN_TOP, GREEN_BOT, 0xD916A34A.toInt()),
                box(ctx, 72f, 72f, 227f, 636f, null))
            root.addView(buttonLabel(ctx, "رد"), box(ctx, 72f, 20f, 227f, 722f, null))
        } else {
            root.addView(circleButton(ctx, if (m.muted) ICON_MIC_OFF else ICON_MIC, "كتم", m.muted, BRAND_TOP, BRAND_BOT, 0x00000000),
                box(ctx, 72f, 72f, 67f, 636f, null))
            root.addView(buttonLabel(ctx, "كتم"), box(ctx, 72f, 20f, 67f, 722f, null))

            root.addView(circleButton(ctx, ICON_VOLUME, "السماعة", m.speaker, BRAND_TOP, BRAND_BOT, 0x00000000),
                box(ctx, 72f, 72f, 159f, 636f, null))
            root.addView(buttonLabel(ctx, "السماعة"), box(ctx, 72f, 20f, 159f, 722f, null))

            root.addView(circleButton(ctx, ICON_HANGUP, "إنهاء", false, ROSE_TOP, ROSE_BOT, 0xD9E11D48.toInt()),
                box(ctx, 72f, 72f, 251f, 636f, null))
            root.addView(buttonLabel(ctx, "إنهاء"), box(ctx, 72f, 20f, 251f, 722f, null))
        }

        return root
    }

    /** دايره 72dp: إمّا زجاج بنفسجى (كتم/السماعة) أو تدرّج ملوّن (رد/إنهاء). */
    private fun circleButton(
        ctx: Context, icon: String, label: String, active: Boolean,
        top: Int, bottom: Int, glow: Int
    ): FrameLayout {
        val f = FrameLayout(ctx)
        val glass = glow == 0
        f.background = if (glass) {
            NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                fillSolid = if (active) 0x73FB7185 else 0x298B5CF6,
                strokeColor = if (active) 0xCCFB7185.toInt() else 0x59A855F7,
                strokeWidthPx = NativeStyle.dp(ctx, 1f),
                glowColor = if (active) 0x59FB7185 else 0x33000000,
                glowDy = NativeStyle.dp(ctx, 10f),
                glowBlur = NativeStyle.dp(ctx, 24f), glowSpread = 0f)
        } else {
            NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                fillTop = top, fillBottom = bottom,
                strokeColor = 0x33FFFFFF, strokeWidthPx = NativeStyle.dp(ctx, 1f),
                glowColor = glow, glowDy = NativeStyle.dp(ctx, 14f),
                glowBlur = NativeStyle.dp(ctx, 30f), glowSpread = 0f)
        }
        val ic = NativeStyle.iconView(ctx, icon, 22f, if (active) WHITE else if (glass) LILAC_TEXT else WHITE)
        f.addView(ic, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        return f
    }

    private fun buttonLabel(ctx: Context, s: String): TextView =
        NativeStyle.text(ctx, s, 12f, 0xF2EDE9FE.toInt(), 700)

    private fun box(ctx: Context, w: Float, h: Float, x: Float, y: Float, v: View?): FrameLayout.LayoutParams {
        val lp = FrameLayout.LayoutParams(NativeStyle.dpi(ctx, w), NativeStyle.dpi(ctx, h))
        lp.leftMargin = NativeStyle.dpi(ctx, x)
        lp.topMargin = NativeStyle.dpi(ctx, y)
        return lp
    }

    private fun dp(ctx: Context, v: Float): Float = NativeStyle.dp(ctx, v)

    /** خلفيه الشاشه: لون غامق + توهج بنفسجى فوق وتوهج خفيف تحت. */
    private class GlowBackground(private val ctx: Context) : Drawable() {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds)
            val w = r.width().toFloat()
            val h = r.height().toFloat()
            fill.shader = RadialGradient(
                r.centerX(), r.top + h * 0.22f, w * 0.62f,
                intArrayOf(0x618B5CF6, 0x38581C87, 0x000A0512),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
            fill.color = INK
        }

        override fun draw(canvas: Canvas) {
            canvas.drawRect(r, fill)
            val p2 = Paint(Paint.ANTI_ALIAS_FLAG)
            p2.shader = RadialGradient(
                r.centerX(), r.bottom - r.height() * 0.06f, r.width() * 0.5f,
                intArrayOf(0x4D7C3AED, 0x000A0512), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(r, p2)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
    }
}
