package az.pekstudios.pekcomics.core.archive.rar

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32

/** No free program writes RAR files, so the tests put them together by hand. */
internal class RarPage(
    val name: String,
    val content: ByteArray = name.toByteArray(),
    /** How the content stands in the file. Without it the content is not compressed. */
    val packed: ByteArray? = null,
    val isLocked: Boolean = false,
)

/** The older kind, from RAR 2.9 to 4. */
internal fun oldRarOf(vararg pages: RarPage, mainFlags: Int = 0, isOneBlock: Boolean = false): ByteArray =
    ByteArrayOutputStream().apply {
        write(byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00))
        val allFlags = if (isOneBlock) mainFlags or OLD_ONE_BLOCK else mainFlags
        write(oldBlock(type = 0x73, flags = allFlags) { number(0, bytes = 6) })
        pages.forEachIndexed { index, page ->
            val name = page.name.toByteArray()
            val flags = OLD_CONTENT_FOLLOWS or OLD_UNICODE_NAME or (if (page.isLocked) OLD_LOCKED else 0) or
                (if (isOneBlock && index > 0) OLD_NEEDS_THE_PAGE_BEFORE else 0)
            write(
                oldBlock(type = 0x74, flags = flags) {
                    number(page.packedOrNot.size, bytes = 4)
                    number(page.content.size, bytes = 4)
                    number(3, bytes = 1) // Made on Unix.
                    number(page.content.checksum(), bytes = 4)
                    number(0x5B9A_0000, bytes = 4) // The time.
                    number(29, bytes = 1) // The version.
                    number(if (page.packed != null) 0x33 else 0x30, bytes = 1)
                    number(name.size, bytes = 2)
                    number(REGULAR_FILE, bytes = 4)
                    write(name)
                },
            )
            write(page.packedOrNot)
        }
        write(oldBlock(type = 0x7B, flags = 0x4000) { })
    }.toByteArray()

/** The newer kind, since RAR 5. */
internal fun newRarOf(vararg pages: RarPage, isOneBlock: Boolean = false): ByteArray = ByteArrayOutputStream().apply {
    write(NEW_START)
    write(newBlock(type = 1, flags = 0) { shortNumber(if (isOneBlock) 0x04 else 0) })
    pages.forEachIndexed { index, page ->
        val name = page.name.toByteArray()
        write(
            newBlock(type = 2, flags = NEW_CONTENT_FOLLOWS) {
                shortNumber(page.packedOrNot.size)
                shortNumber(NEW_HAS_CHECKSUM)
                shortNumber(page.content.size)
                shortNumber(REGULAR_FILE)
                number(page.content.checksum(), bytes = 4)
                val method = if (page.packed != null) 3 shl 7 else 0
                shortNumber(if (isOneBlock && index > 0) method or NEW_NEEDS_THE_PAGE_BEFORE else method)
                shortNumber(1) // Made on Unix.
                shortNumber(name.size)
                write(name)
            },
        )
        write(page.packedOrNot)
    }
    write(newBlock(type = 5, flags = 0) { shortNumber(0) })
}.toByteArray()

/** With a password on everything, also on the names. */
internal fun lockedNewRar(): ByteArray = NEW_START + newBlock(type = 4, flags = 0) {
    shortNumber(0)
    shortNumber(0)
    write(ByteArray(17))
} + ByteArray(64)

private val RarPage.packedOrNot get() = packed ?: content

/** The content as the older kind packs it. */
internal fun packedForOld(content: ByteArray): ByteArray = BitWriter().apply {
    bits(0, count = 2)
    // One code more than for the newer kind, for the end of the page. So the last byte shares its place with it.
    codes(eightBits = 255, nineBits = 2, all = 404)
    content.forEach { if (it == LAST_BYTE) bits(0x1FE, count = 9) else bits(it.toInt() and 0xFF, count = 8) }
    bits(0x1FF, count = 9)
    bits(1, count = 2)
}.toByteArray()

/** The content as the newer kind packs it. */
internal fun packedForNew(content: ByteArray): ByteArray {
    val writer = BitWriter().apply {
        codes(eightBits = 256, nineBits = 0, all = 430)
        content.forEach { bits(it.toInt() and 0xFF, count = 8) }
    }
    val block = writer.toByteArray()
    // The only block of the page, three bytes for its size, and how much of its last byte counts.
    val flags = 0x80 or 0x40 or (2 shl 3) or (writer.bitsInLastByte - 1)
    val size = ByteArray(3) { (block.size ushr (8 * it)).toByte() }
    val checksum = size.fold(0x5A xor flags) { sum, byte -> sum xor byte.toInt() }
    return byteArrayOf(flags.toByte(), checksum.toByte()) + size + block
}

/** Says which code stands for what. Here each byte stands for itself, which is correct, only not any smaller. */
private fun BitWriter.codes(eightBits: Int, nineBits: Int, all: Int) {
    // Four instructions for the list below, each with a code of two bits. In this order they are 0, 1, 2 and 3.
    val instructions = listOf(8, 9, 17, 19)
    repeat(20) { bits(if (it in instructions) 2 else 0, count = 4) }
    fun repeated(instruction: Int, times: Int) {
        bits(instruction, count = 2)
        bits(times - 11, count = 7)
    }
    bits(0, count = 2)
    repeated(instruction = 2, times = 138)
    repeated(instruction = 2, times = eightBits - 139)
    repeat(nineBits) { bits(1, count = 2) }
    repeated(instruction = 3, times = 130)
    repeated(instruction = 3, times = all - eightBits - nineBits - 130)
}

private class BitWriter {
    private val bytes = ByteArrayOutputStream()
    private var last = 0
    private var used = 0

    val bitsInLastByte get() = if (used == 0) 8 else used

    fun bits(value: Int, count: Int) {
        for (bit in count - 1 downTo 0) {
            last = last shl 1 or (value ushr bit and 1)
            if (++used == 8) {
                bytes.write(last)
                last = 0
                used = 0
            }
        }
    }

    fun toByteArray(): ByteArray =
        if (used == 0) bytes.toByteArray() else bytes.toByteArray() + (last shl (8 - used)).toByte()
}

private fun oldBlock(type: Int, flags: Int, fields: ByteArrayOutputStream.() -> Unit): ByteArray {
    val content = ByteArrayOutputStream().apply(fields).toByteArray()
    val block = ByteArrayOutputStream().apply {
        number(type, bytes = 1)
        number(flags, bytes = 2)
        number(content.size + 7, bytes = 2)
        write(content)
    }.toByteArray()
    return ByteArrayOutputStream().apply { number(block.checksum(), bytes = 2) }.toByteArray() + block
}

private fun newBlock(type: Int, flags: Int, fields: ByteArrayOutputStream.() -> Unit): ByteArray {
    val content = ByteArrayOutputStream().apply {
        shortNumber(type)
        shortNumber(flags)
        fields()
    }.toByteArray()
    val block = ByteArrayOutputStream().apply { shortNumber(content.size) }.toByteArray() + content
    return ByteArrayOutputStream().apply { number(block.checksum(), bytes = 4) }.toByteArray() + block
}

/** The smallest part first. */
private fun ByteArrayOutputStream.number(value: Int, bytes: Int) = repeat(bytes) { write(value ushr (8 * it)) }

/** Seven bits in each byte. The eighth one says that more follow. */
private fun ByteArrayOutputStream.shortNumber(value: Int) {
    var rest = value
    while (rest > 0x7F) {
        write(rest and 0x7F or 0x80)
        rest = rest ushr 7
    }
    write(rest)
}

private fun ByteArray.checksum(): Int = CRC32().also { it.update(this) }.value.toInt()

private val NEW_START = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0x00)
private const val NEW_CONTENT_FOLLOWS = 0x02
private const val NEW_HAS_CHECKSUM = 0x04
private const val NEW_NEEDS_THE_PAGE_BEFORE = 0x40
private const val OLD_CONTENT_FOLLOWS = 0x8000
private const val OLD_UNICODE_NAME = 0x0200
private const val OLD_ONE_BLOCK = 0x0008
private const val OLD_LOCKED = 0x0004
private const val OLD_NEEDS_THE_PAGE_BEFORE = 0x0010
private const val LAST_BYTE: Byte = -1

/** As Unix writes it: a file that its owner can change and others can read. */
private const val REGULAR_FILE = 0x81A4
