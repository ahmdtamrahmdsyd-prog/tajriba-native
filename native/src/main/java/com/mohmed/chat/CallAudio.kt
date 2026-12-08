package com.mohmed.chat

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.View
import android.media.AudioManager
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

/**
 * صوت المكالمه: WebRTC زي الويب بالحرف — مايك + PeerConnection،
 * والتنسيق على RTDB في calls/<id> (offer / answer / state / ice).
 * الويب بيكتب على Firestore وده مرفوض بالـrules عنده، فالمسار هنا RTDB.
 */
object CallAudio {

    const val RTDB = "https://mohmed-e9bc6-default-rtdb.firebaseio.com"
    private const val TAG = "CallAudio"

    private var factory: PeerConnectionFactory? = null
    private var pc: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localTrack: AudioTrack? = null

    private var callId = ""
    private var role = "caller"
    private var peerName = ""
    private var started = false

    private var callListener: ValueEventListener? = null
    private var iceListener: ValueEventListener? = null
    private val pendingIce = ArrayList<IceCandidate>()

    var onState: ((String) -> Unit)? = null
    var onEnded: ((String) -> Unit)? = null

    fun isActive(): Boolean = started
    fun currentId(): String = callId
    fun peer(): String = peerName

    private fun db() = FirebaseDatabase.getInstance(RTDB).reference

    private fun servers(): List<PeerConnection.IceServer> = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer()
    )

    private fun init(ctx: Context) {
        if (factory != null) return
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(ctx.applicationContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
        )
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
    }

    private fun mic(ctx: Context) {
        val f = factory ?: return
        audioSource = f.createAudioSource(MediaConstraints())
        localTrack = f.createAudioTrack("audio0", audioSource)
    }

    private fun newPc(ctx: Context, myRole: String): PeerConnection? {
        val f = factory ?: return null
        val cfg = PeerConnection.RTCConfiguration(servers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            iceCandidatePoolSize = 2
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        }
        val conn = f.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                if (newState == PeerConnection.IceConnectionState.CONNECTED) onState?.invoke("متصل")
                if (newState == PeerConnection.IceConnectionState.FAILED) onState?.invoke("الاتصال فشل")
            }
            override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                if (newState == PeerConnection.PeerConnectionState.CONNECTED) onState?.invoke("متصل")
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null || callId.isBlank()) return
                val c = HashMap<String, Any>()
                c["sdpMid"] = candidate.sdpMid ?: ""
                c["sdpMLineIndex"] = candidate.sdpMLineIndex
                c["candidate"] = candidate.sdp
                val row = HashMap<String, Any>()
                row["from"] = myRole
                row["c"] = c
                row["t"] = System.currentTimeMillis()
                runCatching { db().child("calls").child(callId).child("ice").push().setValue(row) }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
            override fun onTrack(transceiver: RtpTransceiver?) {
                // صوت المكالمه بيشتغل تلقائي لما التراك ييجي
                onState?.invoke("متصل")
            }
        })
        localTrack?.let { conn?.addTrack(it, listOf("stream0")) }
        return conn
    }

    private fun writeCall(me: String, peer: String) {
        val row = HashMap<String, Any>()
        row["caller"] = Store.canon(if (role == "caller") me else peer)
        row["callee"] = Store.canon(if (role == "caller") peer else me)
        row["callerName"] = if (role == "caller") me else peer
        row["calleeName"] = if (role == "caller") peer else me
        row["state"] = if (role == "caller") "ringing" else "accepted"
        row["createdAt"] = System.currentTimeMillis()
        db().child("calls").child(callId).updateChildren(row)
    }

    /** مكالمه خارجه: مايك + offer + كتابه المستند. */
    fun startOutgoing(ctx: Context, me: String, peer: String, onReady: (String?) -> Unit) {
        if (started) { onReady("فيه مكالمه شغاله"); return }
        init(ctx)
        mic(ctx)
        callId = "c_" + Store.canon(me).replace(Regex("[^A-Za-z0-9]"), "") + "_" + System.currentTimeMillis()
        role = "caller"
        peerName = peer
        started = true
        val conn = newPc(ctx, "caller")
        if (conn == null) { started = false; onReady("مش قادر أبدأ المكالمه"); return }
        pc = conn
        writeCall(me, peer)
        // إشعار للطرف التاني عشان يرن وهو بره التطبيق أو الشاشه مقفوله
        runCatching { Store.notifyCall(peer, callId) }
        watchDoc(me)
        watchIce()
        conn.createOffer(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) { onReady("فشل إنشاء العرض"); return }
                conn.setLocalDescription(object : SdpObserver {
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onSetSuccess() {
                        val o = HashMap<String, Any>()
                        o["type"] = desc.type.canonicalForm()
                        o["sdp"] = desc.description
                        runCatching { db().child("calls").child(callId).child("offer").setValue(o) }
                        onReady(null)
                    }
                    override fun onCreateFailure(p0: String?) { onReady("فشل العرض") }
                    override fun onSetFailure(p0: String?) { onReady("فشل العرض") }
                }, desc)
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(p0: String?) { onReady("فشل إنشاء العرض") }
            override fun onSetFailure(p0: String?) { onReady("فشل العرض") }
        }, MediaConstraints())
    }

    /** رد على مكالمه جايه: نقرا الـoffer، نعمل answer، ونكتب الحاله accepted. */
    fun acceptIncoming(ctx: Context, id: String, me: String, caller: String, onReady: (String?) -> Unit) {
        if (started) { onReady("فيه مكالمه شغاله"); return }
        init(ctx)
        mic(ctx)
        callId = id
        role = "callee"
        peerName = caller
        started = true
        db().child("calls").child(id).get()
            .addOnSuccessListener { snap ->
                val offerSdp = snap.child("offer").child("sdp").getValue(String::class.java)
                if (offerSdp.isNullOrBlank()) { started = false; onReady("مفيش عرض مكالمه"); return@addOnSuccessListener }
                val conn = newPc(ctx, "callee")
                if (conn == null) { started = false; onReady("مش قادر أرد"); return@addOnSuccessListener }
                pc = conn
                val remote = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
                conn.setRemoteDescription(object : SdpObserver {
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onSetSuccess() {
                        flushIce()
                        conn.createAnswer(object : SdpObserver {
                            override fun onCreateSuccess(answer: SessionDescription?) {
                                if (answer == null) { onReady("فشل الرد"); return }
                                conn.setLocalDescription(object : SdpObserver {
                                    override fun onCreateSuccess(p0: SessionDescription?) {}
                                    override fun onSetSuccess() {
                                        val a = HashMap<String, Any>()
                                        a["type"] = answer.type.canonicalForm()
                                        a["sdp"] = answer.description
                                        runCatching {
                                            db().child("calls").child(callId).child("answer").setValue(a)
                                            db().child("calls").child(callId).child("state").setValue("accepted")
                                        }
                                        onReady(null)
                                    }
                                    override fun onCreateFailure(p0: String?) { onReady("فشل الرد") }
                                    override fun onSetFailure(p0: String?) { onReady("فشل الرد") }
                                }, answer)
                            }
                            override fun onSetSuccess() {}
                            override fun onCreateFailure(p0: String?) { onReady("فشل الرد") }
                            override fun onSetFailure(p0: String?) { onReady("فشل الرد") }
                        }, MediaConstraints())
                    }
                    override fun onCreateFailure(p0: String?) { onReady("فشل الرد") }
                    override fun onSetFailure(p0: String?) { onReady("فشل الرد") }
                }, remote)
                watchDoc(me)
                watchIce()
            }
            .addOnFailureListener { onReady("مش قادر أقرا المكالمه") }
    }

    private fun flushIce() {
        val conn = pc ?: return
        val q = ArrayList(pendingIce)
        pendingIce.clear()
        for (c in q) runCatching { conn.addIceCandidate(c) }
    }

    private fun watchDoc(me: String) {
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val answer = snap.child("answer").child("sdp").getValue(String::class.java)
                if (role == "caller" && !answer.isNullOrBlank() && pc?.remoteDescription == null) {
                    val desc = SessionDescription(SessionDescription.Type.ANSWER, answer)
                    pc?.setRemoteDescription(object : SdpObserver {
                        override fun onCreateSuccess(p0: SessionDescription?) {}
                        override fun onSetSuccess() { flushIce() }
                        override fun onCreateFailure(p0: String?) {}
                        override fun onSetFailure(p0: String?) {}
                    }, desc)
                }
                when (snap.child("state").getValue(String::class.java) ?: "") {
                    "accepted" -> onState?.invoke("متصل")
                    "rejected" -> { onState?.invoke("تم رفض المكالمه"); end("rejected") }
                    "busy" -> { onState?.invoke("مشغول"); end("busy") }
                    "missed" -> { onState?.invoke("مفيش رد"); end("noanswer") }
                    "ended" -> end("ended")
                    "declined" -> { onState?.invoke("تم رفض المكالمه"); end("rejected") }
                }
            }
            override fun onCancelled(e: DatabaseError) {}
        }
        callListener = l
        db().child("calls").child(callId).addValueEventListener(l)
    }

    private fun watchIce() {
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                for (child in snap.children) {
                    val from = child.child("from").getValue(String::class.java) ?: continue
                    if (from == role) continue
                    val sdp = child.child("c").child("candidate").getValue(String::class.java) ?: continue
                    val mid = child.child("c").child("sdpMid").getValue(String::class.java) ?: ""
                    val idx = child.child("c").child("sdpMLineIndex").getValue(Int::class.java) ?: 0
                    val cand = IceCandidate(mid, idx, sdp)
                    val conn = pc ?: continue
                    if (conn.remoteDescription == null) pendingIce.add(cand)
                    else runCatching { conn.addIceCandidate(cand) }
                }
            }
            override fun onCancelled(e: DatabaseError) {}
        }
        iceListener = l
        db().child("calls").child(callId).child("ice").addValueEventListener(l)
    }

    /** إنهاء المكالمه وتسجيل الحاله. */
    fun end(state: String = "ended") {
        val id = callId
        callListener?.let { runCatching { db().child("calls").child(id).removeEventListener(it) } }
        iceListener?.let { runCatching { db().child("calls").child(id).child("ice").removeEventListener(it) } }
        callListener = null
        iceListener = null
        runCatching { localTrack?.setEnabled(false) }
        runCatching { pc?.close() }
        runCatching { localTrack?.dispose() }
        runCatching { audioSource?.dispose() }
        pc = null
        localTrack = null
        audioSource = null
        started = false
        if (id.isNotBlank()) runCatching { db().child("calls").child(id).child("state").setValue(state) }
        callId = ""
        onEnded?.invoke(state)
    }

    fun setMuted(muted: Boolean) {
        runCatching { localTrack?.setEnabled(!muted) }
    }
}

/** شاشة المكالمه: الاسم + الحاله + كتم + إنهاء. الصوت نفسه من CallAudio. */
class CallActivity : Activity() {

    private var statusView: android.widget.TextView? = null
    private var peer = ""
    private var incoming = false
    private var cid = ""
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        peer = intent.getStringExtra("peer_name").orEmpty().ifBlank { "مستخدم" }
        incoming = intent.getBooleanExtra("incoming", false)
        cid = intent.getStringExtra("call_id").orEmpty()
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        val NS = com.mohmed.chat.nativeui.NativeStyle
        val root = android.widget.FrameLayout(this)
        root.background = NS.Box(this, 0f, fillTop = 0xFF2A1B54.toInt(), fillBottom = 0xFF07060F.toInt())
        setContentView(root)

        val col = android.widget.LinearLayout(this)
        col.orientation = android.widget.LinearLayout.VERTICAL
        col.gravity = android.view.Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(NS.dpi(this, 28f), NS.dpi(this, 104f), NS.dpi(this, 28f), NS.dpi(this, 56f))
        root.addView(col, android.widget.FrameLayout.LayoutParams(-1, -1))

        val av = android.widget.TextView(this)
        av.text = peer.removePrefix("@").take(1).uppercase()
        av.typeface = NS.cairo(this, 900)
        av.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 46f)
        av.setTextColor(android.graphics.Color.WHITE)
        av.gravity = android.view.Gravity.CENTER
        av.background = NS.DiagGradient(intArrayOf(0xFFA78BFA.toInt(), 0xFF7C3AED.toInt()), NS.dp(this, 66f),
            glowColor = 0x66A78BFA, glowDy = NS.dp(this, 16f), glowBlur = NS.dp(this, 44f), glowSpread = NS.dp(this, -6f))
        col.addView(av, android.widget.LinearLayout.LayoutParams(NS.dpi(this, 132f), NS.dpi(this, 132f)))

        val name = android.widget.TextView(this)
        name.text = peer
        name.typeface = NS.cairo(this, 900)
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 24f)
        name.setTextColor(android.graphics.Color.WHITE)
        name.gravity = android.view.Gravity.CENTER
        val nLp = android.widget.LinearLayout.LayoutParams(-1, -2)
        nLp.topMargin = NS.dpi(this, 30f)
        col.addView(name, nLp)

        val st = android.widget.TextView(this)
        st.text = if (incoming) "مكالمه وارده..." else "جاري الاتصال..."
        st.typeface = NS.cairo(this, 600)
        st.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f)
        st.setTextColor(0xFFC4B5FD.toInt())
        st.gravity = android.view.Gravity.CENTER
        val sLp = android.widget.LinearLayout.LayoutParams(-1, -2)
        sLp.topMargin = NS.dpi(this, 10f)
        col.addView(st, sLp)
        statusView = st

        val spacer = View(this)
        col.addView(spacer, android.widget.LinearLayout.LayoutParams(-1, 0, 1f))

        val row = android.widget.LinearLayout(this)
        row.orientation = android.widget.LinearLayout.HORIZONTAL
        row.gravity = android.view.Gravity.CENTER
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val mute = android.widget.TextView(this)
        mute.text = "كتم"
        mute.typeface = NS.cairo(this, 800)
        mute.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f)
        mute.setTextColor(android.graphics.Color.WHITE)
        mute.gravity = android.view.Gravity.CENTER
        mute.background = NS.Box(this, NS.dp(this, 36f), fillSolid = 0x33FFFFFF, strokeColor = 0x4DFFFFFF, strokeWidthPx = NS.dp(this, 1f))
        mute.setOnClickListener {
            mute.isSelected = !mute.isSelected
            mute.text = if (mute.isSelected) "إلغاء الكتم" else "كتم"
            mute.setTextColor(if (mute.isSelected) 0xFF0B0714.toInt() else android.graphics.Color.WHITE)
            mute.background = if (mute.isSelected) NS.Box(this, NS.dp(this, 36f), fillSolid = 0xFFFFFFFF)
            else NS.Box(this, NS.dp(this, 36f), fillSolid = 0x33FFFFFF, strokeColor = 0x4DFFFFFF, strokeWidthPx = NS.dp(this, 1f))
            CallAudio.setMuted(mute.isSelected)
        }

        val hang = android.widget.TextView(this)
        hang.text = "إنهاء"
        hang.typeface = NS.cairo(this, 900)
        hang.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f)
        hang.setTextColor(android.graphics.Color.WHITE)
        hang.gravity = android.view.Gravity.CENTER
        hang.background = NS.Box(this, NS.dp(this, 36f), fillSolid = 0xFFE11D48.toInt(), glowColor = 0x66E11D48, glowDy = NS.dp(this, 12f), glowBlur = NS.dp(this, 28f), glowSpread = NS.dp(this, -6f))
        hang.setOnClickListener {
            CallAudio.end("ended")
            finish()
        }

        val mLp = android.widget.LinearLayout.LayoutParams(NS.dpi(this, 96f), NS.dpi(this, 96f))
        val hLp = android.widget.LinearLayout.LayoutParams(NS.dpi(this, 96f), NS.dpi(this, 96f))
        hLp.marginStart = NS.dpi(this, 28f)
        row.addView(mute, mLp)
        row.addView(hang, hLp)
        col.addView(row, android.widget.LinearLayout.LayoutParams(-1, -2))

        CallAudio.onState = { s -> runOnUiThread { statusView?.text = s } }
        CallAudio.onEnded = { runOnUiThread { finish() } }

        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            statusView?.text = "لازم إذن الميكروفون عشان المكالمه تشتغل"
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 61)
        } else {
            begin()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 61) return
        val ok = grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (ok) {
            begin()
        } else {
            statusView?.text = "من غير إذن الميكروفون مفيش مكالمه — تقدر تسمحه من إعدادات التطبيق"
            CallAudio.end("ended")
        }
    }

    private fun begin() {
        if (ready) return
        ready = true
        Store.resolveUsername { me ->
            runOnUiThread {
                if (me.isBlank()) {
                    statusView?.text = "مش عارفين اسم المستخدم بتاع الحساب ده"
                    return@runOnUiThread
                }
                if (incoming) {
                    CallAudio.acceptIncoming(this, cid, me, peer) { err ->
                        if (err != null) runOnUiThread { statusView?.text = err }
                    }
                } else {
                    CallAudio.startOutgoing(this, me, peer) { err ->
                        if (err != null) runOnUiThread { statusView?.text = err }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        CallAudio.onState = null
        CallAudio.onEnded = null
        super.onDestroy()
    }
}
