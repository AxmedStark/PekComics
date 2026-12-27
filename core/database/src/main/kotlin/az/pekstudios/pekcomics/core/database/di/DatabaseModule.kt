package az.pekstudios.pekcomics.core.database.di

import android.content.Context
import androidx.room.Room
import az.pekstudios.pekcomics.core.database.PekComicsDatabase
import az.pekstudios.pekcomics.core.database.ReadingDirectionDao
import az.pekstudios.pekcomics.core.database.ReadingProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PekComicsDatabase =
        Room.databaseBuilder(context, PekComicsDatabase::class.java, "pekcomics_db").build()

    @Provides
    fun provideReadingProgressDao(database: PekComicsDatabase): ReadingProgressDao = database.readingProgressDao()

    @Provides
    fun provideReadingDirectionDao(database: PekComicsDatabase): ReadingDirectionDao = database.readingDirectionDao()
}
