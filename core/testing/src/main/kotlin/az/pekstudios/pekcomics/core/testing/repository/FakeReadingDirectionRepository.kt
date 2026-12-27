package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.ReadingDirectionRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingDirection

class FakeReadingDirectionRepository : ReadingDirectionRepository {

    val directions = mutableMapOf<ComicId, ReadingDirection>()

    override suspend fun direction(id: ComicId): ReadingDirection = directions[id] ?: ReadingDirection.LEFT_TO_RIGHT

    override suspend fun save(id: ComicId, direction: ReadingDirection) {
        directions[id] = direction
    }
}
