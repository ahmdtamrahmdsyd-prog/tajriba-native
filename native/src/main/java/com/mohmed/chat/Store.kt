package com.mohmed.chat

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import java.security.MessageDigest

data class UserRow(val uid: String, val username: String, val name: String, val avatar: String)

data class ChatRow(
    val id: String,
    val peerUid: String,
    val peerName: String,
    val lastText: String,
    val lastTs: Long,
    val lastFrom: String
)

/** كل التعامل مع Firebase: الحساب، الأسماء، المحادثات، الإعدادات. */
object Store {

    const val DOMAIN = "chat.mohmed.app"

    val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    fun normalize(raw: String): String = raw.trim().removePrefix("@").trim().lowercase()

    fun pretty(raw: String): String = "@" + normalize(raw)

    fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(s.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    fun emailFor(raw: String): String = sha1(normalize(raw)) + "@" + DOMAIN

    fun uid(): String? = auth.currentUser?.uid

    fun signOut() {
        try { auth.signOut() } catch (ignored: Exception) {}
    }

    private fun arabicError(e: Throwable): String {
        if (e is FirebaseAuthException) {
            return when (e.errorCode) {
                "ERROR_EMAIL_ALREADY_IN_USE" -> "الاسم ده مستخدم بالفعل، جرّب اسم تاني"
                "ERROR_INVALID_CREDENTIALS", "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD" -> "الاسم أو كلمة المرور غلط"
                "ERROR_USER_NOT_FOUND" -> "مفيش حساب بالاسم ده"
                "ERROR_WEAK_PASSWORD" -> "كلمة المرور ضعيفة، ٨ حروف على الأقل"
                "ERROR_NETWORK_REQUEST_FAILED" -> "النت واقع، جرّب تاني"
                "ERROR_TOO_MANY_REQUESTS" -> "محاولات كتير، استنى شوية وجرّب تاني"
                "ERROR_INVALID_EMAIL", "ERROR_MALFORMED_CREDENTIAL" -> "الاسم مش مقبول، استخدم حروف إنجليزي أو أرقام"
                else -> "حصلت مشكلة: " + (e.message ?: e.errorCode)
            }
        }
        return e.message ?: "حصلت مشكلة غير متوقعة"
    }


    /** رسالة مفهومة لأخطاء السيرفر بدل ما نلوم النت على طول. */
    fun serverError(e: Throwable?): String {
        if (e is FirebaseFirestoreException) {
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "السيرفر رفض العملية (صلاحيات). لو بتتكرر كلّم الأدمن"
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "النت واقع أو السيرفر مش متاح، جرّب تاني"
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "لازم تسجل دخول تاني"
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "الحاجة المطلوبة مش موجودة"
                else -> "مشكلة في السيرفر: " + e.code.name
            }
        }
        val m = e?.message ?: ""
        if (m.contains("PERMISSION_DENIED")) return "السيرفر رفض العملية (صلاحيات). لو بتتكرر كلّم الأدمن"
        if (m.contains("UNAVAILABLE") || m.contains("network", true) || m.contains("timeout", true))
            return "النت واقع أو السيرفر مش متاح، جرّب تاني"
        return "حصلت مشكلة: " + (if (m.isBlank()) "غير معروفة" else m)
    }

    /** كلمة مرور ضعيفه؟ بيرجّع رساله واضحه، أو null لو مقبوله. */
    fun weakPassword(rawUser: String, password: String): String? {
        if (password.length < 8) return "كلمة المرور ٨ حروف على الأقل"
        val p = password.lowercase()
        val common = listOf(
            "123456", "12345678", "123456789", "1234567890", "1234567", "password", "password1",
            "qwerty", "qwerty123", "111111", "abc123", "iloveyou", "admin", "admin123", "welcome",
            "123123", "000000", "pass", "12345", "654321", "letmein", "monkey", "dragon",
            "zaq12wsx", "1q2w3e4r", "asd123", "mohamed", "ahmed", "egypt", "iloveyou1", "samsung"
        )
        if (common.contains(p)) return "كلمة المرور دي شائعة جدًا، اختار كلمة أقوى"
        if (password.all { it.isDigit() }) return "كلمة المرور كلها أرقام، ضيف حروف"
        if (password.toSet().size <= 2) return "كلمة المرور مكررة، اختار كلمة أقوى"
        if (p == normalize(rawUser)) return "خلي كلمة المرور مختلفة عن اسم المستخدم"
        return null
    }

    /** هل الاسم متاح؟ بيتنادى وانت بتكتب، مش بعد ما تخلص الفورم. */
    fun checkUsername(rawUser: String, onResult: (Boolean, String) -> Unit) {
        val key = normalize(rawUser)
        if (key.isEmpty()) { onResult(false, ""); return }
        if (key.length < 3) { onResult(false, "٣ حروف على الأقل"); return }
        if (!key.matches(Regex("[a-z0-9._]{3,20}"))) {
            onResult(false, "حروف إنجليزي صغيرة أو أرقام أو . أو _ بس")
            return
        }
        db.collection("usernames").document(key).get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) onResult(false, "الاسم ده مستخدم بالفعل، جرّب اسم تاني")
                else onResult(true, "الاسم متاح")
            }
            .addOnFailureListener { onResult(false, "مش قادرين نتأكد من الاسم دلوقتي") }
    }

    fun register(rawUser: String, password: String, onDone: (String?) -> Unit) {
        val key = normalize(rawUser)
        if (key.length < 3) { onDone("الاسم قصير، ٣ حروف على الأقل"); return }
        if (!key.matches(Regex("[a-z0-9._]{3,20}"))) {
            onDone("الاسم يبقى حروف إنجليزي صغيرة أو أرقام أو . أو _ (من ٣ لـ ٢٠)")
            return
        }
        weakPassword(rawUser, password)?.let { onDone(it); return }

        db.collection("usernames").document(key).get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) {
                    onDone("الاسم ده مستخدم بالفعل، جرّب اسم تاني")
                    return@addOnSuccessListener
                }
                auth.createUserWithEmailAndPassword(emailFor(key), password)
                    .addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            onDone(arabicError(task.exception ?: Exception("خطأ")))
                            return@addOnCompleteListener
                        }
                        val u = auth.currentUser
                        if (u == null) { onDone("مشكلة في إنشاء الحساب"); return@addOnCompleteListener }
                        val profile = hashMapOf<String, Any>(
                            "username" to key,
                            "name" to pretty(key),
                            "avatar" to "",
                            "createdAt" to System.currentTimeMillis()
                        )
                        db.collection("users").document(u.uid).set(profile)
                            .addOnSuccessListener {
                                db.collection("usernames").document(key)
                                    .set(hashMapOf("uid" to u.uid, "createdAt" to System.currentTimeMillis()))
                                    .addOnSuccessListener { onDone(null) }
                                    .addOnFailureListener { e -> onDone(serverError(e)) }
                            }
                            .addOnFailureListener { e -> onDone(serverError(e)) }
                    }
            }
            .addOnFailureListener { e -> onDone(serverError(e)) }
    }

    fun login(rawUser: String, password: String, onDone: (String?) -> Unit) {
        val key = normalize(rawUser)
        if (key.isEmpty() || password.isEmpty()) { onDone("اكتب الاسم وكلمة المرور"); return }
        auth.signInWithEmailAndPassword(emailFor(key), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) onDone(null)
                else onDone(arabicError(task.exception ?: Exception("خطأ")))
            }
    }

    fun myProfile(onResult: (UserRow?) -> Unit) {
        val u = auth.currentUser ?: run { onResult(null); return }
        db.collection("users").document(u.uid).get()
            .addOnSuccessListener { d -> onResult(readUser(d)) }
            .addOnFailureListener { onResult(null) }
    }

    private fun readUser(d: DocumentSnapshot?): UserRow? {
        if (d == null || !d.exists()) return null
        return UserRow(
            d.id,
            d.getString("username") ?: "",
            d.getString("name") ?: "",
            d.getString("avatar") ?: ""
        )
    }

    fun searchUser(raw: String, onResult: (UserRow?, String?) -> Unit) {
        val key = normalize(raw)
        if (key.isEmpty()) { onResult(null, "اكتب اسم المستخدم"); return }
        db.collection("usernames").document(key).get()
            .addOnSuccessListener { snap ->
                val owner = snap.getString("uid")
                if (owner == null) { onResult(null, "مفيش حد بالاسم ده"); return@addOnSuccessListener }
                db.collection("users").document(owner).get()
                    .addOnSuccessListener { d -> onResult(readUser(d), null) }
                    .addOnFailureListener { e -> onResult(null, serverError(e)) }
            }
            .addOnFailureListener { e -> onResult(null, serverError(e)) }
    }

    /** نفس طريقة الويب: معرّف المحادثة = الاسمين بـ @ مرتبين ومفصولين بـ _ */
    fun canon(name: String): String = "@" + normalize(name)

    fun chatIdFor(a: String, b: String): String {
        val x = canon(a)
        val y = canon(b)
        return if (x < y) x + "_" + y else y + "_" + x
    }

    private fun rtdb() = com.google.firebase.database.FirebaseDatabase
        .getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com").reference

    private fun isoNow(): String {
        val f = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
        f.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return f.format(java.util.Date())
    }

    private fun timeOf(v: Any?): Long {
        return when (v) {
            is Long -> v
            is Int -> v.toLong()
            is Double -> v.toLong()
            is String -> {
                try {
                    val f = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
                    f.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    f.parse(v)?.time ?: 0L
                } catch (e: Exception) { 0L }
            }
            else -> 0L
        }
    }

    fun ensureChat(me: String, other: String, onReady: (String) -> Unit) {
        onReady(chatIdFor(me, other))
    }

    /** إرسال زي الويب بالحرف: chat_messages + chat_user_lists للطرفين + إشعار للسيرفر الوسيط */
    fun send(chatId: String, me: String, peer: String, text: String, onDone: (String?) -> Unit) {
        val rt = rtdb()
        val now = System.currentTimeMillis()
        val msg = hashMapOf<String, Any>(
            "sender" to canon(me),
            "text" to text,
            "time" to isoNow(),
            "seen" to false
        )
        rt.child("chat_messages").child(chatId).child("msgs").push().setValue(msg)
            .addOnSuccessListener {
                // زي الويب بالحرف: القايمه بتتكتب للطرفين، فأول رساله بتعمل صف عند المستقبِل فوراً
                val a = canon(me)
                val b = canon(peer)
                for (pr in arrayOf(a to b, b to a)) {
                    rt.child("chat_user_lists").child(pr.first).child(pr.second)
                        .setValue(hashMapOf("peer" to pr.second, "lastMsg" to text, "time" to now))
                }
                notifyPeer(peer, text, chatId)
                onDone(null)
            }
            .addOnFailureListener { e -> onDone("مش قادر أبعت الرسالة، جرّب تاني") }
    }

    /** إرسال صوره/فيديو زي الويب بالحرف: type + mediaUrl، قايمتين، وإشعار. */
    fun sendMedia(chatId: String, me: String, peer: String, type: String, dataUrl: String, onDone: (String?) -> Unit) {
        val rt = rtdb()
        val now = System.currentTimeMillis()
        val label = if (type == "video") "\uD83C\uDFAC فيديو" else "\uD83D\uDCF7 صورة"
        val msg = hashMapOf<String, Any>(
            "sender" to canon(me),
            "type" to type,
            "mediaUrl" to dataUrl,
            "time" to isoNow(),
            "seen" to false
        )
        rt.child("chat_messages").child(chatId).child("msgs").push().setValue(msg)
            .addOnSuccessListener {
                val a = canon(me)
                val b = canon(peer)
                for (pr in arrayOf(a to b, b to a)) {
                    rt.child("chat_user_lists").child(pr.first).child(pr.second)
                        .setValue(hashMapOf("peer" to pr.second, "lastMsg" to label, "time" to now))
                }
                notifyPeer(peer, label, chatId)
                onDone(null)
            }
            .addOnFailureListener { e -> onDone(e.message ?: "مش قادر أبعت") }
    }

    /** رساله صوتيه زي الويب بالحرف: type=audio + audioData + dur، قايمتين، وإشعار. */
    fun sendAudio(chatId: String, me: String, peer: String, dataUrl: String, dur: Int, onDone: (String?) -> Unit) {
        val rt = rtdb()
        val now = System.currentTimeMillis()
        val label = "\uD83C\uDFA4 رسالة صوتية (" + ChatMedia.fmtDur(dur) + ")"
        val msg = hashMapOf<String, Any>(
            "sender" to canon(me),
            "type" to "audio",
            "audioData" to dataUrl,
            "dur" to dur,
            "time" to isoNow(),
            "seen" to false
        )
        rt.child("chat_messages").child(chatId).child("msgs").push().setValue(msg)
            .addOnSuccessListener {
                val a = canon(me)
                val b = canon(peer)
                for (pr in arrayOf(a to b, b to a)) {
                    rt.child("chat_user_lists").child(pr.first).child(pr.second)
                        .setValue(hashMapOf("peer" to pr.second, "lastMsg" to label, "time" to now))
                }
                notifyPeer(peer, label, chatId)
                onDone(null)
            }
            .addOnFailureListener { e -> onDone("مش قادر أبعت الرساله الصوتيه، جرّب تاني") }
    }

    /** عنوان سطر المكالمه زي الويب بالحرف. */
    fun callLabel(status: String, dir: String): String = when (status) {
        "missed" -> "مكالمة صوتية فائتة"
        "rejected" -> if (dir == "out") "المكالمة اترفضت" else "مكالمة صوتية مرفوضة"
        "answered" -> if (dir == "out") "مكالمة صوتية صادرة" else "مكالمة صوتية واردة"
        "noanswer" -> "مكالمة صوتية لم يتم الرد عليها"
        "busy" -> "مكالمة صوتية — كان مشغول"
        "failed" -> "المكالمة فشلت"
        else -> "مكالمة صوتية"
    }

    /**
     * سطر المكالمه في الشات: اللي بينهي المكالمه هو اللي بيكتبه (سطر واحد لكل مكالمه)،
     * وبعدها عقدة calls بتتشال بعد شويه عشان مفيش رنه قديمه تفضل معلّقه.
     */
    fun logCall(callId: String, status: String, duration: Int) {
        if (callId.isBlank()) return
        resolveUsername { name ->
            val me = canon(name)
            if (me.isBlank() || me == "@") return@resolveUsername
            val node = rtdb().child("calls").child(callId)
            node.get().addOnSuccessListener { snap ->
                val caller = canon(snap.child("caller").getValue(String::class.java) ?: "")
                val callee = canon(snap.child("callee").getValue(String::class.java) ?: "")
                if (caller.isBlank() || callee.isBlank()) {
                    runCatching { node.removeValue() }
                    return@addOnSuccessListener
                }
                val peer = if (me == caller) callee else caller
                val dir = if (me == caller) "out" else "in"
                val label = callLabel(status, dir)
                val now = System.currentTimeMillis()
                rtdb().child("chat_messages").child(chatIdFor(me, peer)).child("msgs").push()
                    .setValue(hashMapOf<String, Any>(
                        "sender" to me,
                        "type" to "call",
                        "callStatus" to status,
                        "dir" to dir,
                        "peer" to peer,
                        "duration" to duration,
                        "time" to isoNow(),
                        "seen" to false
                    ))
                for (pr in arrayOf(me to peer, peer to me)) {
                    rtdb().child("chat_user_lists").child(pr.first).child(pr.second)
                        .setValue(hashMapOf("peer" to pr.second, "lastMsg" to label, "time" to now))
                }
                // الحذف بعد ما حالة المكالمه تتفهم من الطرف التاني
                android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed({ runCatching { node.removeValue() } }, 2500L)
            }
        }
    }

    /** إشعار للطرف التاني عن طريق نفس الريلاي اللي الويب بيستخدمه. */
    fun pushSelfTest(onDone: (String) -> Unit) {
        val user = auth.currentUser
        if (user == null) { onDone("مفيش حساب مسجل"); return }
        val out = HashMap<String, Any>()
        out["at"] = isoNow()
        db.collection("tokens").document(user.uid).get()
            .addOnSuccessListener { t ->
                val tok = t.getString("token") ?: ""
                out["hasToken"] = tok.isNotBlank()
                out["tokenHead"] = if (tok.length > 14) tok.substring(0, 14) else tok
                out["tokenLen"] = tok.length
                if (tok.isBlank()) { saveDiag(out, onDone, "مفيش توكن مخزّن"); return@addOnSuccessListener }
                user.getIdToken(false).addOnSuccessListener { tr ->
                    Thread {
                        var code = -1
                        var body = ""
                        try {
                            val c = java.net.URL("https://mado-mail-api.vercel.app/api/push").openConnection() as java.net.HttpURLConnection
                            c.requestMethod = "POST"
                            c.connectTimeout = 15000
                            c.readTimeout = 15000
                            c.setRequestProperty("Content-Type", "application/json")
                            c.setRequestProperty("Authorization", "Bearer " + tr.token)
                            c.doOutput = true
                            val j = org.json.JSONObject()
                            j.put("type", "test")
                            j.put("targetToken", tok)
                            j.put("chatId", "selftest")
                            j.put("fromUid", user.uid)
                            j.put("fromName", meName)
                            j.put("text", "اختبار")
                            c.outputStream.write(j.toString().toByteArray())
                            code = c.responseCode
                            body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
                        } catch (e: Exception) { body = e.message ?: "error" }
                        out["status"] = code
                        out["body"] = body.take(300)
                        saveDiag(out, onDone, "الريلاي رد " + code)
                    }.start()
                }.addOnFailureListener { saveDiag(out, onDone, "مش قادر أجيب صلاحيه") }
            }
            .addOnFailureListener { saveDiag(out, onDone, "مش قادر أقرا التوكن") }
    }

    private fun saveDiag(out: HashMap<String, Any>, onDone: (String) -> Unit, msg: String) {
        runCatching { rtdb().child("diag").child(uid() ?: "x").child("push").setValue(out) }
        onDone(msg)
    }
    fun notifyPeer(peer: String, text: String, chatId: String) {
        val user = auth.currentUser ?: return
        val key = normalize(peer)
        db.collection("usernames").document(key).get()
            .addOnSuccessListener { u ->
                val peerUid = u.getString("uid") ?: return@addOnSuccessListener
                if (peerUid == user.uid) return@addOnSuccessListener
                db.collection("tokens").document(peerUid).get()
                    .addOnSuccessListener { t ->
                        val tok = t.getString("token") ?: ""
                        if (tok.isBlank()) return@addOnSuccessListener
                        user.getIdToken(false).addOnSuccessListener { tr ->
                            val body = org.json.JSONObject()
                            body.put("type", "msg")
                            body.put("targetToken", tok)
                            body.put("chatId", chatId)
                            body.put("fromUid", user.uid)
                            body.put("fromName", meName)
                            body.put("text", text)
                            Thread {
                                try {
                                    val c = java.net.URL("https://mado-mail-api.vercel.app/api/push")
                                        .openConnection() as java.net.HttpURLConnection
                                    c.requestMethod = "POST"
                                    c.setRequestProperty("Content-Type", "application/json")
                                    c.setRequestProperty("Authorization", "Bearer " + tr.token)
                                    c.doOutput = true
                                    c.outputStream.use { it.write(body.toString().toByteArray()) }
                                    c.responseCode
                                    c.disconnect()
                                } catch (e: Exception) { }
                            }.start()
                        }
                    }
            }
    }

    /** إشعار مكالمه للطرف التاني: نفس الريلاي، بس type=call عشان الشاشه الكامله والرنه. */
    fun notifyCall(peer: String, callId: String) {
        val user = auth.currentUser ?: return
        val key = normalize(peer)
        db.collection("usernames").document(key).get()
            .addOnSuccessListener { u ->
                val peerUid = u.getString("uid") ?: return@addOnSuccessListener
                if (peerUid == user.uid) return@addOnSuccessListener
                db.collection("tokens").document(peerUid).get()
                    .addOnSuccessListener { t ->
                        val tok = t.getString("token") ?: ""
                        if (tok.isBlank()) return@addOnSuccessListener
                        user.getIdToken(false).addOnSuccessListener { tr ->
                            val body = org.json.JSONObject()
                            body.put("type", "call")
                            body.put("targetToken", tok)
                            body.put("callId", callId)
                            body.put("fromUid", user.uid)
                            body.put("fromName", meName)
                            Thread {
                                try {
                                    val c = java.net.URL("https://mado-mail-api.vercel.app/api/push")
                                        .openConnection() as java.net.HttpURLConnection
                                    c.requestMethod = "POST"
                                    c.connectTimeout = 15000
                                    c.readTimeout = 15000
                                    c.setRequestProperty("Content-Type", "application/json")
                                    c.setRequestProperty("Authorization", "Bearer " + tr.token)
                                    c.doOutput = true
                                    c.outputStream.use { it.write(body.toString().toByteArray()) }
                                    c.responseCode
                                    c.disconnect()
                                } catch (e: Exception) { }
                            }.start()
                        }
                    }
            }
    }

    /** تشخيص مؤقت: بيكتب آخر الرسايل اللي التطبيق شايفها في المحادثه على diag/<uid>/chat */
    fun diagChat(chatId: String, list: List<Map<String, Any?>>) {
        runCatching {
            val rows = ArrayList<HashMap<String, Any>>()
            for (m in list.takeLast(10)) {
                val t = (m["text"] as? String) ?: ""
                val media = (m["mediaUrl"] as? String) ?: (m["audioData"] as? String) ?: ""
                rows.add(hashMapOf(
                    "type" to ((m["type"] as? String) ?: ""),
                    "textLen" to t.length,
                    "mediaLen" to media.length,
                    "dur" to (m["dur"] ?: 0L)
                ))
            }
            rtdb().child("diag").child(uid() ?: "x").child("chat").setValue(hashMapOf(
                "chatId" to chatId,
                "count" to list.size,
                "at" to isoNow(),
                "rows" to rows
            ))
        }
    }

    /** اسمي اللي بيتبعت في الإشعارات */
    @Volatile
    var meName: String = ""

    /** يقرا chat_users/<name> بالاسم زي ما هو، ولو مش موجود يجرّب الحروف الصغيره (مفاتيح الريال تايم حساسه للحاله). */
    fun readChatUser(name: String, onResult: (String?, Boolean) -> Unit) {
        val rt = com.google.firebase.database.FirebaseDatabase.getInstance("https://mohmed-e9bc6-default-rtdb.firebaseio.com")
        val exact = if (name.startsWith("@")) name else "@" + name
        val lower = canon(name)
        var fellBack = false
        fun read(key: String) {
            rt.getReference("chat_users").child(key)
                .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                    override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                        if (s.exists()) {
                            onResult(
                                s.child("avatar").getValue(String::class.java),
                                s.child("verified").getValue(Boolean::class.java) ?: false
                            )
                        } else if (!fellBack && lower != key) {
                            fellBack = true
                            read(lower)
                        } else {
                            onResult(null, false)
                        }
                    }
                    override fun onCancelled(e: com.google.firebase.database.DatabaseError) {
                        if (!fellBack && lower != key) { fellBack = true; read(lower) } else onResult(null, false)
                    }
                })
        }
        read(exact)
    }

    fun listenMessages(chatId: String, onData: (List<Map<String, Any?>>) -> Unit) {
        rtdb().child("chat_messages").child(chatId).child("msgs")
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                    val list = ArrayList<Map<String, Any?>>()
                    for (c in snap.children) {
                        list.add(
                            hashMapOf(
                                "id" to c.key,
                                "from" to (c.child("sender").getValue(String::class.java) ?: ""),
                                "text" to (c.child("text").getValue(String::class.java) ?: ""),
                                "type" to c.child("type").getValue(String::class.java),
                                "mediaUrl" to c.child("mediaUrl").getValue(String::class.java),
                                "audioData" to c.child("audioData").getValue(String::class.java),
                                "dur" to (c.child("dur").getValue(Long::class.java) ?: 0L),
                                "callStatus" to (c.child("callStatus").getValue(String::class.java) ?: ""),
                                "dir" to (c.child("dir").getValue(String::class.java) ?: ""),
                                "ts" to timeOf(c.child("time").getValue()),
                                "seen" to (c.child("seen").getValue(Boolean::class.java) ?: false)
                            )
                        )
                    }
                    onData(list)
                }
                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
            })
    }

    /** كاش التحميل المسبق: القايمه وصور وتوثيق الأصحاب، بيتعمّر في السبلا ش قبل ما القايمه تفتح */
    object Warm {
        @Volatile var chats: List<ChatRow>? = null
        @Volatile var meAvatar: android.graphics.Bitmap? = null
        @Volatile var peers: MutableMap<String, Pair<android.graphics.Bitmap?, Boolean>> =
            java.util.concurrent.ConcurrentHashMap()
        @Volatile var done = false
    }

    fun decodeAvatarData(raw: String?): android.graphics.Bitmap? {
        if (raw.isNullOrBlank()) return null
        return try {
            val b64 = if (raw.contains(",")) raw.substringAfter(",") else raw
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) { null }
    }

    /** بيحمّل القايمه وصورها قبل ما شاشة المحادثات تفتح، وبيبلّغ لما الكل يبقى جاهز. */
    fun warm(me: String, onDone: () -> Unit = {}) {
        if (Warm.done) { onDone(); return }
        val pending = java.util.concurrent.atomic.AtomicInteger(0)
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val finish = {
            if (finished.compareAndSet(false, true)) { Warm.done = true; onDone() }
        }
        runCatching { readChatUser(canon(me)) { av, _ -> Warm.meAvatar = decodeAvatarData(av) } }
        listenChats(me, { list ->
            Warm.chats = list
            for (row in list) {
                if (Warm.peers.containsKey(row.peerUid)) continue
                pending.incrementAndGet()
                readChatUser(canon(row.peerUid)) { av, ver ->
                    Warm.peers[row.peerUid] = Pair(decodeAvatarData(av), ver)
                    if (pending.decrementAndGet() <= 0) finish()
                }
            }
            if (pending.get() <= 0) finish()
        }, { finish() })
    }

    fun listenChats(me: String, onData: (List<ChatRow>) -> Unit, onError: (String) -> Unit = {}) {
        val rt = rtdb()
        val merged = HashMap<String, ChatRow>()
        val publish = { onData(merged.values.sortedByDescending { it.lastTs }) }
        for (k in listOf(canon(me))) {
            rt.child("chat_user_lists").child(k)
                .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                    override fun onDataChange(snap: com.google.firebase.database.DataSnapshot) {
                        for (c in snap.children) {
                            val peer = c.child("peer").getValue(String::class.java)
                                ?: c.key ?: continue
                            val last = c.child("lastMsg").getValue(String::class.java) ?: ""
                            val ts = timeOf(c.child("time").getValue())
                            merged[peer] = ChatRow(
                                chatIdFor(normalize(me), peer),
                                normalize(peer),
                                canon(peer),
                                last,
                                ts,
                                ""
                            )
                        }
                        publish()
                    }
                    override fun onCancelled(e: com.google.firebase.database.DatabaseError) {
                        onError("مش قادرين نقرا محادثاتك دلوقتي. اتأكد من الاتصال وجرّب تاني.")
                    }
                })
        }
    }

    /** اسم المستخدم بتاع الحساب المسجّل. لو users/<uid>.username فاضي بندوّر في usernames. */
    /** نفس saveProfile بتاع الويب: كلمه مرور جديده + تغيير اسم المستخدم مع نقل بياناته. */
    fun saveProfile(oldUser: String, rawUser: String, newPass: String, onDone: (String?) -> Unit) {
        val u = auth.currentUser ?: run { onDone("مش مسجّل دخول"); return }
        val oldKey = normalize(oldUser)
        val newKey = normalize(rawUser)
        if (newKey.length < 3) { onDone("الاسم قصير، ٣ حروف على الأقل"); return }
        if (!newKey.matches(Regex("[a-z0-9._]{3,20}"))) { onDone("الاسم يبقى حروف إنجليزي صغيرة أو أرقام أو . أو _ (من ٣ لـ ٢٠)"); return }
        if (newPass.isNotBlank() && newPass.length < 6) { onDone("كلمة المرور ٦ حروف على الأقل"); return }

        val finish = { msg: String? -> onDone(msg) }

        if (newPass.isNotBlank()) {
            u.updatePassword(newPass).addOnFailureListener { e -> finish(arabicError(e)) }
        }
        if (newKey == oldKey) { finish(null); return }

        db.collection("usernames").document(newKey).get()
            .addOnSuccessListener { check ->
                if (check.exists()) { finish("اسم المستخدم مستخدم مسبقاً"); return@addOnSuccessListener }
                rtdb().child("chat_users").child(canon(oldKey)).get()
                    .addOnSuccessListener { old ->
                        val avatar = old.child("avatar").getValue(String::class.java) ?: ""
                        val verified = old.child("verified").getValue(Boolean::class.java) ?: false
                        val row = HashMap<String, Any>()
                        row["uid"] = u.uid
                        row["email"] = u.email ?: ""
                        row["createdAt"] = System.currentTimeMillis()
                        db.collection("usernames").document(newKey).set(row)
                            .addOnSuccessListener {
                                db.collection("usernames").document(oldKey).delete()
                                val node = HashMap<String, Any>()
                                node["avatar"] = avatar
                                node["verified"] = verified
                                node["online"] = true
                                rtdb().child("chat_users").child(canon(newKey)).setValue(node)
                                rtdb().child("chat_users").child(canon(oldKey)).removeValue()
                                finish(null)
                            }
                            .addOnFailureListener { e -> finish(arabicError(e)) }
                    }
                    .addOnFailureListener { e -> finish(arabicError(e)) }
            }
            .addOnFailureListener { e -> finish(arabicError(e)) }
    }

    fun resolveUsername(onResult: (String) -> Unit) {
        val u = auth.currentUser ?: run { onResult(""); return }
        db.collection("users").document(u.uid).get()
            .addOnSuccessListener { d ->
                val name = d.getString("username") ?: ""
                if (name.isNotBlank()) { onResult(normalize(name)); return@addOnSuccessListener }
                db.collection("usernames").whereEqualTo("uid", u.uid).limit(1).get()
                    .addOnSuccessListener { qs ->
                        val doc = qs.documents.firstOrNull()
                        onResult(if (doc != null) normalize(doc.id) else "")
                    }
                    .addOnFailureListener { onResult("") }
            }
            .addOnFailureListener { onResult("") }
    }

    /** الحضور: online في chat_users مع onDisconnect يرجّعه false لو التطبيق اتقفل. */
    fun presence(me: String, online: Boolean) {
        val ref = rtdb().child("chat_users").child(canon(me))
        ref.child("online").setValue(online)
        if (online) ref.child("online").onDisconnect().setValue(false)
    }

    fun watchPeerOnline(peer: String, onData: (Boolean) -> Unit) {
        rtdb().child("chat_users").child(canon(peer)).child("online")
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                    onData(s.getValue(Boolean::class.java) ?: false)
                }
                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
            })
    }

    fun isBlocked(me: String, peer: String, onData: (Boolean) -> Unit) {
        rtdb().child("chat_blocks").child(canon(me)).child(canon(peer))
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(s: com.google.firebase.database.DataSnapshot) {
                    onData(s.getValue(Boolean::class.java) ?: false)
                }
                override fun onCancelled(e: com.google.firebase.database.DatabaseError) {}
            })
    }

    fun toggleBlock(me: String, peer: String, onData: (Boolean) -> Unit) {
        val ref = rtdb().child("chat_blocks").child(canon(me)).child(canon(peer))
        ref.get().addOnSuccessListener { s ->
            val now = s.getValue(Boolean::class.java) ?: false
            ref.setValue(!now)
            onData(!now)
        }
    }

    fun saveToken(uid: String, token: String) {
        db.collection("tokens").document(uid)
            .set(hashMapOf("token" to token, "updatedAt" to System.currentTimeMillis()))
    }

    fun peerToken(peerUid: String, onToken: (String?) -> Unit) {
        db.collection("tokens").document(peerUid).get()
            .addOnSuccessListener { d -> onToken(d.getString("token")) }
            .addOnFailureListener { onToken(null) }
    }

    /** إعدادات السيرفر: الشاشات والأزرار والألوان. */
    fun listenConfig(onData: (Map<String, Any?>) -> Unit) {
        db.collection("config").document("app")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) onData(snap.data ?: emptyMap())
                else onData(emptyMap())
            }
    }

    fun configOnce(onData: (Map<String, Any?>) -> Unit) {
        db.collection("config").document("app").get()
            .addOnSuccessListener { d -> onData(if (d.exists()) d.data ?: emptyMap() else emptyMap()) }
            .addOnFailureListener { onData(emptyMap()) }
    }

    /** آخر أيقونة مختارة من السيرفر، محفوظة على الجهاز. */
    /** يحفظ الأيقونة المطلوبة من السيرفر من غير ما يغيّرها في نفس اللحظة. */
    fun saveIcon(ctx: android.content.Context, key: Any?) {
        val k = key?.toString()?.trim() ?: "1"
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .edit().putString("iconKey", k).apply()
    }

    fun cacheIcon(ctx: android.content.Context, key: Any?) {
        // بنحفظ بس. التطبيق الفعلي للأيقونة بيحصل في App.kt وقت الخلفية،
        // عشان ما يقفلش التطبيق قدام المستخدم.
        saveIcon(ctx, key)
    }

    /** الاختيار المحفوظ على الجهاز بالحرف، أو null لو لسه مفيش (تثبيت جديد). */
    fun cachedIconRaw(ctx: android.content.Context): String? =
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .getString("iconKey", null)

    fun cachedIcon(ctx: android.content.Context): String {
        val saved = cachedIconRaw(ctx)
        if (saved != null && saved.isNotBlank()) return saved
        // مفيش اختيار محفوظ (تثبيت جديد): الافتراضي هو اللي جوه النسخة نفسها،
        // فمفيش أي تبديل ولا قفلة أول ما يفتح.
        val cur = IconSwitch.current(ctx)
        return if (cur in 1..9) cur.toString() else "1"
    }

    /** لينك صفحة الويب اللي التطبيق بيعرضها (من إعدادات السيرفر). */
    fun saveWebUrl(ctx: android.content.Context, url: Any?) {
        val u = url?.toString()?.trim() ?: ""
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .edit().putString("webUrl", u).apply()
    }

    fun cachedWebUrl(ctx: android.content.Context): String =
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .getString("webUrl", "") ?: ""

    /** وضع الواجهة: "native" أو "web". */
    fun saveUi(ctx: android.content.Context, mode: Any?) {
        val m = mode?.toString()?.trim()?.lowercase() ?: ""
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .edit().putString("ui", m).apply()
    }

    fun cachedUi(ctx: android.content.Context): String =
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .getString("ui", "") ?: ""

    /** رد سريع من الإشعار: بنحفظه لحد ما الصفحه تفتح وتبعتة. */
    fun savePendingReply(ctx: android.content.Context, peer: String, name: String, text: String) {
        ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
            .edit().putString("pending_reply", peer + "\u0001" + name + "\u0001" + text).apply()
    }

    fun takePendingReply(ctx: android.content.Context): String {
        val sp = ctx.getSharedPreferences("app", android.content.Context.MODE_PRIVATE)
        val v = sp.getString("pending_reply", "") ?: ""
        if (v.isNotEmpty()) sp.edit().remove("pending_reply").apply()
        return v
    }
}


