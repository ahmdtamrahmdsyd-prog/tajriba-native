package com.mohmed.chat

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore

/**
 * مفاتيح الميزات من السيرفر: مستند واحد app_config/flags.
 * كل حاجة مفتوحة افتراضياً، والفيديو مقفول. لو المستند مش موجود بيتعمل بالافتراضي.
 */
object Flags {

    private val defaults: Map<String, Boolean> = linkedMapOf(
        "login" to true,
        "chatList" to true,
        "chatRoom" to true,
        "profile" to true,
        "themes" to true,
        "stories" to true,
        "calls" to true,
        "newChat" to true,
        "media" to true,
        "video" to false
    )

    private var values: Map<String, Boolean> = defaults

    fun on(key: String): Boolean = values[key] ?: defaults[key] ?: true

    fun load(ctx: Context, done: () -> Unit = {}) {
        val prefs = ctx.getSharedPreferences("flags", Context.MODE_PRIVATE)
        val cached = HashMap<String, Boolean>()
        for (k in prefs.all.keys) cached[k] = prefs.getBoolean(k, false)
        if (cached.isNotEmpty()) values = defaults + cached

        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("app_config").document("flags")
        ref.get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) {
                    val remote = HashMap<String, Boolean>()
                    for ((k, v) in snap.data.orEmpty()) if (v is Boolean) remote[k] = v
                    values = defaults + remote
                    val e = prefs.edit()
                    for ((k, v) in remote) e.putBoolean(k, v)
                    e.apply()
                } else {
                    ref.set(defaults).addOnCompleteListener { }
                }
                done()
            }
            .addOnFailureListener { done() }
    }
}
