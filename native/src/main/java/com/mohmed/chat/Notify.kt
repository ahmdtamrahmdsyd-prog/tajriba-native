package com.mohmed.chat

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * الإشعارات بنفس قنوات التطبيق القديم بالحرف: messages2 للرسايل، calls للمكالمات،
 * missed للمكالمات الفائتة. الضغط على إشعار رسالة بيفتح المحادثة نفسها.
 */
object Notify {

    const val CH_MSG = "messages2"
    const val CH_CALLS = "calls"
    const val CH_MISSED = "missed"

    fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH_MSG, "الرسائل", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                setShowBadge(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_CALLS, "المكالمات", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_MISSED, "مكالمات فائتة", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            }
        )
    }

    /** بيسأل على إذن الإشعارات لو النظام محتاجه، وبعدها بيسجّل توكن الجهاز على الحساب. */
    fun register(ctx: Context) {
        channels(ctx)
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted && ctx is android.app.Activity) {
                ctx.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 41)
            }
        }
        saveTokenNow(0)
    }

    /** توكن الجهاز بيتكتب على الحساب في فايرستور. لو الحساب لسه بيتحمّل بنستنى لحد ما يجهز. */
    fun saveTokenNow(tries: Int) {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                val uid = Store.uid()
                if (uid != null) {
                    Store.saveToken(uid, token)
                } else {
                    com.google.firebase.auth.FirebaseAuth.getInstance()
                        .addAuthStateListener(object : com.google.firebase.auth.FirebaseAuth.AuthStateListener {
                            override fun onAuthStateChanged(a: com.google.firebase.auth.FirebaseAuth) {
                                val u = a.currentUser ?: return
                                Store.saveToken(u.uid, token)
                                a.removeAuthStateListener(this)
                            }
                        })
                }
            }
            .addOnFailureListener {
                if (tries < 3) {
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        runCatching { saveTokenNow(tries + 1) }
                    }, 20000)
                }
            }
    }

    /** الإشعارات مقفوله من النظام؟ (إذن مرفوض أو القناه مقفوله) */
    fun blocked(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return true
        if (!androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = nm.getNotificationChannel(CH_MSG)
            if (ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE) return true
        }
        return false
    }

    /** بيفتح شاشة إعدادات إشعارات التطبيق. */
    fun openSettings(ctx: Context) {
        runCatching {
            val i = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            } else {
                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:" + ctx.packageName))
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }
    }

    const val SUMMARY_ID = 1001

    /** ذاكره قصيره لكل محادثه عشان الإشعار يتحدّث في مكانه زي واتساب. */
    private val histories = HashMap<String, ArrayList<NotificationCompat.MessagingStyle.Message>>()

    fun history(chatId: String): ArrayList<NotificationCompat.MessagingStyle.Message> =
        histories.getOrPut(chatId) { ArrayList() }

    fun clearHistory(chatId: String) {
        histories.remove(chatId)
    }

    /** ملخص المجموعه: لما يبقى فيه أكتر من محادثه، النظام بيجمعهم تحت التطبيق. */
    fun summary(ctx: Context, nm: NotificationManager) {
        runCatching {
            val chats = nm.activeNotifications.count {
                it.notification.group == "chats" &&
                    (it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) == 0
            }
            if (chats < 2) {
                nm.cancel(SUMMARY_ID)
                return@runCatching
            }
            val s = NotificationCompat.Builder(ctx, CH_MSG)
                .setSmallIcon(R.drawable.ic_stat_chat)
                .setColor(0xFF8B5CF6.toInt())
                .setContentTitle("دردشة")
                .setContentText("عندك رسايل جديده")
                .setGroup("chats")
                .setGroupSummary(true)
                .setAutoCancel(true)
                .build()
            nm.notify(SUMMARY_ID, s)
        }
    }
}

class MsgService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        val uid = Store.uid()
        if (uid != null) Store.saveToken(uid, token) else Notify.saveTokenNow(0)
    }

    override fun onMessageReceived(m: RemoteMessage) {
        val d = m.data
        val type = d["type"] ?: "message"
        val fromName = d["fromName"] ?: m.notification?.title ?: "رسالة جديدة"
        val text = d["text"] ?: m.notification?.body ?: ""
        val chatId = d["chatId"] ?: d["chat_id"] ?: ""
        val peerUid = d["fromUid"] ?: d["peer_uid"] ?: ""
        val callId = d["callId"] ?: ""

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Notify.channels(this)

        val open = Intent(this, ChatRoomActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("chat_id", chatId)
            putExtra("peer_uid", peerUid)
            putExtra("peer_name", fromName)
        }
        val pi = PendingIntent.getActivity(
            this, chatId.hashCode(), open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channel = when (type) {
            "call" -> Notify.CH_CALLS
            "missed" -> Notify.CH_MISSED
            else -> Notify.CH_MSG
        }
        val title = if (type == "call") "$fromName — مكالمة واردة"
        else if (type == "missed") "$fromName — مكالمة فائتة"
        else fromName

        val b = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_stat_chat)
            .setColor(0xFF8B5CF6.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
        if (type == "call" || type == "missed") {
            b.setDefaults(NotificationCompat.DEFAULT_ALL)
        } else {
            // زي واتساب: إشعار واحد لكل محادثه بيتحدّث في مكانه، مجموع تحت التطبيق، وفيه رد سريع
            val me = androidx.core.app.Person.Builder().setName(Store.meName.ifBlank { "أنا" }).build()
            val who = androidx.core.app.Person.Builder().setName(fromName.ifBlank { "مستخدم" }).build()
            val hist = Notify.history(chatId)
            hist.add(NotificationCompat.MessagingStyle.Message(
                if (text.isBlank()) "رساله جديده" else text, System.currentTimeMillis(), who))
            while (hist.size > 8) hist.removeAt(0)
            val st = NotificationCompat.MessagingStyle(me).setConversationTitle(fromName)
            for (h in hist) st.addMessage(h)
            b.setStyle(st)
            b.setGroup("chats")
            val reply = androidx.core.app.RemoteInput.Builder("reply_text").setLabel("اكتب رد…").build()
            val ri = Intent(this, ReplyReceiver::class.java).apply {
                putExtra("chat_id", chatId)
                putExtra("peer_name", fromName)
            }
            val rpi = PendingIntent.getBroadcast(
                this, ("reply" + chatId).hashCode(), ri,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            b.addAction(NotificationCompat.Action.Builder(0, "رد", rpi).addRemoteInput(reply).build())
        }
        if (type == "call") {
            // المكالمه لازم تفتح شاشة الرنين (بزرار رد ورفض) مش المحادثه
            val ring = Intent(this, IncomingCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("call_id", callId)
                putExtra("caller_name", fromName)
                putExtra("from", peerUid)
            }
            val ringPi = PendingIntent.getActivity(
                this, ("ring" + callId).hashCode(), ring,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val acc = Intent(this, IncomingCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("call_id", callId)
                putExtra("caller_name", fromName)
                putExtra("auto_accept", true)
            }
            val dec = Intent(this, IncomingCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("call_id", callId)
                putExtra("caller_name", fromName)
                putExtra("auto_decline", true)
            }
            val accPi = PendingIntent.getActivity(this, ("acc" + callId).hashCode(), acc,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val decPi = PendingIntent.getActivity(this, ("dec" + callId).hashCode(), dec,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            // الرنه والاهتزاز من الخدمه نفسها: مش مستنيين شاشة الرنين تفتح عشان تسمع
            val stopPi = PendingIntent.getBroadcast(
                this, ("stop" + callId).hashCode(),
                Intent(this, RingStopReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try { Ring.start(this) } catch (ignored: Exception) {}
            b.setDeleteIntent(stopPi)
            b.setTimeoutAfter(Ring.RING_MS)
            b.setCategory(NotificationCompat.CATEGORY_CALL)
            b.setOngoing(true)
            b.setContentIntent(ringPi)
            b.setFullScreenIntent(ringPi, true)
            // رد/رفض من الدرج من غير ما يفتح التطبيق
            b.addAction(0, "رد", accPi)
            b.addAction(0, "رفض", decPi)
        }
        val id = if (callId.isNotBlank()) callId.hashCode() else chatId.hashCode()
        if (callId.isNotBlank()) {
            try {
                nm.notify(id, b.build())
            } catch (ignored: Exception) {
            }
            return
        }
        // رساله: صورة المرسل تبقى الأيقونه الكبيره، وبعد 1.2 ثانيه نطلع الإشعار بأي حال
        val posted = java.util.concurrent.atomic.AtomicBoolean(false)
        val post = { av: android.graphics.Bitmap? ->
            if (posted.compareAndSet(false, true)) {
                runCatching {
                    if (av != null) b.setLargeIcon(av)
                    nm.notify(id, b.build())
                    Notify.summary(this, nm)
                }
            }
        }
        runCatching { Store.readChatUser(Store.canon(fromName)) { av, _ -> post(decodeAvatarB64(av)) } }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ post(null) }, 1200)
    }
}

