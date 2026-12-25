package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLang
import com.example.core.LocalStrings
import com.example.core.stringsFor
import com.example.ui.screens.HomeRoleScreen
import com.example.ui.screens.customer.CustomerStoreScreen
import com.example.ui.screens.shopkeeper.ShopkeeperShell
import com.example.ui.theme.KiranaProTheme
import com.example.ui.viewmodel.AppMode
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as KiranaApp

        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val appMode by viewModel.appMode.collectAsStateWithLifecycle()
            val metrics by viewModel.metrics.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.toastEvents.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            val strings = stringsFor(settings.language)
            KiranaProTheme(isHindi = settings.language == AppLang.HI) {
                CompositionLocalProvider(LocalStrings provides strings) {
                    when (appMode) {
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
                            snackbarHostState = snackbarHostState,
                            onExitToHome = { viewModel.setMode(AppMode.ROLE_HOME) }
                        )
                        AppMode.CUSTOMER -> CustomerStoreScreen(
                            viewModel = viewModel,
                            snackbarHostState = snackbarHostState,
                            onExitToHome = { viewModel.setMode(AppMode.ROLE_HOME) }
                        )
                    }
                }
            }
        }
    }
}
