package az.pekstudios.pekcomics

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

// Nothing before there is a server: made-up comics must not reach Google Play.

@Suppress("UnusedParameter") // The dev app needs it.
internal fun seriesTabs(navController: NavController) = emptyList<AppTab>()

@Suppress("UnusedParameter", "UnusedReceiverParameter")
internal fun NavGraphBuilder.seriesScreens(navController: NavController) = Unit
