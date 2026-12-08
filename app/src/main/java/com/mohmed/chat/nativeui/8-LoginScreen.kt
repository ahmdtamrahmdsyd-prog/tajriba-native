package com.mohmed.chat.nativeui

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * شاشة الدخول native — نسخه طبق الأصل من #auth-screen في الصفحه القديمه.
 * كل رقم هنا (.ap-card / .ap-logo / .ap-title / .ap-tabs / .ap-field / .ap-submit)
 * مأخوذ من الـCSS نفسه، والوحدة dp = نفس الـCSS px.
 */
object LoginScreen {

    data class Texts(
        val title: String = "المحادثات الفورية",
        val subBefore: String = "اسم المستخدم لازم يبدأ بـ ",
        val subAt: String = "@",
        val tabLogin: String = "تسجيل الدخول",
        val tabRegister: String = "إنشاء حساب",
        val userHint: String = "اسم المستخدم (مثال: mohamed@)",
        val passHint: String = "كلمة المرور",
        val submit: String = "دخول الدردشة"
    )

    /** بيبني الشاشه كامله. [logo] صوره الأيقونه اللي فوق (بتروح من إعدادات السيرفر). */
    fun build(ctx: Context, logo: android.graphics.Bitmap?, t: Texts = Texts()): View {
        val s = NativeStyle
        val root = FrameLayout(ctx)
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.background = NativeStyle.AuthBackground(ctx)
        val padH = s.dpi(ctx, 18f)
        val padV = s.dpi(ctx, 26f)
        root.setPadding(padH, padV, padH, padV)

        val dm = ctx.resources.displayMetrics
        val screenW = dm.widthPixels
        val cardW = Math.min(s.dpi(ctx, 400f), screenW - padH * 2)

        val card = LinearLayout(ctx)
        card.clipChildren = false
        card.clipToPadding = false
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(s.dpi(ctx, 25f), s.dpi(ctx, 31f), s.dpi(ctx, 25f), s.dpi(ctx, 27f))
        card.background = NativeStyle.Box(
            ctx,
            s.dp(ctx, 30f),
            fillTop = s.CARD_TOP,
            fillBottom = s.CARD_BOTTOM,
            strokeColor = s.CARD_STROKE
        )
        val lp = FrameLayout.LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.gravity = Gravity.CENTER
        root.addView(card, lp)

        val logoBox = FrameLayout(ctx)
        logoBox.background = NativeStyle.Box(
            ctx, s.dp(ctx, 26f),
            fillSolid = s.LOGO_BG,
            strokeColor = s.LOGO_STROKE,
            glowColor = 0x8F8B5CF6.toInt(), glowDy = s.dp(ctx, 20f), glowBlur = s.dp(ctx, 44f), glowSpread = -s.dp(ctx, 14f)
        )
        if (logo != null) {
            val iv = RoundLogoView(ctx, logo, s.dp(ctx, 28f))
            logoBox.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            // مفيش لوجو من السيرفر: أيقونة التطبيق نفسها اللي متثبت بيها، مش حرف ولا بلاسهولدر
            val iv = android.widget.ImageView(ctx)
            runCatching { iv.setImageDrawable(ctx.applicationInfo.loadIcon(ctx.packageManager)) }
            iv.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            logoBox.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val logoLp = LinearLayout.LayoutParams(s.dpi(ctx, 96f), s.dpi(ctx, 96f))
        logoLp.gravity = Gravity.CENTER_HORIZONTAL
        card.addView(logoBox, logoLp)

        val title = s.text(ctx, t.title, 24f, s.TITLE, 900)
        title.letterSpacing = 0.2f / 23f
        val titleLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        titleLp.topMargin = s.dpi(ctx, 12f)
        card.addView(title, titleLp)

        val sub = SpannableString(t.subBefore + t.subAt)
        val atStart = t.subBefore.length
        sub.setSpan(ForegroundColorSpan(s.SUB_AT), atStart, sub.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sub.setSpan(WeightSpan(s.cairo(ctx, 900)), atStart, sub.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val subView = s.text(ctx, sub, 12.5f, s.SUB, 700)
        val subLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 23f))
        subLp.topMargin = s.dpi(ctx, 1f)
        card.addView(subView, subLp)

        val tabs = LinearLayout(ctx)
        tabs.clipChildren = false
        tabs.clipToPadding = false
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.layoutDirection = View.LAYOUT_DIRECTION_LTR
        tabs.setPadding(s.dpi(ctx, 6f), s.dpi(ctx, 6f), s.dpi(ctx, 6f), s.dpi(ctx, 6f))
        tabs.background = NativeStyle.Box(ctx, s.dp(ctx, 16f), fillSolid = s.TAB_BG, strokeColor = s.TAB_STROKE)
        val tabsLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        tabsLp.topMargin = s.dpi(ctx, 22f)
        card.addView(tabs, tabsLp)

        val tabOn = s.text(ctx, t.tabLogin, 12.5f, 0xFFFFFFFF.toInt(), 800)
        tabOn.background = NativeStyle.DiagGradient(
            intArrayOf(s.PURPLE, s.PURPLE_D), s.dp(ctx, 12f),
            glowColor = 0xF28B5CF6.toInt(), glowDy = s.dp(ctx, 12f), glowBlur = s.dp(ctx, 24f), glowSpread = -s.dp(ctx, 12f)
        )
        val tabOff = s.text(ctx, t.tabRegister, 12.5f, s.TAB_OFF, 800)
        val tabOffLp = LinearLayout.LayoutParams(0, s.dpi(ctx, 41f), 1f)
        tabOffLp.setMargins(0, 0, s.dpi(ctx, 6f), 0)
        tabs.addView(tabOff, tabOffLp)
        tabs.addView(tabOn, LinearLayout.LayoutParams(0, s.dpi(ctx, 41f), 1f))

        val form = LinearLayout(ctx)
        form.clipChildren = false
        form.clipToPadding = false
        form.orientation = LinearLayout.VERTICAL
        val formLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        formLp.topMargin = s.dpi(ctx, 18f)
        card.addView(form, formLp)

        form.addView(fieldLabel(ctx, "اسم المستخدم"))
        form.addView(field(ctx, t.userHint, "\u0040", false))
        form.addView(fieldLabel(ctx, "كلمة المرور"))
        val f2 = field(ctx, t.passHint, "\uF023", true)
        val f2Lp = (f2.layoutParams as LinearLayout.LayoutParams).apply { topMargin = s.dpi(ctx, 12f) }
        form.addView(f2, f2Lp)

        val submit = s.text(ctx, t.submit, 15f, 0xFFFFFFFF.toInt(), 900)
        submit.letterSpacing = 0.2f / 13f
        submit.background = NativeStyle.DiagGradient(
            intArrayOf(s.PURPLE, s.PURPLE_D, s.PURPLE_DD), s.dp(ctx, 16f),
            floatArrayOf(0f, 0.62f, 1f),
            glowColor = 0xFF8B5CF6.toInt(), glowDy = s.dp(ctx, 20f), glowBlur = s.dp(ctx, 36f), glowSpread = -s.dp(ctx, 16f)
        )
        val subLpBtn = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 56f))
        subLpBtn.topMargin = s.dpi(ctx, 18f)
        form.addView(submit, subLpBtn)

        // خطأ الدخول: سطر أحمر تحت الزر، مفيش توست
        val errLine = s.text(ctx, "", 12f, 0xFFF87171.toInt(), 700)
        errLine.tag = "authError"
        errLine.visibility = View.GONE
        val errLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        errLp.topMargin = s.dpi(ctx, 10f)
        form.addView(errLine, errLp)

        return root
    }

    /** عنوان الخانه فوقها، زي الشكل المطلوب. */
    private fun fieldLabel(ctx: Context, text: String): View {
        val s = NativeStyle
        val t = s.text(ctx, text, 13f, s.SUB, 700)
        t.gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
        t.setPadding(s.dpi(ctx, 4f), 0, s.dpi(ctx, 4f), 0)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 20f))
        lp.topMargin = s.dpi(ctx, 10f)
        lp.bottomMargin = s.dpi(ctx, 6f)
        t.layoutParams = lp
        return t
    }

    private fun field(ctx: Context, hint: String, iconCode: String, password: Boolean): View {
        val s = NativeStyle
        val box = FrameLayout(ctx)
        box.background = NativeStyle.Box(ctx, s.dp(ctx, 16f), fillSolid = s.FIELD_BG, strokeColor = s.FIELD_STROKE)
        box.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dpi(ctx, 56f))

        val input = EditText(ctx)
        input.typeface = s.cairo(ctx, 700)
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        input.setTextColor(s.FIELD_TEXT)
        input.setHintTextColor(s.FIELD_HINT)
        input.hint = hint
        input.background = null
        input.setPadding(0, 0, 0, 0)
        input.includeFontPadding = false
        input.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        input.textDirection = View.TEXT_DIRECTION_RTL
        input.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        input.isSingleLine = true
        if (password) {
            input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            // إظهار/إخفاء كلمة المرور
            val eye = s.iconView(ctx, "\uF06E", 12f, s.FIELD_ICON)
            val eyeLp = FrameLayout.LayoutParams(s.dpi(ctx, 18f), s.dpi(ctx, 18f))
            eyeLp.gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
            eyeLp.leftMargin = s.dpi(ctx, 14f)
            box.addView(eye, eyeLp)
            eye.setOnClickListener {
                val visible = input.inputType == (android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
                val sel = input.selectionEnd
                input.inputType = if (visible)
                    android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                else
                    android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                eye.text = if (visible) "\uF06E" else "\uF070"
                if (sel >= 0) input.setSelection(Math.min(sel, input.text.length))
            }
        }
        val inputLp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        inputLp.leftMargin = s.dpi(ctx, if (password) 42f else 16f)
        inputLp.rightMargin = s.dpi(ctx, 46f)
        box.addView(input, inputLp)

        val icon = s.iconView(ctx, iconCode, 12f, s.FIELD_ICON)
        val iconLp = FrameLayout.LayoutParams(s.dpi(ctx, 14f), s.dpi(ctx, 14f))
        iconLp.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        iconLp.rightMargin = s.dpi(ctx, 16f)
        box.addView(icon, iconLp)

        return box
    }

    /** الأيقونه مقصوصه بحواف مدوّره (border-radius 26 + overflow hidden). */
    class RoundLogoView(ctx: Context, private val bmp: android.graphics.Bitmap, private val radius: Float) : View(ctx) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        private val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 1f
            color = NativeStyle.LOGO_STROKE
        }
        private val shader = android.graphics.BitmapShader(
            bmp, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP
        )
        private val rect = android.graphics.RectF()
        private val matrix = android.graphics.Matrix()

        init {
            paint.shader = shader
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            rect.set(0f, 0f, w.toFloat(), h.toFloat())
            val scale = Math.max(w / bmp.width.toFloat(), h / bmp.height.toFloat())
            matrix.setScale(scale, scale)
            matrix.postTranslate(
                (w - bmp.width * scale) / 2f,
                (h - bmp.height * scale) / 2f
            )
            shader.setLocalMatrix(matrix)
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            canvas.drawRoundRect(rect, radius, radius, paint)
            canvas.drawRoundRect(
                rect.left + 0.5f, rect.top + 0.5f, rect.right - 0.5f, rect.bottom - 0.5f,
                radius, radius, stroke
            )
        }
    }

    class WeightSpan(private val face: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(p: TextPaint) {
            p.typeface = face
        }

        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = face
        }
    }
}
