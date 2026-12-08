package com.mohmed.chat

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle

/**
 * شريط التسجيل بعرض الشاشه زي صفحة الويب: زر إلغاء مدور، حبه في النص فيها نقطه + المؤقت +
 * مقياس صوت ناعم (أعمده مدوره بتتحرك مع المايك، مش زجزاج)، وزر إرسال مدور بتدرج بنفسجي.
 */
object RecBar {

    class Holder(
        val dialog: android.app.Dialog,
        private val timer: TextView,
        private val meter: WaveMeter
    ) {
        fun setTime(secs: Int) {
            timer.text = CallScreenUi.digits(String.format(java.util.Locale.US, "%02d:%02d", secs / 60, secs % 60))
        }

        /** level من 0 لـ1 */
        fun push(level: Float) { meter.push(level) }

        fun dismiss() {
            runCatching { dialog.dismiss() }
        }
    }

    fun show(act: Activity, onCancel: () -> Unit, onSend: () -> Unit): Holder {
        val d = android.app.Dialog(act)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        d.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        d.setCancelable(false)

        val root = LinearLayout(act)
        root.orientation = LinearLayout.VERTICAL
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(0xFA030712.toInt())

        val line = View(act)
        line.setBackgroundColor(0x473B82F6)
        root.addView(line, LinearLayout.LayoutParams(-1, Math.max(1, NativeStyle.dpi(act, 1f))))

        val row = LinearLayout(act)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        row.setPadding(
            NativeStyle.dpi(act, 14f), NativeStyle.dpi(act, 12f),
            NativeStyle.dpi(act, 14f), NativeStyle.dpi(act, 12f)
        )
        root.addView(row, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))

        // زر الإلغاء: 46dp مدور 16dp، أيقونة سله
        val cancel = FrameLayout(act)
        cancel.background = NativeStyle.Box(
            act, NativeStyle.dp(act, 16f), fillSolid = 0xF21E293B.toInt(),
            strokeColor = 0x14FFFFFF, strokeWidthPx = NativeStyle.dp(act, 1f)
        )
        val cancelIcon = NativeStyle.iconView(act, "\uF2ED", NativeStyle.dp(act, 15f), 0xFFC4B5FD.toInt())
        cancelIcon.gravity = Gravity.CENTER
        cancel.addView(cancelIcon, FrameLayout.LayoutParams(-1, -1))
        val cLp = LinearLayout.LayoutParams(NativeStyle.dpi(act, 46f), NativeStyle.dpi(act, 46f))
        row.addView(cancel, cLp)

        // الحبه في النص: نقطه + مؤقت + مقياس الصوت
        val mid = LinearLayout(act)
        mid.orientation = LinearLayout.HORIZONTAL
        mid.gravity = Gravity.CENTER_VERTICAL
        mid.layoutDirection = View.LAYOUT_DIRECTION_RTL
        mid.setPadding(NativeStyle.dpi(act, 14f), 0, NativeStyle.dpi(act, 14f), 0)
        mid.background = NativeStyle.Box(
            act, NativeStyle.dp(act, 18f), fillSolid = 0xE60F172A.toInt(),
            strokeColor = 0x12FFFFFF, strokeWidthPx = NativeStyle.dp(act, 1f)
        )
        val mLp = LinearLayout.LayoutParams(0, NativeStyle.dpi(act, 46f), 1f)
        mLp.marginStart = NativeStyle.dpi(act, 12f)
        mLp.marginEnd = NativeStyle.dpi(act, 12f)
        row.addView(mid, mLp)

        val dot = View(act)
        dot.background = NativeStyle.Box(act, NativeStyle.dp(act, 4.5f), fillSolid = 0xFF8B5CF6.toInt())
        mid.addView(dot, LinearLayout.LayoutParams(NativeStyle.dpi(act, 9f), NativeStyle.dpi(act, 9f)))

        val timer = NativeStyle.text(act, "00:00", 12f, Color.WHITE, 800)
        timer.gravity = Gravity.CENTER_VERTICAL
        val tLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        tLp.marginStart = NativeStyle.dpi(act, 10f)
        mid.addView(timer, tLp)

        val meter = WaveMeter(act)
        val wLp = LinearLayout.LayoutParams(0, NativeStyle.dpi(act, 24f), 1f)
        wLp.marginStart = NativeStyle.dpi(act, 10f)
        mid.addView(meter, wLp)

        // زر الإرسال: 46dp مدور 16dp بتدرج بنفسجي
        val send = FrameLayout(act)
        send.background = NativeStyle.DiagGradient(
            intArrayOf(0xFF8B5CF6.toInt(), 0xFF7C3AED.toInt()), NativeStyle.dp(act, 16f)
        )
        val sendIcon = NativeStyle.iconView(act, "\uF1D8", NativeStyle.dp(act, 15f), Color.WHITE)
        sendIcon.gravity = Gravity.CENTER
        send.addView(sendIcon, FrameLayout.LayoutParams(-1, -1))
        val sLp = LinearLayout.LayoutParams(NativeStyle.dpi(act, 46f), NativeStyle.dpi(act, 46f))
        sLp.marginStart = NativeStyle.dpi(act, 12f)
        row.addView(send, sLp)

        cancel.setOnClickListener { onCancel() }
        send.setOnClickListener { onSend() }

        d.setContentView(root)
        d.window?.setGravity(Gravity.BOTTOM)
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
        return Holder(d, timer, meter)
    }
}

/** مقياس صوت ناعم: أعمده مدوره بتتزحلق مع مستوى المايك، بمتوسط متحرك عشان مايبقاش زجزاج. */
class WaveMeter(ctx: Context) : View(ctx) {

    private val bars = 26
    private val levels = FloatArray(bars)
    private var smooth = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private var grad: LinearGradient? = null

    fun push(level: Float) {
        val v = Math.max(0f, Math.min(1f, level))
        smooth = smooth * 0.55f + v * 0.45f
        for (i in 0 until bars - 1) levels[i] = levels[i + 1]
        levels[bars - 1] = smooth
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        grad = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFFC4B5FD.toInt(), 0xFF8B5CF6.toInt(), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val gap = Math.max(2f, w / bars * 0.35f)
        val bw = Math.max(2f, (w - gap * (bars - 1)) / bars)
        val minH = h * 0.18f
        p.shader = grad
        p.style = Paint.Style.FILL
        for (i in 0 until bars) {
            val bh = minH + (h - minH) * levels[i]
            val left = i * (bw + gap)
            val top = (h - bh) / 2f
            r.set(left, top, left + bw, top + bh)
            canvas.drawRoundRect(r, bw / 2f, bw / 2f, p)
        }
    }
}

/**
 * فقاعه الرساله الصوتيه: دايرة تشغيل/إيقاف + موجه بأعمده مدوره الجزء المتشغل منها ملوّن،
 * والمده تحت. كله مرسوم على الكانفس عشان مايتعلقش بخط أو حرف بديل.
 */
class VoiceBubbleView(
    ctx: Context,
    private val dur: Int,
    private val mine: Boolean,
    private val seed: Int,
    private val onTap: () -> Unit
) : View(ctx) {

    var playing: Boolean = false
        set(v) { field = v; invalidate() }
    var progress: Float = 0f
        set(v) { field = v; invalidate() }
    var error: Boolean = false
        set(v) { field = v; invalidate() }

    /** السحب بالإصبع على الموجه بيتنقل على نفس المشغل */
    var onSeek: ((Float) -> Unit)? = null
    private var dragging = false

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val tri = Path()
    private val bars = 30
    private val heights = FloatArray(bars)

    init {
        var s = seed
        for (i in 0 until bars) {
            s = s * 1103515245 + 12345
            val v = ((s ushr 16) and 0x7fff) / 32767f
            heights[i] = 0.25f + v * 0.75f
        }
        setOnClickListener { onTap() }
    }

    private fun waveBox(): FloatArray {
        val play = NativeStyle.dp(context, 34f)
        val pad = NativeStyle.dp(context, 2f)
        val left = pad
        val right = width - pad - play - NativeStyle.dp(context, 8f)
        return floatArrayOf(left, right, width - pad - play)
    }

    override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
        val b = waveBox()
        val left = b[0]
        val right = b[1]
        val circleStart = b[2]
        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN && e.x >= circleStart) return false
        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN && e.x < left - NativeStyle.dp(context, 4f)) return false
        when (e.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                dragging = true
                parent?.requestDisallowInterceptTouchEvent(true)
                applySeek(e.x, left, right)
            }
            android.view.MotionEvent.ACTION_MOVE -> if (dragging) applySeek(e.x, left, right)
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    applySeek(e.x, left, right)
                    dragging = false
                }
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return dragging || e.actionMasked == android.view.MotionEvent.ACTION_UP
    }

    private fun applySeek(x: Float, left: Float, right: Float) {
        if (right <= left) return
        val f = ((x - left) / (right - left)).coerceIn(0f, 1f)
        progress = f
        onSeek?.invoke(f)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = NativeStyle.dpi(context, 208f)
        val h = NativeStyle.dpi(context, 46f)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val play = NativeStyle.dp(context, 34f)
        val pad = NativeStyle.dp(context, 2f)
        val cy = h / 2f

        // دايرة التشغيل على اليمين (RTL)
        val cx = w - pad - play / 2f
        p.shader = null
        p.style = Paint.Style.FILL
        if (mine) {
            p.color = 0x33FFFFFF
            canvas.drawCircle(cx, cy, play / 2f, p)
            p.color = Color.WHITE
        } else {
            p.shader = LinearGradient(
                cx - play / 2f, cy - play / 2f, cx + play / 2f, cy + play / 2f,
                0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt(), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, play / 2f, p)
            p.shader = null
            p.color = Color.WHITE
        }
        if (error) {
            val s = play * 0.34f
            p.color = 0xFFFB7185.toInt()
            p.strokeWidth = Math.max(2f, play * 0.09f)
            p.style = Paint.Style.STROKE
            canvas.drawCircle(cx, cy, s, p)
            p.style = Paint.Style.FILL
            val fx = cx
            val fy = cy
            canvas.drawRoundRect(fx - s * 0.10f, fy - s * 0.55f, fx + s * 0.10f, fy + s * 0.20f, s * 0.1f, s * 0.1f, p)
            canvas.drawCircle(fx, fy + s * 0.52f, s * 0.12f, p)
            p.color = Color.WHITE
        } else if (playing) {
            val bw = play * 0.11f
            val bh = play * 0.34f
            r.set(cx - bw * 1.9f, cy - bh / 2f, cx - bw * 0.9f, cy + bh / 2f)
            canvas.drawRoundRect(r, bw / 2f, bw / 2f, p)
            r.set(cx + bw * 0.9f, cy - bh / 2f, cx + bw * 1.9f, cy + bh / 2f)
            canvas.drawRoundRect(r, bw / 2f, bw / 2f, p)
        } else {
            tri.reset()
            val s = play * 0.30f
            tri.moveTo(cx - s * 0.55f, cy - s)
            tri.lineTo(cx + s * 0.75f, cy)
            tri.lineTo(cx - s * 0.55f, cy + s)
            tri.close()
            canvas.drawPath(tri, p)
        }

        // الموجه على الشمال
        val left = pad
        val right = w - pad - play - NativeStyle.dp(context, 8f)
        val waveW = right - left
        val gap = Math.max(2f, waveW / bars * 0.30f)
        val bw = Math.max(2f, (waveW - gap * (bars - 1)) / bars)
        val waveH = h * 0.42f
        val waveTop = NativeStyle.dp(context, 7f)
        val played = (bars * progress).toInt()
        for (i in 0 until bars) {
            val bh = waveH * heights[i]
            val x = left + i * (bw + gap)
            val top = waveTop + (waveH - bh) / 2f
            r.set(x, top, x + bw, top + bh)
            p.color = if (i < played) 0xFFA78BFA.toInt() else if (mine) 0x66FFFFFF else 0x55334155
            canvas.drawRoundRect(r, bw / 2f, bw / 2f, p)
        }

        // خط التقدم: مسار خافت وجزء متشغل أبيض
        val lineH = NativeStyle.dp(context, 2.5f)
        val lineY = waveTop + waveH + NativeStyle.dp(context, 5f)
        p.style = Paint.Style.FILL
        p.color = if (mine) 0x33FFFFFF else 0x55334155
        r.set(left, lineY, right, lineY + lineH)
        canvas.drawRoundRect(r, lineH / 2f, lineH / 2f, p)
        val doneW = left + (right - left) * progress.coerceIn(0f, 1f)
        if (doneW > left + 0.5f) {
            p.color = Color.WHITE
            r.set(left, lineY, doneW, lineY + lineH)
            canvas.drawRoundRect(r, lineH / 2f, lineH / 2f, p)
            canvas.drawCircle(doneW, lineY + lineH / 2f, NativeStyle.dp(context, 3.6f), p)
        }

        // المده تحت الموجه
        p.color = if (mine) 0xE6FFFFFF.toInt() else 0xFFC4B5FD.toInt()
        p.textSize = NativeStyle.dp(context, 10.5f)
        p.typeface = NativeStyle.cairo(context, 700)
        val label = ChatMedia.fmtDur(dur)
        val ty = h - NativeStyle.dp(context, 3f)
        canvas.drawText(label, left, ty, p)
    }
}
