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
import org.json.JSONObject

/**
 * شاشة البداية كمشهد من المستند: splash في app_layout.json.
 * كل عنصر (خلفيه، هاله، علامه، اسم، سطر، شريط تقدم) له ظهوره ومكانه ومقاسه
 * ولونه من توكنات الثيم، وحركته (fade / scale / rise) بمدتها وتأخيرها ومنحناها.
 * الافتراضيات في الكود هي نفس شكل اليوم بالحرف، فلو المستند ناقص مفيش تغيير.
 */
class SplashView(ctx: Context, private val mark: Bitmap?) : View(ctx) {

    companion object {
        private const val DEFAULTS = "{\"bg\": {\"show\": true, \"drift\": true, \"speed_s\": 9, \"amp\": 1, \"loop\": true, \"stops\": [{\"pos\": 0, \"token\": \"splash_top\"}, {\"pos\": 0.4, \"token\": \"splash_mid\"}, {\"pos\": 0.62, \"token\": \"splash_drift\"}, {\"pos\": 1, \"token\": \"bg\"}]}, \"elements\": [{\"id\": \"glow\", \"kind\": \"glow\", \"show\": true, \"x\": 0.5, \"y\": 0.42, \"w_dp\": 240, \"h_dp\": 240, \"color\": \"splash_glow\", \"color_end\": \"splash_glow_end\", \"opacity\": 1, \"enter\": \"scale\", \"delay_ms\": 0, \"dur_ms\": 600, \"ease\": \"decelerate\", \"from\": 1.25, \"to\": 1.0}, {\"id\": \"mark\", \"kind\": \"mark\", \"show\": true, \"x\": 0.5, \"y\": 0.42, \"w_dp\": 96, \"h_dp\": 96, \"radius_dp\": 24, \"opacity\": 1, \"enter\": \"scale\", \"delay_ms\": 0, \"dur_ms\": 550, \"ease\": \"decelerate\", \"from\": 0.9, \"to\": 1.0}, {\"id\": \"name\", \"kind\": \"text\", \"show\": true, \"text\": \"name\", \"x\": 0.5, \"below\": \"glow\", \"gap_dp\": 20, \"size_dp\": 24, \"weight\": 900, \"color\": \"splash_name_color\", \"opacity\": 1, \"enter\": \"rise\", \"delay_ms\": 280, \"dur_ms\": 550, \"ease\": \"decelerate\", \"rise_dp\": 16}, {\"id\": \"hint\", \"kind\": \"text\", \"show\": true, \"text\": \"hint\", \"x\": 0.5, \"below\": \"name\", \"gap_dp\": 28, \"size_dp\": 11.5, \"weight\": 600, \"color\": \"splash_hint_color\", \"opacity\": 0.82, \"enter\": \"fade\", \"delay_ms\": 500, \"dur_ms\": 500, \"ease\": \"decelerate\"}, {\"id\": \"line\", \"kind\": \"line\", \"show\": true, \"x\": 0.5, \"below\": \"name\", \"gap_dp\": 54, \"w_dp\": 148, \"h_dp\": 3, \"radius_dp\": 1.5, \"color\": \"splash_line\", \"color_end\": \"splash_track\", \"mode\": \"determinate\", \"enter\": \"fade\", \"delay_ms\": 0, \"dur_ms\": 1, \"opacity\": 1}]}"
    }

    private class El(
        val id: String,
        val kind: String,
        val show: Boolean,
        val x: Float,
        val y: Float,
        val below: String,
        val gap: Float,
        val w: Float,
        val h: Float,
        val radius: Float,
        val color: Int,
        val colorEnd: Int,
        val text: String,
        val size: Float,
        val weight: Int,
        val opacity: Float,
        val enter: String,
        val delay: Float,
        val dur: Float,
        val ease: String,
        val from: Float,
        val to: Float,
        val rise: Float,
        val mode: String
    )

    private val els = ArrayList<El>()
    private val stopColors = ArrayList<Int>()
    private val stopPos = ArrayList<Float>()
    private var bgOn = true
    private var bgDrift = true
    private var bgSpeed = 9f
    private var bgAmp = 1f
    private var bgLoop = true

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()
    private val rect = RectF()
    private val bottomOf = HashMap<String, Float>()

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
        build()
    }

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

    private fun build() {
        runCatching { buildScene() }
    }

    private fun buildScene() {
        val def = runCatching { JSONObject(DEFAULTS) }.getOrNull() ?: return
        val doc = Layout.json("splash")
        val bg = doc?.optJSONObject("bg") ?: def.optJSONObject("bg")
        if (bg != null) {
            bgOn = bg.optBoolean("show", true)
            bgDrift = bg.optBoolean("drift", true)
            bgSpeed = bg.optDouble("speed_s", 9.0).toFloat()
            bgAmp = bg.optDouble("amp", 1.0).toFloat()
            bgLoop = bg.optBoolean("loop", true)
            val stops = bg.optJSONArray("stops")
            if (stops != null) {
                for (i in 0 until stops.length()) {
                    val o = stops.optJSONObject(i) ?: continue
                    stopPos.add(o.optDouble("pos", 0.0).toFloat())
                    stopColors.add(Theme.color(o.optString("token"), 0xFF030712.toInt()))
                }
            }
        }
        val docArr = doc?.optJSONArray("elements")
        val arr = if (docArr != null && docArr.length() > 0) docArr else def.optJSONArray("elements")
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            els.add(
                El(
                    o.optString("id"), o.optString("kind"), o.optBoolean("show", true),
                    o.optDouble("x", 0.5).toFloat(), o.optDouble("y", 0.5).toFloat(),
                    o.optString("below"), o.optDouble("gap_dp", 0.0).toFloat(),
                    o.optDouble("w_dp", 0.0).toFloat(), o.optDouble("h_dp", 0.0).toFloat(),
                    o.optDouble("radius_dp", 0.0).toFloat(),
                    Theme.color(o.optString("color"), 0xFFFFFFFF.toInt()),
                    Theme.color(o.optString("color_end"), 0x00FFFFFF),
                    o.optString("text"), o.optDouble("size_dp", 12.0).toFloat(),
                    o.optInt("weight", 700), o.optDouble("opacity", 1.0).toFloat(),
                    o.optString("enter", "none"), o.optDouble("delay_ms", 0.0).toFloat(),
                    o.optDouble("dur_ms", 400.0).toFloat(), o.optString("ease", "decelerate"),
                    o.optDouble("from", 0.9).toFloat(), o.optDouble("to", 1.0).toFloat(),
                    o.optDouble("rise_dp", 16.0).toFloat(), o.optString("mode", "determinate")
                )
            )
        }
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density

    private fun ease(name: String, t: Float): Float {
        val x = if (t < 0f) 0f else if (t > 1f) 1f else t
        return when (name) {
            "linear" -> x
            "accelerate" -> x * x
            "in_out" -> if (x < 0.5f) 2f * x * x else 1f - 2f * (1f - x) * (1f - x)
            else -> 1f - (1f - x) * (1f - x) * (1f - x)
        }
    }

    private fun phase(t: Float): Float {
        if (!bgDrift || still) return 0f
        val s = if (bgSpeed <= 0.1f) 9f else bgSpeed
        val v = Math.sin(t / s.toDouble() * 2.0 * Math.PI).toFloat()
        return if (bgLoop) v else v * 0.5f + 0.5f - 0.5f
    }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (startAt == 0L) startAt = now
        val t = if (still) 10f else (now - startAt).toFloat() / 1000f
        val w = width.toFloat()
        val h = height.toFloat()

        if (bgOn && stopColors.size >= 2) {
            val ph = phase(t) * bgAmp
            val cols = IntArray(stopColors.size) { stopColors[it] }
            val pos = FloatArray(stopPos.size) { i ->
                val base = stopPos[i]
                val drift = if (i == 0 || i == stopPos.size - 1) 0f else 0.06f * ph
                (base + drift).coerceIn(0f, 1f)
            }
            bgPaint.shader = LinearGradient(
                -w * 0.35f, 0f, w * 1.35f, h, cols, pos, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w, h, bgPaint)
        } else {
            bgPaint.shader = null
            bgPaint.color = Theme.color("bg", 0xFF030712.toInt())
            c.drawRect(0f, 0f, w, h, bgPaint)
        }

        bottomOf.clear()
        for (e in els) {
            if (!e.show) continue
            val p = if (still) 1f else ease(e.ease, (t * 1000f - e.delay) / maxOf(1f, e.dur))
            val alpha = (255 * e.opacity * (if (e.enter == "none") 1f else p)).toInt().coerceIn(0, 255)
            val sc = if (e.enter.contains("scale") && !still) e.from + (e.to - e.from) * p else e.to
            val cx = w * e.x
            var cy = if (e.below.isNotBlank() && bottomOf.containsKey(e.below))
                bottomOf[e.below]!! + dp(e.gap) else h * e.y
            if (e.enter.contains("rise") && !still) cy += (1f - p) * dp(e.rise)

            when (e.kind) {
                "glow" -> {
                    val r = dp(e.w) / 2f * sc
                    if (r > 0f) {
                        glowPaint.shader = RadialGradient(
                            cx, cy, r, intArrayOf(e.color, e.colorEnd),
                            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                        )
                        glowPaint.alpha = alpha
                        c.drawCircle(cx, cy, r, glowPaint)
                    }
                    bottomOf[e.id] = cy + dp(e.h) / 2f
                }
                "mark" -> {
                    val sw = dp(e.w) * sc
                    val sh = dp(e.h) * sc
                    if (mark != null && sw > 0f) {
                        rect.set(cx - sw / 2f, cy - sh / 2f, cx + sw / 2f, cy + sh / 2f)
                        val r = dp(e.radius) * sc
                        clip.reset()
                        clip.addRoundRect(rect, r, r, Path.Direction.CW)
                        c.save()
                        c.clipPath(clip)
                        markPaint.alpha = alpha
                        markPaint.isFilterBitmap = true
                        c.drawBitmap(mark, null, rect, markPaint)
                        c.restore()
                    }
                    bottomOf[e.id] = cy + sh / 2f
                }
                "text" -> {
                    val body = when (e.text) {
                        "name" -> Layout.text("splash.name", "دردشة")
                        "hint" -> hintText
                        else -> e.text
                    }
                    textPaint.typeface = NativeStyle.cairo(context, e.weight)
                    textPaint.textSize = dp(e.size)
                    textPaint.color = e.color
                    textPaint.alpha = alpha
                    textPaint.textAlign = Paint.Align.CENTER
                    c.drawText(body, cx, cy, textPaint)
                    bottomOf[e.id] = cy
                }
                "line" -> {
                    val lw = dp(e.w)
                    val lh = dp(e.h)
                    val left = cx - lw / 2f
                    barPaint.shader = null
                    barPaint.color = e.colorEnd
                    rect.set(left, cy - lh / 2f, left + lw, cy + lh / 2f)
                    c.drawRoundRect(rect, dp(e.radius), dp(e.radius), barPaint)
                    if (e.mode == "indeterminate") {
                        val band = lw * 0.35f
                        val travel = (t / 1.3f) % 1f
                        val bx = left - band + (lw + band) * travel
                        barPaint.color = e.color
                        barPaint.alpha = alpha
                        rect.set(bx, cy - lh / 2f, bx + band, cy + lh / 2f)
                        c.drawRoundRect(rect, dp(e.radius), dp(e.radius), barPaint)
                    } else {
                        shown += (target - shown) * 0.10f
                        if (Math.abs(target - shown) < 0.002f) shown = target
                        val fw = lw * shown
                        if (fw > 0f) {
                            barPaint.color = e.color
                            barPaint.alpha = alpha
                            rect.set(left, cy - lh / 2f, left + fw, cy + lh / 2f)
                            c.drawRoundRect(rect, dp(e.radius), dp(e.radius), barPaint)
                            val hr = lh * 3f
                            headPaint.shader = RadialGradient(
                                left + fw, cy, hr,
                                intArrayOf(e.color, e.color and 0x00FFFFFF), floatArrayOf(0f, 1f),
                                Shader.TileMode.CLAMP
                            )
                            headPaint.alpha = 140
                            c.drawCircle(left + fw, cy, hr, headPaint)
                        }
                    }
                    bottomOf[e.id] = cy + lh / 2f
                }
            }
        }

        if (!still) postInvalidateOnAnimation()
    }
}
