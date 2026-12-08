package com.mohmed.chat

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** رد سريع من الإشعار نفسه من غير ما التطبيق يفتح. */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val text = runCatching {
            RemoteInput.getResultsFromIntent(i)?.getCharSequence("reply_text")?.toString()
        }.getOrNull().orEmpty().trim()
        val chatId = i.getStringExtra("chat_id").orEmpty()
        val peer = i.getStringExtra("peer_name").orEmpty()
        if (text.isBlank() || chatId.isBlank()) return
        runCatching { Notify.clearHistory(chatId) }
        Store.resolveUsername { me ->
            if (me.isBlank()) return@resolveUsername
            Store.send(chatId, me, peer, text) { _ -> }
        }
    }
}
