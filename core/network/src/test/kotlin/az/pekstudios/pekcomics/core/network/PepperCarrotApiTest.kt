package az.pekstudios.pekcomics.core.network

import az.pekstudios.pekcomics.core.network.remote.EpisodeDto
import az.pekstudios.pekcomics.core.network.remote.LanguageDto
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class PepperCarrotApiTest {

    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `the episodes are read from the answer`() = runBlocking<Unit> {
        answer("""[{"name":"ep01_Potion-of-Flight","total_pages":4,"translated_languages":["en","ru"]},{"new":1}]""")

        assertThat(api().episodes()).containsExactly(
            EpisodeDto("ep01_Potion-of-Flight", totalPages = 4, languages = listOf("en", "ru")),
            EpisodeDto(name = null, totalPages = null, languages = null),
        ).inOrder()
        assertThat(server.takeRequest().target).isEqualTo("/episodes.json")
    }

    @Test
    fun `the languages have the name that their readers know`() = runBlocking<Unit> {
        answer("""{"ru":{"translators":["Someone"],"name":"Russian","local_name":"Русский","iso_code":"ru"}}""")

        assertThat(api().languages()).containsExactly("ru", LanguageDto("Русский"))
        assertThat(server.takeRequest().target).isEqualTo("/langs.json")
    }

    @Test
    fun `an episode has a title in every language`() = runBlocking<Unit> {
        answer("""{"en":"Episode 1: The Potion of Flight"}""")

        assertThat(api().titles("ep01_Potion-of-Flight")).containsExactly("en", "Episode 1: The Potion of Flight")
        assertThat(server.takeRequest().target).isEqualTo("/ep01_Potion-of-Flight/hi-res/titles.json")
    }

    @Test
    fun `a page is a file of the episode`() = runBlocking<Unit> {
        answer("picture")

        assertThat(api().page("ep01_Potion-of-Flight", "en_E01P00.jpg").string()).isEqualTo("picture")
        assertThat(server.takeRequest().target).isEqualTo("/ep01_Potion-of-Flight/low-res/en_E01P00.jpg")
    }

    /** It could fill the memory. The size that the server says beforehand can be missing. */
    @Test
    fun `an answer that is too large is not read to the end`() {
        val limit = 100
        server.enqueue(MockResponse.Builder().chunkedBody("a".repeat(limit), 10).build())
        server.enqueue(MockResponse.Builder().chunkedBody("a".repeat(limit + 1), 10).build())
        val api = api(maxAnswer = limit.toLong())

        assertThat(runBlocking { api.page("ep01", "1.jpg").string() }).hasLength(limit)
        assertThrows(IOException::class.java) { runBlocking { api.page("ep01", "1.jpg") } }
    }

    /** The app promises to load only from this one site. */
    @Test
    fun `an answer that points to another place is not followed`() {
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "/other").build())
        answer("picture")

        assertThrows(HttpException::class.java) { runBlocking { api().page("ep01", "1.jpg") } }
        assertThat(server.requestCount).isEqualTo(1)
    }

    private fun answer(body: String) = server.enqueue(MockResponse.Builder().body(body).build())

    private fun api(maxAnswer: Long = MAX_ANSWER) =
        pepperCarrotApi(server.url("/").toString(), OkHttpClient().limited(maxAnswer))
}
