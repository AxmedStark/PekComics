package az.pekstudios.pekcomics.feature.auth

import android.content.Context
import az.pekstudios.platform.auth.GoogleAccountPicker
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.CompletableDeferred

internal class FakeGoogleAccountPicker : GoogleAccountPicker {
    var result: PekResult<String?> = PekResult.Success(null)

    /** While it is not done, the picker stays open. */
    var closed: CompletableDeferred<Unit>? = null
    var pickCount = 0
    var forgetCount = 0

    override suspend fun pickIdToken(activityContext: Context): PekResult<String?> {
        pickCount++
        closed?.await()
        return result
    }

    override suspend fun forgetAccount() {
        forgetCount++
    }
}
