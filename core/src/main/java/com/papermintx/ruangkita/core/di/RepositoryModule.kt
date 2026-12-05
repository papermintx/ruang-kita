package com.papermintx.ruangkita.core.di

import com.papermintx.ruangkita.core.data.repository.AuthRepositoryImpl
import com.papermintx.ruangkita.core.data.repository.ChatRepositoryImpl
import com.papermintx.ruangkita.core.data.repository.MemoryRepositoryImpl
import com.papermintx.ruangkita.core.data.repository.PresenceRepositoryImpl
import com.papermintx.ruangkita.core.data.repository.PrivateChatRepositoryImpl
import com.papermintx.ruangkita.core.data.repository.StorageRepositoryImpl
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import com.papermintx.ruangkita.core.domain.repository.ChatRepository
import com.papermintx.ruangkita.core.domain.repository.MemoryRepository
import com.papermintx.ruangkita.core.domain.repository.PresenceRepository
import com.papermintx.ruangkita.core.domain.repository.PrivateChatRepository
import com.papermintx.ruangkita.core.domain.repository.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindPresenceRepository(impl: PresenceRepositoryImpl): PresenceRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindPrivateChatRepository(impl: PrivateChatRepositoryImpl): PrivateChatRepository

    @Binds
    @Singleton
    abstract fun bindMemoryRepository(impl: MemoryRepositoryImpl): MemoryRepository

    @Binds
    @Singleton
    abstract fun bindStorageRepository(impl: StorageRepositoryImpl): StorageRepository
}
