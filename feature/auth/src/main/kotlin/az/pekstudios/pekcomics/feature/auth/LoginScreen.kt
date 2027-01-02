package az.pekstudios.pekcomics.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.component.toUserMessage
import az.pekstudios.platform.ui.theme.PekTheme

/** The first page of the app, until the user has signed in or goes on without an account. */
@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LoginContent(uiState, onSignIn = { viewModel.signIn(context) }, onSkip = viewModel::continueWithoutAccount)
}

@Composable
internal fun LoginContent(uiState: LoginUiState, onSignIn: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.login_title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )
        if (uiState.isSubmitting) {
            PekLoadingView()
        } else {
            PekButton(stringResource(R.string.login_google), onClick = onSignIn, modifier = Modifier.fillMaxWidth())
        }
        uiState.error?.let {
            Text(
                text = it.toUserMessage(),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        TextButton(
            onClick = onSkip,
            enabled = !uiState.isSubmitting,
            modifier = Modifier.padding(top = 16.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        ) {
            Text(stringResource(R.string.login_skip))
        }
    }
}

@Preview
@Composable
internal fun LoginPreview() = PekTheme {
    Surface { LoginContent(LoginUiState(), onSignIn = {}, onSkip = {}) }
}

@Preview
@Composable
internal fun LoginFailedPreview() = PekTheme {
    Surface { LoginContent(LoginUiState(error = DataError.Auth.GoogleUnavailable), onSignIn = {}, onSkip = {}) }
}
