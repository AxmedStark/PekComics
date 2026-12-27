package az.pekstudios.pekcomics

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Provider

@HiltAndroidApp
class PekComicsApplication :
    Application(),
    ImageLoaderFactory {

    @Inject
    lateinit var imageLoader: Provider<ImageLoader>

    /** Coil asks for it when the first picture is shown. */
    override fun newImageLoader(): ImageLoader = imageLoader.get()
}
