package az.pekstudios.pekcomics.feature.profile

import app.cash.turbine.test
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.testing.repository.FakeFollowRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeReadingProgressRepository
import az.pekstudios.platform.common.UserAccount
import az.pekstudios.platform.testing.FakeAuthRepository
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val follows = FakeFollowRepository()
    private val progress = FakeReadingProgressRepository()

    private fun viewModel() = ProfileViewModel(auth, follows, progress)

    @Test
    fun `the page shows who is signed in, until they log out`() = runTest {
        auth.signedInAccount = UserAccount("Jane Doe", "jane@example.com")
        auth.setSignedIn(true)

        viewModel().uiState.test {
            assertThat(expectMostRecentItem().account).isEqualTo(UserAccount("Jane Doe", "jane@example.com"))

            auth.setSignedIn(false)

            assertThat(awaitItem().account).isNull()
        }
    }

    @Test
    fun `the numbers follow what the user follows and reads`() = runTest {
        follows.followed.value = setOf(SeriesId("a"), SeriesId("b"))
        // The first one was read to the end.
        progress.all.value = mapOf(ComicId("1") to ReadingProgress(9, 10), ComicId("2") to ReadingProgress(0, 20))

        viewModel().uiState.test {
            assertThat(expectMostRecentItem())
                .isEqualTo(ProfileUiState(followedSeries = 2, finishedComics = 1, readPages = 11))

            follows.followed.value = emptySet()

            assertThat(awaitItem().followedSeries).isEqualTo(0)
        }
    }
}
