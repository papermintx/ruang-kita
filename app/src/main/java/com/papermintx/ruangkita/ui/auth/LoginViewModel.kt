package com.papermintx.ruangkita.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.R
import com.papermintx.ruangkita.core.domain.usecase.auth.SignInWithGoogleUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SyncUserChatsUseCase
import com.papermintx.ruangkita.ui.common.UiText
import com.papermintx.ruangkita.ui.common.toUiText
import com.papermintx.ruangkita.ui.components.ImagePrefetchHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean = false,
    val isSyncingData: Boolean = false,
    val syncProgress: Float = 0f,
    val syncMessage: UiText? = null,
    val errorMessage: UiText? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val syncUserChatsUseCase: SyncUserChatsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun signInWithGoogleToken(idToken: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isSyncingData = false,
                    syncProgress = 0f,
                    syncMessage = null,
                    errorMessage = null
                )
            }
            signInWithGoogleUseCase(idToken)
                .onSuccess {
                    // Saat pertama kali login, muat seluruh room & pesan terbaru ke cache terlebih dahulu
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSyncingData = true,
                            syncProgress = 0.1f,
                            syncMessage = UiText.StringResource(R.string.login_syncing_all)
                        )
                    }

                    syncUserChatsUseCase.syncAll { progress ->
                        _uiState.update {
                            it.copy(
                                syncProgress = progress.fraction,
                                syncMessage = progress.toUiText()
                            )
                        }
                    }.onSuccess { imageUrls ->
                        ImagePrefetchHelper.prefetch(appContext, imageUrls)
                    }

                    _uiState.update { it.copy(isSyncingData = false, syncProgress = 1f) }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSyncingData = false,
                            errorMessage = error.toUiText(R.string.error_google_login_failed)
                        )
                    }
                }
        }
    }

    fun setError(message: UiText) {
        _uiState.update { it.copy(isLoading = false, isSyncingData = false, errorMessage = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
