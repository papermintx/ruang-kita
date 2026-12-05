package com.papermintx.ruangkita.core.data.source.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.papermintx.ruangkita.core.data.source.remote.dto.UserDirectoryDto
import com.papermintx.ruangkita.core.data.source.remote.dto.UserDto
import com.papermintx.ruangkita.core.domain.model.CoreErrorCode
import com.papermintx.ruangkita.core.domain.model.CoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_USER_DIRECTORY = "user_directory"
        private const val FIELD_CUSTOM_STATUS = "custom_status"
        private const val FIELD_PHOTO_URL = "photo_url"
        private const val FIELD_DISPLAY_NAME = "display_name"
        private const val FIELD_EMAIL = "email"
    }

    fun observeAuthState(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser != null)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    fun getCurrentUserId(): String? = firebaseAuth.currentUser?.uid

    suspend fun signInWithGoogleToken(idToken: String): Result<UserDto> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = firebaseAuth.signInWithCredential(credential).await()
        val firebaseUser = authResult.user
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)

        val userDoc = firestore.collection(COLLECTION_USERS).document(firebaseUser.uid).get().await()
        val existingStatus = userDoc.getString(FIELD_CUSTOM_STATUS) ?: ""
        val existingDisplayName = userDoc.getString(FIELD_DISPLAY_NAME)?.takeIf { it.isNotBlank() }
        val existingPhotoUrl = userDoc.getString(FIELD_PHOTO_URL)?.takeIf { it.isNotBlank() }

        val userDto = UserDto(
            uid = firebaseUser.uid,
            displayName = existingDisplayName ?: firebaseUser.displayName ?: "",
            email = firebaseUser.email ?: "",
            photoUrl = existingPhotoUrl ?: firebaseUser.photoUrl?.toString() ?: "",
            customStatus = existingStatus
        )

        firestore.collection(COLLECTION_USERS)
            .document(firebaseUser.uid)
            .set(userDto, SetOptions.merge())
            .await()

        runCatching { syncUserDirectoryEntry(userDto) }

        userDto
    }

    suspend fun updateCustomStatus(uid: String, status: String): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update(FIELD_CUSTOM_STATUS, status)
            .await()

        val email = firebaseAuth.currentUser?.email.orEmpty()
        if (email.isNotBlank()) {
            runCatching {
                firestore.collection(COLLECTION_USER_DIRECTORY)
                    .document(normalizeEmailKey(email))
                    .update(FIELD_CUSTOM_STATUS, status, "updated_at", System.currentTimeMillis())
                    .await()
            }
        }
    }

    suspend fun updateProfilePhoto(uid: String, photoUrl: String): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update(FIELD_PHOTO_URL, photoUrl)
            .await()

        val email = firebaseAuth.currentUser?.email.orEmpty()
        if (email.isNotBlank()) {
            runCatching {
                firestore.collection(COLLECTION_USER_DIRECTORY)
                    .document(normalizeEmailKey(email))
                    .update(FIELD_PHOTO_URL, photoUrl, "updated_at", System.currentTimeMillis())
                    .await()
            }
        }

        val user = firebaseAuth.currentUser
        if (user != null && user.uid == uid) {
            val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setPhotoUri(android.net.Uri.parse(photoUrl))
                .build()
            user.updateProfile(profileUpdates).await()
        }
        Unit
    }

    suspend fun updateDisplayName(uid: String, displayName: String): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update(FIELD_DISPLAY_NAME, displayName)
            .await()

        val email = firebaseAuth.currentUser?.email.orEmpty()
        if (email.isNotBlank()) {
            runCatching {
                firestore.collection(COLLECTION_USER_DIRECTORY)
                    .document(normalizeEmailKey(email))
                    .update(FIELD_DISPLAY_NAME, displayName, "updated_at", System.currentTimeMillis())
                    .await()
            }
        }

        val user = firebaseAuth.currentUser
        if (user != null && user.uid == uid) {
            val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(displayName)
                .build()
            user.updateProfile(profileUpdates).await()
        }
        Unit
    }

    suspend fun ensureUserDirectorySynced(userDto: UserDto): Result<Unit> = runCatching {
        val currentUid = firebaseAuth.currentUser?.uid
        if (currentUid.isNullOrBlank() || userDto.uid != currentUid || userDto.email.isBlank()) {
            return@runCatching
        }
        syncUserDirectoryEntry(userDto)
    }

    suspend fun findUserByEmail(email: String): Result<UserDto?> = runCatching {
        firebaseAuth.currentUser?.uid
            ?: throw CoreException(CoreErrorCode.USER_NOT_LOGGED_IN)

        val trimmedEmail = email.trim()
        val normalizedEmail = normalizeEmailKey(trimmedEmail)
        if (normalizedEmail.isBlank()) {
            return@runCatching null
        }

        val directorySnapshot = firestore.collection(COLLECTION_USER_DIRECTORY)
            .document(normalizedEmail)
            .get()
            .await()
        if (directorySnapshot.exists()) {
            val entry = directorySnapshot.toObject(UserDirectoryDto::class.java)
            if (entry != null && entry.uid.isNotBlank()) {
                return@runCatching UserDto(
                    uid = entry.uid,
                    displayName = entry.displayName,
                    email = entry.email,
                    photoUrl = entry.photoUrl,
                    customStatus = entry.customStatus
                )
            }
        }

        // Fallback untuk pengguna lama yang akunnya belum memiliki dokumen user_directory
        val lowercaseSnapshot = firestore.collection(COLLECTION_USERS)
            .whereEqualTo(FIELD_EMAIL, normalizedEmail)
            .limit(1)
            .get()
            .await()
        val matchedFromLower = lowercaseSnapshot.documents.firstOrNull()?.toObject(UserDto::class.java)
        if (matchedFromLower != null && matchedFromLower.uid.isNotBlank()) {
            return@runCatching matchedFromLower
        }

        if (trimmedEmail != normalizedEmail) {
            val exactSnapshot = firestore.collection(COLLECTION_USERS)
                .whereEqualTo(FIELD_EMAIL, trimmedEmail)
                .limit(1)
                .get()
                .await()
            val matchedExact = exactSnapshot.documents.firstOrNull()?.toObject(UserDto::class.java)
            if (matchedExact != null && matchedExact.uid.isNotBlank()) {
                return@runCatching matchedExact
            }
        }

        null
    }

    private suspend fun syncUserDirectoryEntry(userDto: UserDto) {
        val normalizedEmail = normalizeEmailKey(userDto.email)
        if (normalizedEmail.isBlank() || userDto.uid.isBlank()) return
        val entry = UserDirectoryDto(
            uid = userDto.uid,
            displayName = userDto.displayName,
            email = normalizedEmail,
            photoUrl = userDto.photoUrl,
            customStatus = userDto.customStatus,
            updatedAt = System.currentTimeMillis()
        )
        firestore.collection(COLLECTION_USER_DIRECTORY)
            .document(normalizedEmail)
            .set(entry, SetOptions.merge())
            .await()
    }

    private fun normalizeEmailKey(email: String): String = email.trim().lowercase()

    fun observeUserProfile(uid: String): Flow<UserDto?> =
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .snapshotFlow<UserDto>()

    suspend fun logout() {
        firebaseAuth.signOut()
    }
}
