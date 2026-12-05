# Panduan Lengkap Penggunaan Use Case — Modul `:core`

Dokumen ini adalah referensi resmi untuk Developer modul `:app` dalam menggunakan seluruh **28 Use Case** yang tersedia di modul `:core`. Setiap Use Case disusun **berurutan sesuai siklus hidup fitur dan alur interaksi pengguna (*user journey*)**, lengkap dengan tanda tangan fungsi (*function signature*), parameter, nilai kembalian, serta contoh implementasi ViewModel di Jetpack Compose.

---

## 📑 Daftar Isi & Indeks Use Case

| No | Nama Use Case | Fitur | Fungsi Utama |
|:---:|:---|:---|:---|
| **1** | [ObserveAuthStateUseCase](#11-observeauthstateusecase) | Auth | Memantau status login pengguna secara real-time |
| **2** | [GetCurrentUserIdUseCase](#12-getcurrentuseridusecase) | Auth | Mengambil UID pengguna yang sedang aktif |
| **3** | [SignInWithGoogleUseCase](#13-signinwithgoogleusecase) | Auth | Login via Google ID Token & upsert profil ke Firestore |
| **4** | [ObserveUserProfileUseCase](#14-observeuserprofileusecase) | Auth | Memantau data profil pengguna (nama, foto, email) |
| **5** | [UpdateCustomStatusUseCase](#15-updatecustomstatususecase) | Auth | Mengubah status kustom (contoh: "Ngopi", "Lagi di jalan") |
| **6** | [UpdateProfilePhotoUseCase](#16-updateprofilephotousecase) | Auth | Memperbarui URL foto profil pengguna |
| **7** | [LogoutUseCase](#17-logoutusecase) | Auth | Keluar dari sesi akun |
| **8** | [UploadImageUseCase](#21-uploadimageusecase) | Storage | Mengunggah gambar (File / ByteArray) ke Cloudinary |
| **8b** | [UploadDocumentUseCase](#22-uploaddocumentusecase) | Storage | Mengunggah dokumen (PDF, Office, TXT, ZIP maks. 10 MB) ke Cloudinary |
| **9** | [SetUserOnlineUseCase](#31-setuseronlineusecase) | Presence | Menyetel status online & mengaktifkan auto-offline |
| **10** | [SetUserOfflineUseCase](#32-setuserofflineusecase) | Presence | Menyetel status offline saat keluar |
| **11** | [ObserveUserPresenceUseCase](#33-observeuserpresenceusecase) | Presence | Memantau status online & last seen pengguna lain |
| **12** | [CreateRoomUseCase](#41-createroomusecase) | Chat | Membuat ruang obrolan baru (generate kode 6 karakter) |
| **13** | [JoinRoomByCodeUseCase](#42-joinroombycodeusecase) | Chat | Bergabung ke ruang obrolan menggunakan kode undangan |
| **14** | [ObserveRoomUseCase](#43-observeroomusecase) | Chat | Memantau informasi room, anggota, dan typing status |
| **15** | [SetTypingStatusUseCase](#44-settypingstatususecase) | Chat | Menyetel indikator "sedang mengetik" pengguna |
| **15b** | [UpdateRoomPhotoUseCase](#44b-updateroomphotousecase) | Chat | Memperbarui URL foto profil ruang obrolan |
| **16** | [ObserveMessagesUseCase](#45-observemessagesusecase) | Chat | Mendengarkan aliran pesan chat secara real-time |
| **17** | [SendMessageUseCase](#46-sendmessageusecase) | Chat | Mengirim pesan (TEXT, IMAGE, WHISPER, CAPSULE) |
| **18** | [GetMessagesPageUseCase](#47-getmessagespageusecase) | Chat | Pagination riwayat pesan lama dengan kursor timestamp |
| **19** | [DeleteWhisperMessageUseCase](#48-deletewhispermessageusecase) | Chat | Menghapus pesan rahasia sekali baca (Whisper) |
| **20** | [CreateMemoryUseCase](#51-creatememoryusecase) | Post/Feed | Membuat postingan cerita baru (teks saja / teks + foto) |
| **21** | [ObserveMemoriesUseCase](#52-observememoriesusecase) | Post/Feed | Memantau aliran feed postingan secara real-time |
| **22** | [GetMemoriesPageUseCase](#53-getmemoriespageusecase) | Post/Feed | Pagination feed postingan lama |
| **23** | [ToggleMemoryLikeUseCase](#54-togglememorylikeusecase) | Post/Feed | Menyukai / membatalkan suka (Like/Unlike) postingan |
| **24** | [ObserveCommentsUseCase](#55-observecommentsusecase) | Post/Feed | Memantau aliran komentar postingan secara real-time |
| **25** | [AddCommentUseCase](#56-addcommentusecase) | Post/Feed | Mengirim komentar baru ke postingan |
| **26** | [DeleteCommentUseCase](#57-deletecommentusecase) | Post/Feed | Menghapus komentar |
| **27** | [UpdateMemoryUseCase](#58-updatememoryusecase) | Post/Feed | Mengedit isi teks atau foto postingan sendiri |
| **28** | [DeleteMemoryUseCase](#59-deletememoryusecase) | Post/Feed | Menghapus postingan kenangan |

---

## 1. Fitur Autentikasi & Akun Pengguna

Alur kerja autentikasi dimulai dari memeriksa apakah pengguna sudah login, melakukan sign-in, mengamati data profil, memperbarui status/foto, hingga logout.

### 1.1. `ObserveAuthStateUseCase`
- **Tujuan:** Mengetahui apakah pengguna sedang login atau tidak secara reaktif. Digunakan di `MainActivity` atau `SplashViewModel` untuk menentukan navigasi (ke layar Login atau Beranda).
- **Signature:**
  ```kotlin
  operator fun invoke(): Flow<Boolean>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  val isUserLoggedIn = observeAuthStateUseCase()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
  ```

### 1.2. `GetCurrentUserIdUseCase`
- **Tujuan:** Mengambil `uid` akun pengguna yang sedang login saat ini secara instan (non-flow).
- **Signature:**
  ```kotlin
  operator fun invoke(): String?
  ```
- **Contoh Penggunaan:**
  ```kotlin
  val myUid = getCurrentUserIdUseCase() ?: return
  ```

### 1.3. `SignInWithGoogleUseCase`
- **Tujuan:** Menerima Google ID Token dari OneTap/GoogleSignInClient, memvalidasi token, login ke Firebase Auth, dan otomatis melakukan upsert profil ke koleksi Firestore `users/{uid}`.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(idToken: String): Result<User>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      signInWithGoogleUseCase(googleIdToken)
          .onSuccess { user ->
              // Navigasi ke beranda
          }
          .onFailure { error ->
              // Tampilkan pesan error
          }
  }
  ```

### 1.4. `ObserveUserProfileUseCase`
- **Tujuan:** Mendengarkan perubahan data profil pengguna (nama, foto, status) secara real-time dari Firestore.
- **Signature:**
  ```kotlin
  operator fun invoke(userId: String): Flow<User?>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun getUserProfile(userId: String): StateFlow<User?> =
      observeUserProfileUseCase(userId)
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
  ```

### 1.5. `UpdateCustomStatusUseCase`
- **Tujuan:** Mengubah status kustom singkat pengguna (misal: "Sedang di jalan", "Ngopi", "Fokus kerja"). Maksimal 100 karakter.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(status: String): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      updateCustomStatusUseCase("Lagi ngopi santai ☕")
  }
  ```

### 1.6. `UpdateProfilePhotoUseCase`
- **Tujuan:** Memperbarui URL foto profil pengguna di Firestore dan Firebase Auth setelah foto diunggah ke Cloudinary.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(photoUrl: String): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      updateProfilePhotoUseCase(secureUrlFromCloudinary)
  }
  ```

### 1.7. `LogoutUseCase`
- **Tujuan:** Menghapus sesi login Firebase Auth di perangkat.
- **Signature:**
  ```kotlin
  suspend operator fun invoke()
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      logoutUseCase()
  }
  ```

---

## 2. Fitur Penyimpanan Media (Cloudinary)

Digunakan untuk mengunggah file biner foto sebelum URL hasilnya disimpan ke postingan, avatar profil, atau pesan chat.

### 2.1. `UploadImageUseCase`
- **Tujuan:** Mengunggah file fisik (`File`) atau data mentah (`ByteArray`) ke CDN Cloudinary menggunakan *Signed Upload* ber-tanda tangan SHA-1 yang aman. Mengembalikan `secure_url` HTTPS.
- **Signature:**
  ```kotlin
  // Versi File:
  suspend operator fun invoke(file: File, folder: String = "ruangkita"): Result<String>

  // Versi ByteArray:
  suspend operator fun invoke(bytes: ByteArray, fileName: String = "...", folder: String = "..."): Result<String>
  ```
- **Folder Rekomendasi:**
  - `"ruangkita/avatars"` (Foto Profil)
  - `"ruangkita/chats"` (Foto Obrolan)
  - `"ruangkita/memories"` (Foto Postingan)
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      uploadImageUseCase(imageFile, folder = "ruangkita/avatars")
          .onSuccess { secureUrl ->
              updateProfilePhotoUseCase(secureUrl)
          }
  }
  ```

### 2.2. `UploadDocumentUseCase`
- **Tujuan:** Mengunggah file dokumen (`File`) atau data mentah (`ByteArray`) ke CDN Cloudinary menggunakan endpoint `raw/upload` (maksimal 10 MB). Mengembalikan `secure_url` HTTPS.
- **Signature:**
  ```kotlin
  // Versi File:
  suspend operator fun invoke(file: File, mimeType: String = "application/octet-stream", folder: String = "ruangkita/documents"): Result<String>

  // Versi ByteArray:
  suspend operator fun invoke(bytes: ByteArray, fileName: String, mimeType: String = "application/octet-stream", folder: String = "ruangkita/documents"): Result<String>
  ```

---

## 3. Fitur Kehadiran Langsung (Live Presence)

Mengatur status online/offline pengguna di Firebase Realtime Database dengan fitur otomatis `onDisconnect()` agar status langsung berubah offline jika aplikasi tertutup mendadak.

### 3.1. `SetUserOnlineUseCase`
- **Tujuan:** Dipanggil saat aplikasi masuk ke foreground (misal di `onStart` / `onResume`). Menandai user sebagai online dan mendaftarkan trigger server agar otomatis offline jika koneksi putus.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(userId: String)
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      setUserOnlineUseCase(myUserId)
  }
  ```

### 3.2. `SetUserOfflineUseCase`
- **Tujuan:** Dipanggil saat pengguna logout atau aplikasi ditutup secara normal.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(userId: String)
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      setUserOfflineUseCase(myUserId)
  }
  ```

### 3.3. `ObserveUserPresenceUseCase`
- **Tujuan:** Mendengarkan status online/offline teman (`UserPresence: isOnline, lastSeen`) secara real-time.
- **Signature:**
  ```kotlin
  operator fun invoke(userId: String): Flow<UserPresence>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun observeFriendPresence(friendId: String): StateFlow<UserPresence> =
      observeUserPresenceUseCase(friendId)
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPresence())
  ```

---

## 4. Fitur Ruang Obrolan & Chat Real-Time

Mencakup pembuatan ruang obrolan tertutup (*private room*), bergabung via kode 6-karakter, indikator mengetik, hingga pengiriman pesan teks, gambar, pesan sekali baca (*whisper*), dan pesan kapsul waktu.

### 4.1. `CreateRoomUseCase`
- **Tujuan:** Membuat room baru dengan nama yang ditentukan. Sistem otomatis menghasilkan 6-karakter kode undangan alfanumerik unik (contoh: `"A7X9K2"`).
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomName: String): Result<Room>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      createRoomUseCase("Circle Sahabat")
          .onSuccess { newRoom ->
              val inviteCode = newRoom.inviteCode // Tampilkan ke user untuk dibagikan
          }
  }
  ```

### 4.2. `JoinRoomByCodeUseCase`
- **Tujuan:** Memasukkan pengguna ke dalam room menggunakan kode undangan 6 karakter.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(inviteCode: String): Result<Room>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      joinRoomByCodeUseCase("A7X9K2")
          .onSuccess { room ->
              // Berhasil masuk ke room
          }
  }
  ```

### 4.3. `ObserveRoomUseCase`
- **Tujuan:** Mendengarkan detail room terkini (nama room, daftar anggota, daftar user yang sedang mengetik).
- **Signature:**
  ```kotlin
  operator fun invoke(roomId: String): Flow<Room?>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun observeRoomDetails(roomId: String) = observeRoomUseCase(roomId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
  ```

### 4.4. `SetTypingStatusUseCase`
- **Tujuan:** Memberi tahu anggota lain bahwa pengguna sedang mengetik (atau berhenti mengetik).
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, isTyping: Boolean): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun onInputTextChanged(text: String) {
      val isTyping = text.isNotBlank()
      viewModelScope.launch {
          setTypingStatusUseCase(roomId, isTyping)
      }
  }
  ```

### 4.4b. `UpdateRoomPhotoUseCase`
- **Tujuan:** Memperbarui URL foto profil ruang obrolan (`room_photo_url`) di Firestore setelah foto diunggah ke Cloudinary (`folder = "ruangkita/rooms"`).
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, photoUrl: String): Result<Unit>
  ```

### 4.5. `ObserveMessagesUseCase`
- **Tujuan:** Mendengarkan aliran pesan chat yang masuk secara real-time terurut waktu menaik (*ascending*). Berkat *Firebase Native Cache*, data langsung terpancar seketika saat offline.
- **Signature:**
  ```kotlin
  operator fun invoke(roomId: String): Flow<List<Message>>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun getMessages(roomId: String) = observeMessagesUseCase(roomId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
  ```

### 4.6. `SendMessageUseCase`
- **Tujuan:** Mengirim pesan obrolan dengan validasi tipe pesan:
  - `MessageType.TEXT`: Konten teks wajib diisi.
  - `MessageType.IMAGE`: `imageUrl` (dari Cloudinary) wajib ada.
  - `MessageType.DOCUMENT`: `documentUrl` dan `documentName` wajib ada.
  - `MessageType.WHISPER`: Pesan rahasia sekali baca.
  - `MessageType.CAPSULE`: Pesan kapsul waktu, `unlockAt` harus waktu di masa depan.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, message: Message): Result<String>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  // Kirim Teks:
  sendMessageUseCase(
      roomId,
      Message(
          senderId = myUid,
          content = "Halo teman-teman!",
          type = MessageType.TEXT
      )
  )

  // Kirim Kapsul Waktu:
  sendMessageUseCase(
      roomId,
      Message(
          senderId = myUid,
          content = "Pesan ini baru boleh dibuka pas tahun baru!",
          type = MessageType.CAPSULE,
          unlockAt = targetTimeEpochMillis
      )
  )
  ```

### 4.7. `GetMessagesPageUseCase`
- **Tujuan:** Memuat riwayat chat terdahulu (*pagination scroll ke atas*) secara efisien menggunakan kursor timestamp.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(
      roomId: String,
      pageSize: Long = 20,
      lastVisibleTimestamp: Long? = null
  ): Result<List<Message>>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      getMessagesPageUseCase(roomId, pageSize = 20, lastVisibleTimestamp = oldestMessageTimestamp)
          .onSuccess { olderMessages ->
              // Gabungkan pesan lama ke bagian atas list
          }
  }
  ```

### 4.8. `DeleteWhisperMessageUseCase`
- **Tujuan:** Menghapus pesan rahasia sekali baca (tipe `WHISPER`) dari database setelah penerima selesai membacanya.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, messageId: String): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun onWhisperRead(messageId: String) {
      viewModelScope.launch {
          deleteWhisperMessageUseCase(roomId, messageId)
      }
  }
  ```

---

## 5. Fitur Postingan Cerita, Like, & Komentar

Fitur linimasa (*feed*) internal circle yang santai seperti media sosial: bisa posting cerita teks biasa atau menyertakan foto, serta interaksi like dan komentar.

### 5.1. `CreateMemoryUseCase`
- **Tujuan:** Membuat postingan baru di dalam room. Postingan valid jika memiliki **teks cerita** ATAU **foto**. Judul bersifat opsional.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, memory: Memory): Result<String>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  val post = Memory(
      content = "Momen seru liburan bareng hari ini!",
      coverImageUrl = imageUrlFromCloudinary, // Kosongkan "" jika hanya teks
      createdBy = myUserId,
      memoryDate = System.currentTimeMillis()
  )
  createMemoryUseCase(roomId, post)
  ```

### 5.2. `ObserveMemoriesUseCase`
- **Tujuan:** Mendengarkan aliran feed postingan di dalam room secara real-time terurut dari yang terbaru (*descending*).
- **Signature:**
  ```kotlin
  operator fun invoke(roomId: String): Flow<List<Memory>>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  val feedPosts = observeMemoriesUseCase(roomId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
  ```

### 5.3. `GetMemoriesPageUseCase`
- **Tujuan:** Pagination untuk memuat postingan lama secara bertahap saat pengguna scroll ke bawah (*infinite scroll*).
- **Signature:**
  ```kotlin
  suspend operator fun invoke(
      roomId: String,
      pageSize: Long = 20,
      lastVisibleTimestamp: Long? = null
  ): Result<List<Memory>>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      getMemoriesPageUseCase(roomId, pageSize = 20, lastVisibleTimestamp = lastPostDate)
          .onSuccess { olderPosts ->
              // Tambahkan ke bawah daftar feed
          }
  }
  ```

### 5.4. `ToggleMemoryLikeUseCase`
- **Tujuan:** Menyukai atau membatalkan suka (Like/Unlike) pada postingan secara atomik. Mengembalikan `true` jika menjadi disukai, `false` jika batal menyukai.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, memoryId: String, userId: String): Result<Boolean>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun onLikeClicked(memoryId: String) {
      viewModelScope.launch {
          toggleMemoryLikeUseCase(roomId, memoryId, myUserId)
      }
  }
  ```

### 5.5. `ObserveCommentsUseCase`
- **Tujuan:** Mendengarkan aliran komentar real-time pada suatu postingan.
- **Signature:**
  ```kotlin
  operator fun invoke(roomId: String, memoryId: String): Flow<List<MemoryComment>>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  fun getComments(memoryId: String) = observeCommentsUseCase(roomId, memoryId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
  ```

### 5.6. `AddCommentUseCase`
- **Tujuan:** Mengirim komentar baru ke postingan (maksimal 500 karakter). Otomatis menaikkan `commentCount` postingan secara atomik.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(
      roomId: String,
      memoryId: String,
      userId: String,
      userName: String,
      userPhotoUrl: String = "",
      content: String
  ): Result<String>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      addCommentUseCase(
          roomId = roomId,
          memoryId = memory.id,
          userId = myUserId,
          userName = myUserName,
          userPhotoUrl = myPhotoUrl,
          content = "Keren banget fotonya!"
      )
  }
  ```

### 5.7. `DeleteCommentUseCase`
- **Tujuan:** Menghapus komentar dan otomatis menurunkan `commentCount` postingan secara atomik.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, memoryId: String, commentId: String): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      deleteCommentUseCase(roomId, memoryId, commentId)
  }
  ```

### 5.8. `UpdateMemoryUseCase`
- **Tujuan:** Mengedit teks atau foto pada postingan yang sudah ada.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, memory: Memory): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      val updatedPost = currentPost.copy(content = "Teks yang sudah diperbaiki")
      updateMemoryUseCase(roomId, updatedPost)
  }
  ```

### 5.9. `DeleteMemoryUseCase`
- **Tujuan:** Menghapus postingan kenangan beserta riwayatnya dari room.
- **Signature:**
  ```kotlin
  suspend operator fun invoke(roomId: String, memoryId: String): Result<Unit>
  ```
- **Contoh Penggunaan:**
  ```kotlin
  viewModelScope.launch {
      deleteMemoryUseCase(roomId, memoryId)
  }
  ```

---

## 6. Contoh Integrasi Komprehensif di Modul `:app`

Berikut adalah contoh satu ViewModel utuh yang mengoordinasikan fitur Feed, Upload Foto, dan Interaksi Like:

```kotlin
package com.papermintx.ruangkita.presentation.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papermintx.ruangkita.core.domain.model.Memory
import com.papermintx.ruangkita.core.domain.usecase.auth.GetCurrentUserIdUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.CreateMemoryUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ObserveMemoriesUseCase
import com.papermintx.ruangkita.core.domain.usecase.memory.ToggleMemoryLikeUseCase
import com.papermintx.ruangkita.core.domain.usecase.storage.UploadImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeMemoriesUseCase: ObserveMemoriesUseCase,
    private val createMemoryUseCase: CreateMemoryUseCase,
    private val toggleMemoryLikeUseCase: ToggleMemoryLikeUseCase,
    private val uploadImageUseCase: UploadImageUseCase
) : ViewModel() {

    val currentUserId: String
        get() = getCurrentUserIdUseCase() ?: ""

    fun getFeed(roomId: String): StateFlow<List<Memory>> =
        observeMemoriesUseCase(roomId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    fun postStory(roomId: String, caption: String, photoFile: File?) {
        val uid = getCurrentUserIdUseCase() ?: return

        viewModelScope.launch {
            var imageUrl = ""

            // 1. Upload foto ke Cloudinary jika user memilih foto
            if (photoFile != null) {
                val uploadResult = uploadImageUseCase(photoFile, folder = "ruangkita/memories")
                imageUrl = uploadResult.getOrDefault("")
            }

            // 2. Simpan postingan ke Firestore
            val newPost = Memory(
                content = caption,
                coverImageUrl = imageUrl,
                createdBy = uid,
                memoryDate = System.currentTimeMillis()
            )
            createMemoryUseCase(roomId, newPost)
        }
    }

    fun onLikeToggled(roomId: String, memoryId: String) {
        val uid = getCurrentUserIdUseCase() ?: return
        viewModelScope.launch {
            toggleMemoryLikeUseCase(roomId, memoryId, uid)
        }
    }
}
```
