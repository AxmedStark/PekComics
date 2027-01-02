package az.pekstudios.pekcomics

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.feature.auth.SkippedSignIn
import org.junit.rules.ExternalResource

/** Starts the app behind the sign-in page. Has to come before the rule that opens the app. */
class PastSignInRule : ExternalResource() {

    override fun before() {
        startFirebase()
        SkippedSignIn(ApplicationProvider.getApplicationContext()).set(true)
    }
}

/** A phone starts Firebase with the app, Robolectric only when it is asked for. */
internal fun startFirebase() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.contentResolver.acquireContentProviderClient("${app.packageName}.firebaseinitprovider")?.close()
}
