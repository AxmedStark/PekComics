package az.pekstudios.pekcomics.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.platform.auth.GoogleAccountPicker
import az.pekstudios.platform.common.AuthRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeleteAccountUiState(
    val isOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val error: DataError? = null,
)

/** Lives longer than the profile page, which is gone as soon as the account is. */
@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val followRepository: FollowRepository,
    private val googleAccountPicker: GoogleAccountPicker,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeleteAccountUiState())
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    fun open() {
        _uiState.value = DeleteAccountUiState(isOpen = true)
    }

    fun close() {
        if (_uiState.value.isDeleting) return
        _uiState.value = DeleteAccountUiState()
    }

    /** [activityContext] is what Google's account picker opens on top of; it is not kept. */
    fun deleteAccount(activityContext: Context) {
        if (_uiState.value.isDeleting) return
        _uiState.value = DeleteAccountUiState(isOpen = true, isDeleting = true)

        viewModelScope.launch {
            val result = googleAccountPicker.pickIdToken(activityContext).flatMap { idToken ->
                // No token means that the user closed the picker, so nothing is deleted.
                if (idToken == null) PekResult.Success(false) else deleteConfirmed(idToken).map { true }
            }

            when (result) {
                is PekResult.Failure -> _uiState.value = DeleteAccountUiState(isOpen = true, error = result.error)
                is PekResult.Success -> if (result.data) finish() else open()
            }
        }
    }

    /** The account goes last: without it nobody could delete the followed series, and with it the user can try again. */
    private suspend fun deleteConfirmed(idToken: String): PekResult<Unit> = authRepository.confirmAccount(idToken)
        .flatMap { followRepository.unfollowAll() }
        .flatMap { authRepository.deleteAccount() }

    private suspend fun finish() {
        _uiState.value = DeleteAccountUiState()

        // Last, because it can take a moment and the sign-in page is already up.
        googleAccountPicker.forgetAccount()
    }
}
