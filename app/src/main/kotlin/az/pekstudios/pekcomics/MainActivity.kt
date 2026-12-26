package az.pekstudios.pekcomics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import az.pekstudios.platform.ui.theme.PekTheme
import az.pekstudios.platform.ui.theme.drawBehindSystemBars
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()
        setContent {
            PekTheme { PekComicsApp() }
        }
    }
}
