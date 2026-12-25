package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLang
import com.example.core.LocalStrings
import com.example.core.stringsFor
import com.example.ui.screens.HomeRoleScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.auth.OtpScreen
import com.example.ui.screens.auth.SignUpScreen
import com.example.ui.screens.customer.CustomerStoreScreen
import com.example.ui.screens.shopkeeper.ShopkeeperShell
import com.example.ui.theme.KiranaProTheme
import com.example.ui.viewmodel.AppMode
import com.example.ui.viewmodel.AuthRoute
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as KiranaApp

        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
            val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(app))

            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val appMode by viewModel.appMode.collectAsStateWithLifecycle()
            val metrics by viewModel.metrics.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.toastEvents.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            // Route authenticated users straight into their saved role on startup / login
            LaunchedEffect(authState.currentUser?.uid) {
                val user = authState.currentUser
                if (user != null) {
                    if (user.role == "CUSTOMER") {
                        viewModel.setMode(AppMode.CUSTOMER)
                    } else {
                        viewModel.setMode(AppMode.SHOPKEEPER)
                    }
                } else {
                    viewModel.setMode(AppMode.ROLE_HOME)
                }
            }

            val strings = stringsFor(settings.language)
            KiranaProTheme(isHindi = settings.language == AppLang.HI) {
                CompositionLocalProvider(LocalStrings provides strings) {
                    when {
                        authState.isCheckingSession -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Storefront,
                                            contentDescription = "KiranaPro",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        authState.currentUser == null -> {
                            when (authState.route) {
                                AuthRoute.LOGIN -> LoginScreen(
                                    uiState = authState,
                                    currentLang = settings.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onRequestOtp = { mobile, act ->
                                        authViewModel.requestLoginOtp(mobile, act, settings.language)
                                    },
                                    onLoginWithPassword = { mobile, secret ->
                                        authViewModel.loginWithPassword(mobile, secret, settings.language)
                                    },
                                    onToggleDebugTestOtp = { authViewModel.toggleDebugTestOtp(it) },
                                    onNavigateToSignUp = { authViewModel.navigateTo(AuthRoute.SIGN_UP) }
                                )

                                AuthRoute.SIGN_UP -> SignUpScreen(
                                    uiState = authState,
                                    currentLang = settings.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onSubmitSignUp = { fullName, mobile, role, shopName, secret, act ->
                                        authViewModel.requestSignUpOtp(
                                            fullName = fullName,
                                            mobileRaw = mobile,
                                            role = role,
                                            shopName = shopName,
                                            passwordOrPin = secret,
                                            activity = act,
                                            lang = settings.language
                                        )
                                    },
                                    onNavigateBackToLogin = { authViewModel.navigateTo(AuthRoute.LOGIN) }
                                )

                                AuthRoute.OTP -> OtpScreen(
                                    uiState = authState,
                                    currentLang = settings.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onVerifyOtp = { code ->
                                        authViewModel.verifyOtpCode(code, settings.language)
                                    },
                                    onResendOtp = { act ->
                                        authViewModel.resendOtp(act, settings.language)
                                    },
                                    onBack = { authViewModel.navigateTo(AuthRoute.LOGIN) }
                                )
                            }
                        }

                        else -> when (appMode) {
                            AppMode.ROLE_HOME -> HomeRoleScreen(
                                settings = settings,
                                metrics = metrics,
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onVerifyPin = { viewModel.verifyAdminPin(it) },
                                onEnterShopkeeper = { viewModel.setMode(AppMode.SHOPKEEPER) },
                                onEnterCustomer = { viewModel.setMode(AppMode.CUSTOMER) }
                            )
                            AppMode.SHOPKEEPER -> ShopkeeperShell(
                                viewModel = viewModel,
                                currentUser = authState.currentUser,
                                snackbarHostState = snackbarHostState,
                                onLogout = { authViewModel.logout() },
                                onExitToHome = { viewModel.setMode(AppMode.ROLE_HOME) }
                            )
                            AppMode.CUSTOMER -> CustomerStoreScreen(
                                viewModel = viewModel,
                                currentUser = authState.currentUser,
                                snackbarHostState = snackbarHostState,
                                onLogout = { authViewModel.logout() },
                                onExitToHome = { viewModel.setMode(AppMode.ROLE_HOME) }
                            )
                        }
                    }
                }
            }
        }
    }
}
