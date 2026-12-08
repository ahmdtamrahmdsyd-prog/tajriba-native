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
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView

/**
 * نافذة "محادثة جديدة" — نسخه نيتف.
 * كارت زجاج فوق خلفيه غامقه، عنوان، حقل اسم المستخدم، وزرار البدء.
 * نفس لغة الشاشات المعتمده: بنفسجى البراند، زوايا كبيره، وظل هادى.
 */
object NewChatScreen {

    const val WHITE = 0xFFFFFFFF.toInt()
    const val MUTED = 0xFF94A3B8.toInt()
    const val CARD_TOP = 0xFF141026.toInt()
    const val CARD_BOT = 0xFF0B0912.toInt()
    const val CARD_STROKE = 0xFF2A2440.toInt()
    const val FIELD_BG = 0xFF0F172A.toInt()
    const val FIELD_STROKE = 0xFF1E293B.toInt()
    const val BRAND_TOP = 0xFF6366F1.toInt()
    const val BRAND_BOT = 0xFFA78BFA.toInt()

    const val ICON_XMARK = "\uF00D"
    const val ICON_AT = "\uF1FA"

    data class Model(
        val title: String = "محادثة جديدة",
        val placeholder: String = "اكتب اسم المستخدم (يبدأ بـ @)...",
        /** اللي المستخدم كتبه — من غير @ (الـ@ ثابته جوّه الحقل) */
        val query: String = "",
        val actionLabel: String = "بدء الدردشة فوراً"
    )

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        root.setBackgroundColor(0xFF030712.toInt())
        root.clipChildren = false

        // ===== خلفيه: توهج خفيف بنفسجى ورا الكارت =====
        val bg = View(ctx)
        bg.background = Backdrop(ctx)
        root.addView(bg, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // ===== الكارت =====
        val card = FrameLayout(ctx)
        card.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 40f),
            fillTop = CARD_TOP, fillBottom = CARD_BOT,
            strokeColor = CARD_STROKE, strokeWidthPx = NativeStyle.dp(ctx, 1f),
            glowColor = 0x99000000.toInt(), glowDy = NativeStyle.dp(ctx, 24f),
            glowBlur = NativeStyle.dp(ctx, 60f), glowSpread = 0f)
        // الكارت في نص الشاشه: عرضه بيقصر لو الشاشه أضيق، ومسافات متساويه يمين وشمال
        card.layoutDirection = View.LAYOUT_DIRECTION_LTR
        val dm = ctx.resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        val cardW = minOf(NativeStyle.dpi(ctx, 342f), screenW - NativeStyle.dpi(ctx, 32f))
        val cardH = minOf(NativeStyle.dpi(ctx, 232f), screenH - NativeStyle.dpi(ctx, 80f))
        // الكارت فى نص المساحه الظاهرى: لو الكيبورد فتح بيفضل فوقه من غير ما المستخدم يظبطه
        val ncLp = FrameLayout.LayoutParams(cardW, cardH, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        ncLp.topMargin = maxOf(0, (screenH - cardH) / 2)
        root.addView(card, ncLp)
        root.viewTreeObserver.addOnGlobalLayoutListener {
            val vis = android.graphics.Rect()
            root.getWindowVisibleDisplayFrame(vis)
            val usable = vis.height()
            if (usable > 0) {
                val top = vis.top + maxOf(NativeStyle.dpi(ctx, 8f), (usable - cardH) / 2)
                if (ncLp.topMargin != top) {
                    ncLp.topMargin = top
                    card.layoutParams = ncLp
                }
            }
        }

        // زر الإغلاق (شمال الكارت)
        val close = NativeStyle.iconView(ctx, ICON_XMARK, 15f, MUTED)
        card.addView(close, box(ctx, 28f, 28f, 16f, 16f, close))

        // ===== العنوان =====
        val title = NativeStyle.text(ctx, m.title, 16f, WHITE, 900)
        card.addView(title, box(ctx, 286f, 26f, 28f, 24f, title))

        // خط تحت العنوان
        val divider = View(ctx)
        divider.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 1f), fillSolid = 0xFF232038.toInt())
        card.addView(divider, box(ctx, 286f, 1f, 28f, 56f, divider))

        // ===== حقل اسم المستخدم =====
        val field = FrameLayout(ctx)
        field.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 18f),
            fillSolid = FIELD_BG,
            strokeColor = if (m.query.isEmpty()) FIELD_STROKE else 0x99A78BFA.toInt(),
            strokeWidthPx = NativeStyle.dp(ctx, 1f))

        // حقل حقيقى بيكتب فيه: بيفتح الكيبورد لوحده وبيتكبر مع الكتابه
        val ed = EditText(ctx)
        ed.background = null
        ed.setTextColor(WHITE)
        ed.hint = m.placeholder
        ed.setHintTextColor(MUTED)
        ed.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        ed.typeface = NativeStyle.cairo(ctx, 700)
        ed.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        ed.setPadding(0, 0, NativeStyle.dpi(ctx, 16f), 0)
        ed.inputType = InputType.TYPE_CLASS_TEXT
        ed.isSingleLine = true
        ed.imeOptions = EditorInfo.IME_ACTION_GO
        ed.layoutDirection = View.LAYOUT_DIRECTION_RTL
        ed.setText(m.query)
        ed.setSelection(ed.text.length)
        field.addView(ed, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        card.addView(field, box(ctx, 286f, 50f, 28f, 76f, field))

        // ===== زرار البدء =====
        val btn = FrameLayout(ctx)
        btn.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 18f),
            fillTop = BRAND_TOP, fillBottom = BRAND_BOT,
            glowColor = 0x80A78BFA.toInt(), glowDy = NativeStyle.dp(ctx, 12f),
            glowBlur = NativeStyle.dp(ctx, 26f), glowSpread = 0f)
        val label = NativeStyle.text(ctx, m.actionLabel, 12.5f, WHITE, 900)
        btn.addView(label, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        card.addView(btn, box(ctx, 286f, 50f, 28f, 144f, btn))

        return root
    }

    private fun box(ctx: Context, w: Float, h: Float, x: Float, y: Float, v: View?): FrameLayout.LayoutParams {
        val lp = FrameLayout.LayoutParams(NativeStyle.dpi(ctx, w), NativeStyle.dpi(ctx, h))
        lp.leftMargin = NativeStyle.dpi(ctx, x)
        lp.topMargin = NativeStyle.dpi(ctx, y)
        return lp
    }

    /** خلفيه النافذه: غامق + توهج بنفسجى خفيف فى النص. */
    private class Backdrop(private val ctx: Context) : Drawable() {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds)
            fill.shader = RadialGradient(
                r.centerX(), r.centerY() * 0.95f, r.width() * 0.85f,
                intArrayOf(0x59312E81, 0x1A0A0512, 0xFF030712.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) {
            canvas.drawRect(r, fill)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
    }
}

