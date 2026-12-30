package az.pekstudios.pekcomics

import android.app.Application
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Libraries add their own parts to the app. These tests show when a new one comes with them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ManifestTest {

    @Test
    fun `other apps can only open the main screen`() {
        val info = packageInfo(
            PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS,
        )
        val parts = listOf<Array<out ComponentInfo>?>(info.activities, info.services, info.receivers, info.providers)
            .flatMap { it?.toList().orEmpty() }

        assertThat(parts.filter { it.exported }.map { it.name }.filterNot { it in TEST_PARTS }).containsExactly(
            MainActivity::class.java.name,
            // Only Android itself may call it: it needs a permission that no app gets.
            "androidx.profileinstaller.ProfileInstallReceiver",
        )
    }

    @Test
    fun `the app only asks for the internet`() {
        val permissions = packageInfo(PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()

        assertThat(permissions.filterNot { it.startsWith("az.pekstudios.pekcomics") }).containsExactly(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
        )
    }

    private fun packageInfo(flags: Int): PackageInfo {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return app.packageManager.getPackageInfo(app.packageName, flags)
    }

    private companion object {
        /** Only in the debug build, for the tests of screens. */
        val TEST_PARTS = setOf("androidx.activity.ComponentActivity", "androidx.compose.ui.tooling.PreviewActivity")
    }
}
