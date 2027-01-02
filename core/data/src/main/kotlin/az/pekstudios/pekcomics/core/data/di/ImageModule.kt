package az.pekstudios.pekcomics.core.data.di

import android.content.Context
import az.pekstudios.pekcomics.core.data.comic.ComicCoverFetcher
import az.pekstudios.pekcomics.core.data.comic.ComicCoverKeyer
import az.pekstudios.pekcomics.core.data.comic.ComicPageFetcher
import az.pekstudios.pekcomics.core.data.comic.ComicPageKeyer
import az.pekstudios.pekcomics.core.network.PepperCarrot
import coil.ImageLoader
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ImageModule {

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        pages: ComicPageFetcher.Factory,
        covers: ComicCoverFetcher.Factory,
        @PepperCarrot freeComics: Lazy<OkHttpClient>,
    ): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(pages)
            add(ComicPageKeyer())
            add(covers)
            add(ComicCoverKeyer())
        }
        // From the internet come only the covers of the free comics and the user's own photo.
        // The client keeps them for a while.
        .callFactory { freeComics.get() }
        // The pages are on the phone already.
        .diskCache(null)
        .build()
}
