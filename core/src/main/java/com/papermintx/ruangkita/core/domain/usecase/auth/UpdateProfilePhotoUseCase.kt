package com.papermintx.ruangkita.core.domain.usecase.auth

import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import com.papermintx.ruangkita.core.domain.repository.AuthRepository
import javax.inject.Inject

class UpdateProfilePhotoUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(photoUrl: String): Result<Unit> {
        if (photoUrl.isBlank()) {
            return Result.failure(CoreException(CoreErrorCode.PROFILE_PHOTO_URL_EMPTY))
        }
        return authRepository.updateProfilePhoto(photoUrl)
    }
}
