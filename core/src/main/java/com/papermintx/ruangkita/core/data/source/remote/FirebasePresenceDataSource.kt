package com.papermintx.ruangkita.core.data.source.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.papermintx.ruangkita.core.data.source.remote.dto.UserPresenceDto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebasePresenceDataSource @Inject constructor(
    private val database: FirebaseDatabase
) {
    companion object {
        private const val PATH_PRESENCE = "presence"
        private const val FIELD_IS_ONLINE = "is_online"
        private const val FIELD_LAST_SEEN = "last_seen"
        private const val FIELD_USER_ID = "user_id"
    }

    suspend fun setUserOnline(userId: String) {
        val ref = database.getReference(PATH_PRESENCE).child(userId)
        val offlineData = mapOf<String, Any>(
            FIELD_IS_ONLINE to false,
            FIELD_LAST_SEEN to ServerValue.TIMESTAMP,
            FIELD_USER_ID to userId
        )
        val onlineData = mapOf<String, Any>(
            FIELD_IS_ONLINE to true,
            FIELD_LAST_SEEN to ServerValue.TIMESTAMP,
            FIELD_USER_ID to userId
        )
        ref.onDisconnect().setValue(offlineData).await()
        ref.setValue(onlineData).await()
    }

    suspend fun setUserOffline(userId: String) {
        val ref = database.getReference(PATH_PRESENCE).child(userId)
        val offlineData = mapOf<String, Any>(
            FIELD_IS_ONLINE to false,
            FIELD_LAST_SEEN to ServerValue.TIMESTAMP,
            FIELD_USER_ID to userId
        )
        runCatching { ref.onDisconnect().cancel().await() }
        ref.setValue(offlineData).await()
    }

    fun observeUserPresence(userId: String): Flow<UserPresenceDto> = callbackFlow {
        val ref = database.getReference(PATH_PRESENCE).child(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dto = snapshot.getValue(UserPresenceDto::class.java)
                    ?: UserPresenceDto(
                        userId = userId,
                        isOnline = snapshot.child(FIELD_IS_ONLINE).getValue(Boolean::class.java) ?: false,
                        lastSeen = snapshot.child(FIELD_LAST_SEEN).getValue(Long::class.java) ?: 0L
                    )
                trySend(dto)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
