package az.pekstudios.pekcomics.core.network.remote

import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path

/** The files of the free comic Pepper&Carrot by David Revoy, CC BY 4.0. */
interface PepperCarrotApi {

    @GET("episodes.json")
    suspend fun episodes(): List<EpisodeDto>

    /** By the code of the language. The codes are the site's own, "cn" is Chinese. */
    @GET("langs.json")
    suspend fun languages(): Map<String, LanguageDto>

    /** By the code of the language. */
    @GET("{episode}/hi-res/titles.json")
    suspend fun titles(@Path("episode") episode: String): Map<String, String>

    /** Not saved with the other answers, because the app keeps the whole episode itself. */
    @Headers("Cache-Control: no-store")
    @GET("{episode}/low-res/{file}")
    suspend fun page(@Path("episode") episode: String, @Path("file") file: String): ResponseBody

    companion object {
        const val BASE_URL = "https://www.peppercarrot.com/0_sources/"
    }
}

data class EpisodeDto(
    val name: String?,
    /** Without the picture with the title, which is page 0. */
    @SerializedName("total_pages") val totalPages: Int?,
    @SerializedName("translated_languages") val languages: List<String>?,
)

data class LanguageDto(@SerializedName("local_name") val localName: String?)
