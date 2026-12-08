package com.mohmed.chat.nativeui

import com.mohmed.chat.Theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.mohmed.chat.R

/**
 * أدوات الرسم للشاشات native: كل قيمة هنا منقولة حرفياً من CSS الصفحه القديمه،
 * عشان الشكل يطلع هو هو بالظبط. كل المقاسات بالـdp (نفس الـCSS px).
 */
object NativeStyle {

    // ===== الألوان =====
    val AUTH_BG: Int get() = Theme.color("bg", 0xFF05070F.toInt())
    val CARD_TOP: Int get() = Theme.color("card_top", 0xF0151C2F.toInt())
    val CARD_BOTTOM: Int get() = Theme.color("card_bottom", 0xF5090D1A.toInt())
    val CARD_STROKE: Int get() = Theme.color("card_line", 0x2494A3B8.toInt()      // rgba(148,163,184,.14))
    const val LOGO_BG = 0xFF0B1220.toInt()
    const val LOGO_STROKE = 0x1AFFFFFF.toInt()      // rgba(255,255,255,.10)
    val TITLE: Int get() = Theme.color("title", 0xFFFFFFFF.toInt())
    val SUB: Int get() = Theme.color("sub", 0xFF8794AB.toInt())
    val SUB_AT: Int get() = Theme.color("sub_accent", 0xFFA78BFA.toInt())
    const val TAB_BG = 0xCC030712.toInt()           // rgba(3,7,18,.8)
    const val TAB_STROKE = 0x1F94A3B8.toInt()       // rgba(148,163,184,.12)
    val TAB_OFF: Int get() = Theme.color("muted", 0xFF93A0B8.toInt())
    val FIELD_BG: Int get() = Theme.color("field_bg", 0xB8020617.toInt()         // rgba(2,6,23,.72))
    val FIELD_STROKE: Int get() = Theme.color("field_line", 0x2994A3B8.toInt()     // rgba(148,163,184,.16))
    val FIELD_TEXT: Int get() = Theme.color("title", 0xFFFFFFFF.toInt())
    val FIELD_HINT: Int get() = Theme.color("time", 0xFF5B6779.toInt())
    val FIELD_ICON: Int get() = Theme.color("time", 0xFF64748B.toInt())
    val PURPLE: Int get() = Theme.color("accent", 0xFFA78BFA.toInt())
    val PURPLE_D: Int get() = Theme.color("accent_dark", 0xFF7C3AED.toInt())
    val PURPLE_DD: Int get() = Theme.color("accent_deep", 0xFF5B21B6.toInt())

    fun dp(ctx: Context, v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    fun dpi(ctx: Context, v: Float): Int = Math.round(dp(ctx, v))

    // ===== الخطوط =====
    private var cairo: Typeface? = null
    private var faSolid: Typeface? = null

    fun cairo(ctx: Context): Typeface {
        cairo?.let { return it }
        val base = ResourcesCompat.getFont(ctx, R.font.cairo_regular) ?: Typeface.DEFAULT
        cairo = base
        return base
    }

    private val weightCache = HashMap<Int, Typeface>()

    /**
     * Cairo بالأوزان اللي الصفحه بتستخدمها. الملف الأصلي متغيّر (variable)،
     * فبنستخدم نسخه ثابته لكل وزن — كده العرض والمسافات زي الصفحه بالحرف.
     */
    fun cairo(ctx: Context, weight: Int): Typeface {
        weightCache[weight]?.let { return it }
        val res = when {
            weight >= 900 -> R.font.cairo_black
            weight >= 800 -> R.font.cairo_extrabold
            weight >= 700 -> R.font.cairo_bold
            weight >= 600 -> R.font.cairo_semibold
            else -> R.font.cairo_regular
        }
        val t = ResourcesCompat.getFont(ctx, res) ?: Typeface.DEFAULT
        weightCache[weight] = t
        return t
    }

    fun fa(ctx: Context): Typeface {
        faSolid?.let { return it }
        val f = ResourcesCompat.getFont(ctx, R.font.fa_solid) ?: Typeface.DEFAULT
        faSolid = f
        return f
    }

    private var faReg: Typeface? = null

    /** نسخة regular من Font Awesome (زي fa-regular في الصفحه). */
    fun faRegular(ctx: Context): Typeface {
        faReg?.let { return it }
        val f = ResourcesCompat.getFont(ctx, R.font.fa_regular) ?: Typeface.DEFAULT
        faReg = f
        return f
    }

    /** أيقونه Font Awesome بنفس الشكل اللي في الصفحه. */
    fun iconView(ctx: Context, codePoint: String, sizePx: Float, color: Int): TextView {
        val t = TextView(ctx)
        t.typeface = fa(ctx)
        t.text = codePoint
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizePx)
        t.setTextColor(color)
        t.includeFontPadding = false
        t.gravity = Gravity.CENTER
        return t
    }

    fun text(
        ctx: Context,
        s: CharSequence,
        sizePx: Float,
        color: Int,
        weight: Int = 400,
        lineHeightPx: Float? = null
    ): TextView {
        val t = TextView(ctx)
        t.typeface = cairo(ctx, weight)
        t.text = s
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizePx)
        t.setTextColor(color)
        t.includeFontPadding = false
        t.gravity = Gravity.CENTER
        if (lineHeightPx != null) {
            // نثبّت ارتفاع السطر على قد الـCSS بالظبط
            t.height = dpi(ctx, lineHeightPx)
            t.gravity = Gravity.CENTER
        }
        return t
    }

    // ===== خلفيات =====
    /** خلفية شاشة الدخول: radial-gradient ×2 فوق لون غامق. */
    class AuthBackground(private val ctx: Context) : Drawable() {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val g1 = Paint(Paint.ANTI_ALIAS_FLAG)
        private val g2 = Paint(Paint.ANTI_ALIAS_FLAG)
        private var built = false
        private var w = 0
        private var h = 0

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            w = bounds.width()
            h = bounds.height()
            fill.shader = null
            fill.color = AUTH_BG
            // 1100x700 at 50% -12%
            g1.shader = RadialGradient(
                0f, 0f, 1f,
                intArrayOf(0x338B5CF6, 0x008B5CF6),
                floatArrayOf(0f, 0.62f),
                Shader.TileMode.CLAMP
            )
            val m1 = android.graphics.Matrix()
            m1.setScale(dp(ctx, 1100f), dp(ctx, 700f))
            m1.postTranslate(w * 0.5f, -h * 0.12f)
            g1.shader.setLocalMatrix(m1)
            // 900x620 at 88% 112%
            g2.shader = RadialGradient(
                0f, 0f, 1f,
                intArrayOf(0x17A78BFA, 0x00A78BFA),
                floatArrayOf(0f, 0.58f),
                Shader.TileMode.CLAMP
            )
            val m2 = android.graphics.Matrix()
            m2.setScale(dp(ctx, 900f), dp(ctx, 620f))
            m2.postTranslate(w * 0.88f, h * 1.12f)
            g2.shader.setLocalMatrix(m2)
            built = true
        }

        override fun draw(canvas: Canvas) {
            if (!built) return
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fill)
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), g1)
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), g2)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
    }

    /**
     * صندوق بحدود مدوّره + تعبئة (لون أو تدرّج) + stroke + توهّج خارجي اختياري.
     * بيحاكي border-radius / linear-gradient / box-shadow بتاع الـCSS.
     */
    class Box(
        private val ctx: Context,
        private val radiusPx: Float,
        private val fillTop: Int? = null,
        private val fillBottom: Int? = null,
        private val fillSolid: Int? = null,
        private val strokeColor: Int? = null,
        private val strokeWidthPx: Float = 1f,
        /** border: dashed — طول الشرطه والفراغ بالـpx (0 = خط متصل) */
        private val dashOnPx: Float = 0f,
        private val dashOffPx: Float = 0f,
        /** توهّج: لون، إزاحه رأسيه، مدى الانتشار */
        private val glowColor: Int? = null,
        private val glowDy: Float = 0f,
        private val glowBlur: Float = 0f,
        private val glowSpread: Float = 0f
    ) : Drawable() {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val g = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()
        private val gr = RectF()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
        }

        override fun draw(canvas: Canvas) {
            val b = r
            if (b.isEmpty) return
            glowColor?.let { color -> drawShadow(canvas, b, radiusPx, color, glowDy, glowBlur, glowSpread) }
            if (fillSolid != null) {
                p.shader = null
                p.color = fillSolid
            } else if (fillTop != null && fillBottom != null) {
                p.shader = LinearGradient(
                    b.left, b.top, b.left, b.bottom,
                    fillTop, fillBottom, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(b, radiusPx, radiusPx, p)
            strokeColor?.let {
                s.color = it
                s.strokeWidth = strokeWidthPx
                s.pathEffect = if (dashOnPx > 0f) {
                    android.graphics.DashPathEffect(floatArrayOf(dashOnPx, Math.max(1f, dashOffPx)), 0f)
                } else null
                canvas.drawRoundRect(
                    b.left + strokeWidthPx / 2, b.top + strokeWidthPx / 2,
                    b.right - strokeWidthPx / 2, b.bottom - strokeWidthPx / 2,
                    radiusPx, radiusPx, s
                )
            }
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** تدرّج 135deg (من أعلى اليسار لأسفل اليمين) زي linear-gradient(135deg,..). */
    private fun drawShadow(canvas: Canvas, r: RectF, radius: Float, color: Int, dy: Float, blur: Float, spread: Float) {
        // مفيش ظل ولا هاله تحت أي عنصر: الأزرار والكروت بتقعد نضيفه على الخلفيه الغامقه
        if (true) return
        if (blur <= 0f) return
        // box-shadow بـ blur: بنحاكيه بطبقات (BlurMaskFilter مش بيشتغل على الهاردوير ولا في الـpreview)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG)
        val steps = 14
        val alpha0 = android.graphics.Color.alpha(color)
        for (i in 0 until steps) {
            val t0 = i.toFloat() / steps
            val t1 = (i + 1).toFloat() / steps
            val a = (alpha0 * (Math.pow((1 - t0).toDouble(), 1.6) - Math.pow((1 - t1).toDouble(), 1.6))).toInt()
            if (a <= 0) continue
            sp.color = (color and 0x00FFFFFF) or (a shl 24)
            val grow = spread + blur * 0.5f * t1
            val rr = RectF(r.left - grow, r.top - grow + dy, r.right + grow, r.bottom + grow + dy)
            canvas.drawRoundRect(rr, Math.max(0f, radius + grow), Math.max(0f, radius + grow), sp)
        }
    }


    class DiagGradient(
        private val colors: IntArray,
        private val radiusPx: Float,
        private val positions: FloatArray? = null,
        private val glowColor: Int? = null,
        private val glowDy: Float = 0f,
        private val glowBlur: Float = 0f,
        private val glowSpread: Float = 0f
    ) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val g = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()
        private val gr = RectF()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
            if (bounds.width() > 0 && bounds.height() > 0) {
                p.shader = LinearGradient(
                    r.left, r.top, r.right, r.bottom,
                    colors, positions, Shader.TileMode.CLAMP
                )
            }
        }

        override fun draw(canvas: Canvas) {
            if (r.isEmpty) return
            glowColor?.let { color -> drawShadow(canvas, r, radiusPx, color, glowDy, glowBlur, glowSpread) }
            canvas.drawRoundRect(r, radiusPx, radiusPx, p)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** صوره مقصوصه بحواف مدوّره (object-fit: cover + border-radius + overflow hidden). */
    class RoundImage(
        private val bitmap: android.graphics.Bitmap,
        private val radiusPx: Float
    ) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val r = RectF()
        private var shader: android.graphics.BitmapShader? = null

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            r.set(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
            if (bounds.width() <= 0 || bounds.height() <= 0) return
            val bw = bitmap.width.toFloat()
            val bh = bitmap.height.toFloat()
            val scale = Math.max(r.width() / bw, r.height() / bh)
            val m = android.graphics.Matrix()
            m.setScale(scale, scale)
            m.postTranslate(
                r.left + (r.width() - bw * scale) / 2f,
                r.top + (r.height() - bh * scale) / 2f
            )
            val bs = android.graphics.BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            bs.setLocalMatrix(m)
            shader = bs
            p.shader = bs
        }

        override fun draw(canvas: Canvas) {
            if (r.isEmpty || shader == null) return
            path.reset()
            path.addRoundRect(r, radiusPx, radiusPx, Path.Direction.CW)
            canvas.drawPath(path, p)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** إطار متدرّج (border-image) للخطوط الرفيعه — مش مستخدم دلوقتي، محفوظ للشاشات الجايه. */
    fun verticalGradient(ctx: Context, top: Int, bottom: Int, radius: Float, stroke: Int?): Drawable =
        Box(ctx, radius, top, bottom, null, stroke)
}



/** كونفرم واحد لكل التطبيق: كارت غامق بنفس الخط والزوايا، أساسي بنفسجي، والحذف أحمر. */
object Confirm {

    fun ask(
        ctx: Context,
        title: String,
        message: String,
        confirmLabel: String,
        destructive: Boolean = false,
        onConfirm: () -> Unit
    ) {
        val d = android.app.Dialog(ctx)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val card = android.widget.LinearLayout(ctx)
        card.orientation = android.widget.LinearLayout.VERTICAL
        card.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        card.setPadding(
            NativeStyle.dpi(ctx, 18f), NativeStyle.dpi(ctx, 18f),
            NativeStyle.dpi(ctx, 18f), NativeStyle.dpi(ctx, 16f)
        )
        card.background = NativeStyle.Box(
            ctx, NativeStyle.dp(ctx, 20f),
            fillTop = 0xFF141A26.toInt(), fillBottom = 0xFF0B1018.toInt(),
            strokeColor = 0x33FFFFFF, strokeWidthPx = NativeStyle.dp(ctx, 1f)
        )

        val t = NativeStyle.text(ctx, title, 14f, 0xFFFFFFFF.toInt(), 900)
        t.gravity = android.view.Gravity.RIGHT
        card.addView(t, android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT))

        val m = NativeStyle.text(ctx, message, 12f, 0xFF94A3B8.toInt(), 600)
        m.gravity = android.view.Gravity.RIGHT
        m.setLineSpacing(0f, 1.6f)
        val mLp = android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        mLp.topMargin = NativeStyle.dpi(ctx, 8f)
        card.addView(m, mLp)

        val yes = NativeStyle.text(ctx, confirmLabel, 12f, 0xFFFFFFFF.toInt(), 800)
        yes.gravity = android.view.Gravity.CENTER
        yes.background = if (destructive) {
            NativeStyle.Box(
                ctx, NativeStyle.dp(ctx, 14f), fillSolid = 0xFFB91C1C.toInt(),
                strokeColor = 0x66F87171, strokeWidthPx = NativeStyle.dp(ctx, 1f),
                glowColor = 0x4DDC2626, glowDy = NativeStyle.dp(ctx, 8f),
                glowBlur = NativeStyle.dp(ctx, 20f), glowSpread = 0f
            )
        } else {
            NativeStyle.DiagGradient(
                intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), NativeStyle.dp(ctx, 14f)
            )
        }
        val yLp = android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(ctx, 46f))
        yLp.topMargin = NativeStyle.dpi(ctx, 16f)
        card.addView(yes, yLp)

        val no = NativeStyle.text(ctx, "إلغاء", 12f, 0xFF94A3B8.toInt(), 800)
        no.gravity = android.view.Gravity.CENTER
        no.background = NativeStyle.Box(
            ctx, NativeStyle.dp(ctx, 14f), fillSolid = 0xFF0F172A.toInt(),
            strokeColor = 0x33FFFFFF, strokeWidthPx = NativeStyle.dp(ctx, 1f)
        )
        val nLp = android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(ctx, 46f))
        nLp.topMargin = NativeStyle.dpi(ctx, 8f)
        card.addView(no, nLp)

        d.setContentView(card)
        val w = ctx.resources.displayMetrics.widthPixels
        d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        d.window?.setLayout((w * 0.86f).toInt(), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        yes.setOnClickListener { d.dismiss(); onConfirm() }
        no.setOnClickListener { d.dismiss() }
        d.show()
    }
}
