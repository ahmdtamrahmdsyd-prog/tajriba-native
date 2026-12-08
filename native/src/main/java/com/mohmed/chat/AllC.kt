package com.mohmed.chat

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.firebase.firestore.FirebaseFirestore
import android.widget.CompoundButton
import android.widget.Switch
import android.widget.Toast
import com.mohmed.chat.nativeui.ChatListScreen
import com.mohmed.chat.nativeui.ChatScreen
import com.mohmed.chat.nativeui.LoginScreen
import com.mohmed.chat.nativeui.NativeStyle
import com.mohmed.chat.nativeui.NewChatScreen
import com.mohmed.chat.nativeui.ProfileScreen
import com.mohmed.chat.nativeui.ThemeScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** كل العناصر تحت الـView بالترتيب. */
fun decodeAvatarB64(raw: String?): android.graphics.Bitmap? {
    if (raw.isNullOrBlank()) return null
    return try {
        val b64 = if (raw.contains(",")) raw.substringAfter(",") else raw
        val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) { null }
}

/** خلفية المحادثة المختاره من شاشة السمات — محفوظه على الجهاز. */
object ChatLook {
    private const val PREFS = "app_look"
    private const val KEY = "chat_theme"

    @Volatile var themeKey: String = "dark"

    fun load(ctx: android.content.Context) {
        themeKey = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getString(KEY, "dark") ?: "dark"
    }

    fun save(ctx: android.content.Context, key: String) {
        themeKey = key
        ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(KEY, key).apply()
    }
}

/** خلفية المحادثة: تدرج بنفسجي داكن + نمط نقطي خفيف زي واتساب، البابلز تفضل مقروءة. */
class ChatPatternBg : android.graphics.drawable.Drawable() {
    private val base = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val tile = android.graphics.Bitmap.createBitmap(56, 56, android.graphics.Bitmap.Config.ARGB_8888)

    init {
        val c = android.graphics.Canvas(tile)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = Theme.color("chat_dot", 0x0CA78BFA)
        c.drawCircle(14f, 14f, 1.4f, p)
        c.drawCircle(42f, 42f, 1.4f, p)
        p.color = Theme.color("chat_dot_soft", 0x07A78BFA)
        c.drawCircle(42f, 14f, 1f, p)
        c.drawCircle(14f, 42f, 1f, p)
    }

    /** ألوان التدرج: سمة المستخدم لو مختار غير الداكن، وإلا من مستند الثيم */
    private fun stops(): IntArray {
        val th = ThemeScreen.THEMES.firstOrNull { it.key == ChatLook.themeKey && it.key != "dark" }
        if (th != null) return th.stops
        return intArrayOf(
            Theme.color("chat_bg_top", 0xFF100D22.toInt()),
            Theme.color("chat_bg_mid", 0xFF08060F.toInt()),
            Theme.color("chat_bg_bottom", 0xFF050508.toInt())
        )
    }

    override fun draw(canvas: android.graphics.Canvas) {
        val r = bounds
        if (r.isEmpty) return
        val g = android.graphics.LinearGradient(
            0f, r.top.toFloat(), 0f, r.bottom.toFloat(),
            stops(),
            floatArrayOf(0f, 0.55f, 1f), android.graphics.Shader.TileMode.CLAMP
        )
        base.shader = g
        canvas.drawRect(r, base)
        val sp = android.graphics.Paint()
        sp.shader = android.graphics.BitmapShader(
            tile, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT
        )
        canvas.drawRect(r, sp)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
}

/** شاشة المكالمة الواردة: بترن وبتعرض المتصل، والرد/الرفض بيتكتبوا في مستند المكالمة. */
class IncomingCallActivity : Activity() {

    private var callId: String = ""
    private var callerName: String = ""
    private var finished = false
    private val timeout = android.os.Handler(android.os.Looper.getMainLooper())
    private val timeoutRun = Runnable { if (!finished) finishCall("missed") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        callId = intent.getStringExtra("call_id").orEmpty()
        callerName = intent.getStringExtra("caller_name").orEmpty().ifBlank { "مستخدم" }
        if (intent.getBooleanExtra("auto_accept", false)) { finishCall("accepted"); return }
        if (intent.getBooleanExtra("auto_decline", false)) { finishCall("declined"); return }
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        CallScreenUi.build(
            ctx = this,
            peerName = callerName,
            state = "مكالمة صوتية واردة...",
            incoming = true,
            onAccept = { finishCall("accepted") },
            onReject = { finishCall("declined") }
        )
        try { Ring.stop(this) } catch (ignored: Exception) {}
        timeout.postDelayed(timeoutRun, Ring.RING_MS)
    }

    private fun finishCall(state: String) {
        if (finished) return
        finished = true
        timeout.removeCallbacks(timeoutRun)
        // الرنه والاهتزاز يتقفلوا الأول، وبعدين الإشعار: من غير ما نعتمد على مسح الإشعار
        try {
            val v = getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
            v.cancel()
        } catch (e: Exception) { }
        try { Ring.stop(this) } catch (e: Exception) { }
        try {
            val nm = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (callId.isNotBlank()) {
                nm.cancel(callId.hashCode())
                nm.cancel(("ring" + callId).hashCode())
            }
        } catch (e: Exception) { }
        if (state == "accepted") {
            startActivity(Intent(this, CallActivity::class.java).apply {
                putExtra("call_id", callId)
                putExtra("peer_name", callerName)
                putExtra("incoming", true)
            })
        } else if (callId.isNotBlank()) {
            runCatching {
                com.google.firebase.database.FirebaseDatabase
                    .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
                    .getReference("calls").child(callId).child("state").setValue(state)
            }
            // سطر المكالمه في الشات: مرفوضه أو فايتة — أحمر وغير مقروءه
            when (state) {
                "declined" -> Store.logCall(callId, "rejected", 0)
                "missed" -> Store.logCall(callId, "missed", 0)
            }
        }
        finish()
    }

    override fun onDestroy() {
        timeout.removeCallbacks(timeoutRun)
        try { Ring.stop(this) } catch (e: Exception) { }
        super.onDestroy()
    }
}



/** مستمع المكالمات الوارده: واحد للتطبيق كله، بيقرا calls كلها ويفلتر بنفسه. */
object CallRing {
    private var shownId = ""
    private var attached = false

    fun attach(activity: android.app.Activity, me: String) {
        if (attached || me.isBlank()) return
        attached = true
        val db = com.google.firebase.database.FirebaseDatabase
            .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
            .getReference("calls")
        db.addValueEventListener(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                val mine = Store.canon(me)
                for (c in snap.children) {
                    val callee = c.child("callee").getValue(String::class.java) ?: continue
                    if (callee != mine) continue
                    val state = c.child("state").getValue(String::class.java) ?: continue
                    if (state != "ringing") continue
                    val id = c.key ?: continue
                    if (id == shownId) continue
                    shownId = id
                    val caller = c.child("callerName").getValue(String::class.java)
                        ?: c.child("caller").getValue(String::class.java) ?: "مستخدم"
                    val i = android.content.Intent(activity, IncomingCallActivity::class.java).apply {
                        putExtra("call_id", id)
                        putExtra("caller_name", caller)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        activity.startActivity(i)
                    } catch (e: Exception) {
                        android.widget.Toast.makeText(activity, "مكالمة واردة من " + caller, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }

            override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
        })
    }
}
