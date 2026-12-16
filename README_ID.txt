NEFZ MOUSE PRO v2.3 — Source Project

Pembaruan v2.3:
- Integrasi awal Shizuku: cek binder/koneksi dan minta izin aplikasi.
- Menambahkan Shizuku API dan provider 13.1.5.
- Panel status membedakan layanan belum terhubung, izin belum diberikan, dan izin diberikan.
- Nikarbel ditandai belum terintegrasi karena nama tersebut belum cukup untuk mengidentifikasi aplikasi/API/intent resminya.
- VersionCode 13, versionName 2.3.

Pembaruan v2.2:
- Ekspor profil mapping ke file JSON melalui Android file picker (Create Document).
- Impor profil mapping dari file JSON melalui Android file picker (Open Document).
- Profil file mencakup label dan posisi tombol, posisi joystick, serta sensitivitas X/Y.
- Validasi jumlah tombol profil (1–40) sebelum konfigurasi diterapkan.
- Pengelolaan profil lokal v2.1 tetap tersedia.
- VersionCode 12, versionName 2.2.

Fitur yang tersedia:
- Dashboard NEFZ dan logo.
- Daftar perangkat input yang dilaporkan Android.
- Monitor input mouse dan keyboard yang diterima aplikasi.
- Pengaturan sensitivitas X/Y dan preview delta di area uji.
- Mapping editor landscape: tambah, pilih, geser, hapus, ikat label keyboard, reset, simpan.
- Joystick editor bisa dipindah.
- Profil mapping lokal: simpan, muat, hapus.
- Profil mapping eksternal: ekspor/impor JSON.
- Panel overlay visual.

Batasan:
- Mapping dan profil adalah konfigurasi editor, bukan kontrol sentuhan virtual.
- Tidak ada penerusan input lintas aplikasi/game.
- Sensitivitas hanya mengolah delta dalam area uji NEFZ; tidak mengubah DPI sensor atau sensitivitas game.
- Android API umum tidak menyediakan pembacaan/perubahan DPI sensor mouse universal.
- Kompatibilitas perangkat dan game belum diuji.
- APK belum dikompilasi atau diverifikasi di perangkat nyata.

Build:
- Android Gradle Plugin 8.6.1, Gradle 8.7, JDK 17, compileSdk 35.
- GitHub Actions workflow tersedia di .github/workflows/build.yml.
