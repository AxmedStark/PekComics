package az.pekstudios.pekcomics.core.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.data.comic.ComicCopies
import az.pekstudios.pekcomics.core.data.comic.CopyLimits
import az.pekstudios.pekcomics.core.data.comic.OpenComics
import az.pekstudios.pekcomics.core.data.comic.SavedCovers
import az.pekstudios.pekcomics.core.data.comic.phoneComicFiles
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.pekcomics.core.network.remote.EpisodeDto
import az.pekstudios.pekcomics.core.network.remote.LanguageDto
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class FreeComicRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val api = TestPepperCarrotApi()
    private val copies = comicCopies()
    private val comics = FreeComicRepositoryImpl(api, copies)

    @Test
    fun `only languages with an episode can be chosen, sorted by name`() = runTest {
        api.episodes += listOf(EpisodeDto(FLIGHT, 4, listOf("ru", "en")), EpisodeDto(PICNIC, 9, listOf("en", "tr")))
        api.languages +=
            mapOf("tr" to LanguageDto("Türkçe"), "en" to LanguageDto("English"), "ru" to LanguageDto("Русский"))
        api.languages["fr"] = LanguageDto("Français")

        assertThat(comics.languages()).isEqualTo(
            PekResult.Success(
                listOf(FreeLanguage("en", "English"), FreeLanguage("tr", "Türkçe"), FreeLanguage("ru", "Русский")),
            ),
        )
    }

    @Test
    fun `a language without a name is shown by its code`() = runTest {
        api.episodes += EpisodeDto(FLIGHT, 4, listOf("en", "xx"))
        api.languages["en"] = LanguageDto(localName = null)

        assertThat(comics.languages())
            .isEqualTo(PekResult.Success(listOf(FreeLanguage("en", "en"), FreeLanguage("xx", "xx"))))
    }

    /** Some languages are written with signs of a font that only the site has. */
    @Test
    fun `a name that a phone can't show is replaced by the code`() = runTest {
        api.episodes += EpisodeDto(FLIGHT, 4, listOf("jz"))
        api.languages["jz"] = LanguageDto(String(Character.toChars(0xE2361)))

        assertThat(comics.languages()).isEqualTo(PekResult.Success(listOf(FreeLanguage("jz", "jz"))))
    }

    @Test
    fun `the episodes of a language have their titles in it`() = runTest {
        api.episodes += listOf(EpisodeDto(FLIGHT, 4, listOf("en", "ru")), EpisodeDto(PICNIC, 9, listOf("en")))
        api.titles[FLIGHT] = mapOf("en" to "Episode 1: The Potion of Flight", "ru" to "Эпизод 1: Зелье полета")

        assertThat(comics.episodes("ru")).isEqualTo(
            PekResult.Success(
                listOf(
                    FreeEpisode(
                        name = FLIGHT,
                        language = "ru",
                        title = "Эпизод 1: Зелье полета",
                        pageCount = 5,
                        cover = "https://www.peppercarrot.com/0_sources/ep01_Potion-of-Flight/low-res/" +
                            "Pepper-and-Carrot_by-David-Revoy_E01.jpg",
                    ),
                ),
            ),
        )
    }

    @Test
    fun `a missing title is taken from English or from the name of the folder`() = runTest {
        api.episodes += listOf(EpisodeDto(FLIGHT, 4, listOf("ru")), EpisodeDto(PICNIC, 9, listOf("ru")))
        api.titles[FLIGHT] = mapOf("en" to "Episode 1: The Potion of Flight")

        assertThat(comics.episodes("ru").getOrNull()!!.map { it.title })
            .containsExactly("Episode 1: The Potion of Flight", "20: The Picnic").inOrder()
    }

    /** The names become a part of an address, so the site can't choose them freely. */
    @Test
    fun `an entry that is not as expected is left out`() = runTest {
        val en = listOf("en")
        api.episodes += listOf(
            EpisodeDto("../ep01_Up", 4, en),
            EpisodeDto("ep01_a/b", 4, en),
            EpisodeDto("ep01_a?b", 4, en),
            EpisodeDto(null, 4, en),
            EpisodeDto("ep02_No-pages", 0, en),
            EpisodeDto("ep03_Too-many-pages", 100_000, en),
            EpisodeDto("ep04_Null", null, en),
            EpisodeDto("ep05_No-language", 4, null),
            EpisodeDto(PICNIC, 9, en + "../en"),
        )

        assertThat(comics.episodes("en").getOrNull()!!.map { it.name }).containsExactly(PICNIC)
        assertThat(comics.languages().getOrNull()!!.map { it.code }).containsExactly("en")
        assertThat(comics.episodes("../en").getOrNull()).isEmpty()
    }

    @Test
    fun `without the internet there is an error`() = runTest {
        api.isOffline = true

        assertThat(comics.languages()).isEqualTo(OFFLINE)
        assertThat(comics.episodes("en")).isEqualTo(OFFLINE)
        assertThat(comics.download(flight())).isEqualTo(OFFLINE)
    }

    @Test
    fun `a downloaded episode is a comic in the app and can be read without the internet`() = runTest {
        addFlight()

        val id = comics.download(flight()).getOrNull()!!
        api.isOffline = true

        val title = "Pepper&Carrot, Episode 1: The Potion of Flight"
        assertThat(open(id)).isEqualTo(PekResult.Success(Comic(id, title, pageCount = 3)))
        assertThat(
            CopiedComicRepositoryImpl(copies, SavedCovers(context)).all.first().map {
                it.title
            },
        ).containsExactly(title)
    }

    @Test
    fun `the pages come in their order, and each one is counted`() = runTest {
        addFlight()
        val counts = mutableListOf<Int>()

        comics.download(flight()) { counts += it }

        assertThat(api.askedPages).containsExactly("$FLIGHT/${page(0)}", "$FLIGHT/${page(1)}", "$FLIGHT/${page(2)}")
            .inOrder()
        assertThat(counts).containsExactly(1, 2, 3).inOrder()
    }

    /** In some languages a phone writes numbers with other signs. */
    @Test
    fun `the names of the pages don't depend on the language of the phone`() = runTest {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        try {
            addFlight()

            assertThat(comics.download(flight())).isInstanceOf(PekResult.Success::class.java)
        } finally {
            Locale.setDefault(before)
        }
    }

    /** Three pages of the comic move, and only those are GIFs. */
    @Test
    fun `a page that is no JPG is a GIF`() = runTest {
        api.addPages(page(0), "en_Pepper-and-Carrot_by-David-Revoy_E01P01.gif", page(2))

        val id = comics.download(flight()).getOrNull()!!

        assertThat((open(id) as PekResult.Success).data.pageCount).isEqualTo(3)
    }

    @Test
    fun `an episode with a missing page is not kept`() = runTest {
        api.addPages(page(0), page(2))

        assertThat(comics.download(flight())).isEqualTo(PekResult.Failure(DataError.NotFound))
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `a connection that breaks in the middle leaves nothing behind`() = runTest {
        addFlight()
        api.onPage = { if (it == page(1)) api.isOffline = true }

        assertThat(comics.download(flight())).isEqualTo(OFFLINE)
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `leaving in the middle stops the download`() = runTest {
        addFlight()

        val job = launch { comics.download(flight()) }
        api.onPage = { job.cancel() }
        job.join()

        assertThat(api.askedPages).hasSize(1)
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `a download never fills the phone`() = runTest {
        addFlight()
        val size = api.pages.values.first().size.toLong()

        assertThat(FreeComicRepositoryImpl(api, comicCopies(CopyLimits(bytes = size))).download(flight()))
            .isEqualTo(PekResult.Failure(DataError.File.TooLarge))
        // It stops at the page that is too much.
        assertThat(api.askedPages).hasSize(2)
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `it is known which episodes are downloaded, until they are removed`() = runTest {
        addFlight()

        comics.downloaded.test {
            assertThat(awaitItem()).isEmpty()

            val id = comics.download(flight()).getOrNull()!!
            assertThat(awaitItem()).containsExactly(flight().id, id)

            CopiedComicRepositoryImpl(copies, SavedCovers(context)).remove(id)
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `it is still known after a new start`() = runTest {
        addFlight()
        val id = comics.download(flight()).getOrNull()!!

        assertThat(FreeComicRepositoryImpl(api, comicCopies()).downloaded.first()).containsExactly(flight().id, id)
    }

    @Test
    fun `an episode that is made up is not asked for`() = runTest {
        assertThat(comics.download(flight().copy(name = "../secret"))).isEqualTo(PekResult.Failure(DataError.NotFound))
        assertThat(comics.download(flight().copy(language = "../"))).isEqualTo(PekResult.Failure(DataError.NotFound))
        assertThat(api.askedPages).isEmpty()
    }

    private fun addFlight() = api.addPages(page(0), page(1), page(2))

    private fun flight() = FreeEpisode(FLIGHT, "en", "Episode 1: The Potion of Flight", pageCount = 3, cover = "")

    private fun page(number: Int) = "en_Pepper-and-Carrot_by-David-Revoy_E01P0$number.jpg"

    private fun comicCopies(limits: CopyLimits = CopyLimits()) = ComicCopies(context, ComicFileOpener(context), limits)

    private suspend fun open(id: ComicId): PekResult<Comic> {
        val files = phoneComicFiles(context)
        val repository = ComicRepositoryImpl(OpenComics(files), files)
        return repository.open(id).also { repository.close(id) }
    }

    private fun filesOfTheApp() = File(context.filesDir, "copies").walk().filter { it.isFile }.toList()

    private companion object {
        const val FLIGHT = "ep01_Potion-of-Flight"
        const val PICNIC = "ep20_The-Picnic"
        val OFFLINE = PekResult.Failure(DataError.Network)
    }
}
