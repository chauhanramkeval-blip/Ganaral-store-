package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.KiranaApp
import com.example.core.AppLang
import com.example.core.AuthStrings
import com.example.core.PasswordHasher
import com.example.core.PreferencesManager
import com.example.core.authStringsFor
import com.example.data.KiranaRepository
import com.example.data.UserEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val OWNER_EMAIL = "chauhanramkeval@gmail.com"

/**
 * Single source of truth for Shopkeeper (Admin/POS) access.
 * Strictly verifies the authenticated FirebaseAuth user's email.
 */
fun isOwner(user: FirebaseUser?): Boolean =
    user?.email?.equals(OWNER_EMAIL, ignoreCase = true) == true

fun isCurrentUserOwner(): Boolean = try {
    isOwner(FirebaseAuth.getInstance().currentUser)
} catch (_: Throwable) {
    false
}

enum class AuthRoute { LOGIN, SIGN_UP }

data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val currentUser: UserEntity? = null,
    val isOwnerUser: Boolean = false,
    val route: AuthRoute = AuthRoute.LOGIN,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isFirebaseConfigured: Boolean = false,
    val showVerificationDialog: Boolean = false,
    val pendingVerificationEmail: String = "",
    val resendSecondsLeft: Int = 0,
    val isResetSending: Boolean = false,
    val resetMessage: String? = null,
    val resetError: String? = null,
    val showResetSuccess: Boolean = false
)

class AuthViewModel(
    application: Application,
    private val repository: KiranaRepository,
    private val preferences: PreferencesManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var resendJob: Job? = null
    private var pendingVerifiedUser: UserEntity? = null

    init {
        val firebaseReady = checkFirebaseConfigured(application)
        _uiState.update { it.copy(isFirebaseConfigured = firebaseReady) }
        checkExistingSession(firebaseReady)
    }

    private fun checkFirebaseConfigured(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun safeAuth(): FirebaseAuth? = try {
        if (_uiState.value.isFirebaseConfigured) FirebaseAuth.getInstance() else null
    } catch (_: Throwable) {
        null
    }

    private fun safeFirestore(): FirebaseFirestore? = try {
        if (_uiState.value.isFirebaseConfigured) FirebaseFirestore.getInstance() else null
    } catch (_: Throwable) {
        null
    }

    /**
     * Startup check:
     * 1. If Firebase Auth has a currentUser, fetch their profile (`name`, `email`, `role`, `shopName`)
     *    from Cloud Firestore (`users/{uid}`) and fall back to Room/DataStore cache if offline.
     * 2. Otherwise (offline/no google-services.json), restore cached local session from DataStore + Room.
     */
    private fun checkExistingSession(firebaseReady: Boolean) {
        viewModelScope.launch {
            try {
                val settings = preferences.settingsFlow.first()
                var restoredUser: UserEntity? = null

                if (firebaseReady) {
                    val fbUser = try {
                        FirebaseAuth.getInstance().currentUser
                    } catch (_: Exception) {
                        null
                    }
                    if (fbUser != null) {
                        restoredUser = resolveProfileForFirebaseUser(fbUser, settings.loggedInRole, settings.shopName)
                        preferences.saveSession(
                            uid = restoredUser.uid,
                            mobile = restoredUser.mobile,
                            role = restoredUser.role,
                            email = restoredUser.email
                        )
                    }
                } else {
                    if (settings.loggedInEmail.isNotBlank()) {
                        restoredUser = repository.getUserByEmail(settings.loggedInEmail)
                    } else if (settings.loggedInUid.isNotBlank()) {
                        restoredUser = repository.getUserByUid(settings.loggedInUid)
                    } else if (settings.loggedInMobile.isNotBlank()) {
                        restoredUser = repository.getUserByMobile(settings.loggedInMobile)
                    }
                }

                val ownerFlag = if (firebaseReady) {
                    isOwner(safeAuth()?.currentUser)
                } else {
                    false
                }
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        currentUser = restoredUser,
                        isOwnerUser = ownerFlag
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isCheckingSession = false) }
            }
        }
    }

    private suspend fun resolveProfileForFirebaseUser(
        fbUser: FirebaseUser,
        fallbackRole: String,
        fallbackShopName: String
    ): UserEntity {
        val cached = repository.getUserByUid(fbUser.uid)
            ?: fbUser.email?.let { repository.getUserByEmail(it) }

        val fsProfile = fetchFirestoreUser(fbUser.uid)
        // Strict owner lock: role is determined exclusively by FirebaseAuth email.
        val role = if (isOwner(fbUser)) "SHOPKEEPER" else "CUSTOMER"

        val name = fsProfile?.name?.takeIf { it.isNotBlank() }
            ?: cached?.fullName?.takeIf { it.isNotBlank() }
            ?: fbUser.displayName?.takeIf { it.isNotBlank() }
            ?: fbUser.email?.substringBefore("@").orEmpty().ifBlank { "Store User" }

        val shopName = fsProfile?.shopName?.takeIf { it.isNotBlank() }
            ?: cached?.shopName?.takeIf { it.isNotBlank() }
            ?: if (role == "SHOPKEEPER") fallbackShopName else ""

        val email = (fbUser.email ?: fsProfile?.email ?: cached?.email.orEmpty()).trim().lowercase()

        val merged = (cached ?: UserEntity(uid = fbUser.uid, fullName = name, role = role)).copy(
            uid = fbUser.uid,
            fullName = name,
            email = email,
            role = role,
            shopName = shopName,
            isEmailVerified = fbUser.isEmailVerified,
            lastLoginAt = System.currentTimeMillis()
        )
        val id = repository.saveUser(merged)
        return merged.copy(id = if (merged.id == 0L) id else merged.id)
    }

    private data class RemoteProfile(
        val name: String,
        val email: String,
        val role: String,
        val shopName: String
    )

    private suspend fun fetchFirestoreUser(uid: String): RemoteProfile? {
        val db = safeFirestore() ?: return null
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) return null
            RemoteProfile(
                name = snap.getString("name").orEmpty(),
                email = snap.getString("email").orEmpty(),
                role = snap.getString("role").orEmpty(),
                shopName = snap.getString("shopName").orEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun saveFirestoreUser(
        uid: String,
        name: String,
        email: String,
        role: String,
        shopName: String
    ) {
        val db = safeFirestore() ?: return
        try {
            val now = System.currentTimeMillis()
            val payload = hashMapOf(
                "name" to name,
                "email" to email,
                "role" to role,
                "shopName" to shopName,
                "createdAt" to now,
                "updatedAt" to now
            )
            db.collection("users").document(uid).set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Firestore may not be enabled or rules may block offline — local Room/DataStore cache remains intact
        }
    }

    fun navigateTo(route: AuthRoute) {
        _uiState.update {
            it.copy(
                route = route,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun clearResetDialogState() {
        _uiState.update {
            it.copy(
                isResetSending = false,
                resetMessage = null,
                resetError = null,
                showResetSuccess = false
            )
        }
    }

    /**
     * Sign in with Firebase Email & Password (with safe offline Room fallback when google-services.json isn't present).
     */
    fun loginWithEmail(emailRaw: String, password: String, lang: AppLang) {
        val s = authStringsFor(lang)
        val email = emailRaw.trim().lowercase()
        when {
            !isValidEmail(email) -> {
                _uiState.update { it.copy(errorMessage = s.errInvalidEmail, infoMessage = null) }
                return
            }
            password.isEmpty() -> {
                _uiState.update { it.copy(errorMessage = s.errEmptyPassword, infoMessage = null) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val auth = safeAuth()
            if (auth == null) {
                // Offline / Local mode fallback so GitHub Actions & local previews work seamlessly
                val existing = repository.getUserByEmail(email)
                if (existing == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = s.errUserNotFound) }
                    return@launch
                }
                val valid = PasswordHasher.verify(password, existing.passwordSalt, existing.passwordHash)
                if (!valid) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = s.errWrongPassword) }
                    return@launch
                }
                repository.updateUserEmailSession(email, existing.uid, existing.isEmailVerified)
                preferences.saveSession(existing.uid, existing.mobile, existing.role, email)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = existing.copy(lastLoginAt = System.currentTimeMillis()),
                        errorMessage = null
                    )
                }
                return@launch
            }

            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val fbUser = result.user ?: error("Missing Firebase user")
                val settings = preferences.settingsFlow.first()
                val user = resolveProfileForFirebaseUser(fbUser, settings.loggedInRole, settings.shopName)

                preferences.saveSession(
                    uid = user.uid,
                    mobile = user.mobile,
                    role = user.role,
                    email = user.email
                )

                if (user.role == "SHOPKEEPER" && user.shopName.isNotBlank()) {
                    syncShopNameToSettings(user.shopName)
                }

                val ownerFlag = isOwner(fbUser)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = user,
                        isOwnerUser = ownerFlag,
                        errorMessage = null,
                        infoMessage = if (!fbUser.isEmailVerified) s.emailNotVerifiedBadge else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = mapFirebaseAuthError(e, s)
                    )
                }
            }
        }
    }

    /**
     * Sign up with Firebase Email & Password:
     * 1. Creates account with `createUserWithEmailAndPassword`
     * 2. Always assigns `role = "CUSTOMER"` in Firestore under `users/{uid}` (no public role picker)
     * 3. Sends verification email via `user.sendEmailVerification()`
     * 4. Shows the Email Verification prompt dialog with Resend button.
     */
    fun signUpWithEmail(
        fullNameRaw: String,
        emailRaw: String,
        password: String,
        confirmPassword: String,
        lang: AppLang
    ) {
        val s = authStringsFor(lang)
        val fullName = fullNameRaw.trim()
        val email = emailRaw.trim().lowercase()
        val role = "CUSTOMER"
        val shopName = ""

        when {
            fullName.length < 2 -> {
                _uiState.update { it.copy(errorMessage = s.errInvalidName) }
                return
            }
            !isValidEmail(email) -> {
                _uiState.update { it.copy(errorMessage = s.errInvalidEmail) }
                return
            }
            password.length < 6 -> {
                _uiState.update { it.copy(errorMessage = s.errPasswordTooShort) }
                return
            }
            password != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = s.errPasswordsMismatch) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val auth = safeAuth()
            if (auth == null) {
                // Safe offline/local mode when google-services.json isn't added yet
                val existing = repository.getUserByEmail(email)
                if (existing != null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = s.errEmailAlreadyInUse) }
                    return@launch
                }
                val salt = PasswordHasher.generateSalt()
                val hash = PasswordHasher.hash(password, salt)
                val localUid = "local_${System.currentTimeMillis()}"
                val entity = UserEntity(
                    uid = localUid,
                    fullName = fullName,
                    email = email,
                    mobile = "",
                    role = role,
                    shopName = shopName,
                    isEmailVerified = false,
                    passwordHash = hash,
                    passwordSalt = salt,
                    createdAt = System.currentTimeMillis(),
                    lastLoginAt = System.currentTimeMillis()
                )
                val rowId = repository.saveUser(entity)
                val saved = entity.copy(id = rowId)
                preferences.saveSession(saved.uid, saved.mobile, saved.role, saved.email)
                pendingVerifiedUser = saved
                startResendCooldown()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOwnerUser = false,
                        showVerificationDialog = true,
                        pendingVerificationEmail = email,
                        infoMessage = s.verificationEmailSent(email)
                    )
                }
                return@launch
            }

            try {
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val fbUser = result.user ?: error("Account created but user is unavailable.")

                // Always assign role = "CUSTOMER" in Firestore users/{uid} for public Sign Up
                saveFirestoreUser(
                    uid = fbUser.uid,
                    name = fullName,
                    email = email,
                    role = role,
                    shopName = shopName
                )

                // Send verification email automatically
                try {
                    fbUser.sendEmailVerification().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // User can still resend from the verification dialog
                }

                // Cache locally in Room + DataStore (no plaintext password stored!)
                val entity = UserEntity(
                    uid = fbUser.uid,
                    fullName = fullName,
                    email = email,
                    mobile = "",
                    role = if (isOwner(fbUser)) "SHOPKEEPER" else role,
                    shopName = shopName,
                    isEmailVerified = fbUser.isEmailVerified,
                    createdAt = System.currentTimeMillis(),
                    lastLoginAt = System.currentTimeMillis()
                )
                val rowId = repository.saveUser(entity)
                val saved = entity.copy(id = rowId)
                preferences.saveSession(saved.uid, saved.mobile, saved.role, saved.email)

                pendingVerifiedUser = saved
                startResendCooldown()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showVerificationDialog = true,
                        pendingVerificationEmail = email,
                        infoMessage = s.verificationEmailSent(email)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = mapFirebaseAuthError(e, s)
                    )
                }
            }
        }
    }

    /**
     * Resends the Firebase email verification link to the current signed-in user.
     */
    fun resendVerificationEmail(lang: AppLang) {
        val s = authStringsFor(lang)
        val state = _uiState.value
        if (state.resendSecondsLeft > 0) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val auth = safeAuth()
            val targetEmail = state.pendingVerificationEmail.ifBlank { state.currentUser?.email.orEmpty() }
            if (auth == null) {
                delay(300)
                startResendCooldown()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "${s.verificationEmailSent(targetEmail)} (${s.offlineModeBadge})"
                    )
                }
                return@launch
            }

            try {
                val fbUser = auth.currentUser
                    ?: error(s.errUserNotFound)
                fbUser.sendEmailVerification().await()
                startResendCooldown()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = s.verificationEmailSent(fbUser.email ?: targetEmail)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = mapFirebaseAuthError(e, s)
                    )
                }
            }
        }
    }

    /**
     * Refreshes Firebase user verification status when the user taps "I've Verified".
     */
    fun checkEmailVerifiedAndProceed(lang: AppLang) {
        val s = authStringsFor(lang)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val auth = safeAuth()
            if (auth == null) {
                proceedAfterVerificationDialog()
                return@launch
            }
            try {
                val fbUser = auth.currentUser
                if (fbUser != null) {
                    fbUser.reload().await()
                    val verified = fbUser.isEmailVerified
                    val email = fbUser.email.orEmpty()
                    if (verified) {
                        repository.updateUserEmailSession(email, fbUser.uid, true)
                        pendingVerifiedUser = pendingVerifiedUser?.copy(isEmailVerified = true)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                infoMessage = s.verifiedSuccessMsg
                            )
                        }
                        proceedAfterVerificationDialog()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = s.stillNotVerifiedMsg
                            )
                        }
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    proceedAfterVerificationDialog()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = mapFirebaseAuthError(e, s)
                    )
                }
            }
        }
    }

    fun proceedAfterVerificationDialog() {
        val nextUser = pendingVerifiedUser ?: _uiState.value.currentUser
        pendingVerifiedUser = null
        resendJob?.cancel()
        val ownerFlag = isOwner(safeAuth()?.currentUser)
        _uiState.update {
            it.copy(
                isLoading = false,
                showVerificationDialog = false,
                currentUser = nextUser,
                isOwnerUser = ownerFlag,
                route = AuthRoute.LOGIN,
                errorMessage = null,
                infoMessage = null,
                resendSecondsLeft = 0
            )
        }
    }

    /**
     * Sends a password reset link via Firebase `sendPasswordResetEmail`.
     */
    fun sendPasswordReset(emailRaw: String, lang: AppLang) {
        val s = authStringsFor(lang)
        val email = emailRaw.trim().lowercase()
        if (!isValidEmail(email)) {
            _uiState.update { it.copy(resetError = s.errInvalidEmail, resetMessage = null, showResetSuccess = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isResetSending = true, resetError = null, resetMessage = null, showResetSuccess = false)
            }
            val auth = safeAuth()
            if (auth == null) {
                delay(350)
                _uiState.update {
                    it.copy(
                        isResetSending = false,
                        showResetSuccess = true,
                        resetMessage = "${s.resetLinkSent(email)} (${s.offlineModeBadge})"
                    )
                }
                return@launch
            }
            try {
                auth.sendPasswordResetEmail(email).await()
                _uiState.update {
                    it.copy(
                        isResetSending = false,
                        showResetSuccess = true,
                        resetMessage = s.resetLinkSent(email)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isResetSending = false,
                        resetError = mapFirebaseAuthError(e, s)
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (_uiState.value.isFirebaseConfigured) {
                    try {
                        FirebaseAuth.getInstance().signOut()
                    } catch (_: Exception) {
                    }
                }
                preferences.clearSession()
            }
            resendJob?.cancel()
            pendingVerifiedUser = null
            _uiState.update {
                it.copy(
                    currentUser = null,
                    isOwnerUser = false,
                    route = AuthRoute.LOGIN,
                    errorMessage = null,
                    infoMessage = null,
                    showVerificationDialog = false,
                    pendingVerificationEmail = "",
                    resendSecondsLeft = 0
                )
            }
        }
    }

    private suspend fun syncShopNameToSettings(shopName: String) {
        val cur = preferences.settingsFlow.first()
        preferences.updateShopInfo(
            name = shopName,
            nameHi = cur.shopNameHi,
            phone = cur.shopPhone,
            address = cur.shopAddress,
            gstin = cur.gstin,
            defaultGst = cur.defaultGstEnabled
        )
    }

    private fun startResendCooldown() {
        resendJob?.cancel()
        resendJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _uiState.update { it.copy(resendSecondsLeft = sec) }
                if (sec > 0) delay(1000)
            }
        }
    }

    private fun isValidEmail(email: String): Boolean =
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun mapFirebaseAuthError(e: Exception, s: AuthStrings): String {
        return when (e) {
            is FirebaseAuthInvalidUserException -> s.errUserNotFound
            is FirebaseAuthUserCollisionException -> s.errEmailAlreadyInUse
            is FirebaseAuthWeakPasswordException -> s.errWeakPassword
            is FirebaseAuthInvalidCredentialsException -> {
                when (e.errorCode) {
                    "ERROR_INVALID_EMAIL" -> s.errInvalidEmail
                    "ERROR_WRONG_PASSWORD" -> s.errWrongPassword
                    else -> s.errInvalidCredentials
                }
            }
            is FirebaseNetworkException -> s.errNetworkError
            is FirebaseTooManyRequestsException -> s.errTooManyRequests
            else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: s.errGenericAuth
        }
    }

    override fun onCleared() {
        super.onCleared()
        resendJob?.cancel()
    }

    class Factory(private val app: KiranaApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(
                app,
                app.container.repository,
                app.container.preferencesManager
            ) as T
        }
    }
}
