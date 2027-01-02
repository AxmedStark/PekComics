package az.pekstudios.pekcomics

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.firebase.FirebaseApp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The sign-in needs Firebase, and only the dev app has one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("FunctionNaming") // detekt knows only the folder "test".
class FirebaseTest {

    @Test
    fun `firebase starts with the app`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // A phone starts this part with the app, Robolectric only when it is asked for.
        app.contentResolver.acquireContentProviderClient("${app.packageName}.firebaseinitprovider")?.close()

        assertThat(FirebaseApp.getApps(app)).hasSize(1)
    }
}
