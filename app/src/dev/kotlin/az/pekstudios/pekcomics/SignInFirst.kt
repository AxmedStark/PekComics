package az.pekstudios.pekcomics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.feature.auth.DeleteAccountDialog
import az.pekstudios.pekcomics.feature.auth.DeleteAccountViewModel
import az.pekstudios.pekcomics.feature.auth.LoginScreen
import az.pekstudios.pekcomics.feature.auth.LoginViewModel
import az.pekstudios.pekcomics.feature.auth.SignInState
import az.pekstudios.pekcomics.feature.profile.ProfileScreen

/** Shows the sign-in page in place of [content] until the user has chosen. */
@Composable
internal fun SignInFirst(content: @Composable () -> Unit) {
    val viewModel: LoginViewModel = hiltViewModel()
    val state by viewModel.signInState.collectAsStateWithLifecycle()

    if (state == SignInState.AskUser) LoginScreen(viewModel) else content()
}

/** Has the same view model as [SignInFirst], because both belong to the same screen. */
@Composable
internal fun ProfileTab() {
    val viewModel: LoginViewModel = hiltViewModel()
    val deleteAccountViewModel: DeleteAccountViewModel = hiltViewModel()
    val state by viewModel.signInState.collectAsStateWithLifecycle()

    ProfileScreen(
        isSignedIn = state == SignInState.SignedIn,
        onSignIn = viewModel::openSignIn,
        onLogOut = viewModel::logOut,
        onDeleteAccount = deleteAccountViewModel::open,
    )
    DeleteAccountDialog(deleteAccountViewModel)
}
