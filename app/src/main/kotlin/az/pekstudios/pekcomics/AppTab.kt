package az.pekstudios.pekcomics

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** One entry of the bar at the bottom. */
internal class AppTab(@StringRes val title: Int, val icon: ImageVector, val content: @Composable () -> Unit)
