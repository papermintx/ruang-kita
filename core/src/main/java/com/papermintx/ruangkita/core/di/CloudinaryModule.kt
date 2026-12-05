package com.papermintx.ruangkita.core.di

import com.papermintx.ruangkita.core.data.source.remote.cloudinary.CloudinaryConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CloudinaryModule {

    // Ganti nilai konstanta di bawah ini dengan kredensial Cloudinary Anda
    // atau sediakan melalui BuildConfig / gradle.properties / local.properties
    private const val DEFAULT_CLOUD_NAME = "qljrsnmq"
    private const val DEFAULT_API_KEY = "455721944918543"
    private const val DEFAULT_API_SECRET = "7oOyr-pTZw23s3Bl-ueNP6ClcJA"

    @Provides
    @Singleton
    fun provideCloudinaryConfig(): CloudinaryConfig {
        return CloudinaryConfig(
            cloudName = DEFAULT_CLOUD_NAME,
            apiKey = DEFAULT_API_KEY,
            apiSecret = DEFAULT_API_SECRET
        )
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
