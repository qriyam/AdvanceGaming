package com.advancegaming.app.core.admin

/**
 * Advance Gaming অ্যাডমিন ও মডারেটর কনফিগারেশন।
 * নির্ধারিত অ্যাডমিন ইমেইল: mr.ariyanahmad@gmail.com
 */
object AdminConfig {
    const val SUPER_ADMIN_EMAIL = "mr.ariyanahmad@gmail.com"

    /**
     * প্রদত্ত ইমেইল অ্যাডমিন কিনা যাচাই করে।
     */
    fun isAdmin(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().equals(SUPER_ADMIN_EMAIL, ignoreCase = true)
    }
}
