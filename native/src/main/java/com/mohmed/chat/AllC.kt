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

/** خلفية المحادثة: تدرج بنفسجي داكن + نمط نقطي خفيف زي واتساب، البابلز تفضل مقروءة. */
class ChatPatternBg : android.graphics.drawable.Drawable() {
    private val base = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val tile = android.graphics.Bitmap.createBitmap(56, 56, android.graphics.Bitmap.Config.ARGB_8888)

    init {
        val c = android.graphics.Canvas(tile)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = 0x1FA78BFA
        c.drawCircle(14f, 14f, 1.7f, p)
        c.drawCircle(42f, 42f, 1.7f, p)
        p.color = 0x12A78BFA
        c.drawCircle(42f, 14f, 1.2f, p)
        c.drawCircle(14f, 42f, 1.2f, p)
    }

    override fun draw(canvas: android.graphics.Canvas) {
        val r = bounds
        if (r.isEmpty) return
        val g = android.graphics.LinearGradient(
            0f, r.top.toFloat(), 0f, r.bottom.toFloat(),
            intArrayOf(0xFF150E2A.toInt(), 0xFF0A0713.toInt(), 0xFF07060F.toInt()),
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

    private var ringtone: android.media.Ringtone? = null
    private var callId: String = ""
    private var callerName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        callId = intent.getStringExtra("call_id").orEmpty()
        callerName = intent.getStringExtra("caller_name").orEmpty().ifBlank { "مستخدم" }
        val caller = callerName
        if (intent.getBooleanExtra("auto_accept", false)) { finishCall("accepted"); return }
        if (intent.getBooleanExtra("auto_decline", false)) { finishCall("declined"); return }
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setBackgroundColor(0xFF07060F.toInt())
        root.setPadding(56, 160, 56, 96)
        setContentView(root)

        val av = TextView(this)
        av.text = caller.removePrefix("@").take(1).uppercase()
        av.typeface = NativeStyle.cairo(this, 900)
        av.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 40f)
        av.setTextColor(Color.WHITE)
        av.gravity = Gravity.CENTER
        av.background = NativeStyle.DiagGradient(
            intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), NativeStyle.dp(this, 32f)
        )
        root.addView(av, LinearLayout.LayoutParams(NativeStyle.dpi(this, 112f), NativeStyle.dpi(this, 112f)))

        val name = TextView(this)
        name.text = caller
        name.typeface = NativeStyle.cairo(this, 900)
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
        name.setTextColor(Color.WHITE)
        name.gravity = Gravity.CENTER
        val nLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        nLp.topMargin = NativeStyle.dpi(this, 26f)
        root.addView(name, nLp)

        val sub = TextView(this)
        sub.text = "مكالمة صوتية واردة..."
        sub.typeface = NativeStyle.cairo(this, 600)
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
        sub.setTextColor(0xFF94A3B8.toInt())
        sub.gravity = Gravity.CENTER
        val sLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        sLp.topMargin = NativeStyle.dpi(this, 8f)
        root.addView(sub, sLp)

        val spacer = View(this)
        root.addView(spacer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER

        val decline = TextView(this)
        decline.text = "رفض"
        decline.typeface = NativeStyle.cairo(this, 900)
        decline.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
        decline.setTextColor(Color.WHITE)
        decline.gravity = Gravity.CENTER
        decline.background = NativeStyle.Box(this, NativeStyle.dp(this, 20f), fillSolid = 0xFFBE123C.toInt())
        decline.setOnClickListener { finishCall("declined") }

        val accept = TextView(this)
        accept.text = "رد"
        accept.typeface = NativeStyle.cairo(this, 900)
        accept.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
        accept.setTextColor(Color.WHITE)
        accept.gravity = Gravity.CENTER
        accept.background = NativeStyle.Box(this, NativeStyle.dp(this, 20f), fillSolid = 0xFF059669.toInt())
        accept.setOnClickListener { finishCall("accepted") }

        val dLp = LinearLayout.LayoutParams(NativeStyle.dpi(this, 120f), NativeStyle.dpi(this, 54f))
        val aLp = LinearLayout.LayoutParams(NativeStyle.dpi(this, 120f), NativeStyle.dpi(this, 54f))
        aLp.marginStart = NativeStyle.dpi(this, 16f)
        row.addView(decline, dLp)
        row.addView(accept, aLp)
        root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        try {
            ringtone = android.media.RingtoneManager.getRingtone(
                this, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            )
            ringtone?.play()
        } catch (e: Exception) { }
    }

    private fun finishCall(state: String) {
        try { ringtone?.stop() } catch (e: Exception) { }
        // الرنه اللي شغاله من خدمة الإشعارات (لو الشاشه فتحت من إشعار والتطبيق كان مقفول)
        try { Ring.stop(this) } catch (e: Exception) { }
        try {
            val nm = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (callId.isNotBlank()) nm.cancel(callId.hashCode())
        } catch (e: Exception) { }
        if (state == "accepted") {
            // نفتح شاشة المكالمه، وهي اللي بتقرا الـoffer وتبعت الـanswer وبتشغّل الصوت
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
        }
        finish()
    }

    override fun onDestroy() {
        try { ringtone?.stop() } catch (e: Exception) { }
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
