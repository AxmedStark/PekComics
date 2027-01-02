package az.pekstudios.pekcomics.feature.auth

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.FakeAuthRepository
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val googleAccounts = FakeGoogleAccountPicker()
    private val context: Context = ApplicationProvider.getApplicationContext<Application>()

    /** With a new [SkippedSignIn], as after a start of the app. */
    private fun viewModel() = LoginViewModel(auth, googleAccounts, SkippedSignIn(context))

    @Test
    fun `the first open asks the user to sign in, and the chosen account does`() = runTest {
        googleAccounts.result = PekResult.Success("token-1")
        val viewModel = viewModel()

        viewModel.signInState.test {
            assertThat(awaitItem()).isEqualTo(SignInState.AskUser)
            viewModel.signIn(context)

            assertThat(awaitItem()).isEqualTo(SignInState.SignedIn)
        }
        assertThat(auth.googleCalls).containsExactly("token-1")
        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState())
    }

    /** Otherwise the sign-in page would flash at every start. */
    @Test
    fun `who is signed in already is known from the start`() {
        auth.setSignedIn(true)

        assertThat(viewModel().signInState.value).isEqualTo(SignInState.SignedIn)
    }

    @Test
    fun `who goes on without an account is not asked at the next start`() = runTest {
        val viewModel = viewModel()

        viewModel.signInState.test {
            assertThat(awaitItem()).isEqualTo(SignInState.AskUser)
            viewModel.continueWithoutAccount()

            assertThat(awaitItem()).isEqualTo(SignInState.WithoutAccount)
        }
        assertThat(viewModel().signInState.value).isEqualTo(SignInState.WithoutAccount)
    }

    @Test
    fun `who has no account can sign in later`() = runTest {
        viewModel().continueWithoutAccount()
        val viewModel = viewModel()

        viewModel.signInState.test {
            assertThat(awaitItem()).isEqualTo(SignInState.WithoutAccount)
            viewModel.openSignIn()

            assertThat(awaitItem()).isEqualTo(SignInState.AskUser)
        }
    }

    @Test
    fun `an old error is gone when the sign-in page opens again`() {
        googleAccounts.result = PekResult.Failure(DataError.Network)
        val viewModel = viewModel()
        viewModel.signIn(context)
        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState(error = DataError.Network))

        viewModel.continueWithoutAccount()
        viewModel.openSignIn()

        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState())
    }

    @Test
    fun `closing the picker is not an error`() {
        val viewModel = viewModel()

        viewModel.signIn(context)

        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState())
        assertThat(googleAccounts.pickCount).isEqualTo(1)
        assertThat(auth.googleCalls).isEmpty()
    }

    @Test
    fun `a failure of the picker is shown`() {
        googleAccounts.result = PekResult.Failure(DataError.Auth.GoogleUnavailable)
        val viewModel = viewModel()

        viewModel.signIn(context)

        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState(error = DataError.Auth.GoogleUnavailable))
        assertThat(auth.googleCalls).isEmpty()
    }

    @Test
    fun `a refused account is shown`() {
        googleAccounts.result = PekResult.Success("token-1")
        auth.googleResult = PekResult.Failure(DataError.Network)
        val viewModel = viewModel()

        viewModel.signIn(context)

        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState(error = DataError.Network))
    }

    @Test
    fun `while the picker is open there is no old error, and a second tap does nothing`() {
        googleAccounts.result = PekResult.Failure(DataError.Network)
        val viewModel = viewModel()
        viewModel.signIn(context)
        googleAccounts.closed = CompletableDeferred()

        viewModel.signIn(context)
        viewModel.signIn(context)

        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState(isSubmitting = true))
        assertThat(googleAccounts.pickCount).isEqualTo(2)
    }

    /** Otherwise the next person on this phone could be signed in with the last account. */
    @Test
    fun `logging out leads to the sign-in page and forgets the Google account`() = runTest {
        auth.setSignedIn(true)
        val viewModel = viewModel()

        viewModel.signInState.test {
            assertThat(awaitItem()).isEqualTo(SignInState.SignedIn)
            viewModel.logOut()

            assertThat(awaitItem()).isEqualTo(SignInState.AskUser)
        }
        assertThat(auth.signOutCallCount).isEqualTo(1)
        assertThat(googleAccounts.forgetCount).isEqualTo(1)
    }
}
