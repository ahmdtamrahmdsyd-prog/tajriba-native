package com.mohmed.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * الحالات: نفس عقد الويب بالحرف.
 * chat_stories/<@name> = { mediaUrl, time, views/<key> = {username, avatar, seenTime},
 *                          reactions/<key> = {username, avatar, time} }
 * المفتاح زي svKey في الويب: أي حاجه مش حرف/رقم بتبقى _.
 */
object StoryLive {
    const val RTDB = "https://mohmed-e9bc6-default-rtdb.firebaseio.com"

    fun key(u: String?): String = (u ?: "").replace(Regex("[^a-zA-Z0-9]"), "_")

    fun allRef() = FirebaseDatabase.getInstance(RTDB).getReference("chat_stories")

    /** بيفضل الاسم زي ما هو (مفاتيح الريال تايم حساسه للحاله)، وبس بيضيف @ لو ناقصه. */
    fun ref(name: String) = allRef().child(if (name.startsWith("@")) name else "@" + name)

    fun decode(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val b64 = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    /** كل اللي عندهم حاله غيري، الأحدث الأول. */
    fun peers(me: String, onData: (List<String>) -> Unit) {
        allRef().addValueEventListener(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val mine = Store.canon(me)
                val list = ArrayList<Pair<String, Long>>()
                for (c in s.children) {
                    val name = c.key ?: continue
                    if (name == mine) continue
                    val url = c.child("mediaUrl").getValue(String::class.java) ?: continue
                    if (url.isBlank()) continue
                    list.add(name to (c.child("time").getValue(Long::class.java) ?: 0L))
                }
                onData(list.sortedByDescending { it.second }.map { it.first })
            }

            override fun onCancelled(e: DatabaseError) { onData(emptyList()) }
        })
    }

    fun watch(name: String, onData: (DataSnapshot) -> Unit) {
        ref(name).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { onData(s) }
            override fun onCancelled(e: DatabaseError) {}
        })
    }

    /** زي svToggleLike: بيكتب أو بيشيل قلبي أنا بس. */
    fun setLiked(peer: String, me: String, avatar: String, on: Boolean) {
        val k = key(Store.canon(me))
        val r = ref(peer).child("reactions").child(k)
        if (on) {
            r.setValue(hashMapOf(
                "username" to Store.canon(me),
                "avatar" to avatar,
                "time" to System.currentTimeMillis()
            ))
        } else {
            r.removeValue()
        }
    }

    /** زي svMarkSeen: بيتكتب مره واحده بس. */
    fun markSeen(peer: String, me: String, avatar: String) {
        val k = key(Store.canon(me))
        ref(peer).child("views").child(k).setValue(hashMapOf(
            "username" to Store.canon(me),
            "avatar" to avatar,
            "seenTime" to System.currentTimeMillis()
        ))
    }
}
