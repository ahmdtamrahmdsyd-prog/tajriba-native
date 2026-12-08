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
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.mohmed.chat.nativeui.NativeStyle
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * تحديث التطبيق من جوه نفسه: بنسأل آخر إصدار على جيت هب، ولو فيه أحدث بنعرض دايالوج بشكل
 * التطبيق، بينزّل الـAPK في الكاش بشريط تقدم، وبيفتح مثبّت النظام. الفحص في الخلفيه ومش بيوقف التطبيق.
 */
object Update {

    private const val REPO = "ahmdtamrahmdsyd-prog/tajriba-native"
    private const val PREF = "update_pref"
    private const val SKIP = "skipped_version"
    const val APK_NAME = "update.apk"

    private var busy = false

    private fun installedAt(ctx: Activity): Long = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime
    } catch (e: Exception) {
        0L
    }

    /** وقت نشر الإصدار على جيت هب: بنقارنه بوقت آخر تحديث للتطبيق، فمش محتاجين رقم نسخه في البيلد. */
    private fun publishedAt(iso: String): Long = try {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US)
        fmt.parse(iso.replace("Z", "+0000"))?.time ?: 0L
    } catch (e: Exception) {
        0L
    }

    fun checkQuietly(ctx: Activity) {
        if (busy) return
        busy = true
        Thread {
            var tag = ""
            var url = ""
            var pub = ""
            try {
                val c = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
                c.connectTimeout = 6000
                c.readTimeout = 6000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                val body = c.inputStream.bufferedReader().readText()
                c.disconnect()
                tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1).orEmpty()
                url = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"").find(body)?.groupValues?.get(1).orEmpty()
                pub = Regex("\"published_at\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1).orEmpty()
            } catch (e: Exception) {
                busy = false
                return@Thread
            }
            val num = tag.removePrefix("native-").toIntOrNull() ?: 0
            val skipped = ctx.getSharedPreferences(PREF, 0).getInt(SKIP, 0)
            val pubMs = publishedAt(pub)
            // أحدث لو اتنشر بعد آخر تحديث للتطبيق على الجهاز، ومش نسخه اتخطّت قبل كده
            val newer = num > 0 && num > skipped && url.isNotBlank() &&
                pubMs > 0L && pubMs > installedAt(ctx) + 120000L
            busy = false
            if (!newer) return@Thread
            ctx.runOnUiThread { runCatching { ask(ctx, num, url) } }
        }.start()
    }

    private fun ask(ctx: Activity, num: Int, url: String) {
        if (ctx.isFinishing) return
        val d = android.app.Dialog(ctx)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(
            NativeStyle.dpi(ctx, 22f), NativeStyle.dpi(ctx, 22f),
            NativeStyle.dpi(ctx, 22f), NativeStyle.dpi(ctx, 18f)
        )
        card.background = NativeStyle.Box(
            ctx, NativeStyle.dp(ctx, 22f),
            fillTop = 0xFF1A1030.toInt(), fillBottom = 0xFF120C1F.toInt(),
            strokeColor = 0x44A78BFA.toInt()
        )
        val title = NativeStyle.text(ctx, "تحديث جديد متاح", 18f, 0xFFFFFFFF.toInt(), 900)
        title.gravity = Gravity.CENTER
        card.addView(title, LinearLayout.LayoutParams(-1, -2))
        val sub = NativeStyle.text(
            ctx,
            "فيه نسخة أحدث من التطبيق. التنزيل بيتم من جوه التطبيق، مش محتاج تفتح أي لينك.",
            12.5f, 0xFFA9A3C2.toInt(), 600
        )
        sub.gravity = Gravity.CENTER
        sub.setLineSpacing(0f, 1.6f)
        val sLp = LinearLayout.LayoutParams(-1, -2)
        sLp.topMargin = NativeStyle.dpi(ctx, 10f)
        card.addView(sub, sLp)
        val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal)
        bar.max = 100
        bar.progress = 0
        bar.visibility = View.GONE
        val bLp = LinearLayout.LayoutParams(-1, NativeStyle.dpi(ctx, 6f))
        bLp.topMargin = NativeStyle.dpi(ctx, 16f)
        card.addView(bar, bLp)
        val err = NativeStyle.text(ctx, "", 12f, 0xFFF87171.toInt(), 700)
        err.gravity = Gravity.CENTER
        err.visibility = View.GONE
        val eLp = LinearLayout.LayoutParams(-1, -2)
        eLp.topMargin = NativeStyle.dpi(ctx, 10f)
        card.addView(err, eLp)
        val go = NativeStyle.text(ctx, "تحديث", 14f, 0xFFFFFFFF.toInt(), 900)
        go.gravity = Gravity.CENTER
        go.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), NativeStyle.dp(ctx, 16f)
        )
        val gLp = LinearLayout.LayoutParams(-1, NativeStyle.dpi(ctx, 52f))
        gLp.topMargin = NativeStyle.dpi(ctx, 18f)
        card.addView(go, gLp)
        val later = NativeStyle.text(ctx, "مش دلوقتي", 13f, 0xFFA9A3C2.toInt(), 700)
        later.gravity = Gravity.CENTER
        val lLp = LinearLayout.LayoutParams(-1, NativeStyle.dpi(ctx, 44f))
        lLp.topMargin = NativeStyle.dpi(ctx, 4f)
        card.addView(later, lLp)
        d.setContentView(card)
        d.setCancelable(true)
        go.setOnClickListener { download(ctx, url, bar, err, go, d) }
        later.setOnClickListener {
            ctx.getSharedPreferences(PREF, 0).edit().putInt(SKIP, num).apply()
            d.dismiss()
        }
        d.show()
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.window?.setLayout(NativeStyle.dpi(ctx, 300f), ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun download(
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
                ctx.runOnUiThread { install(ctx, out, d, err, go) }
            } catch (e: Exception) {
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

    private fun install(ctx: Activity, apk: File, d: android.app.Dialog, err: TextView, go: TextView) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
                d.dismiss()
                runCatching {
                    ctx.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                    )
                }
                return
            }
            val uri = Uri.parse("content://" + ctx.packageName + ".updates/" + APK_NAME)
            val i = Intent(Intent.ACTION_VIEW)
            i.setDataAndType(uri, "application/vnd.android.package-archive")
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            d.dismiss()
            ctx.startActivity(i)
        } catch (e: Exception) {
            err.visibility = View.VISIBLE
            err.text = "مش قادر أفتح المثبّت. جرّب تاني."
            go.isEnabled = true
            go.text = "تحديث"
        }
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
