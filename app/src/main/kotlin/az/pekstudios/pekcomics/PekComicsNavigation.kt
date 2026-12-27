package az.pekstudios.pekcomics

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.feature.library.LibraryScreen
import az.pekstudios.pekcomics.feature.library.OpenFileScreen
import az.pekstudios.pekcomics.feature.reader.ReaderScreen
import kotlinx.serialization.Serializable

@Serializable
internal data object LibraryRoute

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal data class ReaderRoute(val comicKey: String)

/** The address of a single file, from another app or chosen in this one. */
@Serializable
internal data class OpenFileRoute(val address: String)

internal fun NavGraphBuilder.pekComicsScreens(navController: NavController) {
    composable<LibraryRoute> {
        LibraryScreen(onComicClick = navController::openReader, onFileChosen = navController::openFile)
    }

    composable<OpenFileRoute> { backStackEntry ->
        OpenFileScreen(
            address = backStackEntry.toRoute<OpenFileRoute>().address,
            onOpened = navController::openCopy,
            onBackClick = navController::leaveFile,
        )
    }

    composable<ReaderRoute> { backStackEntry ->
        ReaderScreen(comicId = backStackEntry.comicId(), onBackClick = navController::leaveReader)
    }
}

/** Whatever was open is closed, so the way back always leads to the comics. */
internal fun NavController.openFile(address: String) {
    navigate(OpenFileRoute(address)) {
        popUpTo<LibraryRoute>()
    }
}

/** The reader takes the place of the screen that copied the file. */
internal fun NavController.openCopy(id: ComicId) {
    navigate(ReaderRoute(id.key)) {
        popUpTo<LibraryRoute>()
    }
}

internal fun NavController.leaveFile() {
    popBackStack<OpenFileRoute>(inclusive = true)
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
