package az.pekstudios.pekcomics.core.data.comic

import timber.log.Timber
import java.io.IOException

/** The code that answers belongs to another app, so any exception can come out of it. */
@Suppress("TooGenericExceptionCaught")
internal fun <T> askOtherApp(question: () -> T?): T? = try {
    question()
} catch (e: IOException) {
    logProblem(e)
} catch (e: RuntimeException) {
    logProblem(e)
}

/** Only the kind of the problem: its message can hold the name of the user's file. */
private fun logProblem(e: Exception): Nothing? {
    Timber.w("Another app could not answer: %s", e.javaClass.simpleName)
    return null
}
