package com.nfcpay.app.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.nfcpay.app.ui.screens.*
import com.nfcpay.app.viewmodel.AppViewModel

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Navigation Graph
// ─────────────────────────────────────────────────────────────────────────────

object Routes {
    const val SPLASH       = "splash"
    const val ONBOARDING   = "onboarding"
    const val LOGIN        = "login"
    const val HOME         = "home"
    const val SEND         = "send"
    const val NFC_PAY      = "nfc_pay"
    const val TRANSACTIONS = "transactions"
    const val QR           = "qr"
    const val PROFILE      = "profile"
    const val RECEIVE      = "receive"
}

@Composable
fun NfcPayNavGraph(
    navController: NavHostController,
    startDestination: String = Routes.SPLASH
) {
    val viewModel: AppViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition  = {
            slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(320)) +
            fadeIn(animationSpec = tween(320))
        },
        exitTransition   = {
            slideOutHorizontally(targetOffsetX = { -it / 3 }, animationSpec = tween(320)) +
            fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideInHorizontally(initialOffsetX = { -it / 3 }, animationSpec = tween(320)) +
            fadeIn(animationSpec = tween(320))
        },
        popExitTransition  = {
            slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(320)) +
            fadeOut(animationSpec = tween(200))
        }
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onComplete = {
                    navController.navigate(Routes.ONBOARDING) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onComplete = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onSendClick        = { navController.navigate(Routes.SEND) },
                onNfcClick         = { navController.navigate(Routes.NFC_PAY) },
                onQrClick          = { navController.navigate(Routes.QR) },
                onTransactionsClick = { navController.navigate(Routes.TRANSACTIONS) },
                onProfileClick     = { navController.navigate(Routes.PROFILE) },
                onReceiveClick     = { navController.navigate(Routes.RECEIVE) }
            )
        }

        composable(Routes.SEND) {
            SendScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.NFC_PAY) {
            NfcPayScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.TRANSACTIONS) {
            TransactionsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.QR) {
            QrScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.RECEIVE) {
            ReceiveScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
