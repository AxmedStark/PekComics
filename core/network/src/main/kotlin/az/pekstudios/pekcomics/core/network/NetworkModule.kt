package az.pekstudios.pekcomics.core.network

import az.pekstudios.pekcomics.core.network.remote.PepperCarrotApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

/** The general client comes from `:platform:network`. */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    @Provides
    @Singleton
    @PepperCarrot
    fun providePepperCarrotClient(client: OkHttpClient): OkHttpClient = client.limited()

    @Provides
    @Singleton
    fun providePepperCarrotApi(@PepperCarrot client: OkHttpClient): PepperCarrotApi =
        pepperCarrotApi(PepperCarrotApi.BASE_URL, client)
}

internal fun pepperCarrotApi(baseUrl: String, client: OkHttpClient): PepperCarrotApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(PepperCarrotApi::class.java)
