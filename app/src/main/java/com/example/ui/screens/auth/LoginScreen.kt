package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private val BrandForestDeep = Color(0xFF073614)
private val BrandEmerald = Color(0xFF0E7C52)
private val BrandGold = Color(0xFFFBBF24)
private val BrandGoldDark = Color(0xFFD97706)

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    currentLang: AppLang,
    onToggleLanguage: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onClearResetDialogState: () -> Unit,
    onNavigateToSignUp: () -> Unit
) {
    val authS = authStringsFor(currentLang)
    val semantic = LocalSemanticColors.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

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
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Dark Green & Golden Top Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(2.dp, BrandGold),
                            shadowElevation = 3.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_chauhan_store_fg),
                                contentDescription = authS.brandTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Text(
                            text = authS.brandTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BilingualTogglePill(currentLang = currentLang, onToggle = onToggleLanguage)
                }

                Spacer(Modifier.height(18.dp))

                // Editorial Dark Green & Gold Welcome Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(BrandForestDeep, BrandEmerald)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (uiState.isFirebaseConfigured) {
                                BrandGold.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isFirebaseConfigured) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = BrandGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (uiState.isFirebaseConfigured) authS.liveFirebaseBadge else authS.offlineModeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = authS.welcomeTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = authS.loginSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                // Helpful Offline Mode notice when google-services.json isn't uploaded yet
                AnimatedVisibility(visible = !uiState.isFirebaseConfigured) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.warningContainer,
                        border = BorderStroke(1.dp, BrandGoldDark.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = authS.offlineModeBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.warning,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Login Form Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = authS.loginTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(authS.emailLabel) },
                            placeholder = { Text(authS.emailHint) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = BrandEmerald) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandEmerald,
                                focusedLabelColor = BrandEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("login_email_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(authS.passwordLabel) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = BrandEmerald) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandEmerald,
                                focusedLabelColor = BrandEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("login_password_input")
                        )

                        // Forgot Password link aligned right
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = {
                                    onClearResetDialogState()
                                    showForgotDialog = true
                                },
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = authS.forgotPasswordLink,
                                    color = BrandGoldDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Error Banner
                        uiState.errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.dangerContainer,
                                modifier = Modifier.fillMaxWidth().testTag("login_error_banner")
                            ) {
                                Text(
                                    text = err,
                                    color = semantic.danger,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Info Banner
                        uiState.infoMessage?.let { info ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.successContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = info,
                                    color = semantic.success,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onLogin(email, password) },
                            enabled = !uiState.isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandForestDeep,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("login_submit_button")
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = BrandGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = BrandGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = authS.loginBtn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Text(
                            text = authS.noAccountPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )

                        OutlinedButton(
                            onClick = onNavigateToSignUp,
                            border = BorderStroke(1.5.dp, BrandGoldDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("go_to_signup_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = BrandGoldDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = authS.createNewAccountBtn,
                                color = BrandGoldDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Forgot Password Dialog
    if (showForgotDialog) {
        var resetEmail by remember(showForgotDialog) { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = {
                showForgotDialog = false
                onClearResetDialogState()
            },
            icon = {
                Icon(Icons.Default.LockReset, contentDescription = null, tint = BrandGoldDark, modifier = Modifier.size(30.dp))
            },
            title = { Text(authS.forgotPasswordTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = authS.forgotPasswordSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(authS.emailLabel) },
                        placeholder = { Text(authS.emailHint) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("forgot_email_input")
                    )
                    uiState.resetError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.dangerContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(err, color = semantic.danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    uiState.resetMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.successContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(msg, color = semantic.success, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSendPasswordReset(resetEmail) },
                    enabled = !uiState.isResetSending,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandForestDeep),
                    modifier = Modifier.testTag("send_reset_link_button")
                ) {
                    if (uiState.isResetSending) {
                        CircularProgressIndicator(color = BrandGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(authS.sendResetLink)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showForgotDialog = false
                        onClearResetDialogState()
                    }
                ) { Text(authS.cancel) }
            }
        )
    }
}
