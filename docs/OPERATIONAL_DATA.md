# Data operasional sintetis EduSphere

Pengisian 23 November 2026 menambahkan 66.347 baris ke PostgreSQL lokal. Cadangan sebelum pengisian berada di `backups/20261123-103810/`. Pemeriksaan hash baris setelah impor pertama mengonfirmasi bahwa 69 baris awal tetap identik. Impor tambahan juga mempertahankan seluruh baris yang telah ada saat itu. [EduSphere](http://localhost:5173)

| Data | Jumlah baris ditambahkan |
|---|---:|
| Akun | 639 |
| Kategori | 9 |
| Kursus | 62 |
| Relasi prasyarat | 2 |
| Modul dan pelajaran | 496 |
| Evaluasi dan tugas | 192 |
| Pendaftaran | 3.085 |
| Snapshot aktivitas wajib dan opsional | 26.929 |
| Penyelesaian materi | 11.263 |
| Percobaan kuis dan ujian | 4.313 |
| Pengumpulan tugas | 1.598 |
| Versi pengumpulan sebelumnya | 378 |
| Sertifikat | 948 |
| Berkas | 1.521 |
| Utas dan balasan diskusi | 892 |
| Laporan moderasi | 58 |
| Notifikasi | 6.355 |
| Riwayat pengingat tenggat | 125 |
| Catatan audit | 7.482 |

Katalog memuat 59 kursus terbit dari total 68 kursus. Studi kasus mencakup ritel, logistik, layanan, keuangan, pengembangan produk, dan pekerjaan kantor. Aktivitas mencakup prasyarat, materi wajib dan opsional, unduhan, video, percobaan ulang, evaluasi manual, tugas terlambat dengan penalti, revisi, serta sertifikat valid dan dibatalkan.

Enam kursus bawaan mendapat latihan opsional berbobot nol, 209 pendaftaran tambahan, serta kegiatan diskusi dan penilaian. Pendaftaran yang sudah ada memakai snapshot kurikulum awal sesuai aturan aplikasi. Gateway pembayaran tetap nonaktif. Formulir baru menunggu masukan pengguna, sedangkan sesi dan token dibuat melalui alur autentikasi.

## Akses dan verifikasi

Kredensial untuk ketiga akun pemeriksaan tersedia di `data/operational-accounts.json`, yang diabaikan Git. Peserta dan pengajar dapat membuka **Excel untuk Rekonsiliasi Stok** untuk melihat materi, nilai, diskusi, dan statistik. Akun demo awal tetap bisa digunakan.

- PostgreSQL memvalidasi prasyarat, snapshot kurikulum, waktu aktivitas, jawaban objektif, bobot nilai, tugas, dan sertifikat sebelum commit.
- Playwright menguji halaman publik, lima tab belajar, tujuh tab pengajar, sembilan tab admin, serta katalog seluler. Hasil aktual tersedia di `data/operational-verification/hasil.json`.
- Statistik peserta dicocokkan dengan PostgreSQL. Laporan difilter menurut kursus, kategori, status, peserta, dan tanggal. Jumlah baris CSV diperiksa.
- Metadata seluruh berkas dicocokkan dengan ukuran berkas pada volume penyimpanan. Pratinjau PDF dan unduhan sertifikat diperiksa.
- `scripts/test.ps1` menjalankan 18 tes integrasi pada database terpisah. Build Vue berhasil.

Tab **Peserta** memakai statistik dari API analitik. Daftar pilihan kursus di laporan admin dan formulir prasyarat membaca seluruh halaman. Daftar sertifikat admin memakai komponen pagination yang sudah ada. Umpan balik tugas yang dikembalikan terlihat oleh peserta saat menyiapkan revisi.

## Jalankan ulang di instalasi lokal

Jalankan dari root proyek. Impor yang sudah tercatat langsung selesai tanpa menambahkan duplikat.

```powershell
docker compose up -d --build
python -m pip install bcrypt pillow reportlab imageio-ffmpeg playwright pymupdf
python -m playwright install chromium
./scripts/backup.ps1
python -B scripts/seed_operational.py --apply
python -B scripts/seed_starter_activity.py
python -B scripts/verify_operational.py
```

Pemeriksaan browser memakai instalasi awal yang enam kursus bawaannya masih tersedia. Pemeriksaan relasi dasar bisa dijalankan sendiri melalui `seed_operational.py --check-sql <path>` dan `psql -v ON_ERROR_STOP=1 -f <path>` dalam satu sesi database.
