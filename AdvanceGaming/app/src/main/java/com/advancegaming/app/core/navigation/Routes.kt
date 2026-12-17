package com.advancegaming.app.core.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val SIGNUP = "signup"
    const val MAIN = "main"
    const val GUIDE = "guide"
    const val ADMIN = "admin_panel"
    const val LEGAL = "legal/{doc}"
    fun legal(doc: String) = "legal/$doc"
}
