# Status implementasi terhadap PRD

Dokumen sumber telah dibaca menyeluruh: ringkasan/tujuan, ruang lingkup, seluruh domain fungsional 6.1–6.16, alur, aturan lintas modul, kebutuhan nonfungsional, teknologi, entitas, tahapan MVP, penerimaan, skenario uji, dan keputusan terbuka. Instruksi di dalam dokumen diperlakukan sebagai referensi kebutuhan produk, bukan otorisasi tindakan eksternal.

## Tahap 1 — Fondasi pembelajaran

| Domain / ID PRD | Implementasi |
|---|---|
| AUTH-01–11 | Registrasi peserta, email unik, login/logout, BCrypt, token reset satu kali 30 menit, token verifikasi 24 jam, rate limit 20 permintaan auth/menit/IP, profil, admin peran/status, tanggal akun/aktivitas login. Verifikasi wajib dapat diaktifkan lewat environment. |
| CAT-01–10 | Katalog Published, detail, pencarian judul/ringkasan, kategori, urutan terbaru/relevansi judul, pagination, status lengkap, kategori CRUD/arsip, harga. Enrollment berbayar diblokir selama gateway belum dikonfigurasi. |
| CRS-01–11 | Draft, metadata, thumbnail, harga, prasyarat, penyimpanan perubahan, review/reject/publish/archive, peserta, pemeriksaan kepemilikan, jejak audit. |
| CUR-01–12 | Modul/pelajaran, urutan dengan tombol atas/bawah, teks/video/dokumen/presentasi/tautan, wajib/opsional, urutan terkunci, sebelumnya/berikutnya. Aktivitas evaluasi terpisah pada tab kursus. |
| FILE-01–07 | Upload dengan progress, batas ukuran, ekstensi + MIME/signature Tika, validasi struktur Office, nama dinormalisasi, ID acak, file privat dengan session/permission, unduhan terkontrol, hapus file tidak direferensikan. Ganti file melalui upload lalu edit referensi materi. |
| ENR-01–07 | Gratis, satu enrollment user/kursus, status, daftar sendiri, admin suspend/activate/cancel. Snapshot aktivitas menjaga retensi riwayat. |
| LEARN-01–10 | Ruang belajar, materi, progres wajib, lanjut dari pelajaran terakhir yang diselesaikan, waktu selesai, progres peserta untuk pengajar. Last-access pasif belum dicatat; posisi terakhir diambil saat menandai selesai. |
| ASM-01–15 | Kuis/ujian, jadwal, timer server, attempt terbatas, pilihan tunggal/jamak/boolean, jawaban singkat manual, bobot, acak soal/opsi, autosave, expiry scheduler 15 detik, submit idempoten, publikasi nilai/pembahasan terkontrol, riwayat. Jawaban singkat tersimpan saat blur/change; tidak setiap keystroke. |
| TASK-01–11 | Instruksi/lampiran, tenggat, format teks/file/keduanya, batas/ekstensi, submit/revisi, versi pengumpulan, late/reject, penalti, review dan nilai/feedback pengajar, returned-for-revision. |
| GRADE-01–07 | Nilai tersimpan, gradebook, hasil terbaik kuis, bobot total 100% pada publikasi, nilai akhir hanya saat lengkap, ambang lulus, koreksi wajib alasan dan audit. |
| DISC-01–09 | Topik/balasan, identitas penulis server, edit sendiri, pin/lock/hide, laporan, retensi konten moderasi, notifikasi balasan penulis topik. Penghapusan sendiri memakai alur edit; tidak ada tombol hapus permanen kiriman. |
| CERT-01–08 | Satu sertifikat/enrollment, syarat wajib + kelulusan, snapshot nama/kursus/pengajar/tanggal, PDF, kode unik dan verifikasi publik, pencabutan dengan alasan/audit. |
| DASH-01–04 | Dashboard sesuai peran, kursus/progres, agenda tenggat, sertifikat, kursus pengajar, peserta dan pekerjaan penilaian, ringkasan operasional admin. |

## Tahap 2 — Operasional

| Domain | Status |
|---|---|
| NOTIF-01–08 | In-app notification center, enrollment, tugas dinilai/dikembalikan, balasan topik, sertifikat, reminder tugas/ujian dalam 24 jam (scheduler per menit, deduplikasi), tanda baca dan tautan. Email digunakan untuk reset/verifikasi, belum semua kejadian operasional. |
| RPT-01–04 | Admin laporan enrollment dengan periode/kursus/kategori/status/peserta, pagination, CSV maksimal 5.000 baris; analitik pengajar per kursus, completion rate, rata-rata nilai evaluasi, CSV peserta milik sendiri. |
| AUD/MOD | Perubahan peran/status, kursus/materi/evaluasi, nilai, enrollment, sertifikat, moderasi, pengaturan dicatat; pencarian aktor/tindakan/periode, laporan konten. |
| PAY-01–09 | **Belum diaktifkan.** PRD mewajibkan pemilihan penyedia sebelum integrasi. API riwayat menyatakan `enabled:false`; kursus berbayar tidak menghasilkan enrollment. Checkout, webhook, rekonsiliasi dan refund belum dibuat karena kontrak provider belum ada. |

## Tahap 3 / integrasi lanjutan

Prasyarat kursus (termasuk pencegahan siklus), revisi tugas, dan pelaporan/moderasi dasar tersedia. Jalur belajar visual, live video hosting/transcoding, kalender/konferensi video, gamifikasi, rekomendasi, LTI/SCORM, SSO dan aplikasi native belum diimplementasikan; sebagian besar secara eksplisit di luar ruang lingkup awal PRD. Tidak ada klaim semua integrasi produksi sudah selesai.

## Keputusan operasional

- Local storage via Docker volume; bukan object storage. Backup database dan file harus berpasangan.
- Review admin default aktif; satu akun satu peran utama.
- Akses materi setelah Completed tetap diizinkan; status Suspended/Cancelled ditolak.
- Data yang berelasi diarsipkan, bukan dipurge. Retensi otomatis belum dijadwalkan karena lama retensi belum ditetapkan.
- Nilai dan aktivitas evaluasi tidak diedit di tempat setelah digunakan. Untuk revisi definisi, arsipkan dan buat aktivitas baru, berlaku pada enrollment berikutnya. Attempt memiliki snapshot soal dan opsi.
- Sertifikat menggunakan template internal. Nama berkarakter di luar font Latin standar memiliki keterbatasan rendering PDF; detail verifikasi tetap menyimpan nama asli.
- Tidak ada antivirus/quarantine, antivirus file harus ditambahkan sebelum menerima unggahan dari publik dalam skala produksi. Tipe yang tidak diizinkan ditolak, zip tidak dieksekusi atau diekstrak untuk penyajian.
- Belum diuji untuk skala besar/multi-instance. Rate limit lokal memori perlu diganti shared store jika backend direplikasi.
- Pengujian otomatis berjalan pada PostgreSQL nyata. Uji beban, audit keamanan independen, dan pemulihan bencana penuh merupakan pekerjaan operasional terpisah.

## Langkah implementasi pembayaran berikutnya

Pilih gateway, tetapkan mata uang/biaya/refund, buat tabel transaksi dengan snapshot nominal dan ID event unik, gunakan signature provider serta idempotency key, baru aktifkan checkout. Enrollment hanya diaktifkan dalam transaksi database setelah callback tepercaya diverifikasi. Redirect browser tidak pernah menjadi bukti pembayaran.
