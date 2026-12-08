package com.mohmed.chat

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.database.FirebaseDatabase

/** حالات المستخدم: نفس عقد الويب — chat_stories/<@name> = {mediaUrl, time, views}. */
object StoryStore {
    const val RTDB = "https://mohmed-e9bc6-default-rtdb.firebaseio.com"

    fun ref(name: String) =
        FirebaseDatabase.getInstance(RTDB).getReference("chat_stories/" + Store.canon(name))

    fun decode(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val b64 = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun publish(name: String, dataUrl: String) {
        val node = HashMap<String, Any>()
        node["mediaUrl"] = dataUrl
        node["time"] = System.currentTimeMillis()
        node["views"] = HashMap<String, Any>()
        ref(name).setValue(node)
    }

    fun remove(name: String) {
        ref(name).removeValue()
    }
}

/** معاينة الحالة قبل النشر: صوره + زرار "نشر الحالة الآن". */
class StoryComposerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("data_url")
        if (url.isNullOrBlank()) { finish(); return }

        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF000000.toInt())

        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        img.setImageBitmap(StoryStore.decode(url))
        root.addView(img, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val close = TextView(this)
        close.text = "\u00D7"
        close.textSize = 26f
        close.setTextColor(0xFFFFFFFF.toInt())
        close.gravity = Gravity.CENTER
        val closeLp = FrameLayout.LayoutParams(dpi(44), dpi(44))
        closeLp.gravity = Gravity.TOP or Gravity.LEFT
        closeLp.leftMargin = dpi(12)
        closeLp.topMargin = dpi(28)
        close.setOnClickListener { finish() }
        root.addView(close, closeLp)

        val publish = TextView(this)
        publish.text = "نشر الحالة الآن"
        publish.textSize = 13f
        publish.setTextColor(0xFFFFFFFF.toInt())
        publish.gravity = Gravity.CENTER
        publish.setPadding(dpi(22), dpi(12), dpi(22), dpi(12))
        publish.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
            intArrayOf(0xFF8B5CF6.toInt(), 0xFF7C3AED.toInt()), dpi(16).toFloat())
        val pLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        pLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        pLp.bottomMargin = dpi(36)
        publish.setOnClickListener {
            publish.isEnabled = false
            publish.text = "جاري النشر..."
            val me = Store.meName
            if (me.isBlank()) {
                Toast.makeText(this, "فشل نشر الحالة، تأكد من اتصال الإنترنت.", Toast.LENGTH_SHORT).show()
                publish.isEnabled = true
                publish.text = "نشر الحالة الآن"
                return@setOnClickListener
            }
            runCatching { StoryStore.publish(me, url) }
                .onSuccess {
                    Toast.makeText(this, "تم نشر حالتك", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .onFailure {
                    Toast.makeText(this, "فشل نشر الحالة، تأكد من اتصال الإنترنت.", Toast.LENGTH_SHORT).show()
                    publish.isEnabled = true
                    publish.text = "نشر الحالة الآن"
                }
        }
        root.addView(publish, pLp)

        setContentView(root)
    }

    private fun dpi(v: Int) = (v * resources.displayMetrics.density).toInt()
}

/** عرض حالتي: الصوره + "حذف حالتي" بنفس تأكيد الويب. */
class StoryViewerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("data_url")

        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF000000.toInt())

        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        img.setImageBitmap(StoryStore.decode(url))
        root.addView(img, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val close = TextView(this)
        close.text = "\u00D7"
        close.textSize = 26f
        close.setTextColor(0xFFFFFFFF.toInt())
        close.gravity = Gravity.CENTER
        val closeLp = FrameLayout.LayoutParams(dpi(44), dpi(44))
        closeLp.gravity = Gravity.TOP or Gravity.LEFT
        closeLp.leftMargin = dpi(12)
        closeLp.topMargin = dpi(28)
        close.setOnClickListener { finish() }
        root.addView(close, closeLp)

        val del = TextView(this)
        del.text = "حذف حالتي"
        del.textSize = 12f
        del.setTextColor(0xFFFFFFFF.toInt())
        del.gravity = Gravity.CENTER
        del.setPadding(dpi(18), dpi(10), dpi(18), dpi(10))
        del.background = com.mohmed.chat.nativeui.NativeStyle.DiagGradient(
            intArrayOf(0xFFDC2626.toInt(), 0xFF9F1239.toInt()), dpi(14).toFloat())
        val dLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        dLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        dLp.bottomMargin = dpi(36)
        del.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("هل تريد حذف حالتك؟")
                .setPositiveButton("حذف") { _, _ ->
                    runCatching { StoryStore.remove(Store.meName) }
                    Toast.makeText(this, "تم حذف حالتك", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }
        root.addView(del, dLp)

        setContentView(root)
    }

    private fun dpi(v: Int) = (v * resources.displayMetrics.density).toInt()
}
