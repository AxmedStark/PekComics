package az.pekstudios.pekcomics

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.samples.SampleSeriesRepository
import az.pekstudios.pekcomics.feature.search.SearchScreen
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The tabs that need a server. Until there is one, the dev app fills them with made-up comics. */
internal val seriesTabs = listOf(
    AppTab(R.string.tab_search, Icons.Default.Search) { SearchScreen() },
)

@Module
@InstallIn(SingletonComponent::class)
internal object SamplesModule {

    @Provides
    @Singleton
    fun provideSeriesRepository(): SeriesRepository = SampleSeriesRepository()
}
