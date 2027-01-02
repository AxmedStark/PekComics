package az.pekstudios.pekcomics.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import az.pekstudios.platform.common.AuthRepository
import az.pekstudios.platform.common.UserAccount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ProfileUiState(
    /** Null without an account. */
    val account: UserAccount? = null,
    val followedSeries: Int = 0,
    val finishedComics: Int = 0,
    val readPages: Int = 0,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    followRepository: FollowRepository,
    progressRepository: ReadingProgressRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.account,
        followRepository.followed,
        progressRepository.all,
    ) { account, followed, progress ->
        ProfileUiState(
            account = account,
            followedSeries = followed.size,
            finishedComics = progress.values.count { it.page + 1 >= it.pageCount },
            readPages = progress.values.sumOf { it.page + 1 },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ProfileUiState(),
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
