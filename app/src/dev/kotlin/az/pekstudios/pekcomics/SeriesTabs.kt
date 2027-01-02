package az.pekstudios.pekcomics

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.samples.SampleFollowRepository
import az.pekstudios.pekcomics.core.samples.SampleSeriesRepository
import az.pekstudios.pekcomics.feature.following.FollowingScreen
import az.pekstudios.pekcomics.feature.home.HomeScreen
import az.pekstudios.pekcomics.feature.profile.PrivacyScreen
import az.pekstudios.pekcomics.feature.search.SearchScreen
import az.pekstudios.pekcomics.feature.series.SeriesScreen
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.Serializable
import java.io.File
import javax.inject.Singleton

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal data class SeriesRoute(val seriesKey: String)

@Serializable
internal data object PrivacyRoute

/** The [library] and the tabs that need a server. Until there is one, the dev app fills them with made-up comics. */
internal fun tabsWith(library: AppTab, navController: NavController) = listOf(
    AppTab(R.string.tab_home, Icons.Default.Home) { HomeScreen(onSeriesClick = navController::openSeries) },
    library,
    AppTab(R.string.tab_search, Icons.Default.Search) { SearchScreen(onSeriesClick = navController::openSeries) },
    AppTab(R.string.tab_following, Icons.Default.Bookmarks) {
        FollowingScreen(onSeriesClick = navController::openSeries)
    },
    AppTab(R.string.tab_profile, Icons.Default.Person) { ProfileTab(navController::openPrivacy) },
)

/** The screens that such a tab leads to. */
internal fun NavGraphBuilder.seriesScreens(navController: NavController) {
    composable<SeriesRoute> { backStackEntry ->
        SeriesScreen(
            seriesId = SeriesId(backStackEntry.toRoute<SeriesRoute>().seriesKey),
            onBackClick = { navController.popBackStack<SeriesRoute>(inclusive = true) },
        )
    }

    composable<PrivacyRoute> {
        PrivacyScreen(onBackClick = { navController.popBackStack<PrivacyRoute>(inclusive = true) })
    }
}

/** A second quick tap does not open it twice. */
private fun NavController.openSeries(id: SeriesId) {
    navigate(SeriesRoute(id.key)) {
        launchSingleTop = true
    }
}

/** From the sign-in page too: it can be read before there is an account. */
internal fun NavController.openPrivacy() {
    navigate(PrivacyRoute) {
        launchSingleTop = true
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal object SamplesModule {

    @Provides
    @Singleton
    fun provideSeriesRepository(): SeriesRepository = SampleSeriesRepository()

    @Provides
    @Singleton
    fun provideFollowRepository(@ApplicationContext context: Context): FollowRepository =
        SampleFollowRepository(File(context.filesDir, "followed_samples"))
}
