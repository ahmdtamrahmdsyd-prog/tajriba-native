    /** مكالمة واردة: بنسمع عقدة calls في الريال تايم (فايرستور بيمنع القراءة هناك). */
    private fun listenIncomingCalls(uname: String) {
        if (callsListening) return
        callsListening = true
        com.google.firebase.database.FirebaseDatabase.getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
            .getReference("calls")
            .orderByChild("callee").equalTo(uname)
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

fun clockTime(ts: Long): String =
    if (ts <= 0L) "" else SimpleDateFormat("HH:mm", Locale.US).format(Date(ts))

/** أول شاشة: الدخول النشط على نفس فايربيز، والتبويبات بتشتغل فعلاً. */
class NativeLoginActivity : Activity() {

    private var registerMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

        user?.imeOptions = EditorInfo.IME_ACTION_NEXT
        pass?.imeOptions = EditorInfo.IME_ACTION_DONE
        pass?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submitNow(user, pass, confirm); true } else false
        }
        submit?.setOnClickListener { submitNow(user, pass, confirm) }
    }

    private fun submitNow(user: EditText?, pass: EditText?, confirm: EditText?) {
        val u = user?.text?.toString()?.trim().orEmpty()
        val p = pass?.text?.toString().orEmpty()
        if (u.isBlank() || p.isBlank()) {
            Toast.makeText(this, "اكتب اسم المستخدم وكلمة المرور", Toast.LENGTH_SHORT).show()
            return
        }
        if (registerMode) {
            val c = confirm?.text?.toString().orEmpty()
            if (c != p) {
                Toast.makeText(this, "كلمتا المرور مش متطابقتين", Toast.LENGTH_LONG).show()
                return
            }
            if (p.length < 6) {
                Toast.makeText(this, "كلمة المرور لازم ٦ حروف على الأقل", Toast.LENGTH_LONG).show()
                return
            }
        }
        val done: (String?) -> Unit = { err ->
            if (err == null) {
                Auth.checkEnabled { on ->
                    if (!on) {
                        Auth.signOut()
                        Toast.makeText(this, "التسجيل مقفول دلوقتي، جرّب بعد شوية", Toast.LENGTH_LONG).show()
                    } else {
                        Notify.register(this)
                        startActivity(Intent(this, ChatListActivity::class.java))
                        finish()
                    }
                }
            } else Toast.makeText(this, err, Toast.LENGTH_LONG).show()
        }
        if (registerMode) Auth.register(u, p, done) else Auth.login(u, p, done)
    }
}

/** قايمة المحادثات النيتف على بيانات فايربيز. */
class ChatListActivity : Activity() {

    private lateinit var content: FrameLayout
    private var alive = true
    private var me: UserRow? = null
    private var chats: List<ChatRow> = emptyList()
    private var callsListening = false
    private var shownCallId: String? = null
    private val peerInfo = HashMap<String, Pair<android.graphics.Bitmap?, Boolean>>()

    /** مكالمة واردة: بنسمع مستندات calls اللي callee بتاعي وحالتها ringing. */
    private fun listenIncomingCalls(uname: String) {
        if (callsReg != null) return
        callsReg = Store.db.collection("calls")
            .whereEqualTo("callee", uname)
            .whereEqualTo("state", "ringing")
            .addSnapshotListener { snap, _ ->
                val doc = snap?.documents?.lastOrNull() ?: return@addSnapshotListener
                if (doc.id == shownCallId) return@addSnapshotListener
                shownCallId = doc.id
                val caller = doc.getString("callerName") ?: doc.getString("caller") ?: "مستخدم"
                try {
                    startActivity(Intent(this, IncomingCallActivity::class.java).apply {
                        putExtra("call_id", doc.id)
                        putExtra("caller_name", caller)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                } catch (e: Exception) { }
            }
    }
    private val peerTried = HashSet<String>()

    /** الصورة والتوثيق من نفس المكان اللي الويب بيقرأ منه: chat_users/<username> */
    private fun loadPeer(uname: String) {
        if (peerTried.contains(uname)) return
        peerTried.add(uname)
        com.google.firebase.database.FirebaseDatabase
            .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
            .getReference("chat_users").child(Store.canon(uname))
            .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                    val av = s.child("avatar").getValue(String::class.java)
                    val ver = s.child("verified").getValue(Boolean::class.java) ?: false
                    peerInfo[uname] = Pair(decodeAvatar(av), ver)
                    if (alive) render()
                }
                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
            })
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
        Auth.watch()
        Notify.register(this)
        Flags.load(this) { if (alive) render() }
        Store.myProfile { row ->
            if (alive) { me = row; render() }
            if (row != null && row.username.isNotBlank()) {
                Store.meName = row.username
                Store.presence(row.username, true)
                listenIncomingCalls(row.username)
                Store.listenChats(row.username) { list -> if (alive) { chats = list; render() } }
            }
        }
    }

    override fun onDestroy() {
        alive = false
        if (Store.meName.isNotBlank()) Store.presence(Store.meName, false)
        super.onDestroy()
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        if (!alive) return
        content.removeAllViews()
        val rows = chats.map { c ->
            loadPeer(c.peerUid)
            val info = peerInfo[c.peerUid]
            ChatListScreen.Row(
                name = c.peerName.ifBlank { "@" + c.peerUid.take(6) },
                last = c.lastText,
                time = clockTime(c.lastTs),
                unread = 0,
                online = false,
                avatar = info?.first,
                verified = info?.second ?: false
            )
        }
        val m = ChatListScreen.Model(
            meName = me?.name?.ifBlank { me?.username ?: "" } ?: "",
            meInitial = (me?.name?.firstOrNull() ?: 'U').toString(),
            status = "متصل الآن",
            rows = rows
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
            onNewChat = { if (Flags.on("newChat")) startActivity(Intent(this, NewChatActivity::class.java)) },
            onSearch = { if (Flags.on("newChat")) startActivity(Intent(this, NewChatActivity::class.java)) },
            onProfile = { if (Flags.on("profile")) startActivity(Intent(this, ProfileActivity::class.java)) }
        )))
    }
}

/** غرفة المحادثة النيتف: رسائل حقيقية وإرسال. */
class ChatRoomActivity : Activity() {

    private lateinit var content: FrameLayout
    private var alive = true
    private var chatId: String = ""
    private var peerName: String = ""
    private var peerUid: String = ""
    private var peerAvatar: android.graphics.Bitmap? = null
    private var peerVerified: Boolean = false
    private var peerLoaded = false
    private var msgs: List<Map<String, Any?>> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        chatId = intent.getStringExtra("chat_id").orEmpty()
        peerName = intent.getStringExtra("peer_name").orEmpty().ifBlank { "المستخدم" }
        peerUid = intent.getStringExtra("peer_uid").orEmpty()
        if (Store.uid() == null || chatId.isBlank()) { finish(); return }
        content = FrameLayout(this)
        content.background = ChatPatternBg()
        setContentView(content)
        Store.listenMessages(chatId) { list -> if (alive) { msgs = list; render() } }
        if (Store.meName.isBlank()) {
            Store.myProfile { row -> if (row != null) { Store.meName = row.username; Store.presence(row.username, true) } }
        }
        loadPeerCard()
    }

    /** صورة وتوثيق الطرف التاني من chat_users/<username> زي الويب. */
    private fun loadPeerCard() {
        if (peerLoaded || peerUid.isBlank()) return
        peerLoaded = true
        Store.db.collection("users").document(peerUid).get()
            .addOnSuccessListener { doc ->
                val uname = doc.getString("username")
                if (uname.isNullOrBlank()) return@addOnSuccessListener
                com.google.firebase.database.FirebaseDatabase.getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
                    .getReference("chat_users").child(Store.canon(uname))
                    .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                        override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                            peerAvatar = decodeAvatarB64(s.child("avatar").getValue(String::class.java))
                            peerVerified = s.child("verified").getValue(Boolean::class.java) ?: false
                            if (alive) render()
                        }
                        override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
                    })
            }
    }

    override fun onDestroy() { alive = false; super.onDestroy() }

    private fun render() {
        if (!alive) return
        content.removeAllViews()
        val myUid = Store.uid()
        val list = msgs.mapNotNull { m ->
            val text = m["text"] as? String ?: return@mapNotNull null
            if (text.isBlank()) return@mapNotNull null
            ChatScreen.Msg(text = text, time = clockTime((m["ts"] as? Long) ?: 0L), me = (m["from"] as? String) == Store.canon(Store.meName))
        }
        val model = ChatScreen.Model(
            peerName = peerName,
            status = "متصل الآن",
            online = true,
            verified = peerVerified,
            avatar = peerAvatar,
            initial = (peerName.removePrefix("@").firstOrNull() ?: 'U').uppercase(),
            msgs = list
        )
        val root = ChatScreen.build(this, model)
        content.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.findText(ChatScreen.ICON_BACK)?.setOnClickListener { finish() }
        // الشريط العلوي زي الويب: مكالمة + سمات + حظر
        root.findText(ChatScreen.ICON_PALETTE)?.setOnClickListener {
            startActivity(Intent(this, ThemeActivity::class.java))
        }
        root.findText(ChatScreen.ICON_PHONE)?.setOnClickListener {
            Toast.makeText(this, "المكالمات لسه مش متاحة في النسخة دي", Toast.LENGTH_SHORT).show()
        }

        val hint = root.findText(model.hint) ?: return
        val parent = hint.parent as? ViewGroup ?: return
        val idx = parent.indexOfChild(hint)
        val lp = hint.layoutParams
        val ed = EditText(this)
        ed.typeface = NativeStyle.cairo(this, 600)
        ed.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        ed.setTextColor(Color.WHITE)
        ed.setHintTextColor(ChatScreen.FIELD_HINT)
        ed.hint = model.hint
        ed.includeFontPadding = false
        ed.background = hint.background
        ed.setPadding(hint.paddingLeft, 0, hint.paddingRight, 0)
        ed.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        ed.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        ed.imeOptions = EditorInfo.IME_ACTION_SEND
        ed.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { send(ed); true } else false
        }
        parent.removeViewAt(idx)
        parent.addView(ed, idx, lp)
    }

    private fun send(ed: EditText) {
        val text = ed.text.toString().trim()
        if (text.isEmpty()) return
        ed.setText("")
        Store.send(chatId, Store.meName, peerUid, text) { err ->
            if (err != null) Toast.makeText(this, err, Toast.LENGTH_LONG).show()
        }
    }
}

/** الملف الشخصي: بيانات الحساب الحقيقية، والخروج. */
class ProfileActivity : Activity() {

    private var me: UserRow? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = FrameLayout(this)
        content.setBackgroundColor(0xFF030712.toInt())
        setContentView(content)
        Store.myProfile { row ->
            me = row
            content.removeAllViews()
            val m = ProfileScreen.Model(
                username = row?.username?.let { "@" + it } ?: "",
                initial = (row?.name?.firstOrNull() ?: 'U').toString(),
                appLockAvailable = false,
                appLockOn = false
            )
            val root = ProfileScreen.build(this, m)
            content.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            val isAdmin = Store.uid() == Auth.ADMIN_UID
            val save = root.findText(m.saveLabel)
            if (isAdmin) {
                save?.text = "لوحة الأدمن"
                save?.setOnClickListener { startActivity(Intent(this, AdminActivity::class.java)) }
            } else {
                save?.visibility = View.GONE
            }
            root.findText(m.logoutLabel)?.setOnClickListener {
                Store.signOut()
                startActivity(Intent(this, NativeLoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                })
                finish()
            }
        }
    }
}

/** سمة الدردشة: الشاشة المعتمدة زي ما هي. */
class ThemeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = ThemeScreen.build(this, ThemeScreen.Model())
        setContentView(root)
        root.findText(ThemeScreen.Model().resetLabel)?.setOnClickListener { finish() }
    }
}

/** محادثة جديدة: بحث حقيقي على اسم المستخدم، وبعدها بيفتح المحادثة. */
class NewChatActivity : Activity() {

    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show()
    }

    private fun show() {
        val m = NewChatScreen.Model(query = query)
        val root = NewChatScreen.build(this, m)
        setContentView(root)

        val fields = allViews(root).filterIsInstance<EditText>()
        val ed = fields.firstOrNull()
        if (ed != null) {
            ed.setText(query)
            ed.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { query = s?.toString().orEmpty() }
            })
            ed.imeOptions = EditorInfo.IME_ACTION_GO
            ed.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) { start(ed.text.toString()); true } else false
            }
        }
        root.findText(m.actionLabel)?.setOnClickListener { start(ed?.text?.toString() ?: query) }
    }

    private fun start(raw: String) {
        val name = raw.trim().removePrefix("@").trim()
        if (name.isBlank()) {
            Toast.makeText(this, "اكتب اسم المستخدم", Toast.LENGTH_SHORT).show()
            return
        }
        Store.searchUser(name) { user, err ->
            if (user == null) {
                Toast.makeText(this, err ?: "مفيش مستخدم بالاسم ده", Toast.LENGTH_LONG).show()
                return@searchUser
            }
            Store.myProfile { me ->
                if (me == null) return@myProfile
                Store.ensureChat(me.username, user.username) { chatId ->
                    startActivity(Intent(this, ChatRoomActivity::class.java).apply {
                        putExtra("chat_id", chatId)
                        putExtra("peer_uid", user.username)
                        putExtra("peer_name", "@" + user.username)
                    })
                    finish()
                }
            }
        }
    }
}

/** لوحة الأدمن: مفتاح واحد «تفعيل الحسابات» — التغيير بيوصل للتطبيق في نفس الثانية. */
class AdminActivity : Activity() {

    private var listener: com.google.firebase.firestore.ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = NativeStyle
        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF030712.toInt())
        setContentView(root)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(s.dpi(this, 18f), s.dpi(this, 26f), s.dpi(this, 18f), s.dpi(this, 18f))
        root.addView(col, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val back = TextView(this)
        back.text = "رجوع"
        back.typeface = s.cairo(this, 700)
        back.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        back.setTextColor(0xFFA78BFA.toInt())
        back.gravity = Gravity.CENTER_VERTICAL
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, s.dpi(this, 40f)
        ))

        val title = TextView(this)
        title.text = "لوحة الأدمن"
        title.typeface = s.cairo(this, 900)
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 18f)
        title.setTextColor(Color.WHITE)
        val tLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        tLp.topMargin = s.dpi(this, 10f)
        col.addView(title, tLp)

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(s.dpi(this, 16f), s.dpi(this, 14f), s.dpi(this, 16f), s.dpi(this, 14f))
        card.background = NativeStyle.Box(
            this, s.dp(this, 16f), fillSolid = 0xE60F172A.toInt(),
            strokeColor = 0x12FFFFFF, strokeWidthPx = s.dp(this, 1f)
        )
        val cLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cLp.topMargin = s.dpi(this, 18f)
        col.addView(card, cLp)

        val label = TextView(this)
        label.text = "تفعيل الحسابات"
        label.typeface = s.cairo(this, 700)
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13.5f)
        label.setTextColor(0xFFE9EEF7.toInt())
        card.addView(label)

        val hint = TextView(this)
        hint.text = "لما تقفله: مفيش تسجيل جديد ومفيش دخول جديد. اللي جوّه حسابه بيفضل زي ما هو، وأنا (الأدمن) بدخل عادي."
        hint.typeface = s.cairo(this, 600)
        hint.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11.5f)
        hint.setTextColor(0xFF94A3B8.toInt())
        val hLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        hLp.topMargin = s.dpi(this, 6f)
        card.addView(hint, hLp)

        val sw = Switch(this)
        sw.typeface = s.cairo(this, 700)
        sw.setTextColor(0xFFE9EEF7.toInt())
        sw.text = "مفتوح"
        val sLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, s.dpi(this, 48f)
        )
        sLp.topMargin = s.dpi(this, 10f)
        card.addView(sw, sLp)

        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("users").document(Auth.ADMIN_UID)
        listener = ref.addSnapshotListener { snap, _ ->
            val on = snap?.getBoolean("accountsOn") ?: true
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = on
            sw.text = if (on) "مفتوح" else "مقفول"
            sw.setOnCheckedChangeListener { _: CompoundButton, checked: Boolean ->
                sw.text = if (checked) "مفتوح" else "مقفول"
                ref.set(hashMapOf("accountsOn" to checked), com.google.firebase.firestore.SetOptions.merge())
            }
        }
    }

    override fun onDestroy() {
        listener?.remove()
        super.onDestroy()
    }
}

/** فك صورة الأفاتار (base64 من الريال تايم) إلى Bitmap. */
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        callId = intent.getStringExtra("call_id").orEmpty()
        val caller = intent.getStringExtra("caller_name").orEmpty().ifBlank { "مستخدم" }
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
            intArrayOf(0xFF8B5CF6.toInt(), 0xFF6D28D9.toInt()), NativeStyle.dp(this, 32f)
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
        if (callId.isNotBlank()) {
            com.google.firebase.database.FirebaseDatabase.getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
                .getReference("calls").child(callId).child("state").setValue(state)
        }
        if (state == "accepted") {
            Toast.makeText(this, "الصوت في المكالمة لسه مش متاح في النسخة دي", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onDestroy() {
        try { ringtone?.stop() } catch (e: Exception) { }
        super.onDestroy()
    }
}
