package az.pekstudios.pekcomics

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.feature.free.FreeComicsScreen
import az.pekstudios.pekcomics.feature.library.LibraryScreen
import az.pekstudios.pekcomics.feature.library.OpenFileScreen
import az.pekstudios.pekcomics.feature.reader.ReaderScreen
import kotlinx.serialization.Serializable

@Serializable
internal data object LibraryRoute

@Serializable
internal data object FreeComicsRoute

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal data class ReaderRoute(val comicKey: String)

/** The address of a single file, from another app or chosen in this one. */
@Serializable
internal data class OpenFileRoute(val address: String)

internal fun NavGraphBuilder.pekComicsScreens(navController: NavController) {
    seriesScreens(navController)

    composable<LibraryRoute> {
        SignInFirst(navController) {
            val library = AppTab(R.string.tab_comics, Icons.AutoMirrored.Filled.LibraryBooks) {
                LibraryScreen(
                    onComicClick = navController::openReader,
                    onFileChosen = navController::openFile,
                    onFreeComics = navController::openFreeComics,
                )
            }
            MainScreen(tabsWith(library, navController))
        }
    }

    composable<FreeComicsRoute> {
        FreeComicsScreen(onComicClick = navController::openReader, onBackClick = navController::leaveFreeComics)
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

/** Whatever was open is closed, so the way back always leads to the tabs. */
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

/** A second quick tap does not open them twice. */
internal fun NavController.openFreeComics() {
    navigate(FreeComicsRoute) {
        launchSingleTop = true
    }
}

internal fun NavController.leaveFreeComics() {
    popBackStack<FreeComicsRoute>(inclusive = true)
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
