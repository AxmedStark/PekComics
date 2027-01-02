package az.pekstudios.pekcomics

import android.content.Context
import az.pekstudios.platform.auth.GoogleClientId
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal object SignInModule {

    /** The text comes from google-services.json. */
    @Provides
    @GoogleClientId
    fun provideGoogleClientId(@ApplicationContext context: Context): String =
        context.getString(R.string.default_web_client_id)
}
