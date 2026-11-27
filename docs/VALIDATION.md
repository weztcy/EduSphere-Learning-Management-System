# Hasil verifikasi — 9 November 2026

## Otomatis

- **18 integration tests lulus**, 0 failures, 0 errors, 0 skipped. JDK 21 dalam container Maven, PostgreSQL 17 nyata, migrasi Flyway V1–V4.
- Frontend `vue-tsc --noEmit` dan Vite production build berhasil. Dependency frontend terpasang dengan lockfile.
- Docker Compose berhasil membangun dan menjalankan frontend Nginx, backend Spring Boot, PostgreSQL dan Mailpit. API health mengembalikan UP.
- **51 permintaan HTTP deployment berhasil** melalui Nginx, termasuk login/logout tiga peran, dashboard, katalog, materi, progres/nilai, peserta/analitik, penilaian, notifikasi, sertifikat dan API administrasi. Hasil detail di `validation/deployment-smoke.json`.
- Script `scripts/test.ps1` dijalankan langsung dan berhasil; bukan hanya perintah Maven ad hoc.
- Script backup menghasilkan `database.dump` custom PostgreSQL dan arsip file lokal. Restore ke lingkungan pemulihan terpisah belum dijalankan.

## Skenario integrasi yang dicakup

1. Email duplikat ditolak dan peserta tidak dapat menaikkan peran sendiri.
2. Enrollment wajib dan kursus draft tidak terlihat publik.
3. Kepemilikan kursus dan review admin diberlakukan.
4. Pengajar dapat menerbitkan ketika kebijakan review dinonaktifkan.
5. Enrollment dan penerbitan sertifikat idempoten; syarat kelulusan, PDF, kepemilikan dan revokasi diverifikasi.
6. Materi berurutan terkunci di backend; arsip tidak merusak snapshot/progres.
7. Attempt/timer/submit idempoten; jawaban terlambat tidak mengganti autosave.
8. Nilai belum dipublikasikan tersembunyi juga dari gradebook.
9. Jawaban subjektif menunggu penilaian manual.
10. Tenggat, Late, versi revisi, penalti dan audit nilai tugas.
11. Kursus berbayar tidak mengaktifkan enrollment tanpa gateway.
12. Akun diblokir kehilangan sesi aktif dan tidak dapat login.
13. Reset password satu kali, expiry dan pencabutan sesi.
14. Upload palsu ditolak, file privat dibatasi, file telah digunakan dilindungi dari penghapusan.
15. Diskusi memvalidasi enrollment/penulis, lock dan moderasi.
16. CSRF guard dan validasi bobot publikasi.
17. Hak laporan admin dan ekspor CSV.
18. Registrasi, role server, verifikasi, login dan logout melalui endpoint nyata.

## Pemeriksaan browser

- Login peserta menghasilkan dashboard dengan data PostgreSQL.
- Ruang belajar kursus demo dibuka, materi diselesaikan: progres 25% → 50% → 75%.
- Kuis demo dikerjakan melalui UI; hasil 100/100, progres100%, sertifikat terbit otomatis.
- Halaman sertifikat menunjukkan kode, penerima dan kursus. Halaman verifikasi menyatakan sertifikat Valid.
- Dashboard pengajar dan editor kurikulum menampilkan modul/pelajaran dari backend; analitik peserta tersedia.
- Panel administrator menampilkan pengguna tiga peran dan laporan enrollment aktif/selesai.
- Tampilan mobile diuji pada viewport390×844; dokumen tidak memiliki overflow horizontal dan navigasi dapat dibuka.
- Override viewport dikembalikan ke ukuran browser semula setelah pemeriksaan.

Tangkapan layar berada di `screenshots/`. Semua akun, kursus dan sertifikat pada bukti ini adalah data demo lokal. Pemeriksaan ini tidak setara dengan audit keamanan independen atau uji beban produksi. Status integrasi yang belum tersedia dijelaskan pada `IMPLEMENTATION.md`.
