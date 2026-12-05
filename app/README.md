# Panduan Pengembangan UI — Modul `:app` (Ruang Kita)

Dokumen ini adalah cetak biru (*blueprint*) dan panduan teknis bagi Frontend/Android Developer untuk membangun antarmuka pengguna (**UI & Presentation Layer**) aplikasi **Ruang Kita** menggunakan **Jetpack Compose**, **Material 3**, dan **Clean Architecture** yang terhubung langsung dengan modul `:core`.

---

## 🗺️ 1. Peta Navigasi & Alur Layar (Screen Flow)

```
[Aplikasi Dibuka]
       │
       ▼
[SplashScreen] ──(Belum Login)──► [LoginScreen] ──(Sukses Login Google)──┐
       │                                                                  │
       └──(Sudah Login)───────────────────────────────────────────────────┤
                                                                          │
                                                                          ▼
                                                                  [MainDashboardScreen]
                                                          (Scaffold + NavigationBar Bawah)
                                                                          │
                      ┌───────────────────────────────────────────────────┼─────────────────────────────────┐
                      ▼                                                   ▼                                 ▼
              [Tab 1: ChatRooms]                                 [Tab 2: Cerita/Feed]              [Tab 3: Profil Saya]
                      │                                                   │                                 │
           ┌──────────┴──────────┐                               ┌────────┴────────┐                        │
           ▼                     ▼                               ▼                 ▼                        ▼
     [CreateRoom]           [JoinRoom]                     [CreatePost]     [CommentSheet]           [EditFoto/Status]
           │                     │                               │                 │                        │
           └──────────┬──────────┘                               └────────┬────────┘                        ▼
                      ▼                                                   ▼                             [Logout]
                 [ChatScreen]                                     [EditPostScreen]
          (Pesan, Foto, Whisper,
           Kapsul Waktu, Presence)
```

---

## 📦 2. Dependensi UI yang Direkomendasikan

Untuk mempercepat pengembangan UI dan membuat tampilan aplikasi mulus (*smooth*), berikut adalah dependensi esensial yang direkomendasikan untuk ditambahkan ke `gradle/libs.versions.toml` dan `app/build.gradle.kts`:

### A. Tambahkan ke `gradle/libs.versions.toml`
```toml
[versions]
# Tambahkan versi berikut:
coilCompose = "2.7.0"
navigationCompose = "2.8.5"
materialIconsExtended = "1.7.6"
lifecycleCompose = "2.8.7"

[libraries]
# 1. Coil (Menampilkan foto Cloudinary secara instan dengan cache & efek fade-in)
coil-compose = { module = "io.coil-kt:coil-compose", version.ref = "coilCompose" }

# 2. Navigation Compose (Navigasi deklaratif antar halaman)
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigationCompose" }

# 3. Material Icons Extended (Ikon lengkap: Love, Chat, Gembok, Send, Kamera, dll)
androidx-compose-material-icons-extended = { module = "androidx.compose.material:material-icons-extended", version.ref = "materialIconsExtended" }

# 4. Lifecycle Runtime Compose (collectAsStateWithLifecycle yang hemat baterai)
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycleCompose" }
```

### B. Tambahkan ke `app/build.gradle.kts`
```kotlin
dependencies {
    // Dependensi yang sudah ada...
    implementation(project(":core"))

    // Tambahan UI Toolkit:
    implementation(libs.coil.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
```

---

## 📱 3. Rincian Halaman & Fitur-Fiturnya

### Halaman 1: Splash Screen (`SplashScreen`)
- **Tujuan:** Gerbang awal aplikasi untuk memeriksa sesi login.
- **Komponen UI:** Logo "Ruang Kita", animasi fade-in lembut, teks *"Ruang Privat untuk Lingkaran Terdekatmu"*.
- **Use Case Terkait:**
  - `ObserveAuthStateUseCase`
- **Logika:**
  - Jika mengembalikan `true`: Otomatis navigasi ke `MainDashboardScreen`.
  - Jika mengembalikan `false`: Navigasi ke `LoginScreen`.

---

### Halaman 2: Layar Masuk (`LoginScreen`)
- **Tujuan:** Autentikasi pengguna menggunakan akun Google.
- **Komponen UI:**
  - Ilustrasi sambutan yang hangat & minimalis.
  - Tombol elegan: `"Masuk dengan Google"`.
  - Indikator loading saat proses verifikasi token.
- **Use Case Terkait:**
  - `SignInWithGoogleUseCase`
- **Fitur Otomatis:**
  - Begitu akun Google terpilih, sistem otomatis menyimpan data profil (nama, email, foto avatar) ke Firestore `users/{uid}`.

---

### Halaman 3: Layar Utama (`MainDashboardScreen`)
- **Tujuan:** Wadah utama aplikasi dengan **Bottom Navigation Bar** Material 3.
- **Tiga Tab Navigasi Bawah:**
  1. **Tab Obrolan (Chat):** Menampilkan daftar room aktif atau riwayat pesan.
  2. **Tab Cerita (Feed):** Linimasa postingan santai anggota circle.
  3. **Tab Profil:** Info akun, edit foto Cloudinary, ganti status kustom.
- **Komponen Global:**
  - Floating Action Button (FAB) adaptif: Berubah fungsi tergantung tab (Tab Chat: Tombol *"Buat/Gabung Room"*, Tab Feed: Tombol *"Tulis Cerita"*).

---

### Halaman 4: Dialog Buat & Gabung Room
#### A. Buat Room Baru (`CreateRoomDialog`)
- **Input:** Nama room (contoh: `"Sahabat Sejati"`, `"Keluarga Cemara"`).
- **Use Case:** `CreateRoomUseCase`.
- **Output:** Dialog pop-up menampilkan **Kode Undangan 6-Karakter** (contoh: `K7X9PQ`) dengan tombol *"Salin Kode"* untuk dibagikan lewat WhatsApp.

#### B. Gabung Room (`JoinRoomDialog`)
- **Input:** 6 karakter kode undangan (`TextField` berformat huruf besar otomatis).
- **Use Case:** `JoinRoomByCodeUseCase`.
- **Aksi:** Memvalidasi kode, menambahkan UID ke daftar member room, lalu langsung membuka `ChatScreen`.

---

### Halaman 5: Layar Obrolan (`ChatScreen`)
- **Tujuan:** Obrolan real-time dengan status kehadiran dan pesan multimedia.
- **Komponen TopBar:**
  - Nama Room & Jumlah Anggota.
  - **Dot Kehadiran:** Titik hijau jika ada teman yang sedang online (`ObserveUserPresenceUseCase`).
  - **Indikator Mengetik:** Teks animasi `"Dika sedang mengetik..."` (`ObserveRoomUseCase`).
  - Tombol info untuk melihat/menyalin kode undangan room.
- **Komponen Daftar Pesan (`LazyColumn reverseLayout = true`):**
  - **Bubble Pesan Saya (Kanan):** Latar warna primer tema.
  - **Bubble Pesan Teman (Kiri):** Disertai avatar mini dan nama pengirim.
- **Tipe-Tipe Bubble Khusus:**
  1. **Pesan Gambar (`MessageType.IMAGE`):** Menampilkan gambar Cloudinary dengan Coil (`AsyncImage`), bisa diklik untuk pratinjau layar penuh.
  2. **Pesan Rahasia Sekali Baca (`MessageType.WHISPER`):**
     - Awalnya tertutup efek blur / tombol `"Ketuk untuk Buka Rahasia"`.
     - Saat dibuka, tampilkan teks dan mulai hitung mundur 5 detik.
     - Setelah itu otomatis panggil `DeleteWhisperMessageUseCase` sehingga pesan terhapus selamanya dari cloud & perangkat.
  3. **Pesan Kapsul Waktu (`MessageType.CAPSULE`):**
     - Jika waktu sekarang `< unlockAt`: Tampilkan ikon gembok terkunci beserta hitung mundur: *"Terkunci hingga 01 Jan 2027"*.
     - Jika waktu sudah terlewati: Gembok terbuka dan pesan otomatis terbaca.
- **Komponen Input Bawah (Bottom Bar):**
  - Tombol Ikon Kamera / Galeri: Memilih foto, upload ke Cloudinary, lalu kirim via `UploadImageUseCase`.
  - Menu Opsi Pesan: Toggle mode reguler, Whisper (sekali baca), atau Kapsul Waktu (pemilih tanggal).
  - Kolom Teks: Otomatis memicu `SetTypingStatusUseCase(isTyping = true)`.
  - Tombol Kirim: Memanggil `SendMessageUseCase`.

---

### Halaman 6: Layar Linimasa Cerita / Feed (`FeedScreen`)
- **Tujuan:** Linimasa postingan santai anggota circle (seperti feed Instagram/Facebook).
- **Komponen Feed Post (`PostCard`):**
  - **Header Kartu:** Avatar Cloudinary pembuat, nama, dan waktu relatif (contoh: *"Baru saja"*, *"15 mnt lalu"*).
  - **Menu Opsi (Titik Tiga):** Tombol **Edit** dan **Hapus** (Hanya tampil jika `post.createdBy == currentUserId`).
  - **Konten Teks:** Teks cerita santai biasa (`post.content`).
  - **Konten Foto:** Foto rasio 1:1 atau 16:9 (`AsyncImage`) jika `post.hasCoverImage == true`. Jika tanpa foto, kartu otomatis mengecil proporsional.
  - **Action Bar:**
    - **Tombol Like:** Ikon hati (Merah jika sudah dilike, abu-abu jika belum) + Counter jumlah like (`post.likeCount`). Pemicu `ToggleMemoryLikeUseCase`.
    - **Tombol Komentar:** Ikon balon obrolan + Counter jumlah komentar (`post.commentCount`). Membuka `CommentBottomSheet`.
- **Dukungan Offline & Pagination:**
  - Otomatis memuat postingan tersimpan saat HP tidak ada internet (latensi 0 ms).
  - Mendukung *infinite scroll* menggunakan `GetMemoriesPageUseCase`.

---

### Halaman 7: Layar Tulis & Edit Postingan (`CreateEditPostScreen`)
- **Tujuan:** Membuat postingan baru atau mengedit postingan lama tanpa ribet sintaks.
- **Komponen UI:**
  - Kolom Teks Bebas: `"Apa cerita seru hari ini?"` (multi-line).
  - Pratinjau Foto: Menampilkan foto yang dipilih dari galeri HP dengan tombol silang (x) untuk membatalkan foto.
  - Tombol Lampirkan Foto: Menggunakan Android Photo Picker modern (`PickVisualMedia`).
  - Tombol Aksi: `"Posting Cerita"` (`CreateMemoryUseCase`) atau `"Simpan Perubahan"` (`UpdateMemoryUseCase`).

---

### Halaman 8: Kolom Komentar (`CommentBottomSheet`)
- **Tujuan:** Membaca dan mengirim komentar pada postingan terpilih.
- **Komponen UI:**
  - ModalBottomSheet yang meluncur dari bawah.
  - Daftar Komentar: Avatar pengguna, nama, teks komentar, dan waktu (`ObserveCommentsUseCase`).
  - Opsi Hapus: Tombol tong sampah mini pada komentar milik sendiri (`DeleteCommentUseCase`).
  - Input Bar Bawah: Kolom ketik komentar + Tombol Kirim (`AddCommentUseCase`). Otomatis menaikkan jumlah komentar postingan.

---

### Halaman 9: Layar Profil & Pengaturan (`ProfileScreen`)
- **Tujuan:** Mengelola identitas pengguna di dalam circle.
- **Komponen UI:**
  - **Avatar Besar:** Dikelilingi lingkaran hijau penanda online. Bisa diketuk untuk memilih foto baru dari galeri -> Upload Cloudinary -> Panggil `UpdateProfilePhotoUseCase`.
  - **Nama & Email:** Ditampilkan dari akun Google.
  - **Status Kustom:** Kartu status dengan tombol pensil (contoh: *"Lagi kerja di kafe ☕"*) yang memicu dialog input via `UpdateCustomStatusUseCase`.
  - **Tombol Keluar Akun (Logout):** Tombol merah dengan dialog konfirmasi sebelum memanggil `LogoutUseCase`.

---

## 🛠️ 4. Cuplikan Kode Helper yang Mempermudah Pengembangan UI

### A. Photo Picker Modern (Tanpa Minta Permission Rumit)
Di Jetpack Compose, Anda **tidak perlu** meminta izin `READ_EXTERNAL_STORAGE` manual. Gunakan `PickVisualMedia` bawaan:

```kotlin
@Composable
fun ImagePickerButton(onImageSelected: (Uri) -> Unit) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { onImageSelected(it) }
    }

    IconButton(onClick = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }) {
        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pilih Foto")
    }
}
```

### B. Menampilkan Foto Cloudinary dengan Placeholder Halus (Coil)
```kotlin
@Composable
fun CloudinaryImage(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(imageUrl)
            .crossfade(true) // Animasi fade-in halus
            .build(),
        contentDescription = "Foto",
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}
```

### C. Helper Format Waktu Relatif yang Ramah
```kotlin
fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60 -> "Baru saja"
        minutes < 60 -> "$minutes mnt lalu"
        hours < 24 -> "$hours jam lalu"
        days < 7 -> "$days hari lalu"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}
```

---

## 🚀 5. Urutan Langkah Pengerjaan yang Disarankan (Sprint Plan)

1. **Langkah 1 (Persiapan Navigasi & Auth):**
   - Tambahkan dependensi Coil & Navigation Compose.
   - Buat `SplashScreen` dan `LoginScreen` (hubungkan dengan `SignInWithGoogleUseCase`).
2. **Langkah 2 (Dashboard & Room):**
   - Buat `MainDashboardScreen` dengan Bottom Navigation.
   - Buat dialog Buat Room & Gabung Room (`CreateRoomUseCase`, `JoinRoomByCodeUseCase`).
3. **Langkah 3 (Feed Cerita & Interaksi):**
   - Buat `FeedScreen` dan kartu postingan `PostCard`.
   - Hubungkan tombol Like (`ToggleMemoryLikeUseCase`) dan komentar (`CommentBottomSheet`).
   - Buat `CreateEditPostScreen` dengan Photo Picker.
4. **Langkah 4 (Layar Obrolan & Media):**
   - Buat `ChatScreen` dengan bubble teks dan gambar.
   - Tambahkan fitur pesan Whisper dan Kapsul Waktu.
   - Integrasikan indikator kehadiran online (`ObserveUserPresenceUseCase`).
5. **Langkah 5 (Profil Pengguna):**
   - Buat `ProfileScreen` dengan penggantian avatar ke Cloudinary dan update status kustom.
