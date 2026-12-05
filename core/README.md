# Ruang Kita — `:core` Module

> **Package:** `com.papermintx.ruangkita.core`  
> **Tech Stack:** Kotlin, Clean Architecture, Jetpack Coroutines & Flow, Dagger Hilt, Firebase SDK (Auth, Cloud Firestore, Realtime Database, Cloud Storage).

---

## 1. Arsitektur & Filosofi Isolasi Kode

Modul `:core` dirancang dengan prinsip **Clean Architecture yang ketat** dan **isolasi total terhadap vendor pihak ketiga (Firebase SDK)**.

```
+-----------------------------------------------------------------------+
|                              :app Module                              |
|                    (Jetpack Compose UI & ViewModels)                  |
+-----------------------------------------------------------------------+
                                   │
                                   ▼ [Menggunakan UseCase / Repository]
+-----------------------------------------------------------------------+
|                            :core (Domain)                             |
|          com.papermintx.ruangkita.core.domain                         |
|   100% PURE KOTLIN. DILARANG import com.google.firebase.* / android.* |
|   - model/ (User, Room, Message, Memory, UserPresence)                |
|   - repository/ (AuthRepository, ChatRepository, dll)                 |
|   - usecase/ (ObserveAuthState, SendMessage, dll)                     |
+-----------------------------------------------------------------------+
                                   ▲
                                   │ [Diimplementasikan oleh]
+-----------------------------------------------------------------------+
|                             :core (Data)                              |
|           com.papermintx.ruangkita.core.data                          |
|   - repository/ (AuthRepositoryImpl, ChatRepositoryImpl, dll)         |
|   - mapper/ (Dto <-> Domain M
odel extension functions)                |
|                                                                       |
|   +-----------------------------+     +-----------------------------+ |
|   | data/source/remote/         |     | data/source/local/ (Next)   | |
|   | **HANYA DI SINI FIREBASE**  |     | Room / DataStore Cache      | |
|   | DataSources & DTOs          |     | (Bisa ditambah tanpa ubah   | |
|   |                             |     |  Remote & Domain!)          | |
|   +-----------------------------+     +-----------------------------+ |
+-----------------------------------------------------------------------+
                                   ▲
                                   │ [Disediakan oleh]
+-----------------------------------------------------------------------+
|                              :core (DI)                               |
|            com.papermintx.ruangkita.core.di                           |
|   - FirebaseModule: @Provides Singleton Firebase Instances            |
|   - RepositoryModule: @Binds RepositoryImpl -> Repository Interface   |
+-----------------------------------------------------------------------+
```

### Aturan Batasan Layer (Boundary Rules)
1. **Layer Domain (`domain/`):**
   - 100% Pure Kotlin. Tidak boleh ada dependensi terhadap Firebase, Android framework, atau library platform lainnya.
   - Semua kelas entitas adalah data class immutable murni.
   - Interface repository hanya mengekspos tipe data domain dan `Flow` / `Result`.
2. **Layer Data Source Remote (`data/source/remote/`):**
   - Seluruh pemanggilan Firebase SDK (`FirebaseAuth`, `FirebaseFirestore`, `FirebaseDatabase`, `FirebaseStorage`) **DIKURUNG** di dalam paket ini saja.
   - Menggunakan DTO terpisah (`dto/`) yang memiliki nilai default di setiap properti untuk mendukung deserialisasi otomatis Firestore/RTDB.
3. **Layer Mapper (`data/mapper/`):**
   - Berisi fungsi ekstensi `toDomain()` dan `toDto()` untuk menjembatani DTO dengan Domain Model.
4. **Layer Repository Impl (`data/repository/`):**
   - Mengimplementasikan interface dari domain. Mengorkestrasi remote data source dan mapper tanpa membocorkan tipe Firebase.
5. **Layer Use Case (`domain/usecase/`):**
   - Mengenkapsulasi satu aksi bisnis spesifik (Single Responsibility Principle) dan memvalidasi aturan bisnis sebelum mengeksekusi repository.

---

## 2. Struktur Pohon Direktori Lengkap

```
core/
├── README.md
└── src/main/java/com/papermintx/ruangkita/core/
    │
    ├── domain/                                 # [Layer Domain - 100% Pure Kotlin]
    │   ├── model/
    │   │   ├── User.kt                         # Profil pengguna
    │   │   ├── UserPresence.kt                 # Status online/offline & last seen
    │   │   ├── Room.kt                         # Ruang private chat
    │   │   ├── Message.kt                      # Pesan (TEXT, IMAGE, WHISPER, CAPSULE)
    │   │   ├── Memory.kt                       # Kenangan scrapbook Markdown (opsional gambar, likes, comments)
    │   │   ├── MemoryComment.kt                # Komentar pada postingan kenangan
    │   │   └── Resource.kt                     # Generic Resource State (Success, Loading, Error)
    │   │
    │   ├── repository/                         # Kontrak Repository (Interface)
    │   │   ├── AuthRepository.kt
    │   │   ├── PresenceRepository.kt
    │   │   ├── ChatRepository.kt
    │   │   ├── MemoryRepository.kt
    │   │   └── StorageRepository.kt            # Kontrak Upload Storage (Cloudinary)
    │   │
    │   └── usecase/                            # Interactor / Business Logic (28 Use Cases)
    │       ├── auth/
    │       │   ├── ObserveAuthStateUseCase.kt
    │       │   ├── GetCurrentUserIdUseCase.kt
    │       │   ├── SignInWithGoogleUseCase.kt
    │       │   ├── UpdateCustomStatusUseCase.kt
    │       │   ├── UpdateProfilePhotoUseCase.kt    # Update foto profil dengan URL Cloudinary
    │       │   ├── ObserveUserProfileUseCase.kt
    │       │   └── LogoutUseCase.kt
    │       ├── presence/
    │       │   ├── SetUserOnlineUseCase.kt
    │       │   ├── SetUserOfflineUseCase.kt
    │       │   └── ObserveUserPresenceUseCase.kt
    │       ├── chat/
    │       │   ├── CreateRoomUseCase.kt
    │       │   ├── JoinRoomByCodeUseCase.kt
    │       │   ├── ObserveRoomUseCase.kt
    │       │   ├── SetTypingStatusUseCase.kt
    │       │   ├── ObserveMessagesUseCase.kt
    │       │   ├── SendMessageUseCase.kt
    │       │   ├── DeleteWhisperMessageUseCase.kt
    │       │   └── GetMessagesPageUseCase.kt   # Pagination kursor timestamp
    │       ├── memory/
    │       │   ├── ObserveMemoriesUseCase.kt
    │       │   ├── CreateMemoryUseCase.kt
    │       │   ├── UpdateMemoryUseCase.kt
    │       │   ├── DeleteMemoryUseCase.kt
    │       │   ├── GetMemoriesPageUseCase.kt   # Pagination kursor timestamp
    │       │   ├── ToggleMemoryLikeUseCase.kt  # Suka / Batal suka (Like/Unlike)
    │       │   ├── ObserveCommentsUseCase.kt   # Real-time komentar
    │       │   ├── AddCommentUseCase.kt        # Tambah komentar
    │       │   └── DeleteCommentUseCase.kt     # Hapus komentar
    │       └── storage/
    │           └── UploadImageUseCase.kt       # Upload gambar ke Cloudinary (URL secure)
    │
    ├── data/                                   # [Layer Data]
    │   ├── util/
    │   │   └── NetworkBoundResource.kt         # Pola Offline-First Flow Builder
    │   │
    │   ├── mapper/                             # Ekstensi konversi Dto <-> Domain
    │   │   ├── UserMapper.kt
    │   │   ├── UserPresenceMapper.kt
    │   │   ├── RoomMapper.kt
    │   │   ├── MessageMapper.kt
    │   │   ├── MemoryMapper.kt
    │   │   └── MemoryCommentMapper.kt
    │   │
    │   ├── repository/                         # Implementasi Repository Contract
    │   │   ├── AuthRepositoryImpl.kt
    │   │   ├── PresenceRepositoryImpl.kt
    │   │   ├── ChatRepositoryImpl.kt
    │   │   ├── MemoryRepositoryImpl.kt
    │   │   └── StorageRepositoryImpl.kt        # Implementasi Storage via Cloudinary
    │   │
    │   └── source/
    │       └── remote/                         # Isolasi Vendor Remote (Firebase & Cloudinary)
    │           ├── FirestoreExt.kt             # Extension: Flow & awaitResult helpers
    │           ├── FirebaseAuthDataSource.kt   # Firebase Auth + Firestore users
    │           ├── FirebasePresenceDataSource.kt# Realtime DB presence + onDisconnect
    │           ├── FirestoreChatDataSource.kt  # Firestore rooms & messages
    │           ├── FirestoreMemoryDataSource.kt# Firestore memories subcollection
    │           ├── cloudinary/                 # Cloudinary Signed Upload API (OkHttp)
    │           │   ├── CloudinaryConfig.kt
    │           │   ├── CloudinarySignatureHelper.kt # SHA-1 Signature generator
    │           │   └── CloudinaryStorageDataSource.kt
    │           │
    │           └── dto/                        # Data Transfer Objects
    │               ├── UserDto.kt
    │               ├── UserPresenceDto.kt
    │               ├── RoomDto.kt
    │               ├── MessageDto.kt
    │               └── MemoryDto.kt
    │
    └── di/                                     # [Dagger Hilt Dependency Injection]
        ├── FirebaseModule.kt                   # @Provides singleton Firebase instances
        ├── CloudinaryModule.kt                 # @Provides CloudinaryConfig & OkHttpClient
        └── RepositoryModule.kt                 # @Binds RepositoryImpl -> Repository
```

---

## 3. Detail Fitur & Spesifikasi Firebase

### 3.1. Auth & User Profile
- **Provider:** Google Sign-In (`GoogleAuthProvider.getCredential(idToken, null)`).
- **Auto Upsert Profile:** Saat login berhasil, profil (`uid`, `displayName`, `email`, `photoUrl`) otomatis disimpan/diperbarui ke koleksi `users/{uid}` di Cloud Firestore dengan `SetOptions.merge()`.
- **Custom Status:** Pengguna dapat memperbarui status teks (misal: "Sedang di jalan", "Ngopi") ke field `custom_status`.
- **Real-time Auth State:** `observeAuthState(): Flow<Boolean>` memancarkan status login terkini secara reaktif.

### 3.2. Live Presence Online/Offline
- **Backend:** Firebase Realtime Database (`presence/{userId}`).
- **Mekanisme `.onDisconnect()`:**
  - Saat `setUserOnline(userId)` dipanggil, data diset ke `{is_online: true, last_seen: ServerValue.TIMESTAMP, user_id: userId}`.
  - Pada saat yang sama, handler `.onDisconnect().setValue(...)` didaftarkan di server Realtime Database. Jika aplikasi tertutup mendadak, jaringan terputus, atau crash, Firebase server otomatis mengubah `is_online` menjadi `false` dan memperbarui `last_seen`.
- **Real-time Stream:** `observeUserPresence(userId): Flow<UserPresence>` memantau perubahan status teman secara instan.

### 3.3. Private Room & Real-Time Chat
- **Struktur Dokumen:**
  - `rooms/{roomId}`: Menyimpan detail ruangan, 6-karakter kode undangan alfanumerik (`invite_code`), daftar member (`members`), dan daftar pengguna yang sedang mengetik (`typing_users`).
  - Sub-koleksi `rooms/{roomId}/messages/{messageId}`: Menyimpan riwayat pesan terurut waktu.
- **Tipe Pesan yang Didukung:**
  1. `TEXT`: Pesan obrolan reguler.
  2. `IMAGE`: Pesan media foto (URL Cloud Storage).
  3. `WHISPER`: Pesan sekali baca (dapat dihapus via `deleteWhisperMessage`).
  4. `CAPSULE`: Kapsul waktu digital dengan timestamp `unlockAt` (pesan terkunci sampai waktu tiba).
- **Indikator Sedang Mengetik (Typing Status):** Menggunakan `FieldValue.arrayUnion()` dan `FieldValue.arrayRemove()` pada field `typing_users`.

### 3.4. Track Record Kenangan Markdown (Digital Scrapbook)
- **Struktur Dokumen:** Sub-koleksi `rooms/{roomId}/memories/{memoryId}`.
- **Fitur Markdown:** Properti `markdownContent` mendukung format Markdown (.MD) lengkap untuk mencatat kenangan, cerita perjalanan, atau jurnal bersama.
- **Custom Styling:** Objek `styleConfig` menyimpan preferensi visual (`theme`, `fontFamily`, `bgColor`).
- **Metadata Lengkap:** Memiliki `coverImageUrl`, `locationTag`, `memoryDate`, `createdBy`, `createdAt`, dan `updatedAt`.

---

## 4. Skema Database

### Cloud Firestore NoSQL Structure
```
users/ (collection)
 └── {userId}/ (document)
      ├── uid: String
      ├── display_name: String
      ├── email: String
      ├── photo_url: String
      └── custom_status: String

rooms/ (collection)
 └── {roomId}/ (document)
      ├── room_id: String
      ├── room_name: String
      ├── invite_code: String (e.g. "K7X9PQ", uppercase 6-chars)
      ├── created_by: String (userId)
      ├── members: List<String> [userId1, userId2, ...]
      ├── created_at: Long (epoch millis)
      ├── typing_users: List<String> [userId1, ...]
      │
      ├── messages/ (sub-collection)
      │    └── {messageId}/ (document)
      │         ├── message_id: String
      │         ├── room_id: String
      │         ├── sender_id: String
      │         ├── sender_name: String
      │         ├── sender_photo_url: String
      │         ├── content: String
      │         ├── image_url: String
      │         ├── type: String ("TEXT" | "IMAGE" | "WHISPER" | "CAPSULE")
      │         ├── timestamp: Long
      │         ├── unlock_at: Long
      │         └── is_read: Boolean
      │
      └── memories/ (sub-collection)
           └── {memoryId}/ (document)
                ├── id: String
                ├── title: String
                ├── markdown_content: String
                ├── cover_image_url: String (opsional: "" jika tanpa foto)
                ├── style_config: Map<String, String>
                │    ├── theme: "vintage" | "modern" | ...
                │    ├── font_family: "serif" | "sans-serif" | ...
                │    └── bg_color: "#FFFDF0"
                ├── location_tag: String
                ├── memory_date: Long
                ├── created_by: String
                ├── likes: List<String> [userId1, userId2, ...]
                ├── comment_count: Int
                ├── created_at: Long
                ├── updated_at: Long
                │
                └── comments/ (sub-collection)
                     └── {commentId}/ (document)
                          ├── comment_id: String
                          ├── memory_id: String
                          ├── room_id: String
                          ├── user_id: String
                          ├── user_name: String
                          ├── user_photo_url: String
                          ├── content: String
                          └── created_at: Long
```

### Firebase Realtime Database Structure
```json
{
  "presence": {
    "<userId>": {
      "user_id": "<userId>",
      "is_online": true,
      "last_seen": 1700000000000
    }
  }
}
```

---

## 5. Cara Penggunaan dari Modul `:app`

> 📘 **Panduan Lengkap Seluruh Use Case:**  
> Untuk panduan detail, tanda tangan fungsi (*function signature*), dan contoh implementasi ViewModel untuk seluruh **28 Use Case** berurutan per fitur, silakan baca dokumentasi khusus: **[USECASE_GUIDE.md](file:///c:/Project/core/USECASE_GUIDE.md)**.

Karena semua dependensi terhubung dengan Dagger Hilt, modul `:app` cukup meng-inject UseCase atau Repository ke dalam ViewModel:

### Contoh: ChatViewModel di Modul `:app`
```kotlin
package com.papermintx.ruangkita.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.core.domain.model.Message
import com.papermintx.ruangkita.core.domain.model.MessageType
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.ObserveMessagesUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SendMessageUseCase
import com.papermintx.ruangkita.core.domain.usecase.chat.SetTypingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val setTypingStatusUseCase: SetTypingStatusUseCase
) : ViewModel() {

    fun getMessages(roomId: String) = observeMessagesUseCase(roomId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun sendTextMessage(roomId: String, text: String) {
        val currentUserId = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            val message = Message(
                roomId = roomId,
                senderId = currentUserId,
                content = text,
                type = MessageType.TEXT,
                timestamp = System.currentTimeMillis()
            )
            sendMessageUseCase(roomId, message)
        }
    }

    fun onTypingChanged(roomId: String, isTyping: Boolean) {
        viewModelScope.launch {
            setTypingStatusUseCase(roomId, isTyping)
        }
    }
}
```

---

## 6. Firebase Native Offline Cache & Persistence

Modul `:core` telah mengaktifkan **Firebase Native Offline Persistence** langsung di layer `di/FirebaseModule.kt`:

1. **Cloud Firestore (Chat, Room, Memory):**
   - Dikonfigurasi dengan `PersistentCacheSettings.CACHE_SIZE_UNLIMITED`.
   - Firestore otomatis menyimpan seluruh dokumen dan koleksi yang pernah dibuka ke database LevelDB/SQLite lokal internal perangkat.
   - Fungsi `snapshotListFlow()` di `FirestoreExt.kt` mendengarkan perubahan secara real-time. Ketika HP tidak ada sinyal/kuota:
     - Data riwayat chat langsung disajikan seketika dari disk lokal (latensi 0 ms).
     - Mengirim pesan saat offline akan disimpan ke antrean lokal (*pending writes*) dan langsung otomatis terkirim saat internet kembali terhubung.
2. **Realtime Database (Presence):**
   - Dikonfigurasi dengan `FirebaseDatabase.setPersistenceEnabled(true)`.
   - Data status kehadiran terakhir tersimpan di disk lokal dan tersinkronisasi otomatis saat terhubung.

---

## 7. Pola NetworkBoundResource & Pagination (Offline-First)

Untuk memuat data besar (riwayat chat panjang atau postingan kenangan) secara bertahap dan hemat kuota, modul `:core` menyediakan kombinasi **NetworkBoundResource** dan **Firestore Cursor Pagination**:

### 7.1. Helper `networkBoundResource`
Berada di `com.papermintx.ruangkita.core.data.util.NetworkBoundResource.kt`. Helper ini mengotomatisasi siklus data:
1. Memancarkan data cache lokal terlebih dahulu ke UI (instan 0 ms).
2. Mengecek kondisi `shouldFetch()`.
3. Memancarkan status `Resource.Loading(cachedData)` sehingga layar tidak blank.
4. Mengambil data baru dari Firestore, menyimpannya ke cache lokal, lalu memancarkan `Resource.Success(newData)`.
5. Jika offline / fetch gagal, memancarkan `Resource.Error(message, cachedData)`. **Data lama tetap terlihat oleh user!**

```kotlin
// Contoh penggunaan di Repository / UseCase:
fun getMemoriesOfflineFirst(roomId: String): Flow<Resource<List<Memory>>> =
    networkBoundResource(
        query = { localDao.getMemoriesFlow(roomId).map { it.map { entity -> entity.toDomain() } } },
        fetch = { firestoreChatDataSource.getMemoriesPage(roomId, pageSize = 20).getOrThrow() },
        saveFetchResult = { remoteDtos -> localDao.insertAll(remoteDtos.map { it.toEntity() }) },
        shouldFetch = { cachedList -> cachedList.isEmpty() || isNetworkAvailable() }
    )
```

### 7.2. Pagination Kursor Firestore (`limit` + `startAfter`)
Firestore tidak mendukung offset berbasis angka yang lambat. Sebagai gantinya, pagination menggunakan kursor timestamp:
- **`GetMessagesPageUseCase(roomId, pageSize = 20, lastVisibleTimestamp = ...)`**
- **`GetMemoriesPageUseCase(roomId, pageSize = 20, lastVisibleTimestamp = ...)`**

```kotlin
// Query di FirestoreChatDataSource / FirestoreMemoryDataSource:
var query = firestore.collection("rooms")
    .document(roomId)
    .collection("messages")
    .orderBy("timestamp", Query.Direction.DESCENDING)
    .limit(pageSize)

// Jika ada kursor dari halaman sebelumnya:
if (lastVisibleTimestamp != null && lastVisibleTimestamp > 0L) {
    query = query.startAfter(lastVisibleTimestamp)
}
```

---

## 8. Integrasi Penyimpanan Cloudinary (Media Storage)

Untuk pengunggahan media foto (chat gambar atau cover scrapbook memory), modul `:core` mengintegrasikan **Cloudinary REST API Signed Upload** menggunakan OkHttp:

### 8.1. Konfigurasi Kredensial
Buka `com.papermintx.ruangkita.core.di.CloudinaryModule.kt` dan masukkan kredensial akun Cloudinary Anda:
```kotlin
private const val DEFAULT_CLOUD_NAME = "YOUR_CLOUD_NAME"
private const val DEFAULT_API_KEY = "YOUR_API_KEY"
private const val DEFAULT_API_SECRET = "YOUR_API_SECRET"
```

### 8.2. Alur Kerja Signed Upload (Aman & Ringan)
1. **Otomatisasi Tanda Tangan SHA-1:** `CloudinarySignatureHelper` mengurutkan parameter (`folder`, `timestamp`) secara alfabetis, menggabungkannya dengan `apiSecret`, dan menghasilkan tanda tangan SHA-1 yang valid.
2. **Kirim via OkHttp:** `CloudinaryStorageDataSource` mengirim *multipart request* langsung ke endpoint resmi `https://api.cloudinary.com/v1_1/<cloud_name>/image/upload`.
3. **Hasil:** Mengembalikan URL aman HTTPS (`secure_url`) yang langsung dapat disimpan ke Firestore (pada pesan `MessageType.IMAGE` atau `coverImageUrl` memory).

### 8.3. Contoh Penggunaan di Modul `:app`
```kotlin
@HiltViewModel
class SendMediaViewModel @Inject constructor(
    private val uploadImageUseCase: UploadImageUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    fun sendImageMessage(roomId: String, imageFile: File) {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            // 1. Upload ke Cloudinary
            uploadImageUseCase(imageFile, folder = "ruangkita/chats")
                .onSuccess { secureUrl ->
                    // 2. Kirim pesan dengan URL gambar hasil upload
                    val message = Message(
                        roomId = roomId,
                        senderId = uid,
                        type = MessageType.IMAGE,
                        imageUrl = secureUrl,
                        timestamp = System.currentTimeMillis()
                    )
                    sendMessageUseCase(roomId, message)
                }
                .onFailure { error ->
                    // Tangani error upload
                }
        }
    }
}
```

---

## 9. Rencana Ekspansi: Menambah Local Data Source (Room/DataStore)

Struktur Clean Architecture ini memungkinkan penambahan local cache tanpa menyentuh layer domain atau data remote:

1. Buat folder `data/source/local/` di `:core`.
2. Tambahkan Room Entity, DAO, dan DataStore preferences di folder tersebut.
3. Ubah konstruktor `XxxRepositoryImpl` di `data/repository/` untuk menerima `LocalXxxDataSource`:
   ```kotlin
   class ChatRepositoryImpl @Inject constructor(
       private val remoteDataSource: FirestoreChatDataSource,
       private val localDataSource: RoomChatDataSource // <-- Tinggal inject di sini
   ) : ChatRepository {
       // Gabungkan flow lokal dan sinkronisasi remote (Offline First)
   }
   ```
4. **Hasil:** Layer `domain/` dan `data/source/remote/` **tidak perlu dimodifikasi sama sekali**.
