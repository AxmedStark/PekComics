package az.pekstudios.pekcomics.feature.profile

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.platform.common.UserAccount
import az.pekstudios.platform.ui.component.PekOutlinedButton
import az.pekstudios.platform.ui.theme.PekTheme

/** For who is signed in; nobody else gets this far. */
@Composable
fun ProfileScreen(
    onLogOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appVersion = remember(context) { context.appVersion() }

    ProfileContent(uiState, appVersion, onLogOut, onDeleteAccount, onPrivacyPolicy)
}

@Composable
internal fun ProfileContent(
    uiState: ProfileUiState,
    appVersion: String,
    onLogOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onPrivacyPolicy: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TitleRow(appVersion)
            // Not known for a moment after the page opens.
            AccountHeader(uiState.account ?: UserAccount(), modifier = Modifier.padding(vertical = 24.dp))
            Stats(uiState)
            Credits(modifier = Modifier.padding(top = 32.dp))
        }
        AccountButtons(onLogOut, onDeleteAccount, onPrivacyPolicy)
    }
}

@Composable
private fun AccountButtons(onLogOut: () -> Unit, onDeleteAccount: () -> Unit, onPrivacyPolicy: () -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PekOutlinedButton(
            text = stringResource(R.string.profile_log_out),
            onClick = onLogOut,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Filled.ExitToApp,
        )
        // With a large font they don't fit next to each other.
        FlowRow(horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = onPrivacyPolicy) {
                Text(
                    stringResource(R.string.profile_privacy_policy),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDeleteAccount) {
                Text(stringResource(R.string.profile_delete_account), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun Stats(uiState: ProfileUiState) {
    // All as high as the one with the longest text.
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val card = Modifier.weight(1f).fillMaxHeight()
        StatCard(uiState.followedSeries, stringResource(R.string.profile_series), card)
        StatCard(uiState.finishedComics, stringResource(R.string.profile_comics), card)
        StatCard(uiState.readPages, stringResource(R.string.profile_pages), card)
    }
}

/** Without the build number and the name of the flavor. */
private fun Context.appVersion(): String =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty().split(".").take(3).joinToString(".")

@Preview
@Composable
internal fun ProfilePreview() = PekTheme {
    val account = UserAccount("Jane Doe", "jane@example.com", "https://example.com/photo.jpg")
    val uiState = ProfileUiState(account, followedSeries = 12, finishedComics = 34, readPages = 1_280)
    Surface { ProfileContent(uiState, "1.0.0", onLogOut = {}, onDeleteAccount = {}, onPrivacyPolicy = {}) }
}
