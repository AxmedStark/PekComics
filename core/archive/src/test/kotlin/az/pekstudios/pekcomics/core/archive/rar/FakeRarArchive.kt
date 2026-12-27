package az.pekstudios.pekcomics.core.archive.rar

import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.platform.common.DataError

/** The library that reads RAR files works only on a real Android, so the tests on the computer use this one. */
internal class FakeRarArchive(private val files: List<FakeRarFile>) : RarArchive {

    var isClosed = false
        private set
    private var position = -1

    override fun next(): RarItem? {
        position++
        val file = files.getOrNull(position) ?: return null
        return RarItem(position, file.name, file.isLocked, file.size)
    }

    override fun read(): ByteArray = files[position].read()

    override fun close() {
        isClosed = true
    }
}

internal class FakeRarFile(
    val name: String,
    val isLocked: Boolean = false,
    val size: Long = name.length.toLong(),
    /** By default the content is the name. */
    val read: () -> ByteArray = { name.toByteArray() },
)

internal fun broken(name: String, error: DataError.File) = FakeRarFile(name) { throw FileProblem(error) }
