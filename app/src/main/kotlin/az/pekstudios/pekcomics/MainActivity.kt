package az.pekstudios.pekcomics

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import az.pekstudios.platform.ui.theme.PekTheme
import az.pekstudios.platform.ui.theme.drawBehindSystemBars
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val pendingFile = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android creates the activity again after a rotation, with the same intent.
        if (savedInstanceState == null) pendingFile.value = intent.fileToOpen()

        drawBehindSystemBars()
        val files = pendingFile.asStateFlow()
        setContent {
            PekTheme {
                PekComicsApp(pendingFile = files, onFileHandled = { pendingFile.value = null })
            }
        }
    }

    /** With launchMode=singleTop a file arrives here while the app is already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.fileToOpen()?.let { pendingFile.value = it }
    }

    /**
     * Samsung stops the frames of an app four seconds after it was left. If the app is opened at just that moment,
     * Compose waits forever for a frame that nobody asks for again, and the screen stays empty. So ask for one here.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.invalidate()
    }

    /** From the list of recent apps the old intent comes again, but its permission to read the file has ended. */
    private fun Intent.fileToOpen(): String? {
        val isFromHistory = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        return if (action == Intent.ACTION_VIEW && !isFromHistory) dataString else null
    }
}
