package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.KiranaApp
import com.example.core.AppLang
import com.example.core.PasswordHasher
import com.example.core.PreferencesManager
import com.example.core.authStringsFor
import com.example.data.KiranaRepository
import com.example.data.UserEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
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
import java.util.concurrent.TimeUnit

enum class AuthRoute { LOGIN, SIGN_UP, OTP }
enum class AuthPurpose { LOGIN, SIGN_UP }

data class PendingSignUpData(
    val fullName: String,
    val mobile: String,
    val role: String, // "SHOPKEEPER" or "CUSTOMER"
    val shopName: String,
    val passwordOrPin: String
)

data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val currentUser: UserEntity? = null,
    val route: AuthRoute = AuthRoute.LOGIN,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isFirebaseConfigured: Boolean = false,
    val useDebugTestOtp: Boolean = false,
    val pendingMobile: String = "",
    val pendingPurpose: AuthPurpose = AuthPurpose.LOGIN,
    val pendingSignUpData: PendingSignUpData? = null,
    val resendSecondsLeft: Int = 0
)

class AuthViewModel(
    application: Application,
    private val repository: KiranaRepository,
    private val preferences: PreferencesManager
) : AndroidViewModel(application) {

    companion object {
        const val DEFAULT_COUNTRY_CODE = "+91"
        const val DEBUG_TEST_OTP = "123456"
    }

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var verificationId: String? = null
    private var resendingToken: PhoneAuthProvider.ForceResendingToken? = null
    private var countdownJob: Job? = null

    init {
        val firebaseReady = checkFirebaseConfigured(application)
        _uiState.update {
            it.copy(
                isFirebaseConfigured = firebaseReady,
                useDebugTestOtp = !firebaseReady && BuildConfig.DEBUG
            )
        }
        checkExistingSession(firebaseReady)
    }

    private fun checkFirebaseConfigured(context: Context): Boolean {
        return try {
            val apps = FirebaseApp.getApps(context)
            apps.isNotEmpty() && FirebaseAuth.getInstance() != null
        } catch (_: Throwable) {
            false
        }
    }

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
                        restoredUser = repository.getUserByUid(fbUser.uid)
                            ?: fbUser.phoneNumber?.removePrefix(DEFAULT_COUNTRY_CODE)?.let {
                                repository.getUserByMobile(it)
                            }
                            ?: UserEntity(
                                uid = fbUser.uid,
                                fullName = fbUser.displayName?.ifBlank { "Store User" } ?: "Store User",
                                mobile = fbUser.phoneNumber?.removePrefix(DEFAULT_COUNTRY_CODE).orEmpty(),
                                role = settings.loggedInRole.ifBlank { "CUSTOMER" },
                                shopName = settings.shopName
                            )
                    }
                }

                if (restoredUser == null && settings.loggedInMobile.isNotBlank()) {
                    restoredUser = repository.getUserByMobile(settings.loggedInMobile)
                }

                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        currentUser = restoredUser
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isCheckingSession = false) }
            }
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

    fun toggleDebugTestOtp(enabled: Boolean) {
        _uiState.update {
            it.copy(
                useDebugTestOtp = enabled,
                errorMessage = null
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    /**
     * Login flow: Sends OTP to 10-digit Indian mobile number (+91).
     */
    fun requestLoginOtp(mobileRaw: String, activity: Activity?, lang: AppLang) {
        val strings = authStringsFor(lang)
        val mobile = mobileRaw.filter { it.isDigit() }.take(10)
        if (!isValidIndianMobile(mobile)) {
            _uiState.update { it.copy(errorMessage = strings.errInvalidMobile) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    infoMessage = null,
                    pendingMobile = mobile,
                    pendingPurpose = AuthPurpose.LOGIN,
                    pendingSignUpData = null
                )
            }
            val existing = repository.getUserByMobile(mobile)
            // In offline/password-less flow allow OTP for returning users or auto-register if Firebase is live
            if (existing == null && !_uiState.value.isFirebaseConfigured) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = strings.errAccountNotFound)
                }
                return@launch
            }
            dispatchOtp(mobile = mobile, activity = activity, lang = lang, forceResend = false)
        }
    }

    /**
     * Sign-up flow: Validates fields and sends real-time OTP before creating account.
     */
    fun requestSignUpOtp(
        fullName: String,
        mobileRaw: String,
        role: String,
        shopName: String,
        passwordOrPin: String,
        activity: Activity?,
        lang: AppLang
    ) {
        val strings = authStringsFor(lang)
        val mobile = mobileRaw.filter { it.isDigit() }.take(10)
        when {
            fullName.trim().length < 2 -> {
                _uiState.update { it.copy(errorMessage = strings.errInvalidName) }
                return
            }
            !isValidIndianMobile(mobile) -> {
                _uiState.update { it.copy(errorMessage = strings.errInvalidMobile) }
                return
            }
            role == "SHOPKEEPER" && shopName.trim().length < 2 -> {
                _uiState.update { it.copy(errorMessage = strings.errShopNameRequired) }
                return
            }
            passwordOrPin.trim().length < 4 -> {
                _uiState.update { it.copy(errorMessage = strings.errInvalidPassword) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val existing = repository.getUserByMobile(mobile)
            if (existing != null) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = strings.errAccountExists)
                }
                return@launch
            }
            val pending = PendingSignUpData(
                fullName = fullName.trim(),
                mobile = mobile,
                role = role,
                shopName = if (role == "SHOPKEEPER") shopName.trim() else "",
                passwordOrPin = passwordOrPin.trim()
            )
            _uiState.update {
                it.copy(
                    pendingMobile = mobile,
                    pendingPurpose = AuthPurpose.SIGN_UP,
                    pendingSignUpData = pending
                )
            }
            dispatchOtp(mobile = mobile, activity = activity, lang = lang, forceResend = false)
        }
    }

    fun resendOtp(activity: Activity?, lang: AppLang) {
        val state = _uiState.value
        if (state.resendSecondsLeft > 0 || state.pendingMobile.isBlank()) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        dispatchOtp(mobile = state.pendingMobile, activity = activity, lang = lang, forceResend = true)
    }

    private fun dispatchOtp(
        mobile: String,
        activity: Activity?,
        lang: AppLang,
        forceResend: Boolean
    ) {
        val strings = authStringsFor(lang)
        val fullPhone = "$DEFAULT_COUNTRY_CODE$mobile"
        val state = _uiState.value

        // Offline / Debug fallback when google-services.json isn't uploaded yet
        if (!state.isFirebaseConfigured || (BuildConfig.DEBUG && state.useDebugTestOtp)) {
            verificationId = "DEBUG_TEST_VERIFICATION"
            startResendCountdown()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    route = AuthRoute.OTP,
                    infoMessage = "${strings.infoOtpSent(fullPhone)} (${strings.testOtpHint})"
                )
            }
            return
        }

        if (activity == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Unable to start OTP verification from this context."
                )
            }
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(isLoading = true, infoMessage = strings.errOtpAutoRetrieved)
                    }
                    signInWithFirebaseCredential(credential, lang)
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val friendly = when (e) {
                    is FirebaseAuthInvalidCredentialsException -> strings.errInvalidMobile
                    is FirebaseTooManyRequestsException ->
                        if (lang == AppLang.HI) "बहुत अधिक प्रयास किए गए। थोड़ी देर बाद प्रयास करें।"
                        else "Too many OTP requests. Please try again later."
                    else -> e.localizedMessage ?: "OTP verification failed."
                }
                _uiState.update { it.copy(isLoading = false, errorMessage = friendly) }
            }

            override fun onCodeSent(
                verId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = verId
                resendingToken = token
                startResendCountdown()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        route = AuthRoute.OTP,
                        infoMessage = strings.infoOtpSent(fullPhone)
                    )
                }
            }
        }

        try {
            val builder = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(fullPhone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
            if (forceResend && resendingToken != null) {
                builder.setForceResendingToken(resendingToken!!)
            }
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Unable to trigger Firebase Phone Auth."
                )
            }
        }
    }

    /**
     * Verifies the 6-digit OTP entered by the user.
     */
    fun verifyOtpCode(codeRaw: String, lang: AppLang) {
        val strings = authStringsFor(lang)
        val code = codeRaw.filter { it.isDigit() }
        if (code.length != 6) {
            _uiState.update { it.copy(errorMessage = strings.errInvalidOtp) }
            return
        }

        val verId = verificationId
        val state = _uiState.value
        if (verId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = strings.errWrongOtp) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            if (verId == "DEBUG_TEST_VERIFICATION") {
                delay(450)
                if (code == DEBUG_TEST_OTP) {
                    completeVerifiedUser(uid = "local_${state.pendingMobile}")
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = strings.errWrongOtp) }
                }
                return@launch
            }

            try {
                val credential = PhoneAuthProvider.getCredential(verId, code)
                signInWithFirebaseCredential(credential, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = strings.errWrongOtp) }
            }
        }
    }

    private suspend fun signInWithFirebaseCredential(credential: PhoneAuthCredential, lang: AppLang) {
        val strings = authStringsFor(lang)
        try {
            val result = FirebaseAuth.getInstance().signInWithCredential(credential).await()
            val uid = result.user?.uid ?: "fb_${_uiState.value.pendingMobile}"
            completeVerifiedUser(uid = uid)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.update { it.copy(isLoading = false, errorMessage = strings.errWrongOtp) }
        }
    }

    private suspend fun completeVerifiedUser(uid: String) {
        val state = _uiState.value
        val signUp = state.pendingSignUpData
        val user: UserEntity = if (state.pendingPurpose == AuthPurpose.SIGN_UP && signUp != null) {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hash(signUp.passwordOrPin, salt)
            val entity = UserEntity(
                uid = uid,
                fullName = signUp.fullName,
                mobile = signUp.mobile,
                countryCode = DEFAULT_COUNTRY_CODE,
                role = signUp.role,
                shopName = signUp.shopName,
                passwordHash = hash,
                passwordSalt = salt,
                createdAt = System.currentTimeMillis(),
                lastLoginAt = System.currentTimeMillis()
            )
            val id = repository.saveUser(entity)
            if (signUp.role == "SHOPKEEPER" && signUp.shopName.isNotBlank()) {
                val cur = preferences.settingsFlow.first()
                preferences.updateShopInfo(
                    name = signUp.shopName,
                    nameHi = cur.shopNameHi,
                    phone = signUp.mobile,
                    address = cur.shopAddress,
                    gstin = cur.gstin,
                    defaultGst = cur.defaultGstEnabled
                )
            }
            entity.copy(id = id)
        } else {
            val existing = repository.getUserByMobile(state.pendingMobile)
            if (existing != null) {
                repository.updateUserLoginSession(existing.mobile, uid)
                existing.copy(uid = uid, lastLoginAt = System.currentTimeMillis())
            } else {
                val newCustomer = UserEntity(
                    uid = uid,
                    fullName = "Customer",
                    mobile = state.pendingMobile,
                    countryCode = DEFAULT_COUNTRY_CODE,
                    role = "CUSTOMER"
                )
                val id = repository.saveUser(newCustomer)
                newCustomer.copy(id = id)
            }
        }

        preferences.saveSession(uid = user.uid, mobile = user.mobile, role = user.role)
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = false,
                currentUser = user,
                route = AuthRoute.LOGIN,
                pendingSignUpData = null,
                errorMessage = null,
                infoMessage = null,
                resendSecondsLeft = 0
            )
        }
    }

    /**
     * Returning users can also sign in directly using their registered mobile + password/4-digit PIN.
     */
    fun loginWithPassword(mobileRaw: String, secret: String, lang: AppLang) {
        val strings = authStringsFor(lang)
        val mobile = mobileRaw.filter { it.isDigit() }.take(10)
        if (!isValidIndianMobile(mobile)) {
            _uiState.update { it.copy(errorMessage = strings.errInvalidMobile) }
            return
        }
        if (secret.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = strings.errInvalidPassword) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val user = repository.getUserByMobile(mobile)
            if (user == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = strings.errAccountNotFound) }
                return@launch
            }
            val valid = PasswordHasher.verify(secret.trim(), user.passwordSalt, user.passwordHash)
            if (!valid) {
                _uiState.update { it.copy(isLoading = false, errorMessage = strings.errWrongPassword) }
                return@launch
            }
            repository.updateUserLoginSession(user.mobile, user.uid)
            preferences.saveSession(uid = user.uid, mobile = user.mobile, role = user.role)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    currentUser = user,
                    errorMessage = null
                )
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
            countdownJob?.cancel()
            verificationId = null
            resendingToken = null
            _uiState.update {
                it.copy(
                    currentUser = null,
                    route = AuthRoute.LOGIN,
                    errorMessage = null,
                    infoMessage = null,
                    resendSecondsLeft = 0
                )
            }
        }
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _uiState.update { it.copy(resendSecondsLeft = sec) }
                if (sec > 0) delay(1000)
            }
        }
    }

    private fun isValidIndianMobile(mobile: String): Boolean =
        mobile.length == 10 && mobile.first() in '6'..'9'

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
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

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
