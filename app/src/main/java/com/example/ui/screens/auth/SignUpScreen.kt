package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.authStringsFor
import com.example.ui.components.BilingualTogglePill
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.AuthUiState

private val SignUpForestDeep = Color(0xFF073614)
private val SignUpEmerald = Color(0xFF0E7C52)
private val SignUpGold = Color(0xFFFBBF24)
private val SignUpGoldDark = Color(0xFFD97706)

@Composable
fun SignUpScreen(
    uiState: AuthUiState,
    currentLang: AppLang,
    onToggleLanguage: () -> Unit,
    onSubmitSignUp: (
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        role: String,
        shopName: String
    ) -> Unit,
    onResendVerification: () -> Unit,
    onCheckVerified: () -> Unit,
    onContinueAfterSignUp: () -> Unit,
    onNavigateBackToLogin: () -> Unit
) {
    val authS = authStringsFor(currentLang)
    val semantic = LocalSemanticColors.current

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("SHOPKEEPER") }
    var shopName by remember { mutableStateOf("Chauhan Ganaral store") }

    BackHandler { onNavigateBackToLogin() }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top Bar with Back, Logo & Language Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        IconButton(onClick = onNavigateBackToLogin) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, SignUpGold)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_chauhan_store_fg),
                                contentDescription = authS.brandTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))
                            )
                        }
                        Text(
                            text = authS.brandTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BilingualTogglePill(currentLang = currentLang, onToggle = onToggleLanguage)
                }

                Spacer(Modifier.height(10.dp))
                Text(authS.signUpTitle, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(
                    authS.signUpSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SignUpGold.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SignUpEmerald,
                            focusedLabelColor = SignUpEmerald
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(authS.fullNameLabel) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SignUpEmerald) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("signup_name_input")
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(authS.emailLabel) },
                            placeholder = { Text(authS.emailHint) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = SignUpEmerald) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("signup_email_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(authS.passwordLabel) },
                            supportingText = { Text(authS.passwordHint) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SignUpEmerald) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(authS.confirmPasswordLabel) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SignUpEmerald) },
                            trailingIcon = {
                                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                    Icon(
                                        if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle confirm password"
                                    )
                                }
                            },
                            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                            supportingText = if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                                { Text(authS.errPasswordsMismatch) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input")
                        )

                        // Role Selector
                        Text(authS.selectRole, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RolePickCard(
                                title = authS.roleShopkeeper,
                                icon = Icons.Default.PointOfSale,
                                selected = selectedRole == "SHOPKEEPER",
                                accent = SignUpEmerald,
                                tag = "signup_role_shopkeeper",
                                onClick = { selectedRole = "SHOPKEEPER" },
                                modifier = Modifier.weight(1f)
                            )
                            RolePickCard(
                                title = authS.roleCustomer,
                                icon = Icons.Default.ShoppingBag,
                                selected = selectedRole == "CUSTOMER",
                                accent = SignUpGoldDark,
                                tag = "signup_role_customer",
                                onClick = { selectedRole = "CUSTOMER" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Conditional Shop Name (only when Shopkeeper is selected)
                        AnimatedVisibility(visible = selectedRole == "SHOPKEEPER") {
                            OutlinedTextField(
                                value = shopName,
                                onValueChange = { shopName = it },
                                label = { Text(authS.shopNameRequiredLabel) },
                                leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = SignUpEmerald) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("signup_shop_name_input")
                            )
                        }

                        // Error Banner
                        uiState.errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.dangerContainer,
                                modifier = Modifier.fillMaxWidth().testTag("signup_error_banner")
                            ) {
                                Text(
                                    err,
                                    color = semantic.danger,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSubmitSignUp(fullName, email, password, confirmPassword, selectedRole, shopName)
                            },
                            enabled = !uiState.isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignUpForestDeep,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("signup_submit_button")
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = SignUpGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    authS.createAccountBtn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        authS.haveAccountPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onNavigateBackToLogin) {
                        Text(authS.loginLink, fontWeight = FontWeight.Bold, color = SignUpEmerald)
                    }
                }
            }
        }
    }

    // Email Verification Prompt Dialog shown right after Sign Up
    if (uiState.showVerificationDialog) {
        AlertDialog(
            onDismissRequest = onContinueAfterSignUp,
            icon = {
                Icon(
                    Icons.Default.MarkEmailRead,
                    contentDescription = null,
                    tint = SignUpEmerald,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text(authS.verifyDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = authS.verifyDialogBody(uiState.pendingVerificationEmail),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    uiState.infoMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.successContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(msg, color = semantic.success, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    uiState.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.dangerContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(err, color = semantic.danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onResendVerification,
                        enabled = !uiState.isLoading && uiState.resendSecondsLeft == 0,
                        modifier = Modifier.fillMaxWidth().testTag("resend_verification_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (uiState.resendSecondsLeft > 0) {
                                authS.resendCooldown(uiState.resendSecondsLeft)
                            } else {
                                authS.resendVerificationBtn
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onContinueAfterSignUp,
                    colors = ButtonDefaults.buttonColors(containerColor = SignUpForestDeep),
                    modifier = Modifier.testTag("continue_after_signup_button")
                ) {
                    Text(authS.continueToAppBtn)
                }
            },
            dismissButton = {
                if (uiState.isFirebaseConfigured) {
                    TextButton(
                        onClick = onCheckVerified,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.testTag("check_verified_button")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(authS.checkVerifiedBtn)
                    }
                }
            }
        )
    }
}

@Composable
private fun RolePickCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
