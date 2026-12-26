package az.pekstudios.pekcomics

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import coil.imageLoader
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PagePicturesTest {

    /** Coil's own loader would know nothing about comics, and could write pictures to the phone. */
    @Test
    fun `the screens load their pictures with the loader for comics`() {
        val loader = ApplicationProvider.getApplicationContext<Application>().imageLoader

        assertThat(loader.diskCache).isNull()
    }
}
