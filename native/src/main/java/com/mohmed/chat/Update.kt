package com.mohmed.chat

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * تحديث التطبيق من جوه نفسه، وبوابه إجباريه لما يبقى فيه إصدار أحدث:
 * بنسأل جيت هب بهدوء، ولو مفيش نت أو مفيش إصدار أحدث بنسيب المستخدم يكمل عادي.
 * ولو فيه أحدث فعلاً بنعرض شاشه كامله بشكل التطبيق فيها زر تحديث واحد، بتنزّل الـAPK
 * وتفتح مثبّت النظام (شاشة التثبيت دي حاجه أندرويد نفسه، مش التطبيق).
 */
object Update {

    private const val REPO = "ahmdtamrahmdsyd-prog/tajriba-native"
    private const val PREF = "update_pref"
    private const val DONE_TAG = "downloaded_tag"
    const val APK_NAME = "update.apk"

    private var busy = false
    private var gateShown = false

    private fun installedAt(ctx: Activity): Long = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime
    } catch (e: Exception) {
        0L
    }

    private fun publishedAt(iso: String): Long = try {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US)
        fmt.parse(iso.replace("Z", "+0000"))?.time ?: 0L
    } catch (e: Exception) {
        0L
    }

    /** بيرجّع (رابط التحميل، وقت النشر) أو null لو الفحص نفسه فشل. */
    private fun fetch(): Pair<String, String>? {
        return try {
            val c = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
            c.connectTimeout = 6000
            c.readTimeout = 6000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            val body = c.inputStream.bufferedReader().readText()
            c.disconnect()
            val url = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"").find(body)?.groupValues?.get(1).orEmpty()
            val pub = Regex("\"published_at\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1).orEmpty()
            if (url.isBlank() || pub.isBlank()) null else Pair(url, pub)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * بيتنادى من قايمة المحادثات. فحص فاشل = يعدّي عادي.
     * إصدار أحدث مؤكد = شاشه تحديث إجباريه لحد ما يثبّت.
     */
    fun gate(ctx: Activity) {
        if (busy || gateShown) return
        if (runCatching { CallAudio.isActive() }.getOrDefault(false)) return
        busy = true
        Thread {
            val info = fetch()
            busy = false
            if (info == null) return@Thread
            val pubMs = publishedAt(info.second)
            if (pubMs <= 0L || pubMs <= installedAt(ctx) + 120000L) return@Thread
            ctx.runOnUiThread { runCatching { showGate(ctx, info.first) } }
        }.start()
    }

    private fun showGate(ctx: Activity, url: String) {
        if (gateShown || ctx.isFinishing) return
        gateShown = true
        val d = android.app.Dialog(ctx)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        d.setCancelable(false)
        val root = FrameLayout(ctx)
        root.background = NativeStyle.DiagGradient(
            intArrayOf(0xFF2A0F55.toInt(), 0xFF120A1F.toInt(), 0xFF0B0614.toInt()), 0f
        )
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(
            NativeStyle.dpi(ctx, 28f), 0,
            NativeStyle.dpi(ctx, 28f), 0
        )
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val icon = android.widget.ImageView(ctx)
        runCatching { icon.setImageResource(R.drawable.app_icon) }
        icon.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        col.addView(icon, LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 84f), NativeStyle.dpi(ctx, 84f)))

        val title = NativeStyle.text(ctx, "التطبيق محتاج تحديث", 20f, 0xFFFFFFFF.toInt(), 900)
        title.gravity = Gravity.CENTER
        val tLp = LinearLayout.LayoutParams(-1, -2)
        tLp.topMargin = NativeStyle.dpi(ctx, 18f)
        col.addView(title, tLp)

        val sub = NativeStyle.text(
            ctx,
            "فيه نسخة أحدث لازم تثبتها عشان تكمّل. التنزيل من جوه التطبيق، وبعدها شاشة التثبيت بتاعة أندرويد.",
            12.5f, 0xFFA9A3C2.toInt(), 600
        )
        sub.gravity = Gravity.CENTER
        sub.setLineSpacing(0f, 1.7f)
        val sLp = LinearLayout.LayoutParams(-1, -2)
        sLp.topMargin = NativeStyle.dpi(ctx, 10f)
        col.addView(sub, sLp)

        val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal)
        bar.max = 100
        bar.progress = 0
        bar.visibility = View.GONE
        val bLp = LinearLayout.LayoutParams(-1, NativeStyle.dpi(ctx, 6f))
        bLp.topMargin = NativeStyle.dpi(ctx, 20f)
        col.addView(bar, bLp)

        val err = NativeStyle.text(ctx, "", 12f, 0xFFF87171.toInt(), 700)
        err.gravity = Gravity.CENTER
        err.visibility = View.GONE
        val eLp = LinearLayout.LayoutParams(-1, -2)
        eLp.topMargin = NativeStyle.dpi(ctx, 12f)
        col.addView(err, eLp)

        val go = NativeStyle.text(ctx, "تحديث", 14f, 0xFFFFFFFF.toInt(), 900)
        go.gravity = Gravity.CENTER
        go.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), NativeStyle.dp(ctx, 16f)
        )
        val gLp = LinearLayout.LayoutParams(NativeStyle.dpi(ctx, 220f), NativeStyle.dpi(ctx, 52f))
        gLp.topMargin = NativeStyle.dpi(ctx, 20f)
        col.addView(go, gLp)

        go.setOnClickListener { startDownload(ctx, url, bar, err, go, d) }

        d.setContentView(root)
        d.setOnKeyListener { _, keyCode, _ -> keyCode == android.view.KeyEvent.KEYCODE_BACK }
        d.show()
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    private fun startDownload(
        ctx: Activity, url: String, bar: ProgressBar,
        err: TextView, go: TextView, d: android.app.Dialog
    ) {
        go.isEnabled = false
        go.text = "بنزّل…"
        bar.progress = 0
        bar.visibility = View.VISIBLE
        err.visibility = View.GONE
        Thread {
            val out = File(ctx.cacheDir, APK_NAME)
            var ok = false
            try {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 15000
                c.readTimeout = 30000
                c.instanceFollowRedirects = true
                val total = c.contentLength
                c.inputStream.use { input ->
                    out.outputStream().use { o ->
                        val buf = ByteArray(64 * 1024)
                        var read = 0L
                        var last = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            o.write(buf, 0, n)
                            read += n
                            if (total > 0) {
                                val pct = ((read * 100L) / total).toInt()
                                if (pct != last) {
                                    last = pct
                                    ctx.runOnUiThread { runCatching { bar.progress = pct } }
                                }
                            }
                        }
                    }
                }
                c.disconnect()
                ok = out.length() > 1024L * 1024L
            } catch (e: Exception) {
                ok = false
            }
            if (ok) {
                ctx.runOnUiThread {
                    runCatching {
                        d.dismiss()
                        install(ctx, out)
                    }
                }
            } else {
                runCatching { out.delete() }
                ctx.runOnUiThread {
                    bar.visibility = View.GONE
                    err.visibility = View.VISIBLE
                    err.text = "التحميل مقطوع. جرّب تاني."
                    go.isEnabled = true
                    go.text = "تحديث"
                }
            }
        }.start()
    }

    private fun install(ctx: Activity, apk: File) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)))
            }
            return
        }
        val uri = Uri.parse("content://" + ctx.packageName + ".updates/" + APK_NAME)
        val i = Intent(Intent.ACTION_VIEW)
        i.setDataAndType(uri, "application/vnd.android.package-archive")
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}

/** بيقدّم ملف الـAPK اللي في الكاش للمثبّت كـcontent URI من غير أي ملف XML. */
class UpdateProvider : android.content.ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri, projection: Array<out String>?,
        selection: String?, selectionArgs: Array<out String>?, sortOrder: String?
    ): android.database.Cursor? = null

    override fun getType(uri: Uri): String = "application/vnd.android.package-archive"

    override fun insert(uri: Uri, values: android.content.ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri, values: android.content.ContentValues?,
        selection: String?, selectionArgs: Array<out String>?
    ): Int = 0

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val dir = requireNotNull(context).cacheDir
        val f = File(dir, Update.APK_NAME)
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }
}
