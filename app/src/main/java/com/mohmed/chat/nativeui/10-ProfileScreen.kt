package com.mohmed.chat.nativeui

import com.mohmed.chat.Layout
import com.mohmed.chat.Theme

import android.content.Context
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * شاشه الملف الشخصي native — منقوله من #profile-modal في الصفحه القديمه.
 * كل مقاس من الـgetBoundingClientRect على الصفحه الحقيقيه عند 390×844:
 * الكارت 358×449 (max-w-sm ناقص p-4) وr40، والحشو 28، والعناصر بالظبط زي الصفحه.
 */
object ProfileScreen {

    val SCRIM: Int get() = Theme.color("scrim", 0xCC020617.toInt())   // bg-slate-950/80
    val CARD_TOP: Int get() = Theme.color("card_top", 0xBF111827.toInt())   // rgba(17,24,39,.75)
    val CARD_BOT: Int get() = Theme.color("card_bottom", 0xD90F172A.toInt())   // rgba(15,23,42,.85)
    val CARD_LINE: Int get() = Theme.color("card_line", 0x14FFFFFF.toInt())   // border rgba(255,255,255,.08)
    const val CARD_SHADOW = 0xCC000000.toInt()  // shadow 0 20px 50px -10px rgba(0,0,0,.8)
    const val TITLE_LINE = 0xCC1E293B.toInt()   // slate-800/80
    const val WHITE = 0xFFFFFFFF.toInt()
    val AV_BG: Int get() = Theme.color("story_ring", 0xFF8B5CF6.toInt())   // bg-blue-600 → brand #7c3aed
    val AV_LINE: Int get() = Theme.color("row_avatar_line", 0x80A78BFA.toInt())   // border-blue-400/50 → #8b5cf6
    val CAM_TOP: Int get() = Theme.color("accent", 0xFFA78BFA.toInt())   // neon-btn 135deg
    val CAM_BOT: Int get() = Theme.color("accent_mid", 0xFF8B5CF6.toInt())
    const val CAM_GLOW = 0x1AA78BFA.toInt()     // brand purple glow
    val FIELD_BG: Int get() = Theme.color("field_bg", 0xFF0F172A.toInt())   // bg-slate-900
    val FIELD_LINE: Int get() = Theme.color("field_line", 0xFF1E293B.toInt())   // border-slate-800
    val HINT: Int get() = Theme.color("time", 0xFF64748B.toInt())   // placeholder
    val SAVE_TOP: Int get() = Theme.color("accent", 0xFFA78BFA.toInt())
    val SAVE_BOT: Int get() = Theme.color("accent_mid", 0xFF8B5CF6.toInt())
    const val LOGOUT_BG = 0x664C0519.toInt()    // bg-rose-950/40
    const val LOGOUT_LINE = 0x80881337.toInt()  // border-rose-900/50
    val LOGOUT_TXT: Int get() = Theme.color("red", 0xFFFB7185.toInt())   // text-rose-400
    val CLOSE_TXT: Int get() = Theme.color("muted", 0xFF94A3B8.toInt())   // text-slate-400
    const val LOCK_BG = 0xFF1E293B.toInt()      // #1e293b (مقفول)
    const val LOCK_LINE = 0xFF334155.toInt()    // #334155
    const val LOCK_ON_BG = 0xFF3B0764.toInt()   // #3b0764 (مفعّل)
    const val LOCK_ON_LINE = 0xFF8B5CF6.toInt()
    const val LOCK_ON_TXT = 0xFFE9D5FF.toInt()

    const val ICON_XMARK = "\uF00D"
    const val ICON_CAMERA = "\uF030"
    const val ICON_CHECK = "\uF00C"
    val VERIFIED_TICK: Int get() = Theme.color("seen_tick", 0xFF53BDEB.toInt())

    private var sx = 1f
    private var sy = 1f

    const val CARD_W = 358f
    const val CARD_H = 525f

    data class Model(
        val title: String = "الملف الشخصي",
        val username: String = "",
        val passHint: String = "كلمة مرور جديدة (اتركها فاضية لو مش عايز تغيّر)",
        val initial: String = "Z",
        val avatar: Bitmap? = null,
        /** علامة التوثيق جنب الاسم */
        val verified: Boolean = false,
        val saveLabel: String = "حفظ التغييرات",
        val logoutLabel: String = "تسجيل الخروج",
        /** قفل البصمه: الصفحه بتخفي الصف لو الجهاز مفيهوش قفل (appLockAvailable) */
        val appLockAvailable: Boolean = true,
        val appLockOn: Boolean = false,
        /** رسالة مؤقته لو مفيش بصمه مسجّله على الجهاز */
        val appLockNotice: String? = null
    )

    private fun dp(ctx: Context, v: Float): Int = NativeStyle.dpi(ctx, v)

    private fun place(v: View, w: Float, h: Float, x: Float, y: Float): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams((w * sx).toInt(), (h * sy).toInt()).apply {
            leftMargin = (x * sx).toInt()
            topMargin = (y * sy).toInt()
        }

    private fun label(
        ctx: Context,
        s: CharSequence,
        size: Float,
        color: Int,
        weight: Int,
        gravity: Int = Gravity.CENTER
    ): TextView {
        val t = TextView(ctx)
        t.typeface = NativeStyle.cairo(ctx, weight)
        t.text = s
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size)
        t.setTextColor(color)
        t.includeFontPadding = false
        t.isSingleLine = true
        t.gravity = gravity
        return t
    }

    fun build(ctx: Context, m: Model): View {
        val root = FrameLayout(ctx)
        // bg-slate-950/80 فوق الصفحه اللي ورا (الصفحه بتعمل backdrop-blur-xl)
        root.background = NativeStyle.Box(ctx, 0f, fillSolid = SCRIM)

        val card = FrameLayout(ctx)
        card.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, Layout.num("profile.card_radius_dp", 40f)),
            fillTop = CARD_TOP,
            fillBottom = CARD_BOT,
            strokeColor = CARD_LINE,
            strokeWidthPx = NativeStyle.dp(ctx, 1f),
            glowColor = CARD_SHADOW,
            glowDy = NativeStyle.dp(ctx, 20f),
            glowBlur = NativeStyle.dp(ctx, 50f),
            glowSpread = NativeStyle.dp(ctx, -10f)
        )
        card.clipChildren = false
        card.clipToPadding = false
        // leftMargin جوه FrameLayout RTL بيتلغى ويرمى المحتوى على اليمين — فبنثبّت اتجاه الكارت LTR
        card.layoutDirection = View.LAYOUT_DIRECTION_LTR
        val dm = ctx.resources.displayMetrics
        val cardW = minOf(dp(ctx, CARD_W), dm.widthPixels - dp(ctx, 32f))
        val cardH = minOf(dp(ctx, CARD_H), dm.heightPixels - dp(ctx, 80f))
        // الكارت بياخد عرض الشاشه الحقيقي، فالمحتوى بيتقاس بنفس النسبه (مش 358 ثابته)
        sx = cardW.toFloat() / CARD_W
        sy = cardH.toFloat() / CARD_H
        root.addView(card, FrameLayout.LayoutParams(cardW, cardH, Gravity.CENTER))

        // زر الإغلاق: absolute top-5 left-5
        val close = NativeStyle.iconView(ctx, ICON_XMARK, Layout.num("profile.close_sp", 16f), CLOSE_TXT)
        val closeDp = Layout.num("profile.close_dp", 20f)
        card.addView(close, place(close, 12f, closeDp, closeDp, 20f))

        // العنوان + خط تحتيه
        val title = label(ctx, m.title, Layout.num("profile.title_sp", 16f), WHITE, 900)
        card.addView(title, place(title, 300f, 24f, 29f, 29f))
        val line = View(ctx)
        line.setBackgroundColor(TITLE_LINE)
        card.addView(line, place(line, 300f, 1f, 29f, 65f))

        // الأفاتار 96×96 r24 + زر الكاميرا 32×32
        val avFrame = FrameLayout(ctx)
        avFrame.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, Layout.num("profile.avatar_radius_dp", 24f)),
            fillSolid = AV_BG,
            strokeColor = AV_LINE,
            strokeWidthPx = NativeStyle.dp(ctx, 2f)
        )
        avFrame.clipChildren = true
        avFrame.clipToPadding = true
        if (m.avatar != null) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(m.avatar)
            avFrame.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            val ini = label(ctx, m.initial.uppercase(), Layout.num("profile.avatar_initial_sp", 30f), WHITE, 900)
            avFrame.addView(ini, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val avDp = Layout.num("profile.avatar_dp", 96f)
        card.addView(avFrame, place(avFrame, avDp, avDp, 131f, 86f))

        val cam = NativeStyle.iconView(ctx, ICON_CAMERA, 12f, WHITE)
        cam.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, 16f),
            fillTop = CAM_TOP,
            fillBottom = CAM_BOT,
            glowColor = CAM_GLOW,
            glowDy = 0f,
            glowBlur = NativeStyle.dp(ctx, 20f),
            glowSpread = 0f
        )
        card.addView(cam, place(cam, 32f, 32f, 127f, 154f))

        // حقول الاسم وكلمة المرور: px-4.5 py-3 rounded-2xl
        fun field(y: Float, text: CharSequence, color: Int): TextView {
            val t = label(ctx, text, Layout.num("profile.field_sp", 12f), color, 400, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
            t.setPadding(dp(ctx, Layout.num("profile.field_pad_x_dp", 18f)), 0, dp(ctx, Layout.num("profile.field_pad_x_dp", 18f)), 0)
            t.background = NativeStyle.Box(
                ctx,
                NativeStyle.dp(ctx, Layout.num("profile.field_radius_dp", 16f)),
                fillSolid = FIELD_BG,
                strokeColor = FIELD_LINE,
                strokeWidthPx = NativeStyle.dp(ctx, 1f)
            )
            card.addView(t, place(t, 300f, Layout.num("profile.field_h_dp", 42f), 29f, y))
            return t
        }
        // الاسم + علامة التوثيق (لو الحساب موثّق): الاسم على اليمين والعلامه على شماله
        val nameBox = LinearLayout(ctx)
        nameBox.orientation = LinearLayout.HORIZONTAL
        nameBox.layoutDirection = View.LAYOUT_DIRECTION_RTL
        nameBox.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        nameBox.setPadding(dp(ctx, 18f), 0, dp(ctx, 18f), 0)
        nameBox.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, 16f),
            fillSolid = FIELD_BG,
            strokeColor = FIELD_LINE,
            strokeWidthPx = NativeStyle.dp(ctx, 1f)
        )
        val nameT = label(ctx, m.username, 12f, WHITE, 400, Gravity.CENTER_VERTICAL or Gravity.RIGHT)
        nameBox.addView(nameT, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (m.verified) {
            val tick = NativeStyle.iconView(ctx, ICON_CHECK, 11f, VERIFIED_TICK)
            val tLp = LinearLayout.LayoutParams(dp(ctx, 14f), dp(ctx, 14f))
            tLp.marginEnd = dp(ctx, 6f)
            nameBox.addView(tick, tLp)
        }
        card.addView(nameBox, place(nameBox, 300f, 42f, 29f, 202f))
        field(258f, m.passHint, HINT)

        // حفظ التغييرات: neon-btn py-3.5
        val save = label(ctx, m.saveLabel, 12f, WHITE, 900)
        save.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, 16f),
            fillTop = SAVE_TOP,
            fillBottom = SAVE_BOT,
            glowColor = CAM_GLOW,
            glowDy = 0f,
            glowBlur = NativeStyle.dp(ctx, 20f),
            glowSpread = 0f
        )
        card.addView(save, place(save, 300f, 44f, 29f, 314f))

        // صف قفل البصمه: py-3 rounded-2xl text-xs font-bold، بيتحط قبل تسجيل الخروج
        if (m.appLockAvailable) {
            val lockText = m.appLockNotice
                ?: if (m.appLockOn) "إلغاء قفل البصمة" else "تفعيل قفل البصمة"
            val lock = label(ctx, lockText, 12f, if (m.appLockOn) LOCK_ON_TXT else WHITE, 700)
            lock.background = NativeStyle.Box(
                ctx,
                NativeStyle.dp(ctx, 16f),
                fillSolid = if (m.appLockOn) LOCK_ON_BG else LOCK_BG,
                strokeColor = if (m.appLockOn) LOCK_ON_LINE else LOCK_LINE,
                strokeWidthPx = NativeStyle.dp(ctx, 1f)
            )
            card.addView(lock, place(lock, 300f, 42f, 29f, 392f))
        }

        // تسجيل الخروج: bg-rose-950/40 border-rose-900/50 py-3
        val logout = label(ctx, m.logoutLabel, 12f, LOGOUT_TXT, 700)
        logout.background = NativeStyle.Box(
            ctx,
            NativeStyle.dp(ctx, 16f),
            fillSolid = LOGOUT_BG,
            strokeColor = LOGOUT_LINE,
            strokeWidthPx = NativeStyle.dp(ctx, 1f)
        )
        card.addView(logout, place(logout, 300f, 42f, 29f, 454f))

        return root
    }
}

