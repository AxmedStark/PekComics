package az.pekstudios.pekcomics

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun PekComicsApp(
    pendingFile: StateFlow<String?>,
    onFileHandled: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val file by pendingFile.collectAsStateWithLifecycle()

    LaunchedEffect(file) {
        file?.let { address ->
            navController.openFile(address)
            onFileHandled()
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NavHost(navController = navController, startDestination = LibraryRoute) {
            pekComicsScreens(navController)
        }
    }
}
