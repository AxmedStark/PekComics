package az.pekstudios.pekcomics

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.rules.ExternalResource

/** Starts the app with somebody signed in. Has to come before the rule that opens the app. */
class PastSignInRule : ExternalResource() {

    private val user = mockk<FirebaseUser> {
        every { uid } returns "user-1"
        every { displayName } returns "Jane Doe"
        every { email } returns "jane@example.com"
        every { photoUrl } returns null
    }

    override fun before() {
        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns signedInAuth()
    }

    override fun after() = unmockkStatic(FirebaseAuth::class)

    private fun signedInAuth(): FirebaseAuth = mockk {
        val listeners = mutableListOf<FirebaseAuth.AuthStateListener>()
        every { currentUser } returns user
        every { addAuthStateListener(any()) } answers {
            listeners += firstArg<FirebaseAuth.AuthStateListener>().also { it.onAuthStateChanged(this@mockk) }
        }
        every { removeAuthStateListener(any()) } answers { listeners -= firstArg<FirebaseAuth.AuthStateListener>() }
        every { signOut() } answers {
            every { this@mockk.currentUser } returns null
            listeners.toList().forEach { it.onAuthStateChanged(this@mockk) }
        }
    }
}

/** A phone starts Firebase with the app, Robolectric only when it is asked for. */
internal fun startFirebase() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.contentResolver.acquireContentProviderClient("${app.packageName}.firebaseinitprovider")?.close()
}
