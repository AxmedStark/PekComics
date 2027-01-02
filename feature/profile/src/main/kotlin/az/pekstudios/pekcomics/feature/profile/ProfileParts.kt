package az.pekstudios.pekcomics.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.platform.common.UserAccount
import az.pekstudios.platform.ui.component.UserPhoto

@Composable
internal fun TitleRow(appVersion: String) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Center),
        )
        Text(
            text = stringResource(R.string.profile_version, appVersion),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** Photo, name and email. Without a name the email takes its place. */
@Composable
internal fun AccountHeader(account: UserAccount, modifier: Modifier = Modifier) {
    val lines = listOfNotNull(account.name, account.email)
    Header(
        photoUrl = account.photoUrl,
        title = lines.firstOrNull().orEmpty(),
        text = lines.getOrNull(1),
        modifier = modifier,
    )
}

@Composable
internal fun NoAccountHeader(modifier: Modifier = Modifier) = Header(
    photoUrl = null,
    title = stringResource(R.string.profile_no_account),
    text = stringResource(R.string.profile_why_sign_in),
    modifier = modifier,
)

@Composable
private fun Header(photoUrl: String?, title: String, text: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        UserPhoto(
            url = photoUrl,
            size = 100.dp,
            contentDescription = stringResource(R.string.profile_photo),
            onClick = null,
        )
        Text(
            text = title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        text?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
internal fun StatCard(number: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = number.toString(), style = MaterialTheme.typography.titleLarge)
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
