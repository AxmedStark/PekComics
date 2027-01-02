package az.pekstudios.pekcomics.feature.auth

import android.content.Context
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.testing.repository.FakeFollowRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.FakeAuthRepository
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class DeleteAccountViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { setSignedIn(true) }
    private val follows = FakeFollowRepository().apply { followed.value = setOf(SeriesId("a")) }
    private val googleAccounts = FakeGoogleAccountPicker().apply { result = PekResult.Success("token-1") }
    private val activity = mockk<Context>()

    private val viewModel = DeleteAccountViewModel(auth, follows, googleAccounts)

    private val state get() = viewModel.uiState.value

    @Test
    fun `a confirmed user loses the followed series and the account`() = runTest {
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(auth.confirmCalls).containsExactly("token-1")
        assertThat(follows.followed.value).isEmpty()
        assertThat(auth.isSignedInNow()).isFalse()
        assertThat(googleAccounts.forgetCount).isEqualTo(1)
        assertThat(state).isEqualTo(DeleteAccountUiState())
    }

    @Test
    fun `closing the Google picker deletes nothing and leaves the dialog open`() = runTest {
        googleAccounts.result = PekResult.Success(null)
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(googleAccounts.pickCount).isEqualTo(1)
        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true))
        assertNothingIsDeleted()
    }

    @Test
    fun `another Google account deletes nothing`() = runTest {
        auth.confirmResult = PekResult.Failure(DataError.Auth.DifferentAccount)
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Auth.DifferentAccount))
        assertNothingIsDeleted()
    }

    /** Without the account nobody could delete the followed series any more. */
    @Test
    fun `the account stays if the followed series could not be deleted`() = runTest {
        follows.error = DataError.Network
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Network))
        assertNothingIsDeleted()
    }

    @Test
    fun `an account that could not be deleted can be deleted with a second try`() = runTest {
        auth.deleteResult = PekResult.Failure(DataError.Network)
        viewModel.open()
        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Network))
        assertThat(auth.isSignedInNow()).isTrue()
        assertThat(googleAccounts.forgetCount).isEqualTo(0)

        auth.deleteResult = PekResult.Success(Unit)
        viewModel.deleteAccount(activity)

        assertThat(auth.isSignedInNow()).isFalse()
    }

    @Test
    fun `the dialog cannot be closed while the account is being deleted`() = runTest {
        val server = CompletableDeferred<Unit>()
        follows.beforeUnfollowAll = { server.await() }
        viewModel.open()
        viewModel.deleteAccount(activity)

        viewModel.close()

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, isDeleting = true))
        server.complete(Unit)
        assertThat(state).isEqualTo(DeleteAccountUiState())
    }

    /** The button is only disabled once the screen is drawn again, which a fast second tap does not wait for. */
    @Test
    fun `a double tap asks for the account once`() = runTest {
        googleAccounts.closed = CompletableDeferred()
        viewModel.open()

        viewModel.deleteAccount(activity)
        viewModel.deleteAccount(activity)

        assertThat(googleAccounts.pickCount).isEqualTo(1)
    }

    @Test
    fun `an error is gone when the dialog is opened again`() = runTest {
        auth.confirmResult = PekResult.Failure(DataError.Network)
        viewModel.open()
        viewModel.deleteAccount(activity)
        assertThat(state.error).isEqualTo(DataError.Network)

        viewModel.close()
        assertThat(state).isEqualTo(DeleteAccountUiState())

        viewModel.open()
        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true))
    }

    private fun assertNothingIsDeleted() {
        assertThat(follows.followed.value).containsExactly(SeriesId("a"))
        assertThat(auth.deleteCallCount).isEqualTo(0)
        assertThat(googleAccounts.forgetCount).isEqualTo(0)
    }
}
