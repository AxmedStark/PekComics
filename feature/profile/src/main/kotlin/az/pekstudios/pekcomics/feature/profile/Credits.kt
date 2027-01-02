package az.pekstudios.pekcomics.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp

private const val AUTHOR_PAGE = "https://www.peppercarrot.com"
private const val CC_BY_PAGE = "https://creativecommons.org/licenses/by/4.0/"
private const val LIBARCHIVE_LICENSE = "https://github.com/libarchive/libarchive/blob/master/COPYING"

/** Whose work is in the app. The source of the series has to be named here too, once there is one. */
@Composable
internal fun Credits(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_credits),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        CreditLine {
            append(stringResource(R.string.credits_free_comic))
            append(' ')
            link(AUTHOR_PAGE, stringResource(R.string.credits_david_revoy))
            append(" · ")
            link(CC_BY_PAGE, stringResource(R.string.credits_cc_by))
        }
        CreditLine {
            append(stringResource(R.string.credits_cbr))
            append(' ')
            link(LIBARCHIVE_LICENSE, stringResource(R.string.credits_libarchive))
        }
    }
}

@Composable
private fun CreditLine(content: @Composable AnnotatedString.Builder.() -> Unit) {
    Text(
        text = buildAnnotatedString { content() },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun AnnotatedString.Builder.link(url: String, text: String) {
    val style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    withLink(LinkAnnotation.Url(url, TextLinkStyles(style))) { append(text) }
}
