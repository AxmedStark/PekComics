package az.pekstudios.pekcomics.feature.auth

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Remembers on this phone that the user wants to go on without an account. */
@Singleton
class SkippedSignIn @Inject constructor(@ApplicationContext context: Context) {

    private val preferences = context.getSharedPreferences("sign_in", Context.MODE_PRIVATE)

    private val _isSkipped = MutableStateFlow(preferences.getBoolean(KEY, false))

    /** Known at once, or the sign-in page would flash at every start. */
    val isSkipped: StateFlow<Boolean> = _isSkipped.asStateFlow()

    fun set(isSkipped: Boolean) {
        preferences.edit { putBoolean(KEY, isSkipped) }
        _isSkipped.value = isSkipped
    }

    private companion object {
        const val KEY = "skipped"
    }
}
