package az.pekstudios.pekcomics.core.archive

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

/** A grey PNG. With [rows] it can hold less than its size says, as a broken or harmful one does. */
internal fun pngOf(width: Int, height: Int, bits: Int = 8, rows: Int = height): ByteArray {
    val bytes = ByteArrayOutputStream()
    val png = DataOutputStream(bytes)
    png.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
    png.writePart("IHDR") {
        writeInt(width)
        writeInt(height)
        write(byteArrayOf(bits.toByte(), RGB, 0, 0, 0))
    }
    png.writePart("IDAT") {
        val row = ByteArray(1 + width * 3 * bits / 8) { if (it == 0) 0 else GREY }
        DeflaterOutputStream(this).apply { repeat(rows) { write(row) } }.finish()
    }
    png.writePart("IEND") {}
    return bytes.toByteArray()
}

private fun DataOutputStream.writePart(name: String, content: DataOutputStream.() -> Unit) {
    val part = ByteArrayOutputStream()
    DataOutputStream(part).apply { writeBytes(name) }.content()
    writeInt(part.size() - name.length)
    write(part.toByteArray())
    writeInt(CRC32().apply { update(part.toByteArray()) }.value.toInt())
}

private const val RGB: Byte = 2
internal const val GREY: Byte = 0x55
