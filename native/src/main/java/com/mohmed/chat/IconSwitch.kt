package com.mohmed.chat

import android.content.Context

/**
 * بديل محلي لـIconSwitch بتاع موديول التطبيق القديم.
 * النيتف مش بيضم الموديول ده، فبنوفّر نفس الاسم بدل ما الورك-فلو يعدّل Store.kt وقت البيلد.
 * 1 = الوضع الافتراضي (زرار عادي).
 */
object IconSwitch {
    fun current(ctx: Context): Int = 1
}
