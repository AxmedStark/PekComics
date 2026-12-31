package az.pekstudios.pekcomics.feature.free

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.testing.repository.FakeFreeComicRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test

class FreeComicsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeFreeComicRepository().apply { episodes += listOf(FLIGHT, PICNIC, FLIGHT_RU) }
    private val viewModel by lazy { FreeComicsViewModel(repository) }
    private val state get() = viewModel.uiState.value

    @Test
    fun `it starts with the English episodes`() {
        assertThat(state.languages.map { it.code }).containsExactly("en", "ru").inOrder()
        assertThat(state.language).isEqualTo("en")
        assertThat(state.episodes).containsExactly(FLIGHT, PICNIC).inOrder()
    }

    @Test
    fun `another language shows its own episodes`() {
        viewModel.chooseLanguage("ru")

        assertThat(state.language).isEqualTo("ru")
        assertThat(state.episodes).containsExactly(FLIGHT_RU)
    }

    @Test
    fun `without the internet it says so, and can try again`() {
        repository.failure = OFFLINE
        assertThat(state.error).isEqualTo(DataError.Network)
        assertThat(state.episodes).isNull()

        repository.failure = null
        viewModel.retry()

        assertThat(state.error).isNull()
        assertThat(state.languages).hasSize(2)
        assertThat(state.episodes).hasSize(2)
    }

    @Test
    fun `a downloaded episode is opened once`() {
        viewModel.download(FLIGHT)

        assertThat(state.download).isNull()
        assertThat(state.downloaded.keys).containsExactly(FLIGHT.id)
        assertThat(state.comicToRead).isEqualTo(ComicId("copy of ${FLIGHT.id.key}"))

        viewModel.onReaderOpened()

        assertThat(state.comicToRead).isNull()
    }

    @Test
    fun `it counts the pages, and downloads one episode at a time`() {
        repository.restOfDownload = CompletableDeferred()
        viewModel.download(FLIGHT)
        viewModel.download(PICNIC)

        assertThat(state.download).isEqualTo(FreeDownload(FLIGHT.id, pagesDone = 1))

        repository.restOfDownload.complete(Unit)

        assertThat(state.downloaded.keys).containsExactly(FLIGHT.id)
    }

    @Test
    fun `a failed download says why at its episode, and can be tried again`() {
        repository.restOfDownload = CompletableDeferred()
        viewModel.download(FLIGHT)
        repository.failure = OFFLINE
        repository.restOfDownload.complete(Unit)

        assertThat(state.failedDownload).isEqualTo(FailedDownload(FLIGHT.id, DataError.Network))
        assertThat(state.download).isNull()
        assertThat(state.comicToRead).isNull()
        assertThat(state.episodes).hasSize(2)

        repository.failure = null
        viewModel.download(FLIGHT)

        assertThat(state.failedDownload).isNull()
        assertThat(state.downloaded.keys).containsExactly(FLIGHT.id)
    }

    /** Otherwise the new one would open by surprise after the other one is closed. */
    @Test
    fun `who reads another episode meanwhile is not taken away from it`() {
        repository.restOfDownload = CompletableDeferred()
        viewModel.download(FLIGHT)
        viewModel.read(ComicId("picnic"))
        assertThat(state.comicToRead).isEqualTo(ComicId("picnic"))
        viewModel.onReaderOpened()

        repository.restOfDownload.complete(Unit)

        assertThat(state.comicToRead).isNull()
        assertThat(state.downloaded.keys).containsExactly(FLIGHT.id)
    }

    private companion object {
        val FLIGHT = FreeEpisode("ep01_Flight", "en", "Episode 1: Flight", pageCount = 5, cover = "")
        val PICNIC = FreeEpisode("ep20_Picnic", "en", "Episode 20: Picnic", pageCount = 9, cover = "")
        val FLIGHT_RU = FLIGHT.copy(language = "ru")
        val OFFLINE = PekResult.Failure(DataError.Network)
    }
}
