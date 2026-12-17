package com.advancegaming.app.core.utils

import kotlin.math.abs

object Money {
    /** minor unit (পয়সা) থেকে "BDT 500.00"। float ব্যবহার হয় না। */
    fun format(minor: Long, currency: String): String {
        val a = abs(minor)
        val sign = if (minor < 0) "-" else ""
        return "$currency $sign${a / 100}.${(a % 100).toString().padStart(2, '0')}"
    }
}
