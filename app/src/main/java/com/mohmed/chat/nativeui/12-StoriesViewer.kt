package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView

/**
 * عارض الحاله native — منقول من #story-modal في الصفحه القديمه.
 * المقاسات من getBoundingClientRect على الصفحه عند 390×844:
 * الكارت 366×412 r32، الهيدر 332×66، العارض 332×288، والإغلاق 15×28 عند 16/16.
 */
object StoriesViewer {

    const val SCRIM = 0xF2020617.toInt()      // bg-slate-950/95
    const val CARD_TOP = 0xBF111827.toInt()   // cyber-glass 145deg
    const val CARD_BOT = 0xD90F172A.toInt()
    const val CARD_LINE = 0x14FFFFFF.toInt()
    const val HEAD_BG = 0xCC0F172A.toInt()    // bg-slate-900/80
    const val HEAD_LINE = 0xFF1E293B.toInt()  // border-slate-800
    const val AV_BG = 0xFF8B5CF6.toInt()      // bg-blue-600 → brand
    const val WHITE = 0xFFFFFFFF.toInt()
    const val SLATE_400 = 0xFF94A3B8.toInt()
    const val BLACK = 0xFF000000.toInt()
    const val CLOSE = 0xCCFFFFFF.toInt()      // text-white/80
    const val ICON_XMARK = "\uF00D"

    const val CARD_W = 366f
    const val CARD_H = 412f

    data class Model(
        val name: String = "",
        val time: String = "منذ قليل",
        val avatar: Bitmap? = null,
        val photo: Bitmap? = null,
        val initial: String = "U"
    )

    private fun dp(ctx: Context, v: Float): Int = NativeStyle.dpi(ctx, v)

    private fun place(v: View, w: Float, h: Float, x: Float, y: Float): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams(w.toInt(), h.toInt()).apply {
            leftMargin = x.toInt()
            topMargin = y.toInt()
        }

    private fun label(ctx: Context, s: CharSequence, size: Float, color: Int, weight: Int,
                      gravity: Int = Gravity.CENTER): TextView {
        val t = TextView(ctx)
        t.typeface = NativeStyle.cairo(ctx, weight)
        t.text = s
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size)
        t.setTextColor(color)
        t.includeFontPadding = false
        t.isSingleLine = true
        t.gravity = gravity
        return t
    }

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        root.background = NativeStyle.Box(ctx, 0f, fillSolid = SCRIM)

        // زر الإغلاق فوق شمال
        val close = NativeStyle.iconView(ctx, ICON_XMARK, 20f, CLOSE)
        root.addView(close, place(close, 15f, 28f, 16f, 16f))

        val card = FrameLayout(ctx)
        card.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left + 0.5f, b.top + 0.5f, b.right - 0.5f, b.bottom - 0.5f)
                val r = dp(ctx, 32f).toFloat()
                p.shader = LinearGradient(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(),
                    CARD_TOP, CARD_BOT, Shader.TileMode.CLAMP)
                c.drawRoundRect(rr, r, r, p)
                p.shader = null
                s.color = CARD_LINE
                s.strokeWidth = dp(ctx, 1f).toFloat()
                c.drawRoundRect(rr, r, r, s)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        card.clipChildren = true
        card.clipToPadding = true
        // leftMargin جوه FrameLayout RTL بيتلغى ويرمى المحتوى على اليمين، والكارت الأعرض من الشاشه بيتقص
        card.layoutDirection = View.LAYOUT_DIRECTION_LTR
        val dm = ctx.resources.displayMetrics
        val cardW = minOf(dp(ctx, CARD_W), dm.widthPixels - dp(ctx, 32f))
        val cardH = minOf(dp(ctx, CARD_H), dm.heightPixels - dp(ctx, 80f))
        root.addView(card, FrameLayout.LayoutParams(cardW, cardH, Gravity.CENTER))

        // ===== هيدر الحاله =====
        val head = FrameLayout(ctx)
        head.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 16f), fillSolid = HEAD_BG,
            strokeColor = HEAD_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        card.addView(head, place(head, 332f, 66f, 17f, 17f))

        val avFrame = FrameLayout(ctx)
        avFrame.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f), fillSolid = AV_BG)
        avFrame.clipChildren = true
        avFrame.clipToPadding = true
        if (m.avatar != null) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(m.avatar)
            avFrame.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            val ini = label(ctx, m.initial.uppercase(), 12f, WHITE, 700)
            avFrame.addView(ini, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        head.addView(avFrame, place(avFrame, 40f, 40f, 279f, 13f))

        val name = label(ctx, m.name, 12f, WHITE, 700, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        head.addView(name, place(name, 254f, 16f, 13f, 13f))
        val time = label(ctx, m.time, 10f, SLATE_400, 400, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        head.addView(time, place(time, 254f, 19f, 13f, 34f))

        // ===== العارض =====
        val viewer = FrameLayout(ctx)
        viewer.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 16f), fillSolid = BLACK,
            strokeColor = HEAD_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        viewer.clipChildren = true
        viewer.clipToPadding = true
        card.addView(viewer, place(viewer, 332f, 288f, 17f, 95f))
        if (m.photo != null) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
            iv.setImageBitmap(m.photo)
            viewer.addView(iv, place(iv, 330f, 286f, 1f, 1f))
        }
        return root
    }
}
