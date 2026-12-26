package az.pekstudios.pekcomics.core.data.di

import az.pekstudios.pekcomics.core.data.repository.ReadingProgressRepositoryImpl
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
    @Singleton
    fun bindReadingProgressRepository(impl: ReadingProgressRepositoryImpl): ReadingProgressRepository
}
