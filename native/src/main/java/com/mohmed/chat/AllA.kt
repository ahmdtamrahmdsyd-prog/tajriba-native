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
fun allViews(v: View, out: MutableList<View> = ArrayList()): MutableList<View> {
    out.add(v)
    if (v is ViewGroup) for (i in 0 until v.childCount) allViews(v.getChildAt(i), out)
    return out
}

/** أول عنصر نصّي بنفس النص. */
fun View.findText(text: String): TextView? =
    allViews(this).filterIsInstance<TextView>().firstOrNull { it.text?.toString() == text }

fun clockTime(ts: Long): String {
    if (ts <= 0L) return ""
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = ts
    var h = c.get(java.util.Calendar.HOUR_OF_DAY)
    val mi = c.get(java.util.Calendar.MINUTE)
    val sfx = if (h < 12) "ص" else "م"
    if (h == 0) h = 12 else if (h > 12) h -= 12
    val mm = if (mi < 10) "0" + mi else "" + mi
    // أرقام عربيه زي الويب (toLocaleTimeString ar-EG)
    val raw = h.toString() + ":" + mm + " " + sfx
    val out = StringBuilder()
    for (ch in raw) out.append(if (ch in '0'..'9') ('٠' + (ch - '0')) else ch)
    return out.toString()
}

/** أول شاشة: الدخول النشط على نفس فايربيز، والتبويبات بتشتغل فعلاً. */
class NativeLoginActivity : Activity() {

    private var registerMode = false
    private var authRoot: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // إذن المايك من أول فتحه، مش وقت المكالمه
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 91)
            }
        }
        Auth.watch()
        if (Store.uid() != null) {
            startActivity(Intent(this, ChatListActivity::class.java))
            finish()
            return
        }
        show("", "")
    }

    /** أيقونة التطبيق نفسها (أدابتيف أو عادية) بترسم في صورة للوجو. */
    private fun logo(): Bitmap? = try {
        val d = packageManager.getApplicationIcon(packageName)
        val size = NativeStyle.dpi(this, 192f)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        d.setBounds(0, 0, size, size)
        d.draw(c)
        bmp
    } catch (e: Exception) {
        null
    }

    private fun show(keepUser: String, keepPass: String) {
        val root = LoginScreen.build(this, logo(), LoginScreen.Texts())
        setContentView(root)
        authRoot = root

        val fields = allViews(root).filterIsInstance<EditText>()
        val user = fields.getOrNull(0)
        val pass = fields.getOrNull(1)
        if (keepUser.isNotEmpty()) user?.setText(keepUser)
        if (keepPass.isNotEmpty()) pass?.setText(keepPass)

        val tabLogin = root.findText("تسجيل الدخول")
        val tabRegister = root.findText("إنشاء حساب")
        if (registerMode && tabLogin != null && tabRegister != null) {
            val bg = tabLogin.background
            tabLogin.background = tabRegister.background
            tabRegister.background = bg
            tabLogin.setTextColor(NativeStyle.TAB_OFF)
            tabRegister.setTextColor(Color.WHITE)
        }
        tabLogin?.setOnClickListener {
            if (registerMode) {
                registerMode = false
                show(user?.text?.toString().orEmpty(), pass?.text?.toString().orEmpty())
            }
        }
        tabRegister?.setOnClickListener {
            if (!registerMode) {
                registerMode = true
                show(user?.text?.toString().orEmpty(), pass?.text?.toString().orEmpty())
            }
        }

        val submit = root.findText("دخول الدردشة")
        if (registerMode) submit?.text = "إنشاء الحساب"

        var confirm: EditText? = null
        if (registerMode && pass != null) {
            val box = pass.parent as? ViewGroup
            val form = box?.parent as? ViewGroup
            if (box != null && form != null) {
                val cbox = FrameLayout(this)
                cbox.background = box.background
                val ced = EditText(this)
                ced.typeface = pass.typeface
                ced.setTextSize(TypedValue.COMPLEX_UNIT_PX, pass.textSize)
                ced.setTextColor(pass.currentTextColor)
                ced.setHintTextColor(pass.hintTextColors.defaultColor)
                ced.hint = "تأكيد كلمة المرور"
                ced.background = null
                ced.includeFontPadding = false
                ced.gravity = pass.gravity
                ced.textDirection = pass.textDirection
                ced.textAlignment = pass.textAlignment
                ced.isSingleLine = true
                ced.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                val cLp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                cLp.leftMargin = NativeStyle.dpi(this, 16f)
                cLp.rightMargin = NativeStyle.dpi(this, 16f)
                cbox.addView(ced, cLp)
                val lp = LinearLayout.LayoutParams(box.layoutParams.width, box.layoutParams.height)
                lp.topMargin = NativeStyle.dpi(this, 12f)
                form.addView(cbox, form.indexOfChild(box) + 1, lp)
                confirm = ced
            }
        }

        // الاسم متاح ولا لأ: بنسأل وانت بتكتب (بعد وقفه قصيره) مش بعد ما تخلص
        var userStatus: TextView? = null
        if (registerMode && user != null) {
            val ubox = user.parent as? ViewGroup
            val uform = ubox?.parent as? ViewGroup
            if (ubox != null && uform != null) {
                val st = NativeStyle.text(this, "", 10.5f, 0xFF94A3B8.toInt(), 700)
                st.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
                st.setPadding(NativeStyle.dpi(this, 16f), 0, NativeStyle.dpi(this, 16f), 0)
                val stLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(this, 20f))
                stLp.topMargin = NativeStyle.dpi(this, 6f)
                uform.addView(st, uform.indexOfChild(ubox) + 1, stLp)
                userStatus = st
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                var pending: Runnable? = null
                user.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        pending?.let { handler.removeCallbacks(it) }
                        val raw = s?.toString().orEmpty().trim()
                        if (raw.isEmpty()) { st.text = ""; return }
                        val job = Runnable {
                            Store.checkUsername(raw) { ok, msg ->
                                st.text = msg
                                st.setTextColor(if (ok) 0xFF4ADE80.toInt() else 0xFFF87171.toInt())
                            }
                        }
                        pending = job
                        handler.postDelayed(job, 450)
                    }
                })
            }
        }

        user?.imeOptions = EditorInfo.IME_ACTION_NEXT
        pass?.imeOptions = EditorInfo.IME_ACTION_DONE
        pass?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submitNow(user, pass, confirm); true } else false
        }
        submit?.setOnClickListener { submitNow(user, pass, confirm) }
    }

    /** الخطأ بيتكتب في سطر أحمر تحت الخانات، مش في توست. */
    private fun authError(msg: String) {
        val t = authRoot?.let { r ->
            allViews(r).filterIsInstance<TextView>().firstOrNull { it.tag == "authError" }
        }
        t?.text = msg
        t?.visibility = if (msg.isBlank()) View.GONE else View.VISIBLE
    }

    private fun submitNow(user: EditText?, pass: EditText?, confirm: EditText?) {
        authError("")
        val u = user?.text?.toString()?.trim().orEmpty()
        val p = pass?.text?.toString().orEmpty()
        if (u.isBlank() || p.isBlank()) {
            authError("اكتب اسم المستخدم وكلمة المرور")
            return
        }
        if (registerMode) {
            val c = confirm?.text?.toString().orEmpty()
            if (c != p) {
                authError("كلمتا المرور مش متطابقتين")
                return
            }
            val weak = Store.weakPassword(u, p)
            if (weak != null) {
                authError(weak ?: "")
                return
            }
        }
        val done: (String?) -> Unit = { err ->
            if (err == null) {
                Auth.checkEnabled { on ->
                    if (!on) {
                        Auth.signOut()
                        authError("التسجيل مقفول دلوقتي، جرّب بعد شوية")
                    } else {
                        Notify.register(this)
                        startActivity(Intent(this, ChatListActivity::class.java))
                        finish()
                    }
                }
            } else authError(err ?: "")
        }
        if (registerMode) Auth.register(u, p, done) else Auth.login(u, p, done)
    }
}

/** قايمة المحادثات النيتف على بيانات فايربيز. */
class ChatListActivity : Activity() {
    private val peerInfo = HashMap<String, Pair<android.graphics.Bitmap?, Boolean>>()
    private var meAvatar: android.graphics.Bitmap? = null
    private var meVerified = false
    private var storyPeers: List<String> = emptyList()


    private lateinit var content: FrameLayout
    private var alive = true
    private var me: UserRow? = null
    private var chats: List<ChatRow> = emptyList()
    private var listError = ""
    private var callsListening = false
    private var shownCallId: String? = null

    /** مكالمة واردة من عقدة calls في الريال تايم (فايرستور بيمنع القراءة). */
    private fun listenIncomingCalls(uname: String) {
        if (callsListening) return
        callsListening = true
        com.google.firebase.database.FirebaseDatabase
            .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
            .getReference("calls")
            .orderByChild("callee").equalTo(Store.canon(uname))
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                    for (child in snap.children) {
                        val state = child.child("state").getValue(String::class.java) ?: continue
                        if (state != "ringing") continue
                        val id = child.key ?: continue
                        if (id == shownCallId) continue
                        shownCallId = id
                        val caller = child.child("callerName").getValue(String::class.java)
                            ?: child.child("caller").getValue(String::class.java) ?: "مستخدم"
                        try {
                            startActivity(Intent(this@ChatListActivity, IncomingCallActivity::class.java).apply {
                                putExtra("call_id", id)
                                putExtra("caller_name", caller)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        } catch (e: Exception) { }
                    }
                }
                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
            })
    }

    private val peerTried = HashSet<String>()

    /** الصورة والتوثيق من نفس المكان اللي الويب بيقرأ منه: chat_users/@username */
    private fun loadPeer(uname: String, exactName: String = "") {
        if (peerTried.contains(uname)) return
        peerTried.add(uname)
        val name = if (exactName.isNotBlank()) exactName else Store.canon(uname)
        Store.readChatUser(name) { av, ver ->
            peerInfo[uname] = Pair(decodeAvatar(av), ver)
            if (alive) render()
        }
    }

    /** صورتي أنا من نفس مكان الويب: chat_users/<@name>/avatar */
    private fun loadMeAvatar(uname: String) {
        Store.readChatUser(Store.canon(uname)) { av, _ ->
            val b = decodeAvatar(av)
            if (b != null) { meAvatar = b; if (alive) render() }
        }
    }

    private fun decodeAvatar(raw: String?): android.graphics.Bitmap? {
        if (raw.isNullOrBlank()) return null
        return try {
            val b64 = if (raw.contains(",")) raw.substringAfter(",") else raw
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) { null }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.uid() == null) {
            startActivity(Intent(this, NativeLoginActivity::class.java))
            finish()
            return
        }
        content = FrameLayout(this)
        content.setBackgroundColor(0xFF030712.toInt())
        setContentView(content)
        // اللي اتحمّل في السبلا ش بيظهر في أول فريم على طول
        Store.Warm.chats?.let { if (chats.isEmpty()) chats = it }
        Store.Warm.meAvatar?.let { if (meAvatar == null) meAvatar = it }
        if (Store.Warm.peers.isNotEmpty()) {
            peerInfo.putAll(Store.Warm.peers)
            peerTried.addAll(Store.Warm.peers.keys)
        }
        Auth.watch()
        Notify.register(this)
        Flags.load(this) { if (alive) render() }
        Store.myProfile { row ->
            if (alive) { me = row; render() }
        }
        // القايمه بتتعلّق بالحساب المسجّل، مش بحقل username الاختياري
        Store.resolveUsername { uname ->
            if (!alive) return@resolveUsername
            Store.meName = uname
            if (uname.isBlank()) {
                listError = "مش عارفين اسم المستخدم بتاع الحساب ده. سجّل خروج وادخل تاني."
                render()
                return@resolveUsername
            }
            Store.presence(uname, true)
            CallRing.attach(this, uname)
            loadMeAvatar(uname)
            // علامة التوثيق من chat_users زي صفحة الحساب
            Store.readChatUser(Store.canon(uname)) { _, ver ->
                if (ver != meVerified) {
                    meVerified = ver
                    if (alive) render()
                }
            }
            Store.listenChats(uname,
                { list -> chats = list; if (alive) render() },
                { err -> listError = err; if (alive) render() })
            StoryLive.peers(uname) { list -> storyPeers = list; if (alive) render() }
        }
    }

    override fun onDestroy() {
        alive = false
        if (Store.meName.isNotBlank()) Store.presence(Store.meName, false)
        super.onDestroy()
    }

    override fun onResume() { super.onResume(); render() }

    private val REQ_STORY = 771

    /** حالتك: لو مفيش حاله نفتح الكومبوزر، ولو فيه نعرضها. نفس سلوك الويب. */
    private fun openStory() {
        StoryStore.ref(Store.meName).addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                val url = snap.child("mediaUrl").getValue(String::class.java)
                if (url.isNullOrBlank()) {
                    runCatching {
                        startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), REQ_STORY)
                    }
                } else {
                    startActivity(Intent(this@ChatListActivity, StoryViewerActivity::class.java)
                        .putExtra("peer", Store.meName).putExtra("data_url", url))
                }
            }
            override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
        })
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_STORY || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        val mime = contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = runCatching {
            val ins = contentResolver.openInputStream(uri)
            val b = ins?.readBytes()
            ins?.close()
            b
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) return
        val url = "data:" + mime + ";base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        startActivity(Intent(this, StoryComposerActivity::class.java).putExtra("data_url", url))
    }

    private fun render() {
        if (!alive) return
        content.removeAllViews()
        val rows = chats.map { c ->
            loadPeer(c.peerUid, c.peerName)
            val info = peerInfo[c.peerUid]
            ChatListScreen.Row(
                name = c.peerName.ifBlank { "@" + c.peerUid.take(6) },
                last = c.lastText,
                time = clockTime(c.lastTs),
                unread = 0,
                online = false,
                avatar = info?.first,
                verified = info?.second ?: false,
                peer = c.peerUid
            )
        }
        val m = ChatListScreen.Model(
            meName = me?.name?.ifBlank { me?.username ?: "" } ?: "",
            meInitial = (me?.name?.firstOrNull() ?: 'U').toString(),
            meAvatar = meAvatar,
            meVerified = meVerified,
            status = "متصل الآن",
            rows = rows,
            storyPeers = storyPeers,
            emptyText = listError,
            notifBlocked = Notify.blocked(this)
        )
        content.addView(ChatListScreen.build(this, m, ChatListScreen.Handlers(
            onRow = { i ->
                val c = chats.getOrNull(i)
                if (c != null) {
                    startActivity(Intent(this, ChatRoomActivity::class.java).apply {
                        putExtra("chat_id", c.id)
                        putExtra("peer_uid", c.peerUid)
                        putExtra("peer_name", c.peerName)
                    })
                }
            },
            onDelete = { peerUid ->
                runCatching {
                    com.google.firebase.database.FirebaseDatabase
                        .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
                        .getReference("chat_user_lists/" + Store.canon(Store.meName) + "/" + Store.canon(peerUid))
                        .removeValue()
                }
                chats = chats.filterNot { it.peerUid == peerUid }
                render()
            },
            onNewChat = { if (Flags.on("newChat")) startActivity(Intent(this, NewChatActivity::class.java)) },
            onSearch = { if (Flags.on("newChat")) startActivity(Intent(this, NewChatActivity::class.java)) },
            onProfile = { if (Flags.on("profile")) startActivity(Intent(this, ProfileActivity::class.java)) },
            onMyStory = { openStory() },
            onPeerStory = { p ->
                startActivity(Intent(this, StoryViewerActivity::class.java).putExtra("peer", p))
            },
            onNotifFix = { Notify.openSettings(this) }
        )))
    }
}

/** غرفة المحادثة النيتف: رسائل حقيقية وإرسال. */



/** سبلاش: أيقونة التطبيق الحقيقيه + رسمة محادثات، وبيسأل إذن المايك بدري. */
class SplashActivity : Activity() {
    private var went = false
    private var prog = 0f
    @Volatile private var warmDone = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // الأذونات بدري: الإشعارات والمايك قبل ما يشوف القايمه
        runCatching { Notify.register(this) }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 91)
            }
        }
        // شكل التطبيق من المستند البعيد، وآخر نسخة محفوظة لو النت واقع
        runCatching { Theme.init(this) }
        runCatching { Layout.init(this) }
        runCatching { Screens.init(this) }
        // التحميل بيمشي في الخلفيه والسبلاش ظاهر
        runCatching { Auth.watch() }
        // فحص التحديث بقى شاشه إجباريه في قائمة المحادثات، مش هنا

        val root = FrameLayout(this)
        root.background = NativeStyle.DiagGradient(
            intArrayOf(Theme.color("splash_top", 0xFF160D31.toInt()), Theme.color("splash_mid", 0xFF0A0620.toInt()), Theme.color("bg", 0xFF030712.toInt())),
            NativeStyle.dp(this, 0f)
        )
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        root.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val icon = android.widget.ImageView(this)
        val bmp = logo()
        if (bmp != null) {
            val rd = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(resources, bmp)
            rd.cornerRadius = NativeStyle.dp(this, 26f)
            icon.setImageDrawable(rd)
        } else {
            runCatching { icon.setImageDrawable(applicationInfo.loadIcon(packageManager)) }
        }
        // هاله بنفسجيه ورا الأيقونه
        val iconWrap = FrameLayout(this)
        val glow = View(this)
        val gd = android.graphics.drawable.GradientDrawable()
        gd.shape = android.graphics.drawable.GradientDrawable.OVAL
        gd.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT)
        gd.gradientRadius = NativeStyle.dp(this, 100f)
        gd.colors = intArrayOf(Theme.color("splash_glow", 0x5C8B5CF6), Theme.color("splash_glow_end", 0x008B5CF6))
        glow.background = gd
        iconWrap.addView(glow, FrameLayout.LayoutParams(NativeStyle.dpi(this, 210f), NativeStyle.dpi(this, 210f), Gravity.CENTER))
        iconWrap.addView(icon, FrameLayout.LayoutParams(NativeStyle.dpi(this, 96f), NativeStyle.dpi(this, 96f), Gravity.CENTER))
        col.addView(iconWrap, LinearLayout.LayoutParams(NativeStyle.dpi(this, 210f), NativeStyle.dpi(this, 210f)))

        val name = NativeStyle.text(this, Layout.text("splash.name", "دردشة"), 24f, 0xFFFFFFFF.toInt(), 900)
        name.gravity = Gravity.CENTER
        val nLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        nLp.topMargin = NativeStyle.dpi(this, 16f)
        col.addView(name, nLp)

        val hint = NativeStyle.text(this, Layout.text("splash.line", "بنجهّز شاشتك…"), 11.5f, 0xFF8B93A7.toInt(), 600)
        hint.gravity = Gravity.CENTER
        val hLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        hLp.topMargin = NativeStyle.dpi(this, 14f)
        col.addView(hint, hLp)

        // شريط تقدم حقيقي: بيمشي على خطوات فعليه (الحساب ← بيانات المستخدم) مش على تايمر ثابت
        val trackW = NativeStyle.dpi(this, 148f)
        val track = FrameLayout(this)
        track.background = NativeStyle.Box(this, NativeStyle.dp(this, 2f), fillSolid = 0x33FFFFFF)
        val fillBar = View(this)
        fillBar.background = NativeStyle.Box(this, NativeStyle.dp(this, 2f), fillSolid = Theme.color("accent", 0xFFA78BFA.toInt()))
        track.addView(fillBar, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT))
        val tLp = LinearLayout.LayoutParams(trackW, NativeStyle.dpi(this, 3f))
        tLp.topMargin = NativeStyle.dpi(this, 16f)
        col.addView(track, tLp)

        setContentView(root)
        root.alpha = 0f
        root.animate().alpha(1f).setDuration(260).start()

        runCatching { Store.myProfile { r -> if (r != null && Store.meName.isBlank()) Store.meName = r.username } }
        // التحميل المسبق: القايمه والصور ومستندات الشكل بتتجهز والسبلا ش ظاهر.
        // بنستنى الدخول يخلص الأول، وبنجرّب كذا مره قبل ما نسيب الحرس يعدّي.
        runCatching {
            val h = android.os.Handler(android.os.Looper.getMainLooper())
            var tries = 0
            lateinit var tryWarm: Runnable
            tryWarm = Runnable {
                if (warmDone) return@Runnable
                Store.resolveUsername { uname ->
                    if (uname.isNotBlank()) {
                        Store.meName = uname
                        Store.warm(uname) { warmDone = true }
                    } else {
                        tries++
                        if (tries < 10) h.postDelayed(tryWarm, 250L) else warmDone = true
                    }
                }
            }
            h.postDelayed(tryWarm, 120L)
        }
        val started = android.os.SystemClock.elapsedRealtime()
        val ui = android.os.Handler(android.os.Looper.getMainLooper())
        val step = object : Runnable {
            override fun run() {
                var p = 0.10f
                if (Store.uid() != null) p = 0.45f
                if (Store.uid() != null && Store.meName.isNotBlank()) p = 0.65f
                if (Store.Warm.chats != null) p = 0.85f
                if (warmDone) p = 1f
                if (p > prog) {
                    prog = p
                    fillBar.layoutParams = FrameLayout.LayoutParams(
                        (trackW * prog).toInt(), ViewGroup.LayoutParams.MATCH_PARENT)
                }
                hint.text = if (prog >= 1f) Layout.text("splash.ready", "جاهز")
                else if (Store.uid() == null) Layout.text("splash.line", "بنجهّز شاشتك…")
                else Layout.text("splash.loading", "بنجيب بياناتك…")
                val el = android.os.SystemClock.elapsedRealtime() - started
                // الحرس: الشبكه البطيئه ما تعلّقش المستخدم (6 ثواني بالكتير)، ومن غير حساب على طول للدخول
                // بنطلع لما كل حاجه تبقى جاهزه، وبعد أقل مده معقوله، وحرس للشبكه البطيئه
                if ((prog >= 1f && el >= 900L) || el > 5000L) { go(); return }
                ui.postDelayed(this, 90L)
            }
        }
        ui.postDelayed(step, 90L)
    }

    private fun logo(): Bitmap? = try {
        val d = packageManager.getApplicationIcon(packageName)
        val size = NativeStyle.dpi(this, 192f)
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        d.setBounds(0, 0, size, size)
        d.draw(c)
        b
    } catch (e: Exception) {
        null
    }

    private fun go() {
        if (went || isFinishing) return
        went = true
        val next = if (Store.uid() != null) ChatListActivity::class.java else NativeLoginActivity::class.java
        startActivity(Intent(this, next))
        finish()
    }
}
