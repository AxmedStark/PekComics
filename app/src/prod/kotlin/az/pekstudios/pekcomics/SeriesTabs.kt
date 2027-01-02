package az.pekstudios.pekcomics

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

// Nothing before there is a server: made-up comics must not reach Google Play.

@Suppress("UnusedParameter") // The dev app needs it.
internal fun tabsWith(library: AppTab, navController: NavController) = listOf(library)

/** Nobody has to sign in, because nothing here needs an account yet. */
@Suppress("UnusedParameter")
@Composable
internal fun SignInFirst(navController: NavController, content: @Composable () -> Unit) = content()

@Suppress("UnusedParameter", "UnusedReceiverParameter")
internal fun NavGraphBuilder.seriesScreens(navController: NavController) = Unit
