package com.burixer85.minevera.core.di

import com.burixer85.minevera.BuildConfig
import com.burixer85.minevera.image.data.OpenFoodFactsImageSearch
import com.burixer85.minevera.image.domain.ImageSearch
import com.burixer85.minevera.scan.data.OpenFoodFactsProductLookup
import com.burixer85.minevera.scan.domain.ProductLookup
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = HttpClient(Android) {
        engine {
            connectTimeout = 5_000
            socketTimeout = 5_000
        }
    }

    @Provides
    @Named(OpenFoodFactsProductLookup.USER_AGENT)
    fun provideUserAgent(): String =
        "MiNevera/${BuildConfig.VERSION_NAME} (https://github.com/DavidSevillano/mi-nevera)"
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LookupModule {

    @Binds
    @Singleton
    abstract fun bindProductLookup(impl: OpenFoodFactsProductLookup): ProductLookup
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ImageSearchModule {

    @Binds
    abstract fun bindImageSearch(impl: OpenFoodFactsImageSearch): ImageSearch
}
