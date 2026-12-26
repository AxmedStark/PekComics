package az.pekstudios.pekcomics.core.archive

/** One file inside a zip, as the list at the end of the zip describes it. */
internal data class ZipItem(
    val name: String,
    val isLocked: Boolean,
    val method: Int,
    val packedSize: Long,
    val size: Long,
    val headerPosition: Long,
)
