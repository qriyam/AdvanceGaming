package com.advancegaming.app.core.navigation

/**
 * Notification-এর route অ্যাপে খোলার আগে যাচাই। অজানা বা অদ্ভুত route উপেক্ষা করা হয়,
 * যাতে সার্ভার/নোটিফিকেশন থেকে আসা তথ্য দিয়ে অ্যাপের যেকোনো স্ক্রিন খোলা না যায়।
 */
object DeepLinks {
    private val allowed = listOf(
        Regex("^tournament/[A-Za-z0-9_-]+$"),
        Regex("^match/[A-Za-z0-9_-]+$"),
        Regex("^(leaderboard|my_matches|prizes|team|guide|admin_panel)$"),
    )
    fun isSafe(route: String?): Boolean = route != null && allowed.any { it.matches(route) }
}
