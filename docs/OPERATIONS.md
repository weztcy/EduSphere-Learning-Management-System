# Operasi dan pemulihan

## Konfigurasi

`compose.yaml` menyediakan PostgreSQL 17, backend Java 21, frontend Nginx dan Mailpit. Volume `postgres_data` menyimpan database, `file_data` menyimpan file privat. Semua waktu disimpan sebagai ISO-8601 UTC; browser menampilkan waktu lokal pengguna. `APP_URL` harus sama persis dengan origin frontend (tanpa slash akhir).

Environment backend: `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `APP_URL`, `SECURE_COOKIE`, `STORAGE_PATH`, `DEMO_ENABLED`, `DEMO_PASSWORD`, `EMAIL_VERIFICATION`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_TLS`, `MAIL_FROM`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`. Nilai selain yang di-pass melalui Compose dapat ditambahkan pada blok `backend.environment` untuk konfigurasi deployment Anda.

Kata sandi demo dalam `.env.example` hanya untuk development. `.env` diabaikan Git. Tidak ada secret pembayaran di source.

## Backup

Jalankan `./scripts/backup.ps1` dari PowerShell. Script membuat folder `backups/yyyyMMdd-HHmmss/` berisi `database.dump` (custom-format PostgreSQL) dan `files.tar.gz`. Hindari transaksi/unggahan saat backup untuk snapshot lintas volume yang konsisten; untuk operasi besar gunakan snapshot storage dan prosedur maintenance. Database backup menyimpan hash kata sandi, email, serta data pengguna: simpan dengan akses terbatas dan enkripsi media backup.

## Restore ke instalasi pemulihan

Lakukan pada lingkungan pemulihan terpisah terlebih dahulu. Contoh di bawah sengaja tidak menggunakan `--clean` agar tidak menimpa database berisi data. Jangan menjalankannya terhadap layanan aktif tanpa rencana pemulihan.

1. Siapkan Compose dengan project name terpisah, volume kosong, dan port berbeda.
2. Mulai `db`. Salin `database.dump` ke container db menggunakan `docker compose cp`.
3. Restore ke database kosong: `docker compose exec -T db pg_restore -U edusphere -d edusphere --no-owner /tmp/database.dump`.
4. Jalankan backend, kemudian salin `files.tar.gz` ke container backend. Hentikan akses frontend selama pemulihan file. Ekstrak arsip backup yang Anda buat sendiri ke `/app/data` menggunakan user app. Pastikan direktori `files` dimiliki user app.
5. Jalankan semua layanan, periksa `/api/health`, login, buka sebuah materi privat, bandingkan jumlah enrollment/sertifikat, dan verifikasi satu kode sertifikat.

Migrasi Flyway otomatis dijalankan pada startup. Jangan mengubah SQL migrasi yang sudah diterapkan; buat V4 dan seterusnya untuk perubahan schema berikutnya.

## Diagnosis

```powershell
docker compose ps
docker compose logs --tail=100 backend
docker compose logs --tail=100 frontend
docker compose exec -T db psql -U edusphere -d edusphere -c "SELECT installed_rank, version, success FROM flyway_schema_history"
```

Jika signup/reset gagal, pastikan service `mail` tersedia. Untuk SMTP nyata, isi environment SMTP dan gunakan TLS/auth yang sesuai provider. Mailpit lokal tersedia pada localhost:18025 dan tidak mengirim email keluar.

Jika mutasi menghasilkan 403 asal permintaan, pastikan `APP_URL` sesuai URL browser, dan custom client mengirim `X-EduSphere: 1`. Jika sesi hilang setelah admin mengubah peran/status atau reset password, hal itu memang disengaja: semua sesi akun dibatalkan.

Timer backend menutup attempt kedaluwarsa dalam maksimum sekitar 15 detik, atau langsung saat peserta melakukan request simpan/submit. Jawaban yang tiba setelah expiry tidak menggantikan jawaban tersimpan terakhir. Scheduler deadline berjalan per menit.

## Sebelum produksi

Gunakan HTTPS dan secure cookie, nonaktifkan demo, hapus bootstrap credentials setelah admin dibuat, konfigurasi SMTP produksi, pin image digest sesuai kebijakan organisasi, periksa dependensi, audit kontrol akses, tambahkan scanning file, shared rate limiter, pemantauan/alert, backup terjadwal dan uji restore. Pilih object storage/video hosting jika volume dan bandwidth membesar. Prosedur purge/retensi dan konsekuensi koreksi nilai terhadap sertifikat harus ditetapkan pemilik produk.
