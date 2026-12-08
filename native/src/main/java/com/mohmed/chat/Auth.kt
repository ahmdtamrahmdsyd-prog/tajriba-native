package com.mohmed.chat

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest

/**
 * التسجيل والدخول من غير أي كلمة "محجوز": أي حد يقدر يسجّل بأي اسم.
 * لو الاسم متكرر، الحساب بياخد معرّف داخلي فريد (الاسم + رقم) والاسم الظاهر
 * بيفضل زي ما كتبه بالحرف. الدخول بالاسم بيلاقي كل الحسابات اللي بنفس الاسم
 * ويجرّبهم بكلمة المرور، فالاسم المتكرر بيدخل عادي.
 */
object Auth {

    private const val DOMAIN = "chat.mohmed.app"
    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    const val ADMIN_UID = "THSbRrw45DRY4Da4VV2aearr6Ot1"

    @Volatile
    private var enabled = true

    /** بيقرأ مفتاح تفعيل الحسابات لايف: أي تغيير من لوحة الأدمن يوصل في نفس الثانية. */
    fun watch() {
        db.collection("users").document(ADMIN_UID).addSnapshotListener { snap, _ ->
            if (snap != null) enabled = snap.getBoolean("accountsOn") ?: true
        }
    }

    /** قراءة المفتاح قبل ما نكمّل دخول أو تسجيل (مسموحة لأي مستخدم مسجل). */
    fun checkEnabled(onResult: (Boolean) -> Unit) {
        db.collection("users").document(ADMIN_UID).get()
            .addOnSuccessListener { snap ->
                enabled = snap.getBoolean("accountsOn") ?: true
                onResult(enabled)
            }
            .addOnFailureListener { onResult(enabled) }
    }

    fun signOut() {
        try { auth.signOut() } catch (e: Exception) { }
    }

    fun isEnabled(): Boolean = enabled

    fun isAdmin(name: String, uid: String?): Boolean = name == "admin" || uid == ADMIN_UID

    private fun normalize(raw: String): String = raw.trim().removePrefix("@").trim().lowercase()

    private fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(s.toByteArray())
        val sb = StringBuilder()
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    private fun emailFor(handle: String): String = sha1(handle) + "@" + DOMAIN

    private fun suffix(): String = (1000..9999).random().toString()

    fun register(rawUser: String, password: String, onDone: (String?) -> Unit) {
        val name = normalize(rawUser)
        if (name.length < 3) { onDone("الاسم قصير، ٣ حروف على الأقل"); return }
        if (!name.matches(Regex("[a-z0-9._]{3,20}"))) {
            onDone("الاسم يبقى حروف إنجليزي صغيرة أو أرقام أو . أو _ (من ٣ لـ ٢٠)")
            return
        }
        if (password.length < 6) { onDone("كلمة المرور ٦ حروف على الأقل"); return }
        if (!enabled) { onDone("التسجيل مقفول دلوقتي، جرّب بعد شوية"); return }
        db.collection("usernames").document(name).get()
            .addOnSuccessListener { snap ->
                val handle = if (snap.exists()) name + suffix() else name
                create(handle, name, password, onDone)
            }
            .addOnFailureListener { create(name, name, password, onDone) }
    }

    private fun create(handle: String, display: String, password: String, onDone: (String?) -> Unit) {
        auth.createUserWithEmailAndPassword(emailFor(handle), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    save(handle, display, onDone)
                } else {
                    val retry = display + suffix()
                    auth.createUserWithEmailAndPassword(emailFor(retry), password)
                        .addOnCompleteListener { t2 ->
                            if (t2.isSuccessful) save(retry, display, onDone)
                            else onDone("مش قادر أعمل الحساب دلوقتي، جرّب تاني")
                        }
                }
            }
    }

    private fun save(handle: String, display: String, onDone: (String?) -> Unit) {
        val u = auth.currentUser
        if (u == null) { onDone("مشكلة في إنشاء الحساب"); return }
        val profile = hashMapOf<String, Any>(
            "username" to handle,
            "name" to "@" + display,
            "display" to display,
            "avatar" to "",
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("users").document(u.uid).set(profile)
            .addOnSuccessListener {
                db.collection("usernames").document(handle)
                    .set(hashMapOf("uid" to u.uid, "name" to display, "createdAt" to System.currentTimeMillis()))
                db.collection("names").document(display)
                    .set(hashMapOf("handles" to FieldValue.arrayUnion(handle), "updatedAt" to System.currentTimeMillis()))
                onDone(null)
            }
            .addOnFailureListener { onDone("مش قادر أحفظ الحساب، جرّب تاني") }
    }

    fun login(rawUser: String, password: String, onDone: (String?) -> Unit) {
        val name = normalize(rawUser)
        if (name.isEmpty() || password.isEmpty()) { onDone("اكتب الاسم وكلمة المرور"); return }
        if (!enabled && !isAdmin(name, auth.currentUser?.uid)) {
            onDone("الدخول مقفول دلوقتي، جرّب بعد شوية")
            return
        }
        auth.signInWithEmailAndPassword(emailFor(name), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) { onDone(null); return@addOnCompleteListener }
                db.collection("names").document(name).get()
                    .addOnSuccessListener { ns ->
                        val list = (ns.get("handles") as? List<*>)?.filterIsInstance<String>()
                            ?.filter { it != name } ?: emptyList()
                        tryNext(list, 0, password, onDone)
                    }
                    .addOnFailureListener { onDone("الاسم أو كلمة المرور غلط") }
            }
    }

    private fun tryNext(handles: List<String>, i: Int, password: String, onDone: (String?) -> Unit) {
        if (i >= handles.size) { onDone("الاسم أو كلمة المرور غلط"); return }
        auth.signInWithEmailAndPassword(emailFor(handles[i]), password)
            .addOnCompleteListener { t ->
                if (t.isSuccessful) onDone(null) else tryNext(handles, i + 1, password, onDone)
            }
    }
}
