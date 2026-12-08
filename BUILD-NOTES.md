# OpenCut Fork — BUILD NOTES (seed949/opencut)

## Status (8 Des 2026 ~20:05 WIB)

- **Fork: SELESAI.** `seed949/opencut` (fork dari `zaitxcode/opencut`, commit `89af7e7`, 5 commit upstream, lisensi MIT).
- **Clone lokal: SELESAI.** `~/workspace/opencut-fork/` (sinkron ke main remote `c027179`).
- **FASE 1 SELESAI — APK asli berhasil di-build + terverifikasi (lihat bawah).** Link: https://github.com/seed949/opencut/releases/download/v1.0.3-seedtest/app-release.apk
- **FASE 2: DIMULAI 8 Des 2026 ~20:05 WIB** (lihat bawah).
- **Keystore permanen: SELESAI.** Keystore BARU khusus app ini dibuat 8 Des 2026 19:23 WIB (CN=Seed9496, RSA 2048, valid 10000 hari, alias `opencut`, satu password untuk store+key). Fingerprint sertifikat SHA-256: `B9:7D:B7:6C:31:0D:55:BA:CD:4E:F2:86:99:50:C7:D7:D6:E1:86:E2:2F:EB:17:CC:72:B7:7F:29:7A:45:A3:09`. Keempat Secrets sudah diisi di `seed949/opencut`: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Salinan lokal keystore masih ada di `~/workspace/opencut-build/opencut-release.jks` (di luar repo) — HAPUS (shred) setelah build release bertanda tangan pertama sukses; GitHub Secrets tetap jadi satu-satunya salinan.
- **Job release CI: SELESAI (file).** `.github/workflows/release.yml` ditambahkan di main (commit `d88cc21`): trigger tag `v*` + workflow_dispatch, decode keystore dari Secrets, `./gradlew :app:assembleRelease`, upload artifact, buat GitHub Release via softprops/action-gh-release@v2. Tag `v1.0.3-seedtest` sudah dibuat dan menunjuk ke commit `d88cc21`.
- **Build APK: SUKSES — FASE 1 SELESAI (8 Des 2026 ~20:04 WIB).** Setelah 3 run gagal di SDK 37, perbaikan lanjutan (izin Seed "Ya, lanjut" 19:51 WIB):
  - **Opsi A (canary) TERBUKTI MATI:** manifest resmi Google `repository2-1.xml` — `platforms;android-37` tidak ada di channel mana pun (terbaru android-36, canary 0 paket). Tidak dicoba di CI.
  - **Opsi B percobaan 1 (SDK 36 saja) GAGAL di CI** (run release 48064161022 + build 48064149253, commit d825a60): `checkReleaseAarMetadata` gagal — 14 dependensi upstream (Compose 1.12.1, navigation 2.10.2, lifecycle 2.11.0, core-ktx 1.19.1, activity-compose 1.13.0, dkk.) menuntut compileSdk 37+. Turunkan compileSdk saja tidak cukup.
  - **Opsi B percobaan 2 (SDK 36 + library diturunkan) SUKSES:** `gradle/libs.versions.toml` — Compose BOM 2026.09.00→2026.06.01, core-ktx 1.19.1→1.18.0, activity-compose 1.13.0→1.12.4, lifecycle 2.11.0→2.10.0, navigation 2.10.2→2.9.8 (set SDK-36 yang sudah terbukti); AGP 9.4.1 + Kotlin 2.5.0-Beta1 + Gradle 9.6 tetap. Commit `c027179` di main. Run release **48065137704 SUKSES** + run build **48065128742 SUKSES**.
  - **APK FASE 1 TERVERIFIKASI:** GitHub Release tag `v1.0.3-seedtest` — https://github.com/seed949/opencut/releases/download/v1.0.3-seedtest/app-release.apk — 1.644.403 byte, file SHA-256 `9de6f12f2651abb7f7ca9facf3c3554d9efbecc4da258fb9a646a1effadcb786`. Package `com.zaitxcode.opencut`, versionName `1.0.3`, versionCode `4`. Fingerprint penanda tangan SHA-256 **cocok dengan keystore fork: `B9:7D:B7:6C:31:0D:55:BA:CD:4E:F2:86:99:50:C7:D7:D6:E1:86:E2:2F:EB:17:CC:72:B7:7F:29:7A:45:A3:09`** (subjek CN=Seed9496, OU=OpenCut).
  - Salinan lokal keystore + script pembuatnya sudah di-shred (8 Des 20:05 WIB); satu-satunya salinan keystore kini di GitHub Secrets repo `seed949/opencut`. Salinan APK terverifikasi ada di `~/workspace/opencut-build/app-release-v103-seedtest.apk`.
  - Catatan verifikasi: APK hanya ditandatangani skema v2/v3 (tanpa v1/JAR) — `keytool -printcert -jarfile` tidak bisa dipakai; fingerprint dibaca dengan parse APK Signing Block v2 (script `/tmp/verify_apk.py`, catatan: field pertama signed_data punya prefix panjang tambahan — sertifikat DER ditemukan lewat pencarian `30 82` dan panjang dari header DER).

## Identitas aplikasi (asli, tanpa perubahan)

- Package / applicationId: `com.zaitxcode.opencut`
- versionName: `1.0.3`, versionCode: `4`
- minSdk/targetSdk/compileSdk: lihat `gradle/libs.versions.toml` (README: platform 37)
- Upstream release 1.0.3 APK: 1,58 MB, SHA-256
  `8360db497afb9c8b98ea1769cc968a82ddd461d692dc2d1afcb0a93b2812444c`
  (kunci upstream `FE:39:7D:E1:CF:4D:CF:B8:5B:97:A7:F7:7A:11:86:74:75:E8:BE:49:72:8B:04:B4:13:30:61:51:3E:97:17:B3` — BUKAN kunci fork ini)

## Cara build (dari README + .github/workflows/build.yml)

- Syarat: JDK 21+, Android SDK platform 37 + build-tools 37.0.0, Gradle 9.6 (wrapper ada).
- Debug: `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- Tes unit: `./gradlew :app:testDebugUnitTest` (22 tes).
- Release: `./gradlew :app:assembleRelease` (R8 shrink, hasil ~1,45 MB).
- Signing release dibaca dari `keystore.properties` di root repo (git-ignored):
  `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Tanpa file itu, release
  build tidak ditandatangani.
- **Workflow CI upstream (`.github/workflows/build.yml`) HANYA build debug + tes unit.**
  Belum ada job release. Untuk APK release bertanda tangan di CI, perlu tambah job
  release yang: decode keystore dari GitHub Secret → tulis `keystore.properties` →
  `./gradlew :app:assembleRelease` → upload artifact / buat GitHub Release.

## Rencana keystore permanen fork ini (SELESAI 8 Des 2026 19:23 WIB)

- Keystore BARU khusus app ini dibuat (bukan keystore Video Jernih / Dorry Editor /
  Muse Multi HP). CN=Seed9496, SATU password sama untuk store dan key.
- Sudah tersimpan HANYA di GitHub Secrets repo `seed949/opencut`:
  `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
  `ANDROID_KEY_PASSWORD`. Tidak pernah di-commit ke repo, password tidak ditulis
  di file/chat. Fingerprint SHA-256: `B9:7D:B7:6C:31:0D:55:BA:CD:4E:F2:86:99:50:C7:D7:D6:E1:86:E2:2F:EB:17:CC:72:B7:7F:29:7A:45:A3:09`.
- Salinan lokal di `~/workspace/opencut-build/opencut-release.jks` — shred setelah
  build release bertanda tangan pertama sukses.
- Tag release: `v1.0.3-seedtest` (APK asli, tanpa perubahan
  fitur/UI/nama/package) — sudah dibuat, menunjuk commit `d88cc21`.

## Yang sudah diverifikasi vs belum

- Sudah: fork ada di `seed949/opencut`; clone lengkap; README + workflow + versi dibaca.
- Belum: keystore dibuat; Secrets diisi; job release ditambah; build CI sukses;
  fingerprint SHA-256 kunci fork; link download GitHub Release; tes install di HP Seed.

## FASE 2 — fitur ala CapCut (Seed: "Gas semua", 8 Des 2026 19:16 WIB)

**Status: DIMULAI 8 Des 2026 ~20:05 WIB.** Rencana implementasi (dicatat sebelum coding):

1. Template sekali ketuk: "Drama 60 detik" (9:16, 6 slot @10 dtk + subtitle drama otomatis) dan "Jedag-jedug" (8 slot potongan cepat). Tool TEMPLATE baru di dock; `EditorStore.applyTemplate()` mengganti isi proyek (satu undo entry — bisa di-undo). Slot = segmen IMAGE placeholder (`path=""`, kategori `template-slot`, render abu-abu gelap). Ganti slot: pilih segmen slot di timeline → panel Template → "Ganti dengan Video/Foto" → `EditorStore.replaceSlotMaterial()` (menyalin speedSpec slot, durasi = min(media, slot); gambar selalu penuhi slot). Subtitle: TEXT material `textStyle="drama"` (putih tebal + outline hitam, posisi bawah) + animasi fade. Edit teks subtitle: panel Text bisa ubah teks segmen teks yang dipilih (`updateText`).
2. Auto caption offline dari deteksi jeda suara: `core/audio/AudioAnalysis.kt` — decode range (MediaExtractor+MediaCodec, maks 180 dtk), RMS per jendela 20 ms, ambang 0.02, jeda pisah 400 ms, min ucapan 250 ms. Satu segmen TEXT per segmen ucapan, isi "[isi teks N]", gaya drama. Panel Audio → "Buat caption otomatis". TULIS JUJUR di UI: ini BUKAN transkripsi kata-per-kata, teks diisi sendiri.
3. Animasi teks: Fade, Geser dari bawah, Pop, Ketik per huruf. Disimpan di `Material.animation` (AnimationSpec; sudah ada di model tapi belum dipakai render). Fade/slide/pop diterapkan di `PreviewRenderer.buildState` sebagai modifikasi clip (alpha/posisi/skala) — otomatis ikut ter-export karena export memakai buildState yang sama. Ketik: `RenderLayer.typewriterChars`, bitmap di-render ulang per jumlah huruf; cache tekstur memakai kunci `segmentId:chars` (preview + export).
4. Teks/overlay bisa di-drag langsung di preview: pointer drag di PreviewPane → mapping sentuh ke koordinat kanvas (letterbox, y dibalik) → `EditorStore.updateClipTransient` (tanpa undo per gerakan) + `commitTransient` sekali saat lepas (satu undo entry). Hanya untuk layer TEXT/STICKER yang dipilih.
5. Undo/Redo terlihat: SUDAH ADA di base app (tombol Undo/Redo di top bar EditorScreen, `canUndo`/`canRedo`) — tidak perlu kode, tinggal verifikasi.
6. Preset speed (Normal 1x, Lambat 0,5x, Cepat 2x, Ramp Lambat→Cepat, Ramp Cepat→Lambat) + kotak transisi antar klip di timeline. Ramp: `Material.speedSpec` (sudah ada di model tapi belum dipakai render) — `RenderLayer.sourceTimeUs()` memetakan waktu timeline → waktu source lewat integral trapesium kurva; dipakai preview + export. `setSpeed` uniform menghapus speedSpec. Kotak transisi: digambar di TimelineView di batas antar segmen video (putih penuh kalau transisi sudah dipasang, outline kalau belum); ketuk → pilih segmen + buka panel Transition.
7. Waveform audio di timeline: `AudioAnalysis.waveformPeaks()` (decode range, maks 180 dtk, 240 bucket) → cache `Map<materialId, List<Float>>` di ViewModel (dihitung malas di background) → digambar sebagai bar di dalam klip AUDIO (dan VIDEO yang punya audio) di TimelineView.
8. Bahasa Indonesia: `AppLanguage.INDONESIAN("id")` + `res/values-id/strings.xml` (terjemahan penuh) + chip di AccountScreen. Kunci string baru yang belum ada di values-ar jatuh kembali ke bahasa Inggris (fallback bawaan Android) — bisa diterima.

Keputusan scoping (dicatat jujur): Transisi baru di luar cross-fade TIDAK ditambahkan (renderer hanya punya cross-fade; kotak transisi adalah affordance UI untuk memakai transisi yang ada). Template Jedag-jedug membawa speedSpec ramp-up di semua slot; saat slot diganti video, ramp ikut tersalin ke video baru (durasi target = durasi source/1,25, dibatasi durasi slot). Auto caption TIDAK mentranskripsi kata — hanya deteksi jeda suara + placeholder "[isi teks N]" yang diisi sendiri; ini ditulis jujur di UI panel Audio dan di catatan rilis.

Aturan Fase 2: keystore yang sama, versionName `1.1.0-seed`, GitHub Release baru; fitur yang mentok dilewati dan dicatat alasannya, jangan korbankan keseluruhan build.

### Kemajuan Fase 2

- 8 Des ~20:05 WIB: rencana ditulis; mulai implementasi.
- 8 Des ~20:30 WIB: **FASE 2 SELESAI + RILIS.** Semua 8 fitur masuk (lihat daftar di bawah), tidak ada yang dilewati. Commit lokal `4e2feb1` (implementasi) + `0927e25` (perbaikan test); remote main `4550f8d8` + `18df43f6` — SHA commit berbeda karena commit dibuat via Git Data API (author/committer API), tapi **tree identik** (`095eb313…` dan `7a0b0bc4…` terverifikasi sama di lokal dan remote). Push via script `/tmp/push_opencut.py` (Git Data API: blob → tree → commit → update ref); `git push` HTTPS tetap tidak bisa (tanpa kredensial).
- Build `build.yml` run **48068868975 GAGAL** (1x): compile test — `TemplateTest.kt:115` nullable `String?` ke `find(String)` + ekspektasi ramp salah (4.375.000, benar 3.500.000). Diperbaiki commit `0927e25`, push ulang.
- Build `build.yml` run **48069613976 SUKSES** (unit test 33 test incl. 11 baru + debug APK).
- Release `release.yml` run **48070425742 SUKSES**. Tag `v1.0.3-seedtest` tetap menunjuk Fase 1 (`c027179`); tag baru **`v1.1.0-seed`** → `18df43f6`.
- **APK Fase 2 terverifikasi:** https://github.com/seed949/opencut/releases/download/v1.1.0-seed/app-release.apk — 1.678.499 byte, file SHA-256 `46573ed4b8122ecfaa19c4c4a157128b419c656f1ca6cbc91aa6c8e5233cee81`, package `com.zaitxcode.opencut`, versionName `1.1.0-seed` (terbaca dari string pool AndroidManifest.xml), versionCode `5` (dari build.gradle.kts), fingerprint penanda tangan **B9:7D:B7:6C:31:0D:55:BA:CD:4E:F2:86:99:50:C7:D7:D6:E1:86:E2:2F:EB:17:CC:72:B7:7F:29:7A:45:A3:09** — **COCOK** dengan keystore (subjek CN=Seed9496, OU=OpenCut, O=Seed9496, L=Banyumas, ST=Jawa Tengah, C=ID, berlaku sampai 25 Apr 2054). Salinan lokal: `~/workspace/opencut-build/app-release-v110-seed.apk`. Keystore lokal sudah tidak ada (di-shred saat Fase 1); satu-satunya salinan tetap di GitHub Secrets.
- **PERINGATAN VERIFIKASI:** script lama `/tmp/verify_apk.py` (parse struktur v2) MEMBERI HASH SALAH untuk APK ini (3D:9B… untuk Fase 1, A6:9A… untuk Fase 2) — jangan pakai lagi. Verifikasi benar memakai scan DER `30 82` di blok v2: script baru `/tmp/verify_apk2.py` (sertifikat asli di offset 68, panjang 901 byte, hash B9:7D… cocok di kedua APK).
- **Fitur Fase 2 yang masuk (8/8):**
  1. Template sekali ketuk — Drama 60 detik (6 slot @10 dtk + subtitle drama) + Jedag-jedug (8 slot 1–3 dtk + ramp-up tiap slot); ganti slot via picker; satu undo entry per template.
  2. Auto caption offline — deteksi jeda suara (RMS 20 ms, ambang 0,02, jeda 400 ms); placeholder "[isi teks N]", gaya drama; UI menulis jujur BUKAN transkripsi.
  3. Animasi teks — Fade, Geser dari bawah, Pop, Ketik per huruf; terlihat di preview + ikut ter-export (buildState dipakai preview dan export).
  4. Drag teks/sticker di preview — mapping sentuh→kanvas (Y ke bawah), transient tanpa undo per gerakan, commit sekali saat lepas.
  5. Undo/Redo terlihat — SUDAH ADA di base app (top bar), diverifikasi ada, tidak perlu kode baru.
  6. Preset speed (Normal 1x, Lambat 0,5x, Cepat 2x, Ramp Lambat→Cepat, Ramp Cepat→Lambat) + kotak transisi antar klip di timeline (putih penuh = transisi terpasang, outline = belum; ketuk → buka panel Transition). Ramp via integral trapesium; target = source/1,25.
  7. Waveform audio di timeline — decode offline maks 180 dtk, 240 bucket, cache per material.
  8. Bahasa Indonesia — `AppLanguage.INDONESIAN("id")` + `values-id/strings.xml` lengkap + chip di layar Akun. Kunci baru di values-ar tidak ditambah (fallback Inggris).
- **Yang belum dites di HP Seed:** SEMUA fitur Fase 2 (template, caption, animasi, drag, ramp, transisi, waveform, bahasa Indonesia) + APK Fase 1. Butuh tes: install menimpa Fase 1 (keystore sama → harus bisa tanpa uninstall), buka Template → pakai Drama 60 detik → ganti slot dengan video, cek subtitle drama + animasi, cek auto caption di klip bersuara, cek drag teks, cek ramp, cek waveform, ganti bahasa ke Indonesia, ekspor satu video dan cek animasi/ramp ikut ter-export.

Fitur yang diminta (semuanya, di repo fork `seed949/opencut`):
1. Template sekali ketuk: "Drama 60 detik" (9:16, 6 slot @10 detik + subtitle drama
   otomatis gaya bold putih outline hitam bawah tengah) dan "Jedag-jedug" (8 slot
   potongan cepat + speed ramp).
2. Auto caption offline dari deteksi jeda suara (ffmpeg silencedetect atau setara):
   satu caption per segmen suara, teks placeholder "[isi teks N]" yang diisi Seed
   sendiri. TULIS JUJUR di UI dan catatan rilis bahwa ini BUKAN transkripsi
   kata-per-kata.
3. Animasi teks: Fade, Geser dari bawah, Pop, Ketik per huruf — terlihat di preview
   dan ikut ter-export.
4. Teks/overlay bisa di-drag langsung di preview untuk ganti posisi.
5. Tombol Undo/Redo yang kelihatan di toolbar editor.
6. Preset speed (Normal 1x, Lambat 0.5x, Cepat 2x, Ramp) dan kotak transisi antar
   klip yang gampang dipakai (cross fade sudah ada — tambah pilihan transisi bila
   mudah).
7. Waveform audio di timeline (decode offline) bila memungkinkan tanpa merusak build.
8. Bahasa Indonesia sebagai pilihan bahasa UI (OpenCut baru Inggris + Arab; Seed
   tidak bisa bahasa Inggris).

Aturan Fase 2: satu branch/fitur yang sama di fork; build release bertanda tangan
dengan keystore yang sama dari Fase 1; naikkan versionName (mis. `1.1.0-seed`);
buat GitHub Release baru dengan APK. Kalau satu fitur mentok/berisiko merusak
build, JANGAN korbankan keseluruhan — lewati fitur itu, catat alasannya di sini,
dan lanjutkan fitur lain. Verifikasi tiap fitur dengan build yang sukses.

---

## FASE 3 — tampilan ala CapCut (Seed: "Gas, ubah tampilannya", 8 Des 2026 20:53 WIB)

**Tujuan:** bikin tampilan editor mirip CapCut — layout dan pola interaksi umum
saja (3 zona, filmstrip, toolbar bawah, tema gelap). TIDAK memakai logo, nama,
atau aset proprietary CapCut/ByteDance; merek dan identitas fork (OpenCut)
tetap dipertahankan. Riset tampilan dari `~/workspace/dorry-editor-fix/riset-capcut-youtube-20261208.md`
(deskripsi/ringkasan tertulis video YouTube, BUKAN decompile, BUKAN tontonan
langsung atas gambar bergerak).

**Status: DIMULAI 8 Des 2026 ~20:55 WIB.**

### Perubahan UI yang masuk

1. **Layout 3 zona (EditorScreen.kt):** urutan sekarang — Top bar → Preview
   BESAR → Transport row → Timeline filmstrip → Panel tool (kalau aktif) →
   Dock di paling bawah. Dulu dock ada di atas timeline dengan 2 baris tool.
2. **Timeline filmstrip (TimelineView.kt + core/media/Thumbnails.kt baru):**
   klip VIDEO/IMAGE menampilkan frame-nya sendiri yang di-tile sepanjang klip
   (MediaMetadataRetriever, 6 frame per segmen, maks 160 px, cache per segmen
   di ViewModel, dihitung malas di background seperti waveform). Tint warna
   tipis (alpha 0,25) di atas frame supaya jenis klip tetap kebaca; kalau
   thumbnail gagal/belum ada, jatuh kembali ke blok warna polos. Waveform,
   kotak transisi, dan border klip terpilih tetap seperti semula.
3. **Dock satu baris (DockBar.kt):** 13 tool dalam satu LazyRow horizontal
   yang bisa di-scroll (ikon + label, lebar 62 dp per tombol), bukan grid 2
   baris lagi. Tool yang aktif tetap ditandai warna aksen.
4. **Transport row (EditorScreen.kt):** tombol play/pause + waktu
   `saat ini / total` + rasio kanvas di bawah preview. Tombol play yang dulu
   melayang di atas preview DIHAPUS supaya video tidak ketutup.
5. **Tombol Export pill (EditorScreen.kt):** tombol Export di kanan atas
   sekarang pill berisi warna aksen + teks putih tebal, bukan lagi teks biasa.
6. **Tema gelap (Theme.kt):** background hitam pekat (#000000), surface
   #1B1B1E, surfaceVariant #2E2E33, onSurfaceVariant lebih terang; aksen biru
   fork (#3A7AFE) dipertahankan.
7. **Panel jadi bottom sheet (Panels.kt):** sudut atas membulat 16 dp +
   gagang kecil (handle) di tengah atas panel, seperti sheet CapCut.
8. **Yang TIDAK diubah:** semua fitur fungsional Fase 2 (template, auto
   caption, animasi teks, drag teks di preview, speed ramp, kotak transisi,
   waveform, bahasa Indonesia), package `com.zaitxcode.opencut`, dan merek
   OpenCut. Tidak ada tool kontekstual yang hilang-timbul (toolbar tetap
   menampilkan semua tool seperti sebelumnya, hanya bentuknya berubah).

### Build & rilis

- Commit lokal `8a2464e` (9 file), push via Git Data API script
  `/tmp/push_opencut_v120.py` → remote main `3204149f05a3118a4c7cfc3db476fb0d41fd6845`.
- versionName `1.2.0-seed`, versionCode `6` (app/build.gradle.kts).
- Tag `v1.2.0-seed` → commit di atas (memicu release.yml).
- Keystore SAMA dengan Fase 1/2 (GitHub Secrets, fingerprint
  `B9:7D:B7:6C:31:0D:55:BA:CD:4E:F2:86:99:50:C7:D7:D6:E1:86:E2:2F:EB:17:CC:72:B7:7F:29:7A:45:A3:09`).
  Tidak ada keystore baru.
