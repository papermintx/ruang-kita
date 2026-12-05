package com.papermintx.ruangkita.ui.splash

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.core.domain.usecase.auth.ObserveAuthStateUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.core.domain.usecase.privatechat.SyncPrivateChatsUseCase
import com.papermintx.ruangkita.ui.components.ImagePrefetchHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashDestination {
    data object Loading : SplashDestination
    data object ToLogin : SplashDestination
    data object ToDashboard : SplashDestination
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val syncUserChatsUseCase: SyncUserChatsUseCase,
    private val syncPrivateChatsUseCase: SyncPrivateChatsUseCase
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Loading)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        checkAuthStatus()
    }

    private fun checkAuthStatus() {
        viewModelScope.launch {
            val minSplash = async { delay(500) }
            val isLoggedIn = runCatching { observeAuthStateUseCase().first() }.getOrDefault(false)

            if (isLoggedIn) {
                // Hangatkan ChatWarmCache langsung dari cache disk Firestore (~20-40ms) agar chat langsung muncul instan
                syncUserChatsUseCase.warmFromLocalCache()
                    .onSuccess { cachedImageUrls ->
                        ImagePrefetchHelper.prefetch(appContext, cachedImageUrls)
                    }
                syncPrivateChatsUseCase.warmFromLocalCache()
                    .onSuccess { privateImages ->
                        ImagePrefetchHelper.prefetch(appContext, privateImages)
                    }
            }

            minSplash.await()
            _destination.value = if (isLoggedIn) {
                SplashDestination.ToDashboard
            } else {
                SplashDestination.ToLogin
            }
        }
    }
}
