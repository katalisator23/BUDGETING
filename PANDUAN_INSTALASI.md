# Panduan Akses & Instal NeracaKu (GitHub Pages, Android & Windows)

Proyek ini sekarang memiliki **versi Web/PWA langsung (`docs/`)** sekaligus proyek **Android Native (`app/`)**.

## 1. Akses Langsung Lewat Link GitHub (Paling Mudah — Android & Windows)
Setelah melakukan **Sync/Push** ke GitHub:
1. Buka repositori GitHub Anda → masuk ke **Settings → Pages**.
2. Pada bagian **Build and deployment → Source**, pilih **Deploy from a branch**.
3. Pilih branch **`main`** (atau `master`), folder **`/docs`**, lalu klik **Save**.
4. Tunggu sekitar 1 menit lalu muat ulang halaman — GitHub menampilkan link aplikasi Anda:
   **`https://<username-github>.github.io/<nama-repo>/`**
5. Buka link itu di **Android** atau **Windows** lalu pasang sebagai aplikasi:
   - **Android (Chrome):** ketuk menu **⋮ → Instal aplikasi / Tambahkan ke layar utama**.
   - **Windows (Edge / Chrome):** klik ikon instal di ujung kanan kolom alamat (atau menu **Apps → Install this site as an app**).
   - Berjalan **offline**, langsung terbuka layar penuh, dan semua data tersimpan lokal di perangkat (dengan fitur Ekspor/Impor JSON & CSV).

> Opsional: Jika ingin memakai GitHub Actions, workflow otomatis juga tersedia di `.github/workflows/deploy-pages.yml` (cukup ubah **Source** ke **GitHub Actions**).

## 2. Instal File APK Asli di Android (`.apk`)
### Opsi A — Via GitHub Releases / Actions
1. Di GitHub, buka **Settings → Actions → General → Workflow permissions**, pilih **Read and write permissions**, lalu klik **Save**.
2. Buka tab **Actions** → pilih **Build NeracaKu APK** → klik **Run workflow**.
3. Setelah centang hijau (±3–5 menit), unduh **`NeracaKu-debug.apk`** langsung dari halaman **Releases** (atau **Artifacts → NeracaKu-APK**).
4. Ketuk file tersebut di HP Android, izinkan **Instal dari sumber ini**, lalu ketuk **Instal**.

### Opsi B — Langsung dari AI Studio
1. Dari **Google AI Studio**, buka menu **Settings / Pengaturan → Download APK / AAB**.
2. Unduh/salin ke ponsel Android Anda, ketuk, lalu **Instal**.
