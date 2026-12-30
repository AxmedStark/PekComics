package az.pekstudios.pekcomics.core.data.repository

import android.graphics.Bitmap
import az.pekstudios.pekcomics.core.network.remote.EpisodeDto
import az.pekstudios.pekcomics.core.network.remote.LanguageDto
import az.pekstudios.pekcomics.core.network.remote.PepperCarrotApi
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Stands for the site of the free comic. */
internal class TestPepperCarrotApi : PepperCarrotApi {

    var isOffline = false
    val episodes = mutableListOf<EpisodeDto>()
    val languages = mutableMapOf<String, LanguageDto>()
    val titles = mutableMapOf<String, Map<String, String>>()

    /** By the name of the file. */
    val pages = mutableMapOf<String, ByteArray>()

    /** The files that were asked for. */
    val askedPages = mutableListOf<String>()
    var onPage: (String) -> Unit = {}

    override suspend fun episodes() = answer(episodes)

    override suspend fun languages() = answer(languages)

    override suspend fun titles(episode: String) = answer(titles[episode])

    override suspend fun page(episode: String, file: String): ResponseBody {
        askedPages += "$episode/$file"
        onPage(file)
        return answer(pages[file]).toResponseBody()
    }

    /** Every page has another width, so that no two pages are the same. */
    fun addPages(vararg files: String) = files.forEachIndexed { index, file -> pages[file] = pictureOf(10 + index) }

    private fun <T : Any> answer(content: T?): T {
        if (isOffline) throw IOException("offline")
        return content ?: throw HttpException(Response.error<Any>(404, "".toResponseBody()))
    }

    private fun pictureOf(width: Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        Bitmap.createBitmap(width, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, bytes)
        return bytes.toByteArray()
    }
}
