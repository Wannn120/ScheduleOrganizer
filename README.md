# 📅 Schedule Organizer

**Schedule Organizer** adalah aplikasi Android modern yang dirancang untuk membantu mahasiswa dan profesional mengelola waktu mereka dengan lebih efisien. Dengan integrasi AI Assistant, sistem pengingat ganda, dan pelacakan konsistensi, aplikasi ini memastikan Anda tidak pernah melewatkan tugas atau jadwal penting.

## ✨ Fitur Utama

- **Manajemen Jadwal & Tugas**: Tambahkan, edit, dan kelola jadwal kuliah atau aktivitas harian dengan mudah.
- **Sistem Pengingat Ganda**: Dapatkan notifikasi 5 menit sebelum aktivitas dimulai dan tepat pada waktunya.
- **AI Assistant**: Konsultasikan manajemen waktu Anda dengan asisten virtual bertenaga AI (OpenAI/Gemini).
- **Tracker Konsistensi**: Pantau *streak* harian Anda dalam mematuhi jadwal untuk membangun kebiasaan produktif.
- **Focus Timer**: Timer fokus terintegrasi (Pomodoro-style) untuk meningkatkan produktivitas saat mengerjakan tugas.
- **Daily Notes**: Simpan ide atau perencanaan cepat dalam satu tempat.
- **Privasi & Keamanan**: Data disimpan secara lokal di perangkat Anda dengan opsi enkripsi untuk API Key.

## 🛠️ Teknologi yang Digunakan

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Local Database**: Room Persistence
- **Architecture**: MVVM (Model-View-ViewModel)
- **Dependency Injection**: Manual/Factory-based
- **Background Tasks**: AlarmManager & WorkManager
- **Networking**: HttpURLConnection (OpenAI Integration)

## 🚀 Cara Menjalankan

1. Clone repositori ini:
   ```bash
   git clone https://github.com/YOUR_USERNAME/ScheduleOrganizer.git
   ```
2. Buka proyek di **Android Studio Ladybug** atau yang lebih baru.
3. Sinkronkan Gradle dan jalankan aplikasi di Emulator atau Perangkat Fisik.
4. (Opsional) Masukkan OpenAI API Key di halaman Profil untuk mengaktifkan fitur AI Assistant.

## 🔒 Privasi
Aplikasi ini sangat menghargai privasi pengguna. Semua data jadwal dan tugas disimpan di penyimpanan internal perangkat Anda secara lokal.

---
*Dibuat dengan ❤️ untuk produktivitas yang lebih baik.*
