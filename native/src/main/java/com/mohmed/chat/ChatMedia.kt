package com.mohmed.chat

import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * صور الشات: ضغط قبل الإرسال بنفس أرقام الويب، وعرضها جوّه الفقاعه.
 * الويب (compressChatImage): يحاول [1280,0.75] ثم [1024,0.62] ثم [800,0.5] ثم [640,0.42]
 * ويقبل أول نتيجة طولها <= 700000، وإلا 480×480 بجودة 0.35 بحد 900000.
 */
object ChatMedia {

    private val TRIES = arrayOf(intArrayOf(1280, 75), intArrayOf(1024, 62), intArrayOf(800, 50), intArrayOf(640, 42))
    private const val MAX_URL = 700000
    private const val MAX_URL_FALLBACK = 900000

    private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** يرجّع data:image/jpeg;base64,... أو "" لو الصوره مش مقروءه. */
    fun compress(ctx: Context, uri: Uri): String {
        val src = readBitmap(ctx, uri) ?: return ""
        try {
            for (t in TRIES) {
                val out = render(src, t[0], t[1] / 100f, false)
                if (out.isNotEmpty() && out.length <= MAX_URL) return out
            }
            val last = render(src, 480, 0.35f, true)
            return if (last.isNotEmpty() && last.length <= MAX_URL_FALLBACK) last else ""
        } catch (e: Throwable) {
            return ""
        } finally {
            if (!src.isRecycled) src.recycle()
        }
    }

    private fun render(src: Bitmap, maxDim: Int, q: Float, square: Boolean): String {
        val w0 = src.width
        val h0 = src.height
        if (w0 <= 0 || h0 <= 0) return ""
        val sc = if (square) 1f else Math.min(1f, maxDim.toFloat() / Math.max(w0, h0))
        val cw = Math.max(1, Math.round(w0 * sc))
        val ch = Math.max(1, Math.round(h0 * sc))
        val out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(src, null, Rect(0, 0, cw, ch), Paint(Paint.FILTER_BITMAP_FLAG))
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, Math.round(q * 100f), bos)
        out.recycle()
        return "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    /** يقرا الصوره من المعرض، يقلّبها لو الـEXIF محتاج، ويصغّرها لو كبيره. */
    private fun readBitmap(ctx: Context, uri: Uri): Bitmap? {
        val bytes = try {
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Throwable) {
            null
        } ?: return null
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2400) sample *= 2
        val opts = BitmapFactory.Options()
        opts.inSampleSize = sample
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val deg = try {
            if (Build.VERSION.SDK_INT >= 24) {
                val ex = android.media.ExifInterface(ByteArrayInputStream(bytes))
                when (ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } else 0
        } catch (e: Throwable) {
            0
        }
        if (deg == 0) return raw
        return try {
            val m = Matrix()
            m.postRotate(deg.toFloat())
            val rot = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            if (rot !== raw) raw.recycle()
            rot
        } catch (e: Throwable) {
            raw
        }
    }

    private fun key(dataUrl: String): String = "" + dataUrl.hashCode() + ":" + dataUrl.length

    fun decode(dataUrl: String): Bitmap? {
        val i = dataUrl.indexOf(',')
        if (i < 0) return null
        cache.get(key(dataUrl))?.let { return it }
        return try {
            val raw = Base64.decode(dataUrl.substring(i + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)
        } catch (e: Throwable) {
            null
        }
    }

    /** صوره جوّه الفقاعه بزوايا مدوّره. بتتقاس أول ما الصوره تتفك. */
    fun bubbleView(ctx: Context, dataUrl: String, maxW: Int, maxH: Int): View {
        val holder = FrameLayout(ctx)
        val img = RoundImg(ctx)
        holder.addView(img, FrameLayout.LayoutParams(maxW, Math.round(maxW * 0.72f)))
        val k = key(dataUrl)
        val ready = cache.get(k)
        if (ready != null) {
            fit(holder, img, ready, maxW, maxH)
            attachOpen(ctx, holder, img, dataUrl)
            return holder
        }
        Thread {
            val b = decode(dataUrl)
            if (b != null) cache.put(k, b)
            holder.post {
                if (b != null) {
                    fit(holder, img, b, maxW, maxH)
                    attachOpen(ctx, holder, img, dataUrl)
                }
            }
        }.start()
        return holder
    }

    /** اللمس بيفتح الصوره: بنحطها على الحاويه وعلى الصوره نفسها. */
    private fun attachOpen(ctx: Context, holder: View, img: View, dataUrl: String) {
        val tap = View.OnClickListener { open(ctx, dataUrl) }
        holder.setOnClickListener(tap)
        img.setOnClickListener(tap)
        holder.isClickable = true
        img.isClickable = true
    }

    private fun fit(holder: FrameLayout, img: RoundImg, b: Bitmap, maxW: Int, maxH: Int) {
        if (b.width <= 0 || b.height <= 0) return
        val sc = Math.min(1f, Math.min(maxW.toFloat() / b.width, maxH.toFloat() / b.height))
        var cw = Math.max(1, Math.round(b.width * sc))
        var ch = Math.max(1, Math.round(b.height * sc))
        if (cw > maxW) {
            ch = Math.max(1, Math.round(ch * (maxW.toFloat() / cw)))
            cw = maxW
        }
        img.bmp = b
        val lp = (holder.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(cw, ch)
        lp.width = cw
        lp.height = ch
        holder.layoutParams = lp
    }

    /** فتح الصوره على الشاشه كلها، ولمسه تقفل. */
    fun open(ctx: Context, dataUrl: String) {
        val b = cache.get(key(dataUrl)) ?: decode(dataUrl)
        if (b == null) {
            android.widget.Toast.makeText(ctx, "مش قادر أفتح الصورة", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val d = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val root = FrameLayout(ctx)
        root.setBackgroundColor(Color.BLACK)
        val iv = ImageView(ctx)
        iv.setImageBitmap(b)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        root.addView(iv, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.setOnClickListener { d.dismiss() }
        root.isClickable = true
        d.setContentView(root)
        d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.BLACK))
        d.show()
        d.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    /** معاينه قبل الإرسال زي مودال الويب: الصوره + إرسال/إلغاء. */
    // ===== الرسايل الصوتيه =====
    private var player: android.media.MediaPlayer? = null
    private var playingKey = ""

    fun fmtDur(sec: Int): String {
        val s = if (sec < 0) 0 else sec
        val m = s / 60
        val r = s % 60
        return "" + m + ":" + (if (r < 10) "0" else "") + r
    }

    /** فايل مؤقت للصوت جوه الكاش، بيتكتب مره واحده لكل مقطع. */
    private fun voiceFile(ctx: Context, dataUrl: String): java.io.File? = runCatching {
        val b64 = if (dataUrl.contains(",")) dataUrl.substring(dataUrl.indexOf(",") + 1) else dataUrl
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        val f = java.io.File(ctx.cacheDir, "vn_" + key(dataUrl) + ".m4a")
        if (!f.exists() || f.length() != bytes.size.toLong()) f.writeBytes(bytes)
        f
    }.getOrNull()

    /** مشغل الرساله الصوتيه: زرار تشغيل/وقف + شريط + المده، زي الويب. */
    fun voiceView(ctx: Context, dataUrl: String, dur: Int, mine: Boolean): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = android.view.Gravity.CENTER_VERTICAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val btn = TextView(ctx)
        btn.text = "\u25B6"
        btn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f)
        btn.setTextColor(if (mine) 0xFFFFFFFF.toInt() else 0xFFC4B5FD.toInt())
        btn.gravity = android.view.Gravity.CENTER
        btn.includeFontPadding = false
        btn.background = if (mine) NativeStyle.Box(ctx, NativeStyle.dp(ctx, 17f), fillSolid = 0x33FFFFFF)
        else NativeStyle.DiagGradient(intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), NativeStyle.dp(ctx, 17f))
        row.addView(btn, LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 34f), NativeStyle.dpi(ctx, 34f)))

        val bar = View(ctx)
        bar.background = NativeStyle.Box(ctx, NativeStyle.dp(ctx, 2f),
            fillSolid = if (mine) 0x66FFFFFF else 0x33FFFFFF)
        val bLp = LinearLayout.LayoutParams(0, NativeStyle.dpi(ctx, 4f), 1f)
        bLp.marginStart = NativeStyle.dpi(ctx, 9f)
        bLp.marginEnd = NativeStyle.dpi(ctx, 9f)
        row.addView(bar, bLp)

        val t = TextView(ctx)
        t.text = fmtDur(dur)
        t.typeface = NativeStyle.cairo(ctx, 700)
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 10.5f)
        t.setTextColor(if (mine) 0xE6FFFFFF.toInt() else 0xFFC4B5FD.toInt())
        t.includeFontPadding = false
        t.gravity = android.view.Gravity.CENTER
        row.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        btn.setOnClickListener {
            val k = key(dataUrl)
            if (playingKey == k && player != null) {
                val mp = player
                if (mp!!.isPlaying) { runCatching { mp.pause() }; btn.text = "\u25B6" }
                else { runCatching { mp.start() }; btn.text = "\u23F8" }
                return@setOnClickListener
            }
            runCatching { player?.release() }
            player = null
            playingKey = ""
            btn.text = "\u25B6"
            val f = voiceFile(ctx, dataUrl)
            if (f == null) {
                android.widget.Toast.makeText(ctx, "مش قادر أشغل الرساله", android.widget.Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val mp = android.media.MediaPlayer()
            val ok = runCatching {
                mp.setDataSource(f.absolutePath)
                mp.setOnCompletionListener { btn.text = "\u25B6" }
                mp.prepare()
                mp.start()
            }.isSuccess
            if (ok) {
                player = mp
                playingKey = k
                btn.text = "\u23F8"
            } else {
                runCatching { mp.release() }
                android.widget.Toast.makeText(ctx, "مش قادر أشغل الرساله", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        return row
    }

    fun confirm(ctx: Context, dataUrl: String, onSend: () -> Unit) {
        val b = decode(dataUrl) ?: return
        val d = Dialog(ctx)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(NativeStyle.dpi(ctx, 14f), NativeStyle.dpi(ctx, 14f), NativeStyle.dpi(ctx, 14f), NativeStyle.dpi(ctx, 14f))
        card.background = NativeStyle.Box(
            ctx, NativeStyle.dp(ctx, 18f),
            fillSolid = 0xFF0F172A.toInt(),
            strokeColor = 0x33FFFFFF,
            strokeWidthPx = NativeStyle.dp(ctx, 1f)
        )

        val title = android.widget.TextView(ctx)
        title.typeface = NativeStyle.cairo(ctx, 800)
        title.text = "إرسال الصورة؟"
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f)
        title.setTextColor(Color.WHITE)
        title.includeFontPadding = false
        title.gravity = android.view.Gravity.CENTER
        card.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val iv = ImageView(ctx)
        iv.setImageBitmap(b)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        val ivLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(ctx, 240f))
        ivLp.topMargin = NativeStyle.dpi(ctx, 10f)
        card.addView(iv, ivLp)

        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = android.view.Gravity.END
        val rowLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rowLp.topMargin = NativeStyle.dpi(ctx, 12f)
        card.addView(row, rowLp)

        fun btn(label: String, bg: android.graphics.drawable.Drawable, color: Int, tap: () -> Unit): android.widget.TextView {
            val t = android.widget.TextView(ctx)
            t.typeface = NativeStyle.cairo(ctx, 800)
            t.text = label
            t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12f)
            t.setTextColor(color)
            t.includeFontPadding = false
            t.gravity = android.view.Gravity.CENTER
            t.background = bg
            t.setOnClickListener { tap() }
            return t
        }

        val cancel = btn(
            "إلغاء",
            NativeStyle.Box(ctx, NativeStyle.dp(ctx, 14f), fillSolid = 0x14FFFFFF, strokeColor = 0x33FFFFFF, strokeWidthPx = NativeStyle.dp(ctx, 1f)),
            0xFFE9EEF7.toInt()
        ) { d.dismiss() }
        val cLp = LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 96f), NativeStyle.dpi(ctx, 42f))
        cLp.marginEnd = NativeStyle.dpi(ctx, 8f)
        row.addView(cancel, cLp)

        val send = btn(
            "إرسال",
            NativeStyle.DiagGradient(intArrayOf(0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt()), NativeStyle.dp(ctx, 14f)),
            Color.WHITE
        ) {
            d.dismiss()
            onSend()
        }
        row.addView(send, LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 110f), NativeStyle.dpi(ctx, 42f)))

        val wrap = FrameLayout(ctx)
        wrap.setPadding(NativeStyle.dpi(ctx, 22f), 0, NativeStyle.dpi(ctx, 22f), 0)
        wrap.addView(card, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER))
        d.setContentView(wrap)
        d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
    }

    /** صوره بزوايا مدوّره من غير مكتبات. */
    class RoundImg(ctx: Context) : View(ctx) {
        var bmp: Bitmap? = null
            set(v) {
                field = v
                invalidate()
            }

        private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val path = Path()
        private val rr = RectF()
        private val m = Matrix()
        private val radius = NativeStyle.dp(ctx, 14f)

        override fun onDraw(canvas: Canvas) {
            val b = bmp ?: return
            if (width <= 0 || height <= 0 || b.width <= 0 || b.height <= 0) return
            val sh = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            m.setScale(width.toFloat() / b.width, height.toFloat() / b.height)
            sh.setLocalMatrix(m)
            p.shader = sh
            path.reset()
            rr.set(0f, 0f, width.toFloat(), height.toFloat())
            path.addRoundRect(rr, radius, radius, Path.Direction.CW)
            canvas.drawPath(path, p)
        }
    }
}
