package com.nulldnx.calistenia

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt

/**
 * Resolves a color attribute from the current theme (e.g. R.attr.appBackgroundColor).
 * Essential for dynamic Light/Dark mode contrast support.
 */
@ColorInt
fun Context.getColorFromAttr(@AttrRes attrResId: Int): Int {
    val typedValue = TypedValue()
    theme.resolveAttribute(attrResId, typedValue, true)
    return typedValue.data
}
