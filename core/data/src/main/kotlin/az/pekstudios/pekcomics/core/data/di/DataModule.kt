package az.pekstudios.pekcomics.core.data.di

import az.pekstudios.pekcomics.core.data.comic.ComicFiles
import az.pekstudios.pekcomics.core.data.comic.PhoneComicFiles
import az.pekstudios.pekcomics.core.data.repository.ComicRepositoryImpl
import az.pekstudios.pekcomics.core.data.repository.CopiedComicRepositoryImpl
import az.pekstudios.pekcomics.core.data.repository.FreeComicRepositoryImpl
import az.pekstudios.pekcomics.core.data.repository.LibraryRepositoryImpl
import az.pekstudios.pekcomics.core.data.repository.ReadingDirectionRepositoryImpl
import az.pekstudios.pekcomics.core.data.repository.ReadingProgressRepositoryImpl
import az.pekstudios.pekcomics.core.domain.repository.ComicRepository
import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.domain.repository.FreeComicRepository
import az.pekstudios.pekcomics.core.domain.repository.LibraryRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingDirectionRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {

    @Binds
    fun bindComicFiles(impl: PhoneComicFiles): ComicFiles

    @Binds
    @Singleton
    fun bindComicRepository(impl: ComicRepositoryImpl): ComicRepository

    @Binds
    @Singleton
    fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    fun bindCopiedComicRepository(impl: CopiedComicRepositoryImpl): CopiedComicRepository

    @Binds
    @Singleton
    fun bindFreeComicRepository(impl: FreeComicRepositoryImpl): FreeComicRepository

    @Binds
    @Singleton
    fun bindReadingProgressRepository(impl: ReadingProgressRepositoryImpl): ReadingProgressRepository

    @Binds
    @Singleton
    fun bindReadingDirectionRepository(impl: ReadingDirectionRepositoryImpl): ReadingDirectionRepository
}
