package com.advancegaming.app.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.advancegaming.app.R
import com.advancegaming.app.feature.auth.ForgotPasswordScreen
import com.advancegaming.app.feature.auth.LoginScreen
import com.advancegaming.app.feature.auth.SignupScreen
import com.advancegaming.app.feature.auth.AuthViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.advancegaming.app.feature.legal.LegalScreen
import com.advancegaming.app.feature.legal.legalTitle
import com.advancegaming.app.feature.main.MainScreen
import com.advancegaming.app.feature.onboarding.OnboardingScreen
import com.advancegaming.app.feature.splash.SplashScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavGraph() {
    val nav = rememberNavController()

    fun goTo(route: String) = nav.navigate(route) {
        // back stack পরিষ্কার: logout-এর পর back চাপলে protected screen আসবে না
        popUpTo(0) { inclusive = true }
    }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onLoggedIn = { goTo(Routes.MAIN) },
                onLoggedOut = { goTo(Routes.LOGIN) },
                onOnboarding = { goTo(Routes.ONBOARDING) },
            )
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinished = { goTo(Routes.LOGIN) })
        }
        composable(Routes.LOGIN) {
            val authVm: AuthViewModel = hiltViewModel()
            LoginScreen(
                onLoggedIn = { goTo(Routes.MAIN) },
                onCreateAccount = { nav.navigate(Routes.SIGNUP) },
                onForgotPassword = { nav.navigate(Routes.FORGOT_PASSWORD) },
                onOpenLegal = { doc -> nav.navigate(Routes.legal(doc)) },
                viewModel = authVm,
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            val authVm: AuthViewModel = hiltViewModel()
            ForgotPasswordScreen(
                resetRepo = authVm.passwordResetRepo,
                onBack = { nav.popBackStack() },
                onResetSuccess = { nav.popBackStack() },
            )
        }
        composable(Routes.SIGNUP) {
            SignupScreen(
                onSignedUp = { goTo(Routes.MAIN) },
                onBackToLogin = { nav.popBackStack() },
                onOpenLegal = { doc -> nav.navigate(Routes.legal(doc)) },
            )
        }
        composable(Routes.MAIN) {
            MainScreen(onLoggedOut = { goTo(Routes.LOGIN) })
        }
        composable(
            route = Routes.LEGAL,
            arguments = listOf(navArgument("doc") { type = NavType.StringType }),
        ) { backStackEntry ->
            val doc = backStackEntry.arguments?.getString("doc")
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(legalTitle(doc))) },
                        navigationIcon = {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                    )
                },
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    LegalScreen(doc = doc)
                }
            }
        }
    }
}
