package az.pekstudios.pekcomics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import az.pekstudios.pekcomics.feature.auth.DeleteAccountDialog
import az.pekstudios.pekcomics.feature.auth.DeleteAccountViewModel
import az.pekstudios.pekcomics.feature.auth.LoginScreen
import az.pekstudios.pekcomics.feature.auth.LoginViewModel
import az.pekstudios.pekcomics.feature.profile.ProfileScreen

/** Shows the sign-in page in place of [content] until somebody is signed in. */
@Composable
internal fun SignInFirst(navController: NavController, content: @Composable () -> Unit) {
    val viewModel: LoginViewModel = hiltViewModel()
    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()

    if (isSignedIn) content() else LoginScreen(viewModel, navController::openPrivacy)
}

/** Has the same view model as [SignInFirst], because both belong to the same screen. */
@Composable
internal fun ProfileTab(onPrivacyPolicy: () -> Unit) {
    val viewModel: LoginViewModel = hiltViewModel()
    val deleteAccountViewModel: DeleteAccountViewModel = hiltViewModel()

    ProfileScreen(
        onLogOut = viewModel::logOut,
        onDeleteAccount = deleteAccountViewModel::open,
        onPrivacyPolicy = onPrivacyPolicy,
    )
    DeleteAccountDialog(deleteAccountViewModel)
}
