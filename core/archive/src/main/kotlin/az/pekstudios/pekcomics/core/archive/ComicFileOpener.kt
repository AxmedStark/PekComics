package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.onFailure
import java.nio.channels.FileChannel
import javax.inject.Inject

class ComicFileOpener internal constructor(private val limits: ArchiveLimits) {

    @Inject
    constructor() : this(ArchiveLimits())

    /** Takes over [channel]: it is closed together with the comic, or right away when opening fails. */
    fun open(channel: FileChannel): PekResult<ComicFile> = readingFile { CbzFile.open(channel, limits) }
        .onFailure { channel.close() }
}
