package az.pekstudios.pekcomics.core.archive

/** One file inside a zip, as the list at the end of the zip describes it. */
internal data class ZipItem(
    override val name: String,
    override val isLocked: Boolean,
    val method: Int,
    val packedSize: Long,
    override val size: Long,
    val headerPosition: Long,
) : PackedFile
