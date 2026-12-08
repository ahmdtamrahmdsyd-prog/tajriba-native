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
    private val peerInfo = HashMap<String, Pair<android.graphics.Bitmap?, Boolean>>()
    private var meAvatar: android.graphics.Bitmap? = null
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
                listError = "مش عارفين اسم المستخدم بتاع الحساب ده (uid: " + (Store.uid() ?: "?") + "). الملف users/<uid> مفيهوش username والمستند مش موجود في usernames كمان."
                render()
                return@resolveUsername
            }
            Store.presence(uname, true)
            loadMeAvatar(uname)
            listenIncomingCalls(uname)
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
            status = "متصل الآن",
            rows = rows,
            storyPeers = storyPeers,
            emptyText = if (listError.isNotBlank()) listError else if (chats.isEmpty()) "مفيش محادثات في chat_user_lists/" + Store.canon(Store.meName) else ""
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
            }
        )))
    }
}

/** غرفة المحادثة النيتف: رسائل حقيقية وإرسال. */

