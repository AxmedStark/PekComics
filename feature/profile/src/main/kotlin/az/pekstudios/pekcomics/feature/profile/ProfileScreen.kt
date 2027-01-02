package az.pekstudios.pekcomics.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekOutlinedButton
import az.pekstudios.platform.ui.theme.PekTheme

/** [onSignIn] leads to the sign-in page. */
@Composable
fun ProfileScreen(isSignedIn: Boolean, onSignIn: () -> Unit, onLogOut: () -> Unit) {
    val about = if (isSignedIn) R.string.profile_signed_in else R.string.profile_signed_out

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_title),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(about),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (isSignedIn) {
            PekOutlinedButton(
                text = stringResource(R.string.profile_log_out),
                onClick = onLogOut,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Filled.ExitToApp,
            )
        } else {
            PekButton(
                stringResource(R.string.profile_sign_in),
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview
@Composable
internal fun SignedOutPreview() = PekTheme {
    Surface { ProfileScreen(isSignedIn = false, onSignIn = {}, onLogOut = {}) }
}

@Preview
@Composable
internal fun SignedInPreview() = PekTheme {
    Surface { ProfileScreen(isSignedIn = true, onSignIn = {}, onLogOut = {}) }
}
