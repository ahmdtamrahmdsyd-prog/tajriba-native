package com.mohmed.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import com.mohmed.chat.nativeui.NativeStyle

/**
 * شاشة البداية: خلفيه متدرجه بتتحرك ببطء من غير قطع، علامة التطبيق بتظهر
 * بهدوء (هاله بتستقر + تكبير بسيط + تلاشي)، الاسم بيطلع لمكانه، وشريط تقدم
 * حقيقي بيتحرك على التحميل الفعلي. كل لون ومقاس من مستندي الثيم والشكل،
 * ولو المستخدم قافل الحركة في النظام بتظهر نفس التركيبه ثابته.
 */
class SplashView(ctx: Context, private val mark: Bitmap?) : View(ctx) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val rect = RectF()

    private val bgTop = Theme.color("splash_top", 0xFF160D31.toInt())
    private val bgMid = Theme.color("splash_mid", 0xFF0A0620.toInt())
    private val bgDrift = Theme.color("splash_drift", 0xFF2A1A5E.toInt())
    private val bgEnd = Theme.color("bg", 0xFF030712.toInt())
    private val glowCore = Theme.color("splash_glow", 0x5C8B5CF6)
    private val glowEdge = Theme.color("splash_glow_end", 0x008B5CF6)
    private val nameColor = Theme.color("splash_name_color", 0xFFFFFFFF.toInt())
    private val hintColor = Theme.color("splash_hint_color", 0xFF8B93A7.toInt())
    private val lineColor = Theme.color("splash_line", Theme.color("accent", 0xFFA78BFA.toInt()))
    private val trackColor = Theme.color("splash_track", 0x33FFFFFF)

    private val iconDp = Layout.num("splash.icon_dp", 96f)
    private val iconRadiusDp = Layout.num("splash.icon_radius_dp", 24f)
    private val glowDp = Layout.num("splash.glow_dp", 240f)
    private val nameSp = Layout.num("splash.name_sp", 24f)
    private val hintSp = Layout.num("splash.hint_sp", 11.5f)
    private val lineWidthDp = Layout.num("splash.line_w_dp", 148f)
    private val lineHeightDp = Layout.num("splash.line_h_dp", 3f)
    private val gapNameDp = Layout.num("splash.gap_name_dp", 20f)
    private val gapHintDp = Layout.num("splash.gap_hint_dp", 28f)
    private val gapLineDp = Layout.num("splash.gap_line_dp", 54f)
    private val driftOn = Layout.flag("splash.drift", true)

    private var target = 0.08f
    private var shown = 0.08f
    private var hintText = Layout.text("splash.line", "بنجهّز شاشتك…")
    private var startAt = 0L
    private val still: Boolean

    init {
        val scale = try {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (e: Exception) {
            1f
        }
        still = scale == 0f
    }

    /** التقدم الحقيقي من التحميل، مش مؤقت */
    fun setProgress(p: Float) {
        if (p > target) target = p
        if (still) {
            shown = target
            invalidate()
        } else {
            postInvalidateOnAnimation()
        }
    }

    fun setHint(t: String) {
        if (t != hintText) {
            hintText = t
            invalidate()
        }
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density

    private fun ease(t: Float): Float {
        val x = if (t < 0f) 0f else if (t > 1f) 1f else t
        return 1f - (1f - x) * (1f - x) * (1f - x)
    }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (startAt == 0L) startAt = now
        val t = (now - startAt).toFloat() / 1000f
        val w = width.toFloat()
        val h = height.toFloat()

        // خلفيه: تدرج بأربع محطات بيتزحزح بموجه جيبيه، فمفيش قطع في اللوب
        val phase = if (driftOn && !still) Math.sin(t / 9.0 * 2.0 * Math.PI).toFloat() else 0f
        bgPaint.shader = LinearGradient(
            -w * 0.35f, 0f, w * 1.35f, h,
            intArrayOf(bgTop, bgMid, bgDrift, bgEnd),
            floatArrayOf(0f, 0.40f + 0.05f * phase, 0.62f + 0.06f * phase, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, bgPaint)

        val cx = w / 2f
        val cy = h * 0.42f

        // هاله بتستقر: تبدأ أوسع وأقوى وتنزل لمكانها
        val reveal = if (still) 1f else ease(t / 0.9f)
        val glowR = dp(glowDp) / 2f * (1.25f - 0.25f * reveal)
        glowPaint.shader = RadialGradient(
            cx, cy, glowR, intArrayOf(glowCore, glowEdge), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        glowPaint.alpha = (255 * (if (still) 1f else ease(t / 0.6f))).toInt()
        c.drawCircle(cx, cy, glowR, glowPaint)

        // العلامه: تكبير بسيط من 0.90 لـ 1 مع تلاشي
        val iconA = if (still) 1f else ease(t / 0.55f)
        val iconScale = if (still) 1f else 0.90f + 0.10f * ease(t / 0.7f)
        val side = dp(iconDp) * iconScale
        if (mark != null && iconA > 0f) {
            rect.set(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
            val r = dp(iconRadiusDp) * iconScale
            clipPath.reset()
            clipPath.addRoundRect(rect, r, r, Path.Direction.CW)
            c.save()
            c.clipPath(clipPath)
            markPaint.alpha = (255 * iconA).toInt()
            markPaint.isFilterBitmap = true
            c.drawBitmap(mark, null, rect, markPaint)
            c.restore()
        }

        // الاسم بيطلع لمكانه
        val nameT = if (still) 1f else ease((t - 0.28f) / 0.55f)
        textPaint.typeface = NativeStyle.cairo(context, 900)
        textPaint.textSize = dp(nameSp)
        textPaint.color = nameColor
        textPaint.alpha = (255 * nameT).toInt()
        textPaint.textAlign = Paint.Align.CENTER
        val nameY = cy + dp(glowDp) / 2f + dp(gapNameDp) + (1f - nameT) * dp(16f)
        c.drawText(Layout.text("splash.name", "دردشة"), cx, nameY, textPaint)

        val hintT = if (still) 1f else ease((t - 0.5f) / 0.5f)
        textPaint.typeface = NativeStyle.cairo(context, 600)
        textPaint.textSize = dp(hintSp)
        textPaint.color = hintColor
        textPaint.alpha = (210 * hintT).toInt()
        c.drawText(hintText, cx, nameY + dp(gapHintDp), textPaint)

        // شريط التقدم: تعبيه ناعم برأس مضيء، على التقدم الحقيقي
        shown += (target - shown) * 0.10f
        if (Math.abs(target - shown) < 0.002f) shown = target
        val lw = dp(lineWidthDp)
        val lh = dp(lineHeightDp)
        val ly = nameY + dp(gapLineDp)
        val left = cx - lw / 2f
        barPaint.shader = null
        barPaint.color = trackColor
        rect.set(left, ly, left + lw, ly + lh)
        c.drawRoundRect(rect, lh / 2f, lh / 2f, barPaint)
        val fw = lw * shown
        if (fw > 0f) {
            barPaint.color = lineColor
            rect.set(left, ly, left + fw, ly + lh)
            c.drawRoundRect(rect, lh / 2f, lh / 2f, barPaint)
            val hr = lh * 3f
            headPaint.shader = RadialGradient(
                left + fw, ly + lh / 2f, hr,
                intArrayOf(lineColor, lineColor and 0x00FFFFFF), floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            headPaint.alpha = 140
            c.drawCircle(left + fw, ly + lh / 2f, hr, headPaint)
        }

        if (!still) postInvalidateOnAnimation()
    }
}
