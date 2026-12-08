package com.mohmed.chat.nativeui

import com.mohmed.chat.Theme

import android.content.Context
import com.mohmed.chat.R
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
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
 * شاشه السمات native — منقوله من #theme-modal في الصفحه القديمه.
 * كل مقاس من getBoundingClientRect على الصفحه الحقيقيه عند 390×844:
 * الكارت 366×702 r28، الهيدر 62، hero 336×98، التايلز 106×141.3 بفاصل 9.
 * الخلفيات: لون + تدرّج (زاويه CSS) + نقش SVG بيتكرر كل 150px من النص.
 */
object ThemeScreen {

    val SCRIM: Int get() = com.mohmed.chat.Theme.color("scrim", 0xCC020617.toInt())
    val CARD_TOP: Int get() = com.mohmed.chat.Theme.color("card_top", 0xF7161C30.toInt())   // rgba(22,28,48,.97)
    val CARD_BOT: Int get() = com.mohmed.chat.Theme.color("card_bottom", 0xFB090C18.toInt())   // rgba(9,12,24,.985)
    val CARD_LINE: Int get() = com.mohmed.chat.Theme.color("card_line", 0x2994A3B8.toInt())  // rgba(148,163,184,.16)
    const val HEAD_LINE = 0x1F94A3B8.toInt()  // rgba(148,163,184,.12)
    const val HEAD_GLOW = 0x618B5CF6.toInt()  // radial rgba(124,58,237,.38)
    const val WHITE = 0xFFFFFFFF.toInt()
    const val SLATE_400 = 0xFF94A3B8.toInt()
    const val SLATE_700 = 0xFF334155.toInt()
    val TAG_TXT: Int get() = com.mohmed.chat.Theme.color("accent_soft", 0xFFC4B5FD.toInt())
    const val UPLOAD_TXT = 0xFFC4B5FD.toInt()
    val SEC_TXT: Int get() = com.mohmed.chat.Theme.color("sub", 0xFF8B97AD.toInt())
    val ICO_TOP: Int get() = com.mohmed.chat.Theme.color("accent", 0xFFA78BFA.toInt())
    val ICO_BOT: Int get() = com.mohmed.chat.Theme.color("accent_dark", 0xFF7C3AED.toInt())
    const val ICO_GLOW = 0xF28B5CF6.toInt()
    const val TILE_LINE = 0x2E94A3B8.toInt()  // rgba(148,163,184,.18)
    val TILE_ON_LINE: Int get() = com.mohmed.chat.Theme.color("accent", 0xFFA78BFA.toInt())
    const val TILE_ON_RING = 0xCCA78BFA.toInt()
    val CHECK_BG: Int get() = com.mohmed.chat.Theme.color("story_ring", 0xFF8B5CF6.toInt())
    const val PEER_BG = 0xF0141820.toInt()    // rgba(20,24,32,.94)
    const val PEER_LINE = 0x3394A3B8.toInt()
    val ME_TOP: Int get() = com.mohmed.chat.Theme.color("accent_light", 0xFF9B6BFB.toInt())
    val ME_BOT: Int get() = com.mohmed.chat.Theme.color("accent_dark", 0xFF7C3AED.toInt())
    val RESET_TXT: Int get() = com.mohmed.chat.Theme.color("muted", 0xFF94A3B8.toInt())
    const val RESET_BG = 0xB30F172A.toInt()
    const val RESET_LINE = 0x2494A3B8.toInt()

    const val ICON_XMARK = "\uF00D"
    const val ICON_PALETTE = "\uF53F"
    const val ICON_IMAGE = "\uF03E"
    const val ICON_CHECK = "\uF00C"

    const val CARD_W = 366f
    const val CARD_H = 702f

    /** ثيم من ثيمات الصفحه: لون قاعده + تدرّج بزاويه CSS + نقش بيتكرر كل 150px. */
    data class Theme(
        val key: String,
        val name: String,
        val base: Int,
        val angle: Float,
        val stops: IntArray,
        val pattern: Int
    )

    val THEMES = listOf(
        Theme("cyber", "سايبر نيون", 0xFF0B0F19.toInt(), 160f,
            intArrayOf(0xFF0B1226.toInt(), 0xFF0A0F1D.toInt(), 0xFF0B0F19.toInt()), 0),
        Theme("galaxy", "مجرة فضاء", 0xFF2E1065.toInt(), 160f,
            intArrayOf(0xFF1B1040.toInt(), 0xFF120A2E.toInt(), 0xFF2E1065.toInt()), 1),
        Theme("sunset", "غروب صاخب", 0xFF2C0B14.toInt(), 160f,
            intArrayOf(0xFF3B0D1D.toInt(), 0xFF2C0B14.toInt(), 0xFF1E0A2B.toInt()), 2),
        Theme("matrix", "ماتريكس أخضر", 0xFF022C22.toInt(), 160f,
            intArrayOf(0xFF02231C.toInt(), 0xFF021A15.toInt(), 0xFF022C22.toInt()), 3),
        Theme("gold", "ذهبي ملكي", 0xFF291808.toInt(), 160f,
            intArrayOf(0xFF2B1A08.toInt(), 0xFF291808.toInt(), 0xFF1A1005.toInt()), 4),
        Theme("dark", "داكن أصلي", 0xFF030712.toInt(), 180f,
            intArrayOf(0xFF05070D.toInt(), 0xFF030712.toInt(), 0xFF030712.toInt()), 5)
    )

    data class Model(
        val current: String = "dark",
        val title: String = "سمة الدردشة والخلفيات",
        val sub: String = "اختر خلفية جاهزة بتصميم أنيق أو ارفع صورة من جهازك:",
        val uploadLabel: String = "رفع صورة خلفية من الجهاز",
        val featuredLabel: String = "مميزة",
        val stylesLabel: String = "أنماط",
        val resetLabel: String = "إعادة ضبط الخلفية الافتراضية",
        val heroTag: String = "معاينة",
        /** صوره خلفيه مرفوعه من الجهاز (بدل النقش) */
        val customBg: Bitmap? = null
    )

    /** معامل تصغير أفقي: الكارت بيتقصر على الشاشات الضيقه فالمحتوى يتصغّر معاه. */
    private var sx = 1f
    private var sy = 1f

    private fun dp(ctx: Context, v: Float): Int = NativeStyle.dpi(ctx, v)

    private fun place(v: View, w: Float, h: Float, x: Float, y: Float): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams((w * sx).toInt(), (h * sy).toInt()).apply {
            leftMargin = (x * sx).toInt()
            topMargin = (y * sy).toInt()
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

    /** خلفيه الثيم: لون + تدرّج بزاويه CSS + نقش متكرر 150×150 متمركز. */
    class PatBg(
        private val ctx: Context,
        private val th: Theme,
        private val custom: Bitmap? = null
    ) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tile: Bitmap? = custom ?: patternBitmap(ctx, th.pattern)
        private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            p.style = Paint.Style.FILL
            p.shader = null
            p.color = th.base
            canvas.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)

            // تدرّج CSS: الزاويه من "لفوق" مع عقارب الساعه
            val a = Math.toRadians(th.angle.toDouble())
            val dx = Math.sin(a).toFloat()
            val dy = -Math.cos(a).toFloat()
            val len = Math.abs(w * dx) + Math.abs(h * dy)
            val cx = b.left + w / 2f
            val cy = b.top + h / 2f
            val g = LinearGradient(
                cx - dx * len / 2f, cy - dy * len / 2f,
                cx + dx * len / 2f, cy + dy * len / 2f,
                th.stops, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            p.shader = g
            canvas.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)

            val t = tile
            if (t != null) {
                // background-position:center + background-size:150px، بيتكرر
                val bs = BitmapShader(t, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                val m = Matrix()
                val sx = dp(ctx, 150f) / t.width.toFloat()
                val sy = dp(ctx, 150f) / t.height.toFloat()
                m.setScale(sx, sy)
                val tw = t.width * sx
                val thh = t.height * sy
                m.postTranslate(
                    b.left + (w - tw) / 2f % tw,
                    b.top + (h - thh) / 2f % thh
                )
                bs.setLocalMatrix(m)
                shaderPaint.shader = bs
                canvas.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), shaderPaint)
            }
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }

    private val patCache = HashMap<Int, Bitmap?>()
    private fun patternBitmap(ctx: Context, idx: Int): Bitmap? {
        patCache[idx]?.let { return it }
        val id = when (idx) {
            0 -> R.drawable.pat_cyber
            1 -> R.drawable.pat_galaxy
            2 -> R.drawable.pat_sunset
            3 -> R.drawable.pat_matrix
            4 -> R.drawable.pat_gold
            else -> R.drawable.pat_dark
        }
        val bm = BitmapFactory.decodeResource(ctx.resources, id)
        patCache[idx] = bm
        return bm
    }

    private fun themeOf(key: String): Theme = THEMES.firstOrNull { it.key == key } ?: THEMES.last()

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        root.background = NativeStyle.Box(ctx, 0f, fillSolid = SCRIM)

        val card = FrameLayout(ctx)
        card.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left + 0.5f, b.top + 0.5f, b.right - 0.5f, b.bottom - 0.5f)
                val r = dp(ctx, 28f).toFloat()
                p.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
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
        sx = cardW.toFloat() / CARD_W
        val cardH = minOf(dp(ctx, CARD_H), dm.heightPixels - dp(ctx, 80f))
        // الكارت بيتصغّر على الشاشات الأصغر، فالمحتوى لازم يتصغّر معاه بنفس النسبه
        sy = cardH.toFloat() / CARD_H
        root.addView(card, FrameLayout.LayoutParams(cardW, cardH, Gravity.CENTER))

        // ===== الهيدر =====
        val head = FrameLayout(ctx)
        head.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val line = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: Canvas) {
                val b = bounds
                // radial-gradient(120% 150% at 50% -50%, rgba(124,58,237,.38), transparent 62%)
                val cx = b.width() / 2f
                val cy = -b.height() * 0.5f
                val g = android.graphics.RadialGradient(
                    cx, cy, b.width() * 1.2f,
                    intArrayOf(HEAD_GLOW, 0x008B5CF6),
                    floatArrayOf(0f, 0.62f), Shader.TileMode.CLAMP
                )
                p.shader = g
                c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)
                line.color = HEAD_LINE
                c.drawRect(b.left.toFloat(), b.bottom - dp(ctx, 1f).toFloat(), b.right.toFloat(), b.bottom.toFloat(), line)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        card.addView(head, place(head, CARD_W, 62f, 0f, 0f))

        // زر الإغلاق 30×30 r10 على الشمال
        val x = NativeStyle.iconView(ctx, ICON_XMARK, 12f, SLATE_400)
        x.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 10f), fillSolid = 0xB30F172A.toInt(),
            strokeColor = 0x2E94A3B8.toInt(), strokeWidthPx = NativeStyle.dp(ctx, 1f))
        card.addView(x, place(x, 30f, 30f, 13f, 16.5f))

        // الأيقونه + العنوان (في RTL: العنوان على الشمال والأيقونه على اليمين)
        val ico = NativeStyle.iconView(ctx, ICON_PALETTE, 12f, WHITE)
        ico.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 10f), ICO_TOP, ICO_BOT,
            glowColor = ICO_GLOW, glowDy = NativeStyle.dp(ctx, 8f), glowBlur = NativeStyle.dp(ctx, 18f),
            glowSpread = NativeStyle.dp(ctx, -8f))
        card.addView(ico, place(ico, 30f, 30f, 250.7f, 17.8f))
        val title = label(ctx, m.title, 14f, WHITE, 900)
        card.addView(title, place(title, 157.3f, 21f, 85.3f, 21.5f))

        // ===== الهيرو =====
        val cur = themeOf(m.current)
        val hero = FrameLayout(ctx)
        hero.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 18f), fillSolid = cur.base,
            strokeColor = CARD_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        hero.clipChildren = true
        hero.clipToPadding = true
        card.addView(hero, place(hero, 336f, 98f, 15f, 76.8f))

        val heroPat = View(ctx)
        heroPat.background = PatBg(ctx, cur, m.customBg)
        hero.addView(heroPat, place(heroPat, 334f, 96f, 1f, 1f))

        // inset 0 0 40px rgba(0,0,0,.4) — فينييت على حواف الهيرو
        val vignette = View(ctx)
        vignette.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
                val r = dp(ctx, 18f).toFloat()
                val path = android.graphics.Path()
                path.addRoundRect(rr, r, r, android.graphics.Path.Direction.CW)
                val rad = Math.max(b.width(), b.height()) * 0.62f
                p.shader = android.graphics.RadialGradient(
                    b.width() / 2f, b.height() / 2f, rad,
                    0x00000000, 0x66000000, Shader.TileMode.CLAMP
                )
                val save = c.save()
                c.clipPath(path)
                c.drawRect(rr, p)
                c.restoreToCount(save)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        hero.addView(vignette, place(vignette, 334f, 96f, 1f, 1f))

        val peer = View(ctx)
        peer.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left + 0.5f, b.top + 0.5f, b.right - 0.5f, b.bottom - 0.5f)
                val rad = dp(ctx, 12f).toFloat()
                val tail = dp(ctx, 4f).toFloat()
                val path = android.graphics.Path()
                path.addRoundRect(rr, floatArrayOf(rad, rad, rad, rad, rad, rad, tail, tail), android.graphics.Path.Direction.CW)
                p.color = PEER_BG
                c.drawPath(path, p)
                s.color = PEER_LINE
                s.strokeWidth = dp(ctx, 1f).toFloat()
                c.drawPath(path, s)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        hero.addView(peer, place(peer, 104f, 26f, 14f, 14f))

        val me = View(ctx)
        me.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
                val rad = dp(ctx, 12f).toFloat()
                val tail = dp(ctx, 4f).toFloat()
                val path = android.graphics.Path()
                path.addRoundRect(rr, floatArrayOf(rad, rad, rad, rad, tail, tail, rad, rad), android.graphics.Path.Direction.CW)
                p.shader = LinearGradient(rr.left, rr.top, rr.right, rr.bottom, ME_TOP, ME_BOT, Shader.TileMode.CLAMP)
                c.drawPath(path, p)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        hero.addView(me, place(me, 92f, 26f, 226f, 50f))

        val tag = label(ctx, m.heroTag, 8.5f, TAG_TXT, 800)
        tag.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 999f), fillSolid = 0x9E020617.toInt(),
            strokeColor = 0x3394A3B8.toInt(), strokeWidthPx = NativeStyle.dp(ctx, 1f))
        hero.addView(tag, place(tag, 44.3f, 18.8f, 281.7f, 9f))

        // ===== النص + زر الرفع =====
        val sub = label(ctx, m.sub, 11f, SLATE_400, 700)
        card.addView(sub, place(sub, 336f, 20.9f, 15f, 188.8f))

        // زر الرفع: الزاويه الدايره = أيقونه + نص بفاصل 8، متمركزين كمجموعه
        val upBg = View(ctx)
        upBg.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(dp(ctx, 4f).toFloat(), dp(ctx, 4f).toFloat()), 0f)
            }
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left + 0.5f, b.top + 0.5f, b.right - 0.5f, b.bottom - 0.5f)
                val r = dp(ctx, 16f).toFloat()
                p.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
                    0x298B5CF6, 0x128B5CF6, Shader.TileMode.CLAMP)
                c.drawRoundRect(rr, r, r, p)
                p.shader = null
                s.color = 0x8CA78BFA.toInt()
                s.strokeWidth = dp(ctx, 1f).toFloat()
                c.drawRoundRect(rr, r, r, s)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        card.addView(upBg, place(upBg, 336f, 46f, 15f, 223.7f))

        val density = ctx.resources.displayMetrics.density
        val tp = android.text.TextPaint()
        tp.typeface = NativeStyle.cairo(ctx, 800)
        tp.textSize = 12f * density
        val textW = tp.measureText(m.uploadLabel) / density
        val iconW = 14f
        val gapW = 8f
        val totalW = textW + gapW + iconW
        val startX = 15f + (336f - totalW) / 2f
        val upTxt = label(ctx, m.uploadLabel, 12f, UPLOAD_TXT, 800)
        // هامش متساوي على الجانبين عشان ما يتقصّش، والنص يفضل متمركز في نفس المكان
        card.addView(upTxt, place(upTxt, textW + 30f, 24f, startX - 15f, 234.7f))
        val upIcon = NativeStyle.iconView(ctx, ICON_IMAGE, 12f, UPLOAD_TXT)
        card.addView(upIcon, place(upIcon, iconW, 14f, startX + textW + gapW, 239.7f))

        // ===== الشبكه =====
        buildSection(ctx, card, m, THEMES.subList(0, 3), 307.5f, m.featuredLabel, 283.7f)
        buildSection(ctx, card, m, THEMES.subList(3, 6), 486.6f, m.stylesLabel, 462.8f)

        // ===== زر الإعاده =====
        val reset = label(ctx, m.resetLabel, 11.5f, RESET_TXT, 800)
        reset.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 14f), fillSolid = RESET_BG,
            strokeColor = RESET_LINE, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        card.addView(reset, place(reset, 336f, 43.3f, 15f, 641.9f))

        return root
    }

    private fun buildSection(
        ctx: Context,
        card: FrameLayout,
        m: Model,
        items: List<Theme>,
        gridTop: Float,
        sectionLabel: String,
        labelY: Float
    ) {
        val h = label(ctx, sectionLabel, 10.5f, SEC_TXT, 800, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        h.setPadding(0, 0, dp(ctx, 2f), 0)
        card.addView(h, place(h, 336f, 15.8f, 15f, labelY))
        items.forEachIndexed { i, t ->
            val tx = when (i) { 0 -> 245f; 1 -> 130f; else -> 15f }
            val tv = tile(ctx, t, t.key == m.current, m.customBg)
            card.addView(tv, place(tv, 106f, 141.3f, tx, gridTop))
        }
    }

    /** تايل واحد: خلفيه الثيم + فقاعتين صغيرين + علامه الصح + الاسم. */
    private fun tile(ctx: Context, th: Theme, on: Boolean, custom: Bitmap?): View {
        val root = FrameLayout(ctx)
        root.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            override fun draw(c: Canvas) {
                val b = bounds
                val rr = RectF(b.left + 0.5f, b.top + 0.5f, b.right - 0.5f, b.bottom - 0.5f)
                val r = dp(ctx, 16f).toFloat()
                p.color = th.base
                c.drawRoundRect(rr, r, r, p)
                s.color = if (on) TILE_ON_LINE else TILE_LINE
                s.strokeWidth = dp(ctx, 1f).toFloat()
                if (on) s.strokeWidth = dp(ctx, 1.5f).toFloat()
                c.drawRoundRect(rr, r, r, s)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        root.clipChildren = true
        root.clipToPadding = true

        val pat = View(ctx)
        pat.background = PatBg(ctx, th, custom)
        root.addView(pat, place(pat, 106f, 141.3f, 0f, 0f))

        // b1: 48×16 فوق شمال
        val b1 = View(ctx)
        b1.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 8f), fillSolid = 0xEB0F172A.toInt(),
            strokeColor = 0x29FFFFFF, strokeWidthPx = NativeStyle.dp(ctx, 1f))
        root.addView(b1, place(b1, 48f, 16f, 9f, 11f))

        // b2: 42×15 فوق يمين
        val b2 = View(ctx)
        b2.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 8f), ME_TOP, ME_BOT)
        root.addView(b2, place(b2, 42f, 15f, 55f, 32f))

        // اسم الثيم
        val name = label(ctx, th.name, 9.5f, WHITE, 800)
        name.background = object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun draw(c: Canvas) {
                val b = bounds
                p.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
                    0x00020617, 0xDB020617.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        name.setPadding(0, 0, 0, dp(ctx, 6f))
        name.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        root.addView(name, place(name, 106f, 32f, 0f, 109.3f))

        if (on) {
            val check = FrameLayout(ctx)
            check.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 9f), fillSolid = CHECK_BG)
            val ci = NativeStyle.iconView(ctx, ICON_CHECK, 9f, WHITE)
            check.addView(ci, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
            root.addView(check, place(check, 18f, 18f, 6f, 6f))
        }
        return root
    }
}

