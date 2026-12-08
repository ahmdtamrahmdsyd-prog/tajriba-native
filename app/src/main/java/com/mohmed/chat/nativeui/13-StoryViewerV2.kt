package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * شكل الحاله الجديد (تصميم) — كامل الشاشه، بنفسجى البراند، وقلب زي واتساب.
 * النسخه دى متظبطه بصرياً: سكرم قوى فوق وتحت، زجاج مصنّع (frosted) للأزرار،
 * ستاك أفاتار لصاحب الحاله، وشيت نضيف.
 * من غير أى خطوط جديده: التقيل كله من المسافات والأوزان والتدرجات والظل.
 */
object StoryViewerV2 {

    const val BLACK = 0xFF000000.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val WHITE_90 = 0xE6FFFFFF.toInt()
    const val WHITE_70 = 0xB3FFFFFF.toInt()
    const val WHITE_30 = 0x4DFFFFFF.toInt()
    const val BRAND = 0xFF7C3AED.toInt()
    const val BRAND_TOP = 0xFF8B5CF6.toInt()
    const val BRAND_SOFT = 0xFFA78BFA.toInt()
    const val ROSE = 0xFFFB7185.toInt()
    const val SLATE_400 = 0xFF94A3B8.toInt()
    const val SHEET_TOP = 0xFF1A1430.toInt()
    const val SHEET_BOT = 0xFF0B0912.toInt()

    const val ICON_XMARK = "\uF00D"
    const val ICON_HEART = "\uF004"
    const val ICON_EYE = "\uF06E"

    data class Person(val name: String, val time: String, val avatar: Bitmap? = null)

    data class Model(
        val name: String = "",
        val time: String = "منذ ٣ ساعات",
        val avatar: Bitmap? = null,
        val photo: Bitmap? = null,
        /** الحاله بتاعتي أنا؟ ساعتها بشوف مين عمل قلب بدل ما أحط قلب */
        val mine: Boolean = false,
        val liked: Boolean = false,
        val reactions: List<Person> = emptyList(),
        val viewsCount: Int = 0,
        /** قايمه اللي عملوا قلب مفتوحه */
        val sheetOpen: Boolean = false,
        /** الشيت نازل/طالع — للحركه (0 = مفتوح بالكامل) */
        val sheetSlide: Float = 0f,
        val segments: Int = 3,
        val activeSegment: Int = 0
    )

    private fun dp(ctx: Context, v: Float): Int =
        (v * ctx.resources.displayMetrics.density + 0.5f).toInt()

    /** التصميم اتعمل على كانفس 390×844 — بنحوله لمقاس الشاشه الحقيقي. */
    private var sx = 1f
    private var sy = 1f

    private fun place(v: View, w: Float, h: Float, x: Float, y: Float): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams(dp(ctxOf(v), w * sx), dp(ctxOf(v), h * sy)).apply {
            leftMargin = dp(ctxOf(v), x * sx)
            topMargin = dp(ctxOf(v), y * sy)
        }

    private fun ctxOf(v: View): Context = v.context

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

    private fun box(ctx: Context, w: Float, h: Float, x: Float, y: Float, v: View): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams(dp(ctx, w * sx), dp(ctx, h * sy)).apply {
            leftMargin = dp(ctx, x * sx)
            topMargin = dp(ctx, y * sy)
        }

    /** تدرج رأسى بسيط */
    private fun vScrim(ctx: Context, from: Int, to: Int): Drawable = object : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = bounds
            p.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
                from, to, Shader.TileMode.CLAMP)
            c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)
            p.shader = null
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** فينييت خفيف على الأطراف — بيدى عمق للصوره */
    private fun vignette(ctx: Context): Drawable = object : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = bounds
            p.shader = RadialGradient(
                b.exactCenterX(), b.height() * 0.42f, b.height() * 0.80f,
                0x00000000, 0x70000000.toInt(), Shader.TileMode.CLAMP
            )
            c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)
            p.shader = null
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** دايره فيها صوره أو حرف */
    private fun circleAvatar(ctx: Context, bm: Bitmap?, name: String, size: Float,
                             ringColor: Int?, ringWidth: Float): FrameLayout {
        val wrap = FrameLayout(ctx)
        val ring = ringColor
        val inner = if (ring != null) size - ringWidth * 2f - 2f else size
        val av = FrameLayout(ctx)
        av.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: Canvas) {
                val b = bounds
                val cx = b.exactCenterX()
                val cy = b.exactCenterY()
                val r = Math.min(b.width(), b.height()) / 2f
                p.color = BRAND
                c.drawCircle(cx, cy, r, p)
                if (bm != null) {
                    val bs = android.graphics.BitmapShader(bm, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    val sc = Math.max(r * 2f / bm.width, r * 2f / bm.height)
                    val mat = Matrix()
                    mat.setScale(sc, sc)
                    mat.postTranslate(cx - bm.width * sc / 2f, cy - bm.height * sc / 2f)
                    bs.setLocalMatrix(mat)
                    p.shader = bs
                    c.drawCircle(cx, cy, r, p)
                    p.shader = null
                }
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
        if (bm == null) {
            av.addView(label(ctx, name.take(1).uppercase(), inner * 0.42f, WHITE, 700),
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        wrap.addView(av, FrameLayout.LayoutParams(dp(ctx, inner), dp(ctx, inner), Gravity.CENTER))

        if (ring != null) {
            val rv = View(ctx)
            rv.background = object : Drawable() {
                private val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                override fun draw(c: Canvas) {
                    val b = bounds
                    val r = Math.min(b.width(), b.height()) / 2f - st.strokeWidth / 2f
                    st.strokeWidth = dp(ctx, ringWidth).toFloat()
                    st.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
                        BRAND_TOP, BRAND_SOFT, Shader.TileMode.CLAMP)
                    c.drawCircle(b.exactCenterX(), b.exactCenterY(), r, st)
                    st.shader = null
                }
                override fun setAlpha(alpha: Int) {}
                override fun setColorFilter(cf: ColorFilter?) {}
                @Deprecated("Deprecated in Java")
                override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
            }
            wrap.addView(rv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        return wrap
    }

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        // التصميم على كانفس 390×844: نحسب معامل التحويل لمقاس الشاشه الحقيقي
        val dm = ctx.resources.displayMetrics
        sx = dm.widthPixels.toFloat() / dp(ctx, 390f).toFloat()
        sy = dm.heightPixels.toFloat() / dp(ctx, 844f).toFloat()
        root.layoutDirection = View.LAYOUT_DIRECTION_LTR
        root.setBackgroundColor(BLACK)
        root.clipChildren = false

        // ===== الصوره كامل الشاشه =====
        if (m.photo != null) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(m.photo)
            root.addView(iv, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        // ===== فينييت + سكرم فوق وتحت =====
        val vig = View(ctx)
        vig.background = vignette(ctx)
        root.addView(vig, box(ctx, 390f, 844f, 0f, 0f, vig))

        val top1 = View(ctx)
        top1.background = vScrim(ctx, 0xF5000000.toInt(), 0x00000000)
        root.addView(top1, box(ctx, 390f, 270f, 0f, 0f, top1))

        val bot1 = View(ctx)
        bot1.background = vScrim(ctx, 0x00000000, 0xF2000000.toInt())
        root.addView(bot1, box(ctx, 390f, 300f, 0f, 544f, bot1))

        // ===== شريط التقدّم =====
        val bars = LinearLayout(ctx)
        bars.orientation = LinearLayout.HORIZONTAL
        bars.gravity = Gravity.CENTER_VERTICAL
        val gap = 5f
        val segW = (370f - (m.segments - 1) * gap) / m.segments
        for (i in 0 until m.segments) {
            val seg = View(ctx)
            val lp = LinearLayout.LayoutParams(dp(ctx, segW), dp(ctx, 3f))
            if (i > 0) lp.marginStart = dp(ctx, gap)
            seg.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 2f),
                fillSolid = if (i < m.activeSegment) WHITE_70
                else if (i == m.activeSegment) 0xF2FFFFFF.toInt()
                else 0x38FFFFFF,
                glowColor = if (i == m.activeSegment) 0x66A78BFA else 0x00000000,
                glowDy = 0f, glowBlur = NativeStyle.dp(ctx, 10f), glowSpread = 0f)
            bars.addView(seg, lp)
        }
        root.addView(bars, box(ctx, 370f, 4f, 10f, 15f, bars))

        // ===== زر الإغلاق (زجاج) =====
        val closeWrap = FrameLayout(ctx)
        closeWrap.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
            fillSolid = 0x33FFFFFF, strokeColor = 0x59FFFFFF,
            strokeWidthPx = NativeStyle.dp(ctx, 1f),
            glowColor = 0x66000000, glowDy = NativeStyle.dp(ctx, 6f),
            glowBlur = NativeStyle.dp(ctx, 18f), glowSpread = 0f)
        val close = NativeStyle.iconView(ctx, ICON_XMARK, 13f, WHITE_90)
        closeWrap.addView(close, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        root.addView(closeWrap, box(ctx, 34f, 34f, 14f, 32f, closeWrap))

        // ===== الهيدر: أفاتار + اسم + وقت =====
        val avFrame = circleAvatar(ctx, m.avatar ?: m.photo, m.name, 40f, BRAND_SOFT, 2f)
        root.addView(avFrame, box(ctx, 40f, 40f, 336f, 28f, avFrame))

        val name = label(ctx, m.name, 14f, WHITE, 800, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        name.setShadowLayer(dp(ctx, 6f).toFloat(), 0f, dp(ctx, 1f).toFloat(), 0x99000000.toInt())
        root.addView(name, box(ctx, 250f, 22f, 74f, 25f, name))
        val time = label(ctx, m.time, 11.5f, 0xE6FFFFFF.toInt(), 600, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        time.setShadowLayer(dp(ctx, 6f).toFloat(), 0f, dp(ctx, 1f).toFloat(), 0x99000000.toInt())
        root.addView(time, box(ctx, 250f, 22f, 74f, 48f, time))

        if (m.mine) {
            // ===== صاحب الحاله: ستاك أفاتار + العدد =====
            val chip = FrameLayout(ctx)
            chip.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                fillSolid = 0x38FFFFFF, strokeColor = 0x59FFFFFF,
                strokeWidthPx = NativeStyle.dp(ctx, 1f),
                glowColor = 0x77000000, glowDy = NativeStyle.dp(ctx, 12f),
                glowBlur = NativeStyle.dp(ctx, 30f), glowSpread = 0f)

            var sx = 14f
            m.reactions.take(3).forEach { p ->
                val av = circleAvatar(ctx, p.avatar, p.name, 30f, 0xE61B1030.toInt(), 2f)
                chip.addView(av, box(ctx, 30f, 30f, sx, 11f, av))
                sx += 20f
            }

            val hi = NativeStyle.iconView(ctx, ICON_HEART, 12f, ROSE)
            chip.addView(hi, box(ctx, 14f, 14f, sx + 8f, 19f, hi))

            val cnt = label(ctx, "${m.reactions.size}", 14f, WHITE, 900, Gravity.CENTER_VERTICAL or Gravity.LEFT)
            chip.addView(cnt, box(ctx, 22f, 20f, sx + 27f, 16f, cnt))

            val lbl = label(ctx, "شوف مين", 11.5f, WHITE, 800, Gravity.CENTER_VERTICAL or Gravity.LEFT)
            chip.addView(lbl, box(ctx, 64f, 20f, sx + 52f, 16f, lbl))

            root.addView(chip, box(ctx, 212f, 52f, 160f, 730f, chip))

            val views = LinearLayout(ctx)
            views.orientation = LinearLayout.HORIZONTAL
            views.gravity = Gravity.CENTER_VERTICAL
            val e = NativeStyle.iconView(ctx, ICON_EYE, 11f, WHITE_70)
            val eLp = LinearLayout.LayoutParams(dp(ctx, 13f), dp(ctx, 13f))
            eLp.marginEnd = dp(ctx, 5f)
            views.addView(e, eLp)
            val vt = label(ctx, "${m.viewsCount} مشاهدة", 10.5f, WHITE_70, 600)
            views.addView(vt, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 18f)))
            root.addView(views, box(ctx, 150f, 20f, 222f, 790f, views))
        } else {
            // ===== القلب: زجاج + هاله عند الضغط =====
            if (m.liked) {
                val halo = View(ctx)
                halo.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                    fillSolid = 0x1FFB7185, strokeColor = 0x59FB7185,
                    strokeWidthPx = NativeStyle.dp(ctx, 1.5f),
                    glowColor = 0x88FB7185.toInt(), glowDy = 0f, glowBlur = NativeStyle.dp(ctx, 34f), glowSpread = 0f)
                root.addView(halo, box(ctx, 84f, 84f, 288f, 719f, halo))
            }

            val pill = FrameLayout(ctx)
            pill.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                fillSolid = if (m.liked) 0x4DFB7185 else 0x3DFFFFFF,
                strokeColor = if (m.liked) 0xB3FB7185.toInt() else 0x66FFFFFF,
                strokeWidthPx = NativeStyle.dp(ctx, 1f),
                glowColor = if (m.liked) 0x66FB7185 else 0x77000000,
                glowDy = NativeStyle.dp(ctx, 10f), glowBlur = NativeStyle.dp(ctx, 26f), glowSpread = 0f)
            val hi = NativeStyle.iconView(ctx, ICON_HEART, 22f, if (m.liked) ROSE else WHITE_90)
            pill.addView(hi, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
            root.addView(pill, box(ctx, 84f, 50f, 288f, 736f, pill))
        }

        // ===== قايمه اللي عملوا قلب (لصاحب الحاله) =====
        if (m.sheetOpen) {
            val dim = View(ctx)
            dim.background = NativeStyle.Box(ctx, 0f, fillSolid = if (m.sheetSlide > 40f) 0x66000000.toInt() else 0x99000000.toInt())
            root.addView(dim, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

            val topY = 462f + m.sheetSlide
            val sheet = FrameLayout(ctx)
            sheet.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 30f),
                fillTop = SHEET_TOP, fillBottom = SHEET_BOT,
                glowColor = 0x99000000.toInt(), glowDy = NativeStyle.dp(ctx, -14f),
                glowBlur = NativeStyle.dp(ctx, 40f), glowSpread = 0f)
            root.addView(sheet, box(ctx, 390f, 400f, 0f, topY, sheet))

            val hair = View(ctx)
            hair.background = NativeStyle.Box(ctx, 0f, fillSolid = 0x1FFFFFFF)
            sheet.addView(hair, box(ctx, 330f, 1f, 30f, 0f, hair))

            val handle = View(ctx)
            handle.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 2f), fillSolid = 0x40FFFFFF)
            sheet.addView(handle, box(ctx, 44f, 4f, 173f, 12f, handle))

            val t = label(ctx, "اللي عملوا قلب", 15f, WHITE, 900, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
            sheet.addView(t, box(ctx, 220f, 24f, 60f, 30f, t))

            val cntPill = FrameLayout(ctx)
            cntPill.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f),
                fillSolid = 0x2EFB7185, strokeColor = 0x59FB7185, strokeWidthPx = NativeStyle.dp(ctx, 1f))
            val ph = NativeStyle.iconView(ctx, ICON_HEART, 11f, ROSE)
            cntPill.addView(ph, box(ctx, 12f, 12f, 12f, 8f, ph))
            val pc = label(ctx, "${m.reactions.size}", 11f, ROSE, 900, Gravity.CENTER_VERTICAL or Gravity.LEFT)
            cntPill.addView(pc, box(ctx, 20f, 16f, 28f, 6f, pc))
            sheet.addView(cntPill, box(ctx, 58f, 28f, 22f, 28f, cntPill))

            m.reactions.take(4).forEachIndexed { i, p ->
                val row = FrameLayout(ctx)
                row.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 18f), fillSolid = 0x12FFFFFF)
                sheet.addView(row, box(ctx, 358f, 64f, 16f, 74f + i * 74f, row))

                val av = circleAvatar(ctx, p.avatar, p.name, 44f, BRAND_SOFT, 2f)
                row.addView(av, box(ctx, 44f, 44f, 302f, 10f, av))

                val nm = label(ctx, p.name, 13f, WHITE, 800, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
                row.addView(nm, box(ctx, 200f, 20f, 76f, 11f, nm))
                val tm = label(ctx, p.time, 10.5f, WHITE_70, 500, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
                row.addView(tm, box(ctx, 200f, 20f, 76f, 33f, tm))

                val hb = FrameLayout(ctx)
                hb.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f), fillSolid = 0x2EFB7185)
                val hh = NativeStyle.iconView(ctx, ICON_HEART, 11f, ROSE)
                hb.addView(hh, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
                row.addView(hb, box(ctx, 26f, 26f, 18f, 19f, hb))
            }
        }
        return root
    }
}
