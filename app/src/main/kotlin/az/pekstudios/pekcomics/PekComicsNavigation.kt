package az.pekstudios.pekcomics

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.feature.library.LibraryScreen
import az.pekstudios.pekcomics.feature.reader.ReaderScreen
import kotlinx.serialization.Serializable

@Serializable
internal data object LibraryRoute

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal data class ReaderRoute(val comicKey: String)

internal fun NavGraphBuilder.pekComicsScreens(navController: NavController) {
    composable<LibraryRoute> {
        LibraryScreen(onComicClick = navController::openReader)
    }

    composable<ReaderRoute> { backStackEntry ->
        ReaderScreen(comicId = backStackEntry.comicId(), onBackClick = navController::leaveReader)
    }
}

/** A second quick tap does not open a second reader. */
internal fun NavController.openReader(id: ComicId) {
    navigate(ReaderRoute(id.key)) {
        launchSingleTop = true
    }
}

/** A second quick tap must not close the comics too, that would leave an empty screen. */
internal fun NavController.leaveReader() {
    popBackStack<ReaderRoute>(inclusive = true)
}

internal fun NavBackStackEntry.comicId(): ComicId = ComicId(toRoute<ReaderRoute>().comicKey)
