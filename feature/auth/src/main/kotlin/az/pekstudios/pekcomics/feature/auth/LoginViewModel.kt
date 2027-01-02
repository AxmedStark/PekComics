package az.pekstudios.pekcomics.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.platform.auth.GoogleAccountPicker
import az.pekstudios.platform.common.AuthRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(val isSubmitting: Boolean = false, val error: DataError? = null)

enum class SignInState { SignedIn, WithoutAccount, AskUser }

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val googleAccountPicker: GoogleAccountPicker,
    private val skippedSignIn: SkippedSignIn,
) : ViewModel() {

    val signInState: StateFlow<SignInState> = authRepository.isSignedIn
        .combine(skippedSignIn.isSkipped, ::stateOf)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            // Known at once, or the sign-in page would flash at every start.
            initialValue = stateOf(authRepository.isSignedInNow(), skippedSignIn.isSkipped.value),
        )

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /** [activityContext] is what Google's account picker opens on top of; it is not kept. */
    fun signIn(activityContext: Context) {
        if (_uiState.value.isSubmitting) return
        _uiState.value = LoginUiState(isSubmitting = true)

        viewModelScope.launch {
            val result = googleAccountPicker.pickIdToken(activityContext).flatMap { idToken ->
                // No token means that the user closed the picker, which is fine.
                if (idToken == null) PekResult.Success(Unit) else authRepository.signInWithGoogle(idToken)
            }
            _uiState.value = LoginUiState(error = (result as? PekResult.Failure)?.error)
        }
    }

    fun continueWithoutAccount() {
        _uiState.value = LoginUiState()
        skippedSignIn.set(true)
    }

    /** For who went on without an account and wants one now. */
    fun openSignIn() = skippedSignIn.set(false)

    fun logOut() {
        viewModelScope.launch {
            authRepository.signOut()
            // Last, because it can take a moment and the sign-in page is already up.
            googleAccountPicker.forgetAccount()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun stateOf(isSignedIn: Boolean, isSkipped: Boolean) = when {
    isSignedIn -> SignInState.SignedIn
    isSkipped -> SignInState.WithoutAccount
    else -> SignInState.AskUser
}
