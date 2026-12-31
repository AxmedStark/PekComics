package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicCopies
import az.pekstudios.pekcomics.core.data.comic.ComicWriter
import az.pekstudios.pekcomics.core.domain.repository.FreeComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeEpisodeId
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.pekcomics.core.network.remote.EpisodeDto
import az.pekstudios.pekcomics.core.network.remote.PepperCarrotApi
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.network.runCatchingData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.util.Locale
import javax.inject.Inject

private const val TAG = "Pepper&Carrot"
private const val ENGLISH = "en"
private const val MAX_PAGES = 100
private const val FILE = "Pepper-and-Carrot_by-David-Revoy_E"

/** Goes in front of the id of an episode, in the place where a copy keeps where it came from. */
private const val SOURCE = "peppercarrot/"

/** Both become a part of an address, so nothing else is let through. */
private val EPISODE_NAME = Regex("ep(\\d{2,3})_([A-Za-z0-9-]+)")
private val LANGUAGE_CODE = Regex("[a-z]{2,3}")

internal class FreeComicRepositoryImpl @Inject constructor(
    private val api: PepperCarrotApi,
    private val copies: ComicCopies,
) : FreeComicRepository {

    override val downloaded: Flow<Map<FreeEpisodeId, ComicId>> = copies.changes.map {
        copies.sources()
            .filterKeys { it.startsWith(SOURCE) }
            .mapKeys { (source, _) -> FreeEpisodeId(source.removePrefix(SOURCE)) }
    }.flowOn(Dispatchers.IO)

    override suspend fun languages(): PekResult<List<FreeLanguage>> = runCatchingData(TAG) {
        val names = api.languages()
        usableEpisodes().flatMap { it.languages.orEmpty() }
            .distinct()
            .filter(LANGUAGE_CODE::matches)
            .map { FreeLanguage(it, names[it]?.localName?.takeIf(::canBeShown) ?: it) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    override suspend fun episodes(language: String): PekResult<List<FreeEpisode>> = runCatchingData(TAG) {
        coroutineScope {
            usableEpisodes()
                .filter { LANGUAGE_CODE.matches(language) && language in it.languages.orEmpty() }
                .map { async { it.toEpisode(language) } }
                .awaitAll()
        }
    }

    override suspend fun download(episode: FreeEpisode, onPage: (Int) -> Unit): PekResult<ComicId> {
        val number = EPISODE_NAME.matchEntire(episode.name)?.groupValues?.get(1)
        if (number == null || !LANGUAGE_CODE.matches(episode.language)) return PekResult.Failure(DataError.NotFound)

        return withContext(Dispatchers.IO) {
            copies.add(title = "Pepper&Carrot, ${episode.title}", source = SOURCE + episode.id.key) { comic, limit ->
                writePages(episode, "${episode.language}_$FILE${number}P", comic, limit, onPage)
            }
        }
    }

    private suspend fun writePages(
        episode: FreeEpisode,
        file: String,
        comic: File,
        limit: Long,
        onPage: (Int) -> Unit,
    ): PekResult<String> = ComicWriter(comic, limit).use { writer ->
        repeat(episode.pageCount) { index ->
            currentCoroutineContext().ensureActive()
            val page = runCatchingData(TAG) { page(episode.name, file + twoDigits(index)) }
            if (page is PekResult.Failure) return page
            if (!writer.addPage((page as PekResult.Success).data)) return PekResult.Failure(DataError.File.TooLarge)
            onPage(index + 1)
        }
        PekResult.Success(writer.finish())
    }

    /** Almost every page is a JPG. The few that move are GIFs, and the lists of the site don't tell which. */
    private suspend fun page(episode: String, file: String): ByteArray = try {
        api.page(episode, "$file.jpg")
    } catch (e: HttpException) {
        if (e.code() != HTTP_NOT_FOUND) throw e
        api.page(episode, "$file.gif")
    }.bytes()

    private suspend fun usableEpisodes(): List<EpisodeDto> = api.episodes()
        .filter { it.name?.matches(EPISODE_NAME) == true && it.totalPages in 1..MAX_PAGES }

    /** Without its title an episode can still be read. */
    private suspend fun EpisodeDto.toEpisode(language: String): FreeEpisode {
        val name = checkNotNull(name)
        val (number, words) = checkNotNull(EPISODE_NAME.matchEntire(name)).destructured
        val titles = runCatchingData(TAG) { api.titles(name) }.getOrNull().orEmpty()
        return FreeEpisode(
            name = name,
            language = language,
            title = titles[language] ?: titles[ENGLISH] ?: "$number: ${words.replace('-', ' ')}",
            pageCount = checkNotNull(totalPages) + 1,
            cover = "${PepperCarrotApi.BASE_URL}$name/low-res/$FILE$number.jpg",
        )
    }
}

/** False with signs that no font of a phone has, because they have no fixed meaning. */
private fun canBeShown(text: String) = text.codePoints().noneMatch {
    Character.getType(it) in listOf(Character.UNASSIGNED.toInt(), Character.PRIVATE_USE.toInt())
}

/** Not with a format: that writes the signs of the phone's language. */
private fun twoDigits(number: Int) = number.toString().padStart(2, '0')
