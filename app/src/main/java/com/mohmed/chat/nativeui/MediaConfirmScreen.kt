package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView

/**
 * تأكيد إرسال الصور والفيديوهات — نسخه نيتف.
 * كارت فى نص الشاشه: العنوان، سطر الحاله، صف لكل ملف (اسم + حجم + أيقونه)،
 * وزرارين: إلغاء وإرسال.
 */
object MediaConfirmScreen {

    const val WHITE = 0xFFFFFFFF.toInt()
    const val MUTED = 0xFF94A3B8.toInt()
    const val CARD_TOP = 0xFF141A26.toInt()
    const val CARD_BOT = 0xFF0B0F16.toInt()
    const val CARD_STROKE = 0xFF2B3444.toInt()
    const val ROW_BG = 0xFF1E293B.toInt()
    const val GREEN_TOP = 0xFF34D399.toInt()
    const val GREEN_BOT = 0xFF059669.toInt()

    const val ICON_XMARK = "\uF00D"
    const val ICON_IMAGE = "\uF03E"
    const val ICON_VIDEO = "\uF03D"

    data class Item(val name: String, val size: String, val video: Boolean = false)

    data class Model(
        val title: String = "إرسال الصور والفيديوهات",
        val status: String = "تم اختيار ٣ ملفات، اضغط إرسال.",
        val items: List<Item> = emptyList(),
        val cancelLabel: String = "إلغاء",
        val sendLabel: String = "إرسال"
    )

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        root.setBackgroundColor(0xFF030712.toInt())
        root.clipChildren = false

        val bg = View(ctx)
        bg.background = Backdrop(ctx)
        root.addView(bg, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val rows = m.items.size.coerceAtLeast(1)
        val cardH = 84f + rows * 60f + 82f
        val cardY = (844f - cardH) / 2f

        val card = FrameLayout(ctx)
        card.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 28f),
            fillTop = CARD_TOP, fillBottom = CARD_BOT,
            strokeColor = CARD_STROKE, strokeWidthPx = NativeStyle.dp(ctx, 1f),
            glowColor = 0xB3000000.toInt(), glowDy = NativeStyle.dp(ctx, 20f),
            glowBlur = NativeStyle.dp(ctx, 56f), glowSpread = 0f)
        // كارت في نص الشاشه بدل إزاحه 24dp لليسار: كان بيطلع بره الشاشه على الأجهزه الضيقه
        card.layoutDirection = View.LAYOUT_DIRECTION_LTR
        val dm = ctx.resources.displayMetrics
        val cardW = minOf(NativeStyle.dpi(ctx, 342f), dm.widthPixels - NativeStyle.dpi(ctx, 32f))
        val cardLp = FrameLayout.LayoutParams(cardW, NativeStyle.dpi(ctx, cardH))
        cardLp.leftMargin = (dm.widthPixels - cardW) / 2
        cardLp.topMargin = NativeStyle.dpi(ctx, cardY)
        root.addView(card, cardLp)

        // العنوان + إغلاق
        val title = NativeStyle.text(ctx, m.title, 14f, WHITE, 900)
        title.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        card.addView(title, box(ctx, 250f, 26f, 20f, 20f, title))

        val close = NativeStyle.iconView(ctx, ICON_XMARK, 14f, MUTED)
        card.addView(close, box(ctx, 26f, 26f, 18f, 20f, close))

        // سطر الحاله
        val status = NativeStyle.text(ctx, m.status, 11f, MUTED, 600)
        status.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        card.addView(status, box(ctx, 302f, 20f, 20f, 52f, status))

        // صفوف الملفات
        var y = 84f
        m.items.forEach { it ->
            val row = FrameLayout(ctx)
            row.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 16f), fillSolid = ROW_BG)

            val name = NativeStyle.text(ctx, it.name, 11.5f, 0xFFE2E8F0.toInt(), 700)
            name.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            name.ellipsize = TextUtils.TruncateAt.END
            name.maxLines = 1
            row.addView(name, box(ctx, 176f, 24f, 44f, 14f, name))

            val size = NativeStyle.text(ctx, it.size, 10.5f, MUTED, 600)
            size.gravity = Gravity.CENTER_VERTICAL or Gravity.LEFT
            row.addView(size, box(ctx, 74f, 24f, 14f, 14f, size))

            val ic = NativeStyle.iconView(
                ctx, if (it.video) ICON_VIDEO else ICON_IMAGE, 14f,
                if (it.video) 0xFFA78BFA.toInt() else 0xFFA78BFA.toInt()
            )
            row.addView(ic, box(ctx, 24f, 24f, 226f, 14f, ic))

            card.addView(row, box(ctx, 302f, 52f, 20f, y, row))
            y += 60f
        }

        // الأزرار
        val by = cardH - 66f
        val cancel = FrameLayout(ctx)
        cancel.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 16f), fillSolid = ROW_BG)
        val cl = NativeStyle.text(ctx, m.cancelLabel, 12.5f, 0xFFCBD5E1.toInt(), 800)
        cancel.addView(cl, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        card.addView(cancel, box(ctx, 145f, 46f, 20f, by, cancel))

        val send = FrameLayout(ctx)
        send.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 16f),
            fillTop = GREEN_TOP, fillBottom = GREEN_BOT,
            glowColor = 0x66059669, glowDy = NativeStyle.dp(ctx, 10f),
            glowBlur = NativeStyle.dp(ctx, 22f), glowSpread = 0f)
        val sl = NativeStyle.text(ctx, m.sendLabel, 12.5f, WHITE, 900)
        send.addView(sl, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        card.addView(send, box(ctx, 145f, 46f, 177f, by, send))

        return root
    }

    private fun box(ctx: Context, w: Float, h: Float, x: Float, y: Float, v: View?): FrameLayout.LayoutParams {
        val lp = FrameLayout.LayoutParams(NativeStyle.dpi(ctx, w), NativeStyle.dpi(ctx, h))
        lp.leftMargin = NativeStyle.dpi(ctx, x)
        lp.topMargin = NativeStyle.dpi(ctx, y)
        return lp
    }

    private class Backdrop(private val ctx: Context) : Drawable() {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds)
            fill.shader = RadialGradient(
                r.centerX(), r.centerY() * 0.95f, r.width() * 0.85f,
                intArrayOf(0x3D8B5CF6, 0x140A0512, 0xFF030712.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) { canvas.drawRect(r, fill) }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
    }
}

