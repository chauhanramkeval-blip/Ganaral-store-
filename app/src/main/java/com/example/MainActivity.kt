package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLang
import com.example.core.LocalStrings
import com.example.core.stringsFor
import com.example.ui.screens.HomeRoleScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.auth.SignUpScreen
import com.example.ui.screens.customer.CustomerStoreScreen
import com.example.ui.screens.shopkeeper.ShopkeeperShell
import com.example.ui.theme.KiranaProTheme
import com.example.ui.viewmodel.AppMode
import com.example.ui.viewmodel.AuthRoute
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.isOwner
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Throwable) {
        }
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

            // Source of truth: FirebaseAuth.getInstance().currentUser email checked against OWNER_EMAIL
            val firebaseUser = remember(authState.currentUser?.uid, authState.isOwnerUser) {
                try {
                    FirebaseAuth.getInstance().currentUser
                } catch (_: Throwable) {
                    null
                }
            }
            val ownerAllowed = isOwner(firebaseUser)

            // Route authenticated users strictly based on owner email on startup / login
            LaunchedEffect(authState.currentUser?.uid, ownerAllowed) {
                if (authState.currentUser != null) {
                    if (ownerAllowed) {
                        viewModel.setMode(AppMode.SHOPKEEPER, allowOwnerModes = true)
                    } else {
                        viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = false)
                    }
                } else {
                    viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = false)
                }
            }

            // Route guard: redirect any programmatic attempt to access Shopkeeper/Admin back to Customer Mode
            LaunchedEffect(appMode, authState.currentUser?.uid, ownerAllowed) {
                if (authState.currentUser != null && !ownerAllowed && appMode != AppMode.CUSTOMER) {
                    viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = false)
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
                                    .background(Color(0xFF073614)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        border = BorderStroke(2.dp, Color(0xFFFBBF24))
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_chauhan_store_fg),
                                            contentDescription = strings.appName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(86.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFFBBF24),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    CircularProgressIndicator(color = Color(0xFFFBBF24))
                                }
                            }
                        }

                        authState.currentUser == null -> {
                            when (authState.route) {
                                AuthRoute.LOGIN -> LoginScreen(
                                    uiState = authState,
                                    currentLang = settings.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onLogin = { email, password ->
                                        authViewModel.loginWithEmail(email, password, settings.language)
                                    },
                                    onSendPasswordReset = { email ->
                                        authViewModel.sendPasswordReset(email, settings.language)
                                    },
                                    onClearResetDialogState = {
                                        authViewModel.clearResetDialogState()
                                    },
                                    onNavigateToSignUp = {
                                        authViewModel.navigateTo(AuthRoute.SIGN_UP)
                                    }
                                )

                                AuthRoute.SIGN_UP -> SignUpScreen(
                                    uiState = authState,
                                    currentLang = settings.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onSubmitSignUp = { fullName, email, password, confirmPassword ->
                                        authViewModel.signUpWithEmail(
                                            fullNameRaw = fullName,
                                            emailRaw = email,
                                            password = password,
                                            confirmPassword = confirmPassword,
                                            lang = settings.language
                                        )
                                    },
                                    onResendVerification = {
                                        authViewModel.resendVerificationEmail(settings.language)
                                    },
                                    onCheckVerified = {
                                        authViewModel.checkEmailVerifiedAndProceed(settings.language)
                                    },
                                    onContinueAfterSignUp = {
                                        authViewModel.proceedAfterVerificationDialog()
                                    },
                                    onNavigateBackToLogin = {
                                        authViewModel.navigateTo(AuthRoute.LOGIN)
                                    }
                                )
                            }
                        }

                        !ownerAllowed -> {
                            // Non-owner users are strictly locked to Customer Mode with no Mode Switcher or Admin PIN
                            CustomerStoreScreen(
                                viewModel = viewModel,
                                currentUser = authState.currentUser,
                                showModeSwitcher = false,
                                snackbarHostState = snackbarHostState,
                                onLogout = { authViewModel.logout() },
                                onExitToHome = {
                                    viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = false)
                                }
                            )
                        }

                        else -> when (appMode) {
                            AppMode.ROLE_HOME -> HomeRoleScreen(
                                settings = settings,
                                metrics = metrics,
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onVerifyPin = { viewModel.verifyAdminPin(it) },
                                onEnterShopkeeper = {
                                    viewModel.setMode(AppMode.SHOPKEEPER, allowOwnerModes = ownerAllowed)
                                },
                                onEnterCustomer = {
                                    viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = ownerAllowed)
                                }
                            )
                            AppMode.SHOPKEEPER -> ShopkeeperShell(
                                viewModel = viewModel,
                                currentUser = authState.currentUser,
                                showModeSwitcher = true,
                                snackbarHostState = snackbarHostState,
                                onLogout = { authViewModel.logout() },
                                onExitToHome = {
                                    viewModel.setMode(AppMode.ROLE_HOME, allowOwnerModes = ownerAllowed)
                                },
                                onForceCustomerMode = {
                                    viewModel.setMode(AppMode.CUSTOMER, allowOwnerModes = false)
                                }
                            )
                            AppMode.CUSTOMER -> CustomerStoreScreen(
                                viewModel = viewModel,
                                currentUser = authState.currentUser,
                                showModeSwitcher = true,
                                snackbarHostState = snackbarHostState,
                                onLogout = { authViewModel.logout() },
                                onExitToHome = {
                                    viewModel.setMode(AppMode.ROLE_HOME, allowOwnerModes = ownerAllowed)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
