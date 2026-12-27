package az.pekstudios.pekcomics.core.domain

import az.pekstudios.platform.common.DataError
import java.io.IOException

/** Why there is no picture of a page. Coil only passes on exceptions, so the error travels in one. */
class ComicPageException(val error: DataError) : IOException("$error")
