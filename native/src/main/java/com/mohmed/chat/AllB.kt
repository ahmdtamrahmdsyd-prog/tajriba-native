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
import android.view.WindowManager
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
    private var iBlockedThem = false
    private var theyBlockedMe = false
    private var blocksListening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        chatId = intent.getStringExtra("chat_id").orEmpty()
        // فتح المحادثه بيمسح إشعارها
        runCatching {
            val nm = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.cancel(chatId.hashCode())
            Notify.clearHistory(chatId)
        }
        peerName = intent.getStringExtra("peer_name").orEmpty().ifBlank { "المستخدم" }
        peerUid = intent.getStringExtra("peer_uid").orEmpty()
        if (Store.uid() == null || chatId.isBlank()) { finish(); return }
        content = FrameLayout(this)
        content.background = ChatPatternBg()
        setContentView(content)
        Store.listenMessages(chatId) { list -> if (alive) { msgs = list; render(); Store.diagChat(chatId, list) } }
        if (Store.meName.isBlank()) {
            Store.myProfile { row ->
                if (row != null) {
                    Store.meName = row.username
                    Store.presence(row.username, true)
                    CallRing.attach(this, row.username)
                    listenBlocks()
                }
            }
        } else {
            CallRing.attach(this, Store.meName)
            listenBlocks()
        }
        loadPeerCard()
    }

    /** الحظر زي الويب بالحرف: chat_blocks/<me>/<peer> وchat_blocks/<peer>/<me>. */
    private fun listenBlocks() {
        if (blocksListening) return
        val me = Store.canon(Store.meName)
        val peer = Store.canon(peerName)
        if (Store.meName.isBlank() || peerName.isBlank()) return
        blocksListening = true
        val db = com.google.firebase.database.FirebaseDatabase
            .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
            .getReference("chat_blocks")
        db.child(me).child(peer).addValueEventListener(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                iBlockedThem = s.value == true
                if (alive) render()
            }
            override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
        })
        db.child(peer).child(me).addValueEventListener(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                theyBlockedMe = s.value == true
                if (alive) render()
            }
            override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
        })
    }

    /** صورة وتوثيق الطرف التاني من chat_users/<username> زي الويب. */
    private fun loadPeerCard() {
        if (peerLoaded || peerUid.isBlank()) return
        peerLoaded = true
        // الصوره والتوثيق من chat_users/<@name> زي الويب (مش من users، اللي مفاتيحه uid)
        val name = peerName.ifBlank { Store.canon(peerUid) }
        Store.readChatUser(name) { av, ver ->
            peerAvatar = decodeAvatarB64(av)
            peerVerified = ver
            if (alive) render()
        }
    }

    override fun onDestroy() {
        runCatching { ChatMedia.stopVoice() }
        alive = false
        super.onDestroy()
    }

    private fun render() {
        if (!alive) return
        content.removeAllViews()
        val myUid = Store.uid()
        val list = msgs.mapNotNull { m ->
            val text = m["text"] as? String ?: ""
            val media = (m["mediaUrl"] as? String) ?: (m["audioData"] as? String)
            val dur = (m["dur"] as? Long)?.toInt() ?: ((m["dur"] as? Double)?.toInt() ?: 0)
            val type = m["type"] as? String
            val callStatus = (m["callStatus"] as? String) ?: ""
            if (text.isBlank() && media.isNullOrBlank() && callStatus.isBlank()) return@mapNotNull null
            ChatScreen.Msg(
                text = if (type == "call") Store.callLabel(callStatus, (m["dir"] as? String) ?: "") else text,
                time = clockTime((m["ts"] as? Long) ?: 0L),
                me = (m["from"] as? String) == Store.canon(Store.meName),
                mediaType = type,
                media = media,
                dur = dur,
                callStatus = callStatus
            )
        }
        val blockedNow = iBlockedThem || theyBlockedMe
        val model = ChatScreen.Model(
            blocked = blockedNow,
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
            runCatching {
                startActivity(Intent(this, CallActivity::class.java).apply {
                    putExtra("peer_name", peerName)
                    putExtra("incoming", false)
                })
            }.onFailure {
                Toast.makeText(this, "مش قادر أبدأ المكالمة دلوقتي، جرّب تاني", Toast.LENGTH_SHORT).show()
            }
        }
        // الحظر: بيقلب chat_blocks/<me>/<peer> زي زر الويب
        root.findText(if (blockedNow) "إلغاء الحظر" else "حظر")?.setOnClickListener {
            runCatching {
                com.google.firebase.database.FirebaseDatabase
                    .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
                    .getReference("chat_blocks")
                    .child(Store.canon(Store.meName))
                    .child(Store.canon(peerName))
                    .setValue(!iBlockedThem)
            }.onFailure {
                Toast.makeText(this, "مش قادر أغيّر الحظر دلوقتي", Toast.LENGTH_SHORT).show()
            }
        }

        // المشبك: اختيار صوره، ضغطها زي الويب، وبعدين إرسالها كـtype=image
        root.findText(ChatScreen.ICON_CLIP)?.setOnClickListener { pickImage() }

        val hint = root.findText(model.hint) ?: return
        val parent = hint.parent as? ViewGroup ?: return
        val idx = parent.indexOfChild(hint)
        val lp = hint.layoutParams
        val ed = ChatEditText(this)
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
        // المايك بيبقى زرار إرسال أول ما يكتب حرف، ويرجع مايك لو الحقل فضي
        val micBtn = root.findText(ChatScreen.ICON_MIC)
        ed.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val has = !s.isNullOrBlank()
                micBtn?.text = if (has) ChatScreen.ICON_SEND else ChatScreen.ICON_MIC
            }
        })
        micBtn?.setOnClickListener {
            if (!ed.text.isNullOrBlank()) send(ed)
            else startVoice()
        }
        // زرار الإيموجي بيفتح اللوحه زي الصفحه
        root.findText(ChatScreen.ICON_SMILE)?.setOnClickListener { showEmojiPanel(ed) }

        parent.removeViewAt(idx)
        parent.addView(ed, idx, lp)
    }

    /** لوحة الإيموجي زي الصفحه: شبكه 8 أعمدة فوق صندوق الكتابه. */
    private fun showEmoji(ed: EditText) {
        val d = android.app.Dialog(this)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundColor(0xFF0B1220.toInt())
        card.setPadding(NativeStyle.dpi(this, 8f), NativeStyle.dpi(this, 6f), NativeStyle.dpi(this, 8f), NativeStyle.dpi(this, 6f))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val t = NativeStyle.text(this, "إيموجي", 12f, 0xFFFFFFFF.toInt(), 900)
        t.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        head.addView(t, LinearLayout.LayoutParams(0, NativeStyle.dpi(this, 34f), 1f))
        val x = NativeStyle.text(this, "إغلاق", 11f, 0xFF94A3B8.toInt(), 800)
        x.gravity = Gravity.CENTER
        x.setOnClickListener { d.dismiss() }
        head.addView(x, LinearLayout.LayoutParams(NativeStyle.dpi(this, 70f), NativeStyle.dpi(this, 34f)))
        card.addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        val rowH = NativeStyle.dpi(this, 38f)
        var row: LinearLayout? = null
        EMOJIS.forEachIndexed { i, e ->
            if (i % 8 == 0) {
                val r = LinearLayout(this)
                r.orientation = LinearLayout.HORIZONTAL
                r.layoutDirection = View.LAYOUT_DIRECTION_RTL
                grid.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowH))
                row = r
            }
            val b = TextView(this)
            b.text = e
            b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 20f)
            b.gravity = Gravity.CENTER
            b.setOnClickListener {
                val p0 = ed.selectionStart.coerceAtLeast(0)
                ed.text.insert(p0, e)
            }
            row!!.addView(b, LinearLayout.LayoutParams(0, rowH, 1f))
        }
        val sv = android.widget.ScrollView(this)
        sv.addView(grid)
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, NativeStyle.dpi(this, 232f)))

        d.setContentView(card)
        d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFF0B1220.toInt()))
        d.window?.setGravity(Gravity.BOTTOM)
        val w = resources.displayMetrics.widthPixels
        d.window?.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
    }

    /** لوحة إيموجي فوق صندوق الكتابه: الشبكه ظاهره والكتابه وآخر رساله مش متغطيين. */
    private var emojiPanel: View? = null

    private fun firstScroll(v: View): android.widget.ScrollView? {
        if (v is android.widget.ScrollView) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val r = firstScroll(v.getChildAt(i))
                if (r != null) return r
            }
        }
        return null
    }

    private fun showEmojiPanel(ed: EditText) {
        val open = emojiPanel
        if (open != null) {
            (open.parent as? ViewGroup)?.removeView(open)
            emojiPanel = null
            return
        }
        val input = ed.parent as? ViewGroup ?: return
        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val bg = android.graphics.drawable.GradientDrawable()
        val r = NativeStyle.dp(this, 18f)
        bg.cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        bg.setColor(0xFF0B1220.toInt())
        bg.setStroke(NativeStyle.dpi(this, 1f), 0x1FFFFFFF)
        panel.background = bg

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(NativeStyle.dpi(this, 14f), 0, NativeStyle.dpi(this, 14f), 0)
        val title = NativeStyle.text(this, "إيموجي", 12f, 0xFFFFFFFF.toInt(), 900)
        head.addView(title, LinearLayout.LayoutParams(0, NativeStyle.dpi(this, 34f), 1f))
        val close = NativeStyle.text(this, "إغلاق", 11f, 0xFF94A3B8.toInt(), 800)
        close.gravity = Gravity.CENTER
        close.setOnClickListener {
            (panel.parent as? ViewGroup)?.removeView(panel)
            emojiPanel = null
        }
        head.addView(close, LinearLayout.LayoutParams(NativeStyle.dpi(this, 70f), NativeStyle.dpi(this, 34f)))
        panel.addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        grid.setPadding(NativeStyle.dpi(this, 8f), 0, NativeStyle.dpi(this, 8f), NativeStyle.dpi(this, 8f))
        val rowH = NativeStyle.dpi(this, 38f)
        var row: LinearLayout? = null
        EMOJIS.forEachIndexed { i, e ->
            if (i % 8 == 0) {
                val rl = LinearLayout(this)
                rl.orientation = LinearLayout.HORIZONTAL
                rl.layoutDirection = View.LAYOUT_DIRECTION_RTL
                grid.addView(rl, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowH))
                row = rl
            }
            val b = TextView(this)
            b.text = e
            b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
            b.gravity = Gravity.CENTER
            b.setOnClickListener {
                val at = ed.selectionStart.coerceIn(0, ed.text?.length ?: 0)
                ed.text.insert(at, e)
                ed.setSelection(at + e.length)
            }
            row!!.addView(b, LinearLayout.LayoutParams(0, rowH, 1f))
        }
        val sv = android.widget.ScrollView(this)
        sv.addView(grid)
        panel.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val wantH = NativeStyle.dpi(this, 252f)
        content.post {
            val a = IntArray(2)
            val b = IntArray(2)
            input.getLocationInWindow(a)
            content.getLocationInWindow(b)
            val rowTop = a[1] - b[1]
            val avail = (rowTop - NativeStyle.dpi(this, 10f)).coerceAtLeast(NativeStyle.dpi(this, 140f))
            val h = wantH.coerceAtMost(avail)
            val top = (rowTop - h).coerceAtLeast(0)
            val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h)
            lp.topMargin = top
            content.addView(panel, lp)
            emojiPanel = panel
            // آخر رساله تفضل فوق اللوحه: نزود مساحه تحت الرسايل بمقدار اللوحه وننزل لتحت
            val list = firstScroll(content)
            val inner = list?.getChildAt(0)
            if (inner != null) {
                inner.setPadding(inner.paddingLeft, inner.paddingTop, inner.paddingRight, h)
                list.post { list.fullScroll(View.FOCUS_DOWN) }
            }
        }
    }

    private val EMOJIS = listOf(
        "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
        "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
        "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜",
        "🤪", "🤨", "🧐", "🤓", "😎", "🥳", "😏", "😒",
        "😞", "😔", "😟", "😕", "🙁", "😣", "😖", "😫",
        "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬",
        "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥",
        "👍", "👎", "👏", "🙌", "🤝", "🙏", "💪", "✌️",
        "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
        "💔", "💯", "🔥", "✨", "🎉", "🎊", "🌹", "🌸",
        "🌙", "☀️", "⭐", "⚡", "💧", "🍀", "🎁", "🎈",
        "☕", "🍵", "🍰", "🍕", "🍔", "🍟", "🍎", "🍉"
    )

    private val REQ_IMG = 7712

    private fun pickImage() {
        runCatching {
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), REQ_IMG)
        }.onFailure {
            Toast.makeText(this, "مفيش تطبيق صور على الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_IMG || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        Toast.makeText(this, "بيتم تجهيز الصورة…", Toast.LENGTH_SHORT).show()
        Thread {
            val dataUrl = ChatMedia.compress(this, uri)
            runOnUiThread {
                if (dataUrl.isBlank()) {
                    Toast.makeText(this, "مش قادر أقرا الصورة دي، جرّب صورة تانية.", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                ChatMedia.confirm(this, dataUrl) {
                    Store.sendMedia(chatId, Store.meName, peerUid, "image", dataUrl) { err ->
                        if (err != null) Toast.makeText(this, err, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }.start()
    }

    // ===== الرسايل الصوتيه: إذن عند الضغط، تسجيل، مؤقت مع إلغاء وإرسال =====
    private var rec: android.media.MediaRecorder? = null
    private var recFile: java.io.File? = null
    private var recSecs = 0
    private var recDialog: android.app.Dialog? = null
    private var recBar: RecBar.Holder? = null
    private var recHandler: android.os.Handler? = null

    private fun startVoice() {
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 92)
            return
        }
        if (rec != null) return
        runCatching { beginRecording() }.onFailure {
            stopRecorder()
            Toast.makeText(this, "مش قادر أبدأ التسجيل، اتأكد إن المايك مش مستخدم في حاجه تانيه", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 92) return
        if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) startVoice()
        else Toast.makeText(this, "من غير إذن المايك مش هينفع أسجل رساله صوتيه", Toast.LENGTH_LONG).show()
    }

    private fun beginRecording() {
        val f = java.io.File(cacheDir, "rec_" + System.currentTimeMillis() + ".m4a")
        val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(this) else android.media.MediaRecorder()
        r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(64000)
        r.setAudioSamplingRate(44100)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        rec = r
        recFile = f
        recSecs = 0

        val bar = RecBar.show(this, { finishRecording(false) }, { finishRecording(true) })
        recBar = bar
        recDialog = bar.dialog

        val h = android.os.Handler(android.os.Looper.getMainLooper())
        recHandler = h
        bar.setTime(0)
        val tick = object : Runnable {
            override fun run() {
                recSecs++
                recBar?.setTime(recSecs)
                if (recSecs >= 120) { finishRecording(true); return }
                h.postDelayed(this, 1000)
            }
        }
        h.postDelayed(tick, 1000)

        val amp = object : Runnable {
            override fun run() {
                val rr = rec ?: return
                val v = runCatching { rr.maxAmplitude / 32767f }.getOrDefault(0f)
                recBar?.push(v)
                h.postDelayed(this, 110)
            }
        }
        h.postDelayed(amp, 110)
    }

    private fun stopRecorder() {
        recHandler?.removeCallbacksAndMessages(null)
        recHandler = null
        val r = rec
        rec = null
        if (r != null) {
            runCatching { r.stop() }
            runCatching { r.release() }
        }
    }

    private fun finishRecording(sendIt: Boolean) {
        val secs = recSecs
        stopRecorder()
        recBar?.dismiss()
        recBar = null
        recDialog?.dismiss()
        recDialog = null
        val f = recFile
        recFile = null
        if (f == null) return
        if (!sendIt || secs < 1) {
            runCatching { f.delete() }
            if (sendIt) Toast.makeText(this, "التسجيل قصير جدًا", Toast.LENGTH_SHORT).show()
            return
        }
        // لازم الملف يتقرا كمده صوتيه قبل الإرسال: لو مش مقروء يبقى التسجيل بايظ
        val retriever = android.media.MediaMetadataRetriever()
        val realMs = runCatching {
            retriever.setDataSource(f.absolutePath)
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        }.getOrDefault(0L)
        runCatching { retriever.release() }
        if (realMs < 500L) {
            runCatching { f.delete() }
            Toast.makeText(this, "التسجيل قصير جدًا أو مش سليم، جرّب تاني", Toast.LENGTH_SHORT).show()
            return
        }
        val realSecs = Math.max(1, Math.round(realMs / 1000.0).toInt())
        Thread {
            val bytes = runCatching { f.readBytes() }.getOrNull()
            runOnUiThread {
                if (!alive) { runCatching { f.delete() }; return@runOnUiThread }
                if (bytes == null || bytes.isEmpty()) {
                    Toast.makeText(this, "مش قادر أقرا التسجيل، جرّب تاني", Toast.LENGTH_SHORT).show()
                    runCatching { f.delete() }
                    return@runOnUiThread
                }
                val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                val url = "data:audio/mp4;base64," + b64
                Store.sendAudio(chatId, Store.meName, peerName, url, realSecs) { err ->
                    if (err != null) Toast.makeText(this, err, Toast.LENGTH_LONG).show()
                }
                runCatching { f.delete() }
            }
        }.start()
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
    private var myVerified = false
    private var meAvatarBmp: android.graphics.Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = FrameLayout(this)
        content.setBackgroundColor(0xFF030712.toInt())
        setContentView(content)
        Store.myProfile { row ->
            me = row
            // علامة التوثيق بتيجي من chat_users زي الهيدر
            Store.readChatUser(Store.canon(row?.username ?: "")) { _, ver ->
                if (ver != myVerified) { myVerified = ver; recreate() }
            }
            if (meAvatarBmp == null && row != null) {
                meAvatarBmp = decodeAvatarB64(row.avatar)
                if (meAvatarBmp == null) {
                    Store.readChatUser(Store.canon(row.username)) { av, _ ->
                        val b = decodeAvatarB64(av)
                        if (b != null) {
                            meAvatarBmp = b
                            recreate()
                        }
                    }
                }
            }
            content.removeAllViews()
            val m = ProfileScreen.Model(
                username = row?.username?.let { "@" + it } ?: "",
                initial = (row?.name?.firstOrNull() ?: 'U').toString(),
                avatar = meAvatarBmp,
                appLockAvailable = false,
                appLockOn = false,
                verified = myVerified
            )
            val root = ProfileScreen.build(this, m)
            content.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

            val isAdmin = Store.uid() == Auth.ADMIN_UID
            val save = root.findText(m.saveLabel)
            // الحفظ بيعمل زي الويب: كلمه مرور جديده + تغيير اسم المستخدم
            save?.setOnClickListener {
                val fields = allViews(root).filterIsInstance<EditText>()
                val newUser = fields.getOrNull(0)?.text?.toString().orEmpty().trim().removePrefix("@")
                val newPass = fields.getOrNull(1)?.text?.toString().orEmpty()
                save.isEnabled = false
                Store.saveProfile(me?.username ?: "", newUser, newPass, { err ->
                    save.isEnabled = true
                    if (err == null) {
                        android.widget.Toast.makeText(this, "تم حفظ التغييرات", android.widget.Toast.LENGTH_SHORT).show()
                        Store.myProfile { r2 -> me = r2 }
                    } else {
                        android.widget.Toast.makeText(this, err, android.widget.Toast.LENGTH_LONG).show()
                    }
                })
            }
            root.findText(ProfileScreen.ICON_XMARK)?.setOnClickListener { finish() }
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

/** سمة الدردشة: اختيار الخلفيه بيحفظ ويطبّق على المحادثه على طول. */
class ThemeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ChatLook.load(this)
        val root = ThemeScreen.build(this, ThemeScreen.Model(current = ChatLook.themeKey))
        setContentView(root)
        root.findText(ThemeScreen.ICON_XMARK)?.setOnClickListener { finish() }
        // كل تايل بيثبت سمته
        ThemeScreen.THEMES.forEach { th ->
            val lbl = root.findText(th.name) ?: return@forEach
            val apply = View.OnClickListener {
                ChatLook.save(this, th.key)
                android.widget.Toast.makeText(this, "تم تغيير خلفية المحادثة", android.widget.Toast.LENGTH_SHORT).show()
                recreate()
            }
            lbl.setOnClickListener(apply)
            (lbl.parent as? View)?.setOnClickListener(apply)
        }
        root.findText(ThemeScreen.Model().resetLabel)?.setOnClickListener {
            ChatLook.save(this, "dark")
            android.widget.Toast.makeText(this, "رجعت الخلفية الافتراضية", android.widget.Toast.LENGTH_SHORT).show()
            recreate()
        }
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
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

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
            // التركيز والكيبورد من أول ما الشاشه تفتح
            ed.requestFocus()
            ed.post {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.showSoftInput(ed, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }
        root.findText(NewChatScreen.ICON_XMARK)?.setOnClickListener { finish() }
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

class ChatEditText(ctx: android.content.Context) : EditText(ctx) {

    private fun emojiStart(s: String, cur: Int): Int {
        if (cur <= 0) return cur
        var i = if (cur >= 2 && Character.isLowSurrogate(s[cur - 1])) cur - 2 else cur - 1
        var guard = 0
        while (i > 0 && guard < 16) {
            guard++
            val cp = Character.codePointBefore(s, i)
            val joiner = cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3 || cp in 0x1F3FB..0x1F3FF
            if (joiner) {
                i -= Character.charCount(cp)
                if (cp == 0x200D && i > 0) i -= Character.charCount(Character.codePointBefore(s, i))
                continue
            }
            if (cp in 0x1F1E6..0x1F1FF) { i -= Character.charCount(cp); continue }
            break
        }
        return if (i < 0) 0 else i
    }

    private fun delOne(): Boolean {
        val t = text ?: return false
        val cur = selectionStart
        if (cur <= 0) return false
        val s = t.toString()
        val st = emojiStart(s, cur)
        t.delete(st, cur)
        setSelection(st)
        return true
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_DEL && delOne()) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreateInputConnection(outAttrs: android.view.inputmethod.EditorInfo): android.view.inputmethod.InputConnection? {
        val ic = super.onCreateInputConnection(outAttrs) ?: return null
        return object : android.view.inputmethod.InputConnectionWrapper(ic, false) {
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                if (beforeLength == 1 && afterLength == 0 && delOne()) return true
                return super.deleteSurroundingText(beforeLength, afterLength)
            }
        }
    }
}
