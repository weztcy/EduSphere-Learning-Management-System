# Product Requirements Document (PRD)

## EduSphere --- Learning Management System

  -----------------------------------------------------------------------
  Informasi                           Detail
  ----------------------------------- -----------------------------------
  Nama Produk                         EduSphere

  Jenis Produk                        Learning Management System (LMS)
                                      berbasis web

  Versi Dokumen                       1.0

  Tanggal                             9 November 2026

  Status                              Draft untuk validasi kebutuhan dan
                                      perencanaan pengembangan

  Fokus                               Kebutuhan fungsional, alur
                                      pengguna, aturan bisnis, dan
                                      kriteria penerimaan
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 1. Ringkasan Produk

EduSphere adalah platform pembelajaran digital berbasis web yang
menghubungkan pengajar, peserta didik, dan administrator dalam satu
sistem kelas online. Pengajar dapat membuat dan mengelola kursus,
menyusun kurikulum berbasis modul dan bab, mengunggah materi, serta
menyelenggarakan kuis, ujian, dan tugas. Peserta didik dapat menemukan
dan mendaftar kursus, mengikuti pembelajaran, mengirimkan tugas,
mengerjakan evaluasi, berdiskusi, dan memantau progres. Setelah memenuhi
persyaratan penyelesaian, peserta didik memperoleh sertifikat digital
dengan kode verifikasi. Administrator mengelola pengguna, katalog
kursus, kategori, transaksi, dan laporan aktivitas.

PRD ini mendefinisikan perilaku produk dan kebutuhan fungsional yang
menjadi acuan desain UI/UX, implementasi frontend dan backend,
pengujian, serta penerimaan produk.

## 2. Tujuan Produk

1.  Menyediakan satu platform terpusat untuk penyelenggaraan
    pembelajaran online.
2.  Memungkinkan pengajar membuat, menerbitkan, dan mengelola kursus
    secara mandiri.
3.  Memberikan pengalaman belajar yang terstruktur melalui modul, bab,
    materi, dan evaluasi.
4.  Memungkinkan peserta didik memantau kemajuan dan hasil belajarnya.
5.  Mendukung interaksi pembelajaran melalui diskusi per kursus.
6.  Menghasilkan sertifikat digital yang dapat diverifikasi keasliannya.
7.  Memberikan administrator kendali operasional dan visibilitas
    terhadap aktivitas platform.

### 2.1 Indikator Keberhasilan Produk

Indikator berikut menjadi metrik awal dan perlu ditetapkan target
numeriknya setelah baseline operasional tersedia.

-   Jumlah pengguna terdaftar berdasarkan peran.
-   Jumlah kursus yang dibuat, diterbitkan, dan aktif.
-   Rasio kunjungan halaman kursus terhadap pendaftaran.
-   Rasio peserta terdaftar yang memulai kursus.
-   Tingkat penyelesaian kursus.
-   Tingkat penyelesaian kuis, ujian, dan tugas.
-   Rata-rata nilai peserta per kursus.
-   Jumlah diskusi dan tingkat respons pengajar.
-   Jumlah sertifikat yang diterbitkan dan diverifikasi.
-   Jumlah transaksi berhasil, gagal, dibatalkan, dan dikembalikan (jika
    pembayaran/refund diaktifkan).

## 3. Ruang Lingkup

### 3.1 Termasuk dalam Ruang Lingkup

-   Autentikasi dan pengelolaan akun.
-   Otorisasi berbasis peran: Administrator, Pengajar, dan Peserta
    Didik.
-   Profil pengguna.
-   Katalog kursus dan kategori.
-   Pembuatan serta pengelolaan kursus.
-   Kurikulum berjenjang: kursus, modul, bab/pelajaran, dan materi.
-   Pengelolaan berkas materi berupa video, dokumen, dan presentasi.
-   Pendaftaran/enrollment kursus.
-   Pembelajaran dan pelacakan progres.
-   Kuis, ujian, dan tugas.
-   Penilaian otomatis dan manual.
-   Forum diskusi per kursus.
-   Sertifikat digital dan halaman verifikasi.
-   Pengelolaan transaksi apabila kursus berbayar diaktifkan.
-   Notifikasi dalam aplikasi.
-   Dashboard dan laporan sesuai peran.
-   Pengelolaan data operasional oleh administrator.

### 3.2 Di Luar Ruang Lingkup Rilis Awal

-   Aplikasi native Android dan iOS.
-   Kelas live streaming/video conference bawaan.
-   Integrasi konferensi video pihak ketiga.
-   Sistem proctoring atau pengawasan ujian berbasis kamera.
-   Marketplace instruktur dengan pembagian komisi otomatis.
-   Sistem afiliasi dan kupon promosi kompleks.
-   Gamifikasi lanjutan seperti leaderboard, badge, dan misi.
-   Pembelajaran adaptif berbasis AI.
-   Integrasi SSO institusi.
-   Integrasi LMS eksternal melalui LTI/SCORM, kecuali ditambahkan dalam
    fase lanjutan.

## 4. Pengguna dan Hak Akses

EduSphere memiliki tiga peran utama. Satu akun menggunakan satu peran
utama pada rilis awal. Perubahan peran dilakukan oleh administrator.

  -----------------------------------------------------------------------
  Peran                   Tujuan                  Kapabilitas utama
  ----------------------- ----------------------- -----------------------
  Administrator           Mengoperasikan dan      Mengelola akun, kursus,
                          mengawasi platform      kategori, transaksi,
                                                  laporan, dan
                                                  konfigurasi operasional

  Pengajar                Menyediakan dan         Membuat kursus,
                          mengelola pembelajaran  menyusun materi,
                                                  membuat evaluasi,
                                                  menilai tugas, dan
                                                  memoderasi diskusi

  Peserta Didik           Mengikuti pembelajaran  Menjelajah kursus,
                                                  mendaftar, belajar,
                                                  mengerjakan evaluasi,
                                                  berdiskusi, dan
                                                  memperoleh sertifikat
  -----------------------------------------------------------------------

### 4.1 Matriks Hak Akses

  ----------------------------------------------------------------------------------
  Fitur                   Administrator           Pengajar             Peserta Didik
  ------------------ ------------------ ------------------ -------------------------
  Melihat katalog                    Ya                 Ya                        Ya
  kursus                                                   

  Mengelola akun                     Ya              Tidak  Mengelola profil sendiri
  pengguna                                                 

  Membuat/mengubah         Semua kursus       Kursus milik                     Tidak
  kursus                                           sendiri 

  Menerbitkan kursus                 Ya       Kursus milik                     Tidak
                                           sendiri, sesuai 
                                                 kebijakan 

  Mengelola kategori                 Ya              Tidak                     Tidak

  Mengakses materi     Sesuai kebutuhan     Kursus sendiri       Kursus yang diikuti
  kursus                   administrasi                    

  Mengelola                Semua kursus     Kursus sendiri               Mengerjakan
  kuis/ujian/tugas                                         

  Menilai tugas                      Ya     Kursus sendiri     Melihat hasil sendiri

  Mengikuti diskusi  Ya, untuk moderasi     Kursus sendiri       Kursus yang diikuti

  Melihat progres          Semua kursus     Kursus sendiri           Progres sendiri
  peserta                                                  

  Menerbitkan              Ya, termasuk      Otomatis oleh   Mengunduh/memverifikasi
  sertifikat                   tindakan     sistem setelah             milik sendiri
                          administratif  syarat terpenuhi; 
                                            pengajar dapat 
                                                   melihat 

  Mengelola                          Ya     Tidak, kecuali Melihat transaksi sendiri
  transaksi                                 laporan kursus 
                                            yang diizinkan 

  Melihat laporan                    Ya              Tidak                     Tidak
  global                                                   
  ----------------------------------------------------------------------------------

Semua endpoint backend wajib memvalidasi izin akses. Menyembunyikan
tombol pada frontend tidak dianggap sebagai kontrol otorisasi yang
memadai.

## 5. Struktur Informasi dan Navigasi

### 5.1 Navigasi Publik

-   Beranda.
-   Katalog Kursus.
-   Detail Kursus.
-   Kategori.
-   Tentang/Informasi platform.
-   Masuk.
-   Daftar.
-   Verifikasi Sertifikat.

### 5.2 Navigasi Peserta Didik

-   Dashboard.
-   Kursus Saya.
-   Katalog Kursus.
-   Detail/ruang belajar.
-   Tugas dan Ujian.
-   Diskusi.
-   Nilai dan Hasil Belajar.
-   Sertifikat Saya.
-   Notifikasi.
-   Profil dan Pengaturan Akun.
-   Riwayat Transaksi (jika pembayaran diaktifkan).

### 5.3 Navigasi Pengajar

-   Dashboard Pengajar.
-   Kursus Saya.
-   Buat Kursus.
-   Editor Kurikulum.
-   Materi Pembelajaran.
-   Kuis dan Ujian.
-   Tugas dan Penilaian.
-   Diskusi Kursus.
-   Peserta Kursus.
-   Analitik Kursus.
-   Profil dan Pengaturan Akun.

### 5.4 Navigasi Administrator

-   Dashboard Admin.
-   Manajemen Pengguna.
-   Manajemen Kursus.
-   Manajemen Kategori.
-   Manajemen Transaksi.
-   Manajemen Sertifikat.
-   Moderasi Diskusi/Konten.
-   Laporan dan Analitik.
-   Pengaturan Platform.
-   Audit Aktivitas.

## 6. Kebutuhan Fungsional

Prioritas menggunakan skala: - **P0 --- Wajib:** harus tersedia untuk
rilis MVP. - **P1 --- Penting:** sangat disarankan, dapat menyusul
setelah alur inti stabil. - **P2 --- Lanjutan:** peningkatan pada fase
berikutnya.

### 6.1 Autentikasi dan Akun

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  AUTH-01                 Sistem menyediakan      P0
                          pendaftaran akun        
                          menggunakan nama,       
                          email, dan kata sandi.  

  AUTH-02                 Sistem memvalidasi      P0
                          format email dan        
                          mencegah penggunaan     
                          email yang telah        
                          terdaftar.              

  AUTH-03                 Sistem menyediakan      P0
                          proses masuk            
                          menggunakan email dan   
                          kata sandi.             

  AUTH-04                 Sistem menyediakan      P0
                          fitur keluar yang       
                          mengakhiri sesi         
                          pengguna.               

  AUTH-05                 Sistem menyediakan      P1
                          verifikasi email        
                          sebelum akun memperoleh 
                          akses penuh, sesuai     
                          konfigurasi platform.   

  AUTH-06                 Sistem menyediakan      P0
                          permintaan reset kata   
                          sandi melalui           
                          tautan/token yang       
                          memiliki masa berlaku.  

  AUTH-07                 Sistem membatasi        P1
                          percobaan autentikasi   
                          yang gagal untuk        
                          mengurangi risiko brute 
                          force.                  

  AUTH-08                 Administrator dapat     P0
                          mengaktifkan,           
                          menonaktifkan, atau     
                          memblokir akun.         

  AUTH-09                 Administrator dapat     P0
                          menetapkan atau         
                          mengubah peran          
                          pengguna.               

  AUTH-10                 Pengguna dapat melihat  P0
                          dan memperbarui         
                          profilnya sendiri.      

  AUTH-11                 Sistem menyimpan waktu  P1
                          pembuatan akun dan      
                          waktu aktivitas         
                          terakhir yang relevan.  
  -----------------------------------------------------------------------

**Aturan bisnis:** - Email menjadi identitas login yang unik. - Kata
sandi disimpan dalam bentuk hash yang aman, bukan teks biasa. - Akun
yang dinonaktifkan tidak dapat melakukan autentikasi. - Pengguna hanya
dapat mengubah data profil yang diizinkan; peran tidak dapat diubah
sendiri. - Token reset kata sandi hanya dapat digunakan sekali dan
kedaluwarsa sesuai konfigurasi.

**Kriteria penerimaan:** - Pengguna dapat mendaftar dengan email baru
dan menerima validasi yang jelas. - Pendaftaran dengan email duplikat
ditolak. - Kredensial valid menghasilkan sesi autentikasi; kredensial
tidak valid menghasilkan pesan kesalahan generik yang tidak membocorkan
apakah email terdaftar. - Pengguna yang diblokir tidak dapat masuk. -
Pengguna tidak dapat mengubah perannya melalui manipulasi request
frontend.

### 6.2 Katalog Kursus dan Kategori

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  CAT-01                  Pengunjung dapat        P0
                          melihat daftar kursus   
                          yang berstatus          
                          diterbitkan dan         
                          tersedia untuk publik.  

  CAT-02                  Pengunjung dapat        P0
                          membuka halaman detail  
                          kursus.                 

  CAT-03                  Pengguna dapat mencari  P0
                          kursus berdasarkan      
                          judul atau kata kunci.  

  CAT-04                  Pengguna dapat          P0
                          memfilter kursus        
                          berdasarkan kategori.   

  CAT-05                  Pengguna dapat          P1
                          mengurutkan kursus      
                          berdasarkan terbaru dan 
                          relevansi.              

  CAT-06                  Detail kursus           P0
                          menampilkan deskripsi,  
                          tujuan, kategori,       
                          pengajar, tingkat,      
                          estimasi durasi,        
                          kurikulum, harga, dan   
                          persyaratan.            

  CAT-07                  Administrator dapat     P0
                          membuat, mengubah,      
                          mengarsipkan, dan       
                          menghapus kategori yang 
                          tidak digunakan.        

  CAT-08                  Sistem mendukung status P0
                          kursus: Draft, Menunggu 
                          Review, Published,      
                          Rejected, dan Archived. 

  CAT-09                  Kursus dapat ditandai   P1
                          gratis atau berbayar.   

  CAT-10                  Katalog mendukung       P0
                          pagination agar daftar  
                          kursus tidak dimuat     
                          sekaligus.              
  -----------------------------------------------------------------------

**Aturan bisnis:** - Hanya kursus berstatus Published yang muncul di
katalog publik. - Kursus yang sudah memiliki peserta atau transaksi
tidak dihapus permanen melalui operasi normal; gunakan arsip/nonaktif. -
Setiap kursus wajib memiliki satu kategori utama. - Harga kursus gratis
bernilai nol dan tidak memerlukan transaksi pembayaran. - Kursus
berbayar memerlukan status pembayaran berhasil sebelum enrollment aktif.

### 6.3 Pembuatan dan Pengelolaan Kursus

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  CRS-01                  Pengajar dapat membuat  P0
                          kursus baru dengan      
                          status Draft.           

  CRS-02                  Pengajar dapat mengisi  P0
                          judul, ringkasan,       
                          deskripsi, tujuan,      
                          kategori, tingkat,      
                          bahasa, dan estimasi    
                          durasi.                 

  CRS-03                  Pengajar dapat          P1
                          mengunggah gambar       
                          thumbnail/banner        
                          kursus.                 

  CRS-04                  Pengajar dapat          P1
                          menentukan kursus       
                          gratis atau berbayar    
                          dan mengisi harga jika  
                          berbayar.               

  CRS-05                  Pengajar dapat          P1
                          menentukan prasyarat    
                          kursus.                 

  CRS-06                  Pengajar dapat          P0
                          menyimpan perubahan     
                          sebagai draft.          

  CRS-07                  Pengajar dapat          P0
                          mengajukan kursus untuk 
                          ditinjau atau           
                          menerbitkannya sesuai   
                          kebijakan platform.     

  CRS-08                  Administrator dapat     P0
                          menyetujui, menolak,    
                          atau mengarsipkan       
                          kursus.                 

  CRS-09                  Pengajar dapat melihat  P0
                          daftar peserta yang     
                          terdaftar pada kursus   
                          miliknya.               

  CRS-10                  Pengajar dapat          P0
                          memperbarui kursus yang 
                          dimilikinya tanpa       
                          mengubah kepemilikan    
                          kursus.                 

  CRS-11                  Sistem mencatat waktu   P1
                          dan pengguna yang       
                          membuat serta           
                          memperbarui kursus.     
  -----------------------------------------------------------------------

**Aturan bisnis:** - Pengajar hanya dapat mengelola kursus miliknya,
kecuali administrator. - Kursus tidak dapat diterbitkan jika metadata
wajib, kurikulum minimum, dan ketentuan publikasi belum terpenuhi. -
Perubahan materi pada kursus aktif tidak boleh menghapus riwayat progres
peserta. - Penghapusan konten yang sudah dipakai dalam penilaian harus
dibatasi atau memerlukan konfirmasi dan mekanisme pengarsipan.

### 6.4 Kurikulum, Modul, Bab, dan Materi

Hierarki konten:

**Kursus → Modul → Bab/Pelajaran → Materi atau Aktivitas**

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  CUR-01                  Pengajar dapat membuat  P0
                          beberapa modul dalam    
                          satu kursus.            

  CUR-02                  Pengajar dapat          P0
                          menambahkan, mengubah,  
                          menghapus, dan          
                          mengurutkan modul.      

  CUR-03                  Pengajar dapat membuat  P0
                          bab/pelajaran di dalam  
                          modul.                  

  CUR-04                  Pengajar dapat          P0
                          mengurutkan             
                          bab/pelajaran melalui   
                          kontrol pengurutan.     

  CUR-05                  Setiap bab dapat berisi P0
                          materi video, dokumen,  
                          presentasi, teks,       
                          tautan, atau aktivitas  
                          evaluasi.               

  CUR-06                  Pengajar dapat          P0
                          menetapkan judul,       
                          deskripsi, jenis, dan   
                          estimasi durasi materi. 

  CUR-07                  Pengajar dapat          P1
                          menentukan apakah suatu 
                          materi wajib            
                          diselesaikan.           

  CUR-08                  Pengajar dapat mengatur P1
                          materi sebagai terbuka  
                          atau terkunci           
                          berdasarkan prasyarat.  

  CUR-09                  Peserta didik dapat     P0
                          membuka materi sesuai   
                          hak akses dan urutan    
                          pembelajaran.           

  CUR-10                  Peserta didik dapat     P0
                          menandai materi sebagai 
                          selesai jika aturan     
                          penyelesaian            
                          mengizinkan.            

  CUR-11                  Sistem menyimpan        P0
                          progres penyelesaian    
                          setiap materi per       
                          peserta.                

  CUR-12                  Sistem dapat            P0
                          menampilkan materi      
                          berikutnya dan materi   
                          sebelumnya.             
  -----------------------------------------------------------------------

**Jenis materi:** - Video: file video yang diunggah atau tautan video
yang diizinkan. - Dokumen: PDF dan format dokumen lain yang
ditetapkan. - Presentasi: PPT/PPTX atau PDF hasil ekspor. - Teks: konten
yang ditulis langsung di editor. - Tautan: URL eksternal dengan validasi
protokol. - Aktivitas: kuis, ujian, atau tugas.

**Aturan bisnis:** - Urutan modul dan pelajaran ditentukan oleh
pengajar. - Materi hanya dapat diakses peserta yang memiliki enrollment
aktif. - Jika prasyarat diaktifkan, materi terkunci sampai prasyarat
terpenuhi. - Progres dihitung berdasarkan item wajib yang selesai, bukan
seluruh item opsional. - Perubahan struktur kurikulum harus
mempertahankan rekam progres historis. Item yang sudah dihapus atau
diarsipkan tidak boleh membuat progres peserta menjadi tidak konsisten.

### 6.5 Pengunggahan dan Pengelolaan Berkas

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  FILE-01                 Pengajar dapat          P0
                          mengunggah berkas       
                          materi dari perangkat.  

  FILE-02                 Sistem memvalidasi      P0
                          ekstensi, MIME type,    
                          ukuran, dan status      
                          unggahan.               

  FILE-03                 Sistem menampilkan      P1
                          progres unggahan dan    
                          hasil berhasil/gagal.   

  FILE-04                 Pengajar dapat          P0
                          mengganti atau          
                          menghapus berkas yang   
                          belum digunakan         
                          peserta.                

  FILE-05                 Peserta dapat melihat   P0
                          atau mengunduh berkas   
                          sesuai izin materi.     

  FILE-06                 Sistem menyimpan        P0
                          metadata berkas dan     
                          referensi penyimpanan,  
                          bukan mengandalkan nama 
                          file sebagai identitas. 

  FILE-07                 Sistem membatasi akses  P0
                          berkas privat melalui   
                          otorisasi atau URL      
                          bertanda tangan.        
  -----------------------------------------------------------------------

**Ketentuan awal yang perlu dikonfigurasi:** - Batas ukuran file per
jenis materi. - Daftar ekstensi yang diperbolehkan. - Apakah video
disimpan di object storage atau layanan video eksternal. - Apakah
unduhan materi diperbolehkan oleh pengajar.

**Aturan bisnis dan keamanan:** - Jangan mempercayai ekstensi file saja;
validasi MIME type dan konten file bila memungkinkan. - Nama file harus
dinormalisasi dan tidak digunakan langsung sebagai path penyimpanan. -
Berkas kursus privat tidak boleh dapat diakses hanya dengan menebak
URL. - Penghapusan berkas yang masih direferensikan oleh materi aktif
harus ditolak atau dilakukan melalui alur penggantian yang aman.

### 6.6 Pendaftaran Kursus (Enrollment)

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  ENR-01                  Peserta dapat mendaftar P0
                          pada kursus gratis.     

  ENR-02                  Peserta dapat memulai   P1
                          pendaftaran kursus      
                          berbayar.               

  ENR-03                  Sistem membuat          P0
                          enrollment setelah      
                          syarat pendaftaran      
                          terpenuhi.              

  ENR-04                  Peserta dapat melihat   P0
                          daftar kursus yang      
                          diikuti.                

  ENR-05                  Sistem mencegah         P0
                          enrollment ganda pada   
                          kursus yang sama.       

  ENR-06                  Peserta dapat melihat   P0
                          status enrollment.      

  ENR-07                  Administrator dapat     P1
                          melihat dan mengelola   
                          enrollment untuk        
                          kebutuhan dukungan.     
  -----------------------------------------------------------------------

**Status enrollment:** Pending, Active, Completed, Suspended, Cancelled.

**Aturan bisnis:** - Kursus gratis: enrollment dapat langsung menjadi
Active. - Kursus berbayar: enrollment menjadi Active setelah pembayaran
tervalidasi berhasil. - Satu peserta hanya memiliki satu enrollment
aktif per kursus. - Enrollment yang disuspensi tidak dapat mengakses
materi sampai diaktifkan kembali. - Status Completed ditetapkan oleh
sistem ketika seluruh persyaratan kelulusan kursus terpenuhi.

### 6.7 Ruang Belajar dan Pelacakan Progres

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  LEARN-01                Peserta dapat membuka   P0
                          ruang belajar dari      
                          dashboard atau Kursus   
                          Saya.                   

  LEARN-02                Ruang belajar           P0
                          menampilkan struktur    
                          modul dan pelajaran.    

  LEARN-03                Ruang belajar           P0
                          menampilkan konten      
                          sesuai jenis materi.    

  LEARN-04                Peserta dapat           P1
                          melanjutkan dari materi 
                          terakhir yang diakses.  

  LEARN-05                Peserta dapat menandai  P0
                          materi selesai.         

  LEARN-06                Sistem menghitung       P0
                          persentase progres      
                          kursus.                 

  LEARN-07                Sistem menampilkan      P0
                          status selesai/belum    
                          selesai untuk setiap    
                          materi.                 

  LEARN-08                Peserta dapat melihat   P0
                          ringkasan progres pada  
                          dashboard.              

  LEARN-09                Sistem mencatat waktu   P1
                          akses dan waktu         
                          penyelesaian materi     
                          yang relevan.           

  LEARN-10                Pengajar dapat melihat  P0
                          progres peserta pada    
                          kursusnya.              
  -----------------------------------------------------------------------

**Definisi progres awal:**

`Progres kursus (%) = jumlah item wajib yang selesai / total item wajib yang berlaku × 100`

Kuis, ujian, dan tugas dapat menjadi item wajib. Untuk aktivitas
evaluasi, penyelesaian dan kelulusan merupakan dua status berbeda.
Persyaratan kelulusan kursus dapat mensyaratkan nilai minimum selain
penyelesaian.

### 6.8 Kuis dan Ujian

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  ASM-01                  Pengajar dapat membuat  P0
                          kuis atau ujian pada    
                          kursus.                 

  ASM-02                  Pengajar dapat          P0
                          menentukan judul,       
                          instruksi, durasi,      
                          batas percobaan, nilai  
                          minimum, dan jadwal     
                          aktif.                  

  ASM-03                  Pengajar dapat membuat  P0
                          soal pilihan ganda      
                          dengan satu jawaban     
                          benar.                  

  ASM-04                  Pengajar dapat membuat  P1
                          soal pilihan ganda      
                          dengan beberapa jawaban 
                          benar.                  

  ASM-05                  Pengajar dapat membuat  P0
                          soal benar/salah.       

  ASM-06                  Pengajar dapat membuat  P1
                          soal jawaban singkat.   

  ASM-07                  Pengajar dapat          P0
                          menetapkan bobot nilai  
                          setiap soal.            

  ASM-08                  Pengajar dapat mengacak P1
                          urutan soal dan opsi    
                          jawaban.                

  ASM-09                  Peserta dapat memulai   P0
                          dan mengerjakan         
                          kuis/ujian yang         
                          tersedia.               

  ASM-10                  Sistem menyimpan        P1
                          jawaban sementara       
                          selama pengerjaan.      

  ASM-11                  Sistem mengakhiri       P0
                          pengerjaan saat peserta 
                          mengirim jawaban atau   
                          waktu habis.            

  ASM-12                  Sistem menilai otomatis P0
                          tipe soal yang memiliki 
                          kunci jawaban objektif. 

  ASM-13                  Pengajar dapat meninjau P1
                          dan menilai jawaban     
                          yang memerlukan         
                          penilaian manual.       

  ASM-14                  Peserta dapat melihat   P0
                          nilai dan umpan balik   
                          sesuai pengaturan       
                          publikasi hasil.        

  ASM-15                  Sistem menyimpan        P0
                          riwayat percobaan dan   
                          hasil setiap peserta.   
  -----------------------------------------------------------------------

**Aturan bisnis:** - Waktu pengerjaan dimulai saat peserta memulai
attempt, bukan saat halaman dibuka. - Ketika waktu habis, sistem
mengirimkan jawaban tersimpan terakhir secara otomatis. - Attempt yang
sudah disubmit tidak dapat diubah. - Nilai otomatis dihitung berdasarkan
bobot soal dan aturan penilaian tipe soal. - Pengajar menentukan apakah
jawaban benar dan pembahasan ditampilkan setelah submit, setelah jadwal
berakhir, atau tidak ditampilkan. - Sistem harus menangani submit
berulang secara idempoten agar satu attempt tidak menghasilkan beberapa
hasil. - Penilaian jawaban subjektif tidak boleh dianggap otomatis tanpa
rubrik atau mekanisme yang ditetapkan.

### 6.9 Tugas dan Penilaian

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  TASK-01                 Pengajar dapat membuat  P0
                          tugas dengan judul,     
                          instruksi, lampiran,    
                          tenggat, dan bobot      
                          nilai.                  

  TASK-02                 Pengajar dapat          P0
                          menentukan format       
                          pengumpulan: teks,      
                          berkas, atau keduanya.  

  TASK-03                 Pengajar dapat          P0
                          menentukan tipe dan     
                          ukuran berkas yang      
                          diperbolehkan.          

  TASK-04                 Peserta dapat           P0
                          mengirimkan tugas       
                          sebelum tenggat.        

  TASK-05                 Peserta dapat melihat   P0
                          status pengumpulan dan  
                          waktu submit.           

  TASK-06                 Peserta dapat           P1
                          memperbarui pengumpulan 
                          sebelum tenggat jika    
                          kebijakan mengizinkan.  

  TASK-07                 Pengajar dapat melihat  P0
                          daftar pengumpulan      
                          peserta.                

  TASK-08                 Pengajar dapat memberi  P0
                          nilai dan umpan balik.  

  TASK-09                 Pengajar dapat          P0
                          mengunduh berkas tugas. 

  TASK-10                 Sistem menandai tugas   P0
                          terlambat berdasarkan   
                          tenggat.                

  TASK-11                 Peserta dapat melihat   P0
                          nilai dan umpan balik   
                          tugas.                  
  -----------------------------------------------------------------------

**Status tugas:** Not Submitted, Submitted, Late, Under Review, Graded,
Returned for Revision.

**Aturan bisnis:** - Waktu server menjadi acuan tenggat. - Pengumpulan
setelah tenggat ditolak atau ditandai Late sesuai kebijakan tugas. -
Pengajar dapat menetapkan penalti keterlambatan atau tidak menerima
keterlambatan. - Setiap revisi pengumpulan menyimpan riwayat versi atau
setidaknya metadata submit sebelumnya. - Tugas dinyatakan selesai
setelah status pengumpulan memenuhi aturan kursus; kelulusan dapat
mensyaratkan nilai minimum.

### 6.10 Buku Nilai dan Hasil Belajar

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  GRADE-01                Sistem menyimpan nilai  P0
                          kuis, ujian, dan tugas. 

  GRADE-02                Pengajar dapat melihat  P0
                          buku nilai peserta per  
                          kursus.                 

  GRADE-03                Sistem menghitung nilai P1
                          akhir berdasarkan bobot 
                          komponen yang           
                          ditetapkan pengajar.    

  GRADE-04                Pengajar dapat          P1
                          mengoreksi nilai manual 
                          dengan alasan           
                          perubahan.              

  GRADE-05                Peserta dapat melihat   P0
                          nilai miliknya sendiri. 

  GRADE-06                Sistem menampilkan      P0
                          status lulus/tidak      
                          lulus berdasarkan       
                          ambang nilai kursus.    

  GRADE-07                Sistem menyimpan        P1
                          riwayat perubahan       
                          nilai.                  
  -----------------------------------------------------------------------

**Aturan bisnis:** - Bobot komponen nilai harus berjumlah 100% jika
digunakan untuk menghitung nilai akhir. - Komponen yang belum dinilai
tidak boleh diam-diam dianggap bernilai nol kecuali kebijakan kursus
menyatakan demikian. - Perubahan nilai manual wajib mencatat aktor,
waktu, nilai sebelumnya, nilai baru, dan alasan. - Peserta hanya dapat
melihat hasil miliknya sendiri.

### 6.11 Forum Diskusi Kursus

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  DISC-01                 Setiap kursus memiliki  P0
                          ruang diskusi.          

  DISC-02                 Peserta yang memiliki   P0
                          enrollment aktif dapat  
                          membuat topik diskusi.  

  DISC-03                 Peserta dan pengajar    P0
                          dapat membalas topik.   

  DISC-04                 Pengguna dapat mengedit P1
                          atau menghapus          
                          kirimannya sendiri      
                          sesuai batas kebijakan. 

  DISC-05                 Pengajar dapat          P1
                          menyematkan (pin)       
                          diskusi penting.        

  DISC-06                 Pengajar dan            P0
                          administrator dapat     
                          menyembunyikan konten   
                          yang melanggar aturan.  

  DISC-07                 Sistem menampilkan      P0
                          penulis dan waktu       
                          publikasi.              

  DISC-08                 Sistem menyediakan      P1
                          pelaporan konten oleh   
                          pengguna.               

  DISC-09                 Sistem memberi          P1
                          notifikasi atas balasan 
                          yang relevan.           
  -----------------------------------------------------------------------

**Aturan bisnis:** - Diskusi kursus hanya dapat diakses pengguna yang
berhak. - Konten yang dimoderasi tetap disimpan untuk kebutuhan audit,
bukan langsung dihapus permanen. - Pengguna tidak dapat mengaku sebagai
pengguna lain atau mengubah identitas penulis. - Pengajar dapat mengunci
topik agar tidak menerima balasan baru.

### 6.12 Sertifikat Digital

  -------------------------------------------------------------------------
  ID                      Kebutuhan fungsional      Prioritas
  ----------------------- ------------------------- -----------------------
  CERT-01                 Sistem memeriksa          P0
                          persyaratan penyelesaian  
                          kursus sebelum            
                          menerbitkan sertifikat.   

  CERT-02                 Sistem menerbitkan        P0
                          sertifikat digital untuk  
                          peserta yang memenuhi     
                          persyaratan.              

  CERT-03                 Sertifikat memuat nama    P0
                          peserta, nama kursus,     
                          nama                      
                          pengajar/penyelenggara,   
                          tanggal terbit, dan kode  
                          unik.                     

  CERT-04                 Peserta dapat melihat dan P0
                          mengunduh sertifikat.     

  CERT-05                 Publik dapat              P0
                          memverifikasi sertifikat  
                          menggunakan kode unik     
                          atau URL verifikasi.      

  CERT-06                 Halaman verifikasi        P0
                          menampilkan status        
                          valid/tidak valid dan     
                          informasi sertifikat yang 
                          aman untuk                
                          dipublikasikan.           

  CERT-07                 Administrator dapat       P1
                          membatalkan sertifikat    
                          dengan alasan dan jejak   
                          audit.                    

  CERT-08                 Sistem mencegah           P0
                          penerbitan sertifikat     
                          ganda untuk enrollment    
                          yang sama.                
  -------------------------------------------------------------------------

**Persyaratan penyelesaian default:** 1. Seluruh materi wajib selesai.
2. Seluruh kuis/ujian wajib telah dikerjakan. 3. Nilai minimum kursus
tercapai. 4. Seluruh tugas wajib telah dikumpulkan dan dinilai. 5. Tidak
ada kewajiban kursus lain yang masih tertunda.

Pengajar dapat mengatur persyaratan tersebut pada level kursus.
Sertifikat hanya diterbitkan satu kali per enrollment, kecuali terdapat
proses penerbitan ulang administratif yang tercatat.

**Status sertifikat:** Valid, Revoked.

### 6.13 Transaksi dan Pembayaran

Fitur ini diperlukan apabila EduSphere menyediakan kursus berbayar.
Integrasi penyedia pembayaran belum ditentukan dan harus dipilih sebelum
implementasi.

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  PAY-01                  Sistem membuat          P1
                          transaksi saat peserta  
                          memulai pembelian       
                          kursus berbayar.        

  PAY-02                  Sistem menampilkan      P1
                          ringkasan kursus,       
                          harga, dan identitas    
                          transaksi.              

  PAY-03                  Sistem mengarahkan      P1
                          peserta ke metode       
                          pembayaran yang         
                          disediakan.             

  PAY-04                  Sistem menerima dan     P1
                          memvalidasi notifikasi  
                          status pembayaran dari  
                          penyedia pembayaran.    

  PAY-05                  Sistem mengaktifkan     P1
                          enrollment setelah      
                          pembayaran              
                          terkonfirmasi berhasil. 

  PAY-06                  Peserta dapat melihat   P1
                          riwayat transaksi.      

  PAY-07                  Administrator dapat     P1
                          mencari dan melihat     
                          transaksi.              

  PAY-08                  Administrator dapat     P1
                          mengubah status         
                          transaksi hanya melalui 
                          prosedur koreksi yang   
                          tercatat.               

  PAY-09                  Sistem menangani        P1
                          pembayaran kedaluwarsa, 
                          gagal, dibatalkan, dan  
                          dikembalikan.           
  -----------------------------------------------------------------------

**Status transaksi:** Pending, Paid, Failed, Expired, Cancelled,
Refunded.

**Aturan bisnis:** - Status pembayaran tidak boleh ditentukan hanya
berdasarkan redirect/browser peserta. - Konfirmasi pembayaran harus
berasal dari callback/webhook tervalidasi atau rekonsiliasi resmi
penyedia. - Pemrosesan webhook harus idempoten. - Nominal transaksi
disimpan sebagai snapshot saat transaksi dibuat sehingga perubahan harga
kursus tidak mengubah transaksi historis. - Refund tidak otomatis
menghapus rekam pembelajaran atau sertifikat; kebijakan konsekuensinya
harus ditetapkan terpisah.

### 6.14 Notifikasi

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  NOTIF-01                Sistem menyediakan      P1
                          pusat notifikasi dalam  
                          aplikasi.               

  NOTIF-02                Sistem memberi          P1
                          notifikasi saat peserta 
                          berhasil mendaftar      
                          kursus.                 

  NOTIF-03                Sistem memberi          P1
                          notifikasi terkait      
                          tenggat tugas dan       
                          ujian.                  

  NOTIF-04                Sistem memberi          P1
                          notifikasi saat tugas   
                          dinilai.                

  NOTIF-05                Sistem memberi          P1
                          notifikasi saat ada     
                          balasan diskusi yang    
                          relevan.                

  NOTIF-06                Sistem memberi          P1
                          notifikasi saat         
                          sertifikat diterbitkan. 

  NOTIF-07                Pengguna dapat menandai P1
                          notifikasi sebagai      
                          telah dibaca.           

  NOTIF-08                Pengguna dapat membuka  P1
                          halaman terkait dari    
                          notifikasi.             
  -----------------------------------------------------------------------

Saluran email/push notification dapat ditambahkan setelah kebutuhan
operasional dan penyedia layanan ditetapkan.

### 6.15 Dashboard dan Laporan

**Dashboard peserta didik** - Jumlah kursus aktif. - Daftar kursus yang
sedang diikuti. - Persentase progres setiap kursus. - Materi terakhir
diakses. - Tugas dan ujian yang mendekati tenggat. - Ringkasan nilai. -
Sertifikat yang telah diperoleh.

**Dashboard pengajar** - Jumlah kursus berdasarkan status. - Jumlah
peserta per kursus. - Aktivitas belajar terbaru. - Tugas yang belum
dinilai. - Ringkasan nilai dan tingkat penyelesaian. - Diskusi terbaru
yang membutuhkan respons.

**Dashboard administrator** - Jumlah pengguna berdasarkan peran dan
status. - Jumlah kursus berdasarkan status dan kategori. - Enrollment
aktif dan penyelesaian kursus. - Ringkasan transaksi berdasarkan status
(jika pembayaran aktif). - Aktivitas terbaru. - Indikator konten atau
akun yang membutuhkan moderasi.

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  DASH-01                 Dashboard menampilkan   P0
                          data sesuai peran       
                          pengguna.               

  DASH-02                 Dashboard peserta       P0
                          menampilkan progres dan 
                          aktivitas belajar.      

  DASH-03                 Dashboard pengajar      P0
                          menampilkan performa    
                          kursus dan pekerjaan    
                          penilaian.              

  DASH-04                 Dashboard admin         P0
                          menampilkan ringkasan   
                          operasional platform.   

  RPT-01                  Administrator dapat     P1
                          memfilter laporan       
                          berdasarkan periode.    

  RPT-02                  Administrator dapat     P1
                          memfilter laporan       
                          berdasarkan kursus,     
                          kategori, status, dan   
                          pengguna jika relevan.  

  RPT-03                  Pengajar dapat melihat  P1
                          laporan kursus          
                          miliknya.               

  RPT-04                  Pengajar/admin dapat    P2
                          mengekspor data laporan 
                          ke CSV.                 
  -----------------------------------------------------------------------

### 6.16 Audit Aktivitas dan Moderasi

  -----------------------------------------------------------------------
  ID                      Kebutuhan fungsional    Prioritas
  ----------------------- ----------------------- -----------------------
  AUD-01                  Sistem mencatat         P1
                          tindakan administratif  
                          penting.                

  AUD-02                  Sistem mencatat         P1
                          perubahan peran, status 
                          akun, status kursus,    
                          nilai, transaksi, dan   
                          sertifikat.             

  AUD-03                  Administrator dapat     P1
                          mencari log berdasarkan 
                          aktor, jenis tindakan,  
                          dan rentang waktu.      

  MOD-01                  Administrator dapat     P1
                          meninjau laporan konten 
                          atau diskusi.           

  MOD-02                  Administrator dapat     P0
                          menyembunyikan konten   
                          atau menonaktifkan akun 
                          sesuai kewenangan.      

  MOD-03                  Sistem mencatat alasan  P1
                          dan pelaku tindakan     
                          moderasi.               
  -----------------------------------------------------------------------

## 7. Alur Pengguna Utama

### 7.1 Alur Pengajar Membuat dan Menerbitkan Kursus

1.  Pengajar masuk ke EduSphere.
2.  Pengajar membuka Dashboard Pengajar dan memilih Buat Kursus.
3.  Pengajar mengisi informasi dasar dan memilih kategori.
4.  Pengajar menyimpan kursus sebagai Draft.
5.  Pengajar membuat modul dan bab/pelajaran.
6.  Pengajar menambahkan materi video, dokumen, presentasi, teks, atau
    tautan.
7.  Pengajar membuat kuis, ujian, dan tugas jika diperlukan.
8.  Pengajar mengatur bobot nilai dan persyaratan kelulusan.
9.  Pengajar melihat pratinjau kursus.
10. Pengajar mengajukan kursus untuk review atau menerbitkannya sesuai
    kebijakan.
11. Kursus yang disetujui dan berstatus Published muncul di katalog.

**Kondisi gagal:** metadata wajib belum lengkap, file tidak valid,
kurikulum kosong, atau kursus ditolak saat review. Sistem menampilkan
alasan dan langkah koreksi.

### 7.2 Alur Peserta Mendaftar dan Mengikuti Kursus

1.  Peserta membuat akun atau masuk.
2.  Peserta membuka katalog dan mencari kursus.
3.  Peserta membuka detail kursus dan memeriksa informasi.
4.  Peserta memilih Daftar Kursus.
5.  Untuk kursus gratis, enrollment diaktifkan.
6.  Untuk kursus berbayar, peserta menyelesaikan pembayaran dan sistem
    memvalidasi konfirmasi.
7.  Peserta membuka ruang belajar.
8.  Peserta mengikuti modul dan menyelesaikan materi wajib.
9.  Peserta mengerjakan kuis/ujian dan mengumpulkan tugas.
10. Peserta melihat progres, nilai, dan umpan balik.
11. Setelah semua persyaratan terpenuhi, sistem menandai kursus
    Completed dan menerbitkan sertifikat.

### 7.3 Alur Penilaian Tugas

1.  Peserta membuka tugas dan membaca instruksi serta tenggat.
2.  Peserta menulis jawaban atau mengunggah berkas.
3.  Peserta mengirim pengumpulan.
4.  Sistem menyimpan waktu submit dan status.
5.  Pengajar membuka daftar pengumpulan.
6.  Pengajar meninjau jawaban/berkas, memberi nilai, dan menambahkan
    umpan balik.
7.  Sistem menyimpan hasil dan memberi notifikasi kepada peserta.
8.  Peserta melihat nilai dan umpan balik.

### 7.4 Alur Pengerjaan Ujian

1.  Peserta membuka ujian yang aktif.
2.  Sistem memeriksa enrollment, jadwal, dan batas percobaan.
3.  Peserta memulai attempt dan timer berjalan.
4.  Peserta menjawab soal; sistem menyimpan jawaban sesuai mekanisme
    autosave.
5.  Peserta mengirim jawaban atau sistem mengakhiri attempt saat waktu
    habis.
6.  Sistem menilai soal objektif secara otomatis.
7.  Jawaban subjektif masuk antrean penilaian pengajar.
8.  Hasil ditampilkan sesuai pengaturan publikasi nilai.

### 7.5 Alur Verifikasi Sertifikat

1.  Penerima membuka sertifikat dan menyalin kode verifikasi atau
    membuka URL verifikasi.
2.  Pihak pemeriksa membuka halaman Verifikasi Sertifikat.
3.  Pihak pemeriksa memasukkan kode atau membuka tautan.
4.  Sistem mencari sertifikat berdasarkan kode unik.
5.  Sistem menampilkan status Valid atau Revoked beserta informasi
    minimum yang diperlukan untuk verifikasi.

## 8. Aturan Bisnis Lintas Modul

1.  **Identitas pengguna:** email unik; semua aktivitas penting terkait
    dengan user ID.
2.  **Kepemilikan kursus:** pengajar hanya dapat mengubah kursus
    miliknya, kecuali administrator.
3.  **Publikasi:** hanya kursus Published yang dapat dibeli/diikuti
    melalui katalog.
4.  **Akses materi:** enrollment harus Active atau Completed sesuai
    kebijakan akses pascakursus.
5.  **Progres:** hanya item wajib yang dihitung ke progres penyelesaian.
6.  **Penyelesaian:** status Completed ditentukan oleh sistem
    berdasarkan aturan kursus.
7.  **Nilai:** hasil penilaian harus memiliki riwayat dan identitas
    penilai.
8.  **Sertifikat:** hanya diterbitkan setelah seluruh syarat
    penyelesaian dan kelulusan terpenuhi.
9.  **Transaksi:** pembayaran harus diverifikasi dari sumber tepercaya
    sebelum enrollment diaktifkan.
10. **Penghapusan:** data yang memiliki keterkaitan transaksi,
    penilaian, atau sertifikat menggunakan arsip/soft delete bila
    diperlukan untuk menjaga integritas.
11. **Waktu:** seluruh tenggat dan waktu aktivitas disimpan konsisten;
    zona waktu tampilan mengikuti konfigurasi pengguna/platform.
12. **Otorisasi:** setiap operasi sensitif divalidasi di backend, bukan
    hanya frontend.

## 9. Kebutuhan Nonfungsional Pendukung

Walaupun fokus PRD ini adalah fungsionalitas, kebutuhan berikut
memengaruhi rancangan fitur dan penerimaan sistem.

### 9.1 Keamanan

-   Password hashing menggunakan algoritma yang sesuai standar keamanan.
-   Otorisasi berbasis peran dan pemeriksaan kepemilikan resource.
-   Validasi input pada frontend dan backend.
-   Perlindungan terhadap SQL injection, XSS, CSRF (sesuai mekanisme
    autentikasi), dan akses langsung tanpa izin.
-   Pembatasan rate untuk autentikasi dan endpoint sensitif.
-   File upload divalidasi dan disimpan secara aman.
-   Rahasia aplikasi dan kredensial database dikelola melalui
    environment/secret, bukan source code.
-   Audit log untuk tindakan administratif dan perubahan penting.

### 9.2 Kinerja dan Skalabilitas

-   Daftar kursus, pengguna, peserta, dan transaksi menggunakan
    pagination/filtering di backend.
-   Endpoint dashboard menghindari pengambilan seluruh data mentah yang
    tidak diperlukan.
-   Pengunggahan file besar menggunakan mekanisme yang sesuai, termasuk
    batas ukuran dan timeout.
-   Operasi berat seperti pembuatan laporan atau pemrosesan video dapat
    dijalankan secara asynchronous pada fase lanjutan.

### 9.3 Ketersediaan dan Pemulihan

-   Database memiliki prosedur backup dan restore.
-   File materi memiliki kebijakan backup atau redundansi.
-   Log aplikasi tersedia untuk diagnosis kesalahan.
-   Migrasi database dikelola secara versioned.

### 9.4 Aksesibilitas dan Responsivitas

-   Antarmuka dapat digunakan pada desktop, tablet, dan perangkat
    mobile.
-   Navigasi dan formulir dapat dioperasikan dengan keyboard.
-   Kontras teks dan status visual memadai.
-   Video dan dokumen memiliki informasi pendukung yang relevan bila
    tersedia.

## 10. Rancangan Teknologi dan Batas Tanggung Jawab

  -----------------------------------------------------------------------
  Lapisan                 Teknologi               Tanggung jawab
  ----------------------- ----------------------- -----------------------
  Frontend                Vue.js + TypeScript     UI, navigasi, validasi
                                                  awal, state tampilan,
                                                  pemanggilan API, dan
                                                  penanganan respons

  UI Framework            Bootstrap               Grid, komponen
                                                  antarmuka, layout
                                                  responsif

  Backend                 Java + Spring Boot      REST API, autentikasi,
                                                  otorisasi, aturan
                                                  bisnis, validasi,
                                                  penilaian, dan
                                                  integrasi

  Database                PostgreSQL              Penyimpanan data
                                                  relasional, constraint,
                                                  transaksi, dan query

  Infrastruktur           Docker                  Packaging aplikasi dan
                                                  dependensi

  Orkestrasi lokal        Docker Compose          Menjalankan frontend,
                                                  backend, database, dan
                                                  layanan pendukung untuk
                                                  development
  -----------------------------------------------------------------------

### 10.1 Batas Tanggung Jawab

-   Frontend tidak menjadi sumber kebenaran untuk harga, nilai, hak
    akses, status pembayaran, atau status penyelesaian.
-   Backend menjadi sumber kebenaran untuk aturan bisnis dan validasi.
-   PostgreSQL menjaga integritas relasi dan constraint data.
-   File biner sebaiknya disimpan pada file/object storage; database
    menyimpan metadata dan referensinya.
-   Komunikasi frontend-backend dilakukan melalui API yang
    terdokumentasi.

### 10.2 Kelompok API yang Dibutuhkan

Nama endpoint berikut bersifat rancangan awal dan dapat disesuaikan saat
desain API.

  -------------------------------------------------------------------------------------
  Domain                  Contoh endpoint                       Fungsi
  ----------------------- ------------------------------------- -----------------------
  Auth                    `/api/auth/register`,                 Autentikasi
                          `/api/auth/login`,                    
                          `/api/auth/forgot-password`           

  Users                   `/api/users/me`, `/api/admin/users`   Profil dan administrasi
                                                                pengguna

  Categories              `/api/categories`                     Kategori kursus

  Courses                 `/api/courses`, `/api/courses/{id}`   Katalog dan detail
                                                                kursus

  Course Management       `/api/instructor/courses`             CRUD kursus pengajar

  Curriculum              `/api/courses/{id}/modules`           Modul, bab, dan materi

  Files                   `/api/files`                          Upload dan akses berkas

  Enrollments             `/api/enrollments`                    Pendaftaran kursus

  Learning                `/api/learning/progress`              Progres belajar

  Assessments             `/api/courses/{id}/assessments`       Kuis dan ujian

  Attempts                `/api/assessments/{id}/attempts`      Attempt dan jawaban

  Assignments             `/api/assignments`                    Tugas

  Submissions             `/api/assignments/{id}/submissions`   Pengumpulan dan
                                                                penilaian

  Grades                  `/api/courses/{id}/grades`            Buku nilai

  Discussions             `/api/courses/{id}/discussions`       Forum diskusi

  Certificates            `/api/certificates`,                  Sertifikat
                          `/api/certificates/verify/{code}`     

  Payments                `/api/payments`,                      Transaksi dan callback
                          `/api/payments/webhook`               pembayaran

  Notifications           `/api/notifications`                  Notifikasi

  Reports                 `/api/admin/reports`                  Laporan admin
  -------------------------------------------------------------------------------------

Semua endpoint harus memiliki skema request/response, kode status,
validasi, serta aturan otorisasi yang terdokumentasi.

## 11. Entitas Data Utama

Daftar ini merupakan model konseptual awal, bukan skema database final.

  -----------------------------------------------------------------------
  Entitas                 Fungsi                  Relasi utama
  ----------------------- ----------------------- -----------------------
  User                    Data akun dan identitas Memiliki peran, kursus,
                                                  enrollment, dan
                                                  aktivitas

  Role                    Peran pengguna          Terhubung ke User

  Category                Kategori kursus         Memiliki banyak Course

  Course                  Informasi kursus        Dimiliki
                                                  Instructor/User;
                                                  memiliki modul dan
                                                  enrollment

  CoursePrerequisite      Prasyarat kursus        Menghubungkan Course
                                                  dengan Course lain

  Module                  Unit kurikulum          Milik Course

  Lesson                  Bab/pelajaran           Milik Module

  LearningResource        Konten materi           Milik Lesson

  FileAsset               Metadata file           Direferensikan
                                                  LearningResource atau
                                                  Submission

  Enrollment              Pendaftaran peserta     Menghubungkan User dan
                                                  Course

  LessonProgress          Status materi peserta   Menghubungkan
                                                  Enrollment dan Lesson

  Assessment              Definisi kuis/ujian     Milik Course atau
                                                  Lesson

  Question                Soal evaluasi           Milik Assessment

  AnswerOption            Opsi jawaban            Milik Question

  AssessmentAttempt       Percobaan peserta       Menghubungkan User dan
                                                  Assessment

  AttemptAnswer           Jawaban per soal        Milik AssessmentAttempt

  Assignment              Definisi tugas          Milik Course atau
                                                  Lesson

  Submission              Pengumpulan tugas       Menghubungkan
                                                  Assignment dan
                                                  Enrollment

  Grade                   Nilai dan umpan balik   Menghubungkan peserta
                                                  dengan komponen
                                                  penilaian

  DiscussionThread        Topik diskusi           Milik Course

  DiscussionPost          Isi topik/balasan       Milik Thread dan User

  Certificate             Sertifikat              Terhubung ke Enrollment
                                                  dan User

  Transaction             Transaksi pembayaran    Terhubung ke User dan
                                                  Course/Enrollment

  Notification            Notifikasi pengguna     Milik User

  AuditLog                Catatan tindakan        Mencatat aktor dan
                          penting                 objek yang berubah
  -----------------------------------------------------------------------

### 11.1 Constraint Data Penting

-   Email user harus unik.
-   Kode verifikasi sertifikat harus unik.
-   Kombinasi user dan course pada enrollment harus unik sesuai
    kebijakan satu enrollment per peserta per kursus.
-   Nomor attempt harus unik dalam konteks peserta dan assessment.
-   Nilai, bobot, harga, dan persentase memiliki batas validasi.
-   Penghapusan data induk harus mempertimbangkan foreign key dan
    kebutuhan retensi.
-   Transaksi dan nilai historis harus menyimpan snapshot yang
    diperlukan agar perubahan data terkini tidak mengubah catatan masa
    lalu.

## 12. MVP dan Tahapan Implementasi

### 12.1 MVP --- Fondasi Pembelajaran

**Tujuan:** pengguna dapat membuat kursus, mendaftar, mengakses materi,
dan menyelesaikan pembelajaran dasar.

-   Autentikasi dan role.
-   Profil pengguna.
-   Kategori dan katalog kursus.
-   CRUD kursus dan status publikasi.
-   Modul, bab, materi teks/dokumen/video.
-   Enrollment kursus gratis.
-   Ruang belajar dan progres.
-   Kuis objektif dasar.
-   Tugas dan penilaian manual.
-   Dashboard dasar untuk tiga peran.
-   Forum diskusi sederhana.
-   Sertifikat digital dan verifikasi.

### 12.2 Fase 2 --- Operasional dan Monetisasi

-   Kursus berbayar dan integrasi payment gateway.
-   Ujian dengan timer, batas attempt, dan pengacakan.
-   Penilaian berbobot dan buku nilai lebih lengkap.
-   Notifikasi dalam aplikasi dan email.
-   Analitik kursus dan laporan ekspor.
-   Review/persetujuan kursus dan audit log lebih lengkap.

### 12.3 Fase 3 --- Pengembangan Lanjutan

-   Prasyarat dan jalur belajar.
-   Fitur revisi tugas.
-   Moderasi dan pelaporan konten lebih lengkap.
-   Integrasi video hosting/streaming.
-   Integrasi kalender dan konferensi video.
-   Gamifikasi, badge, dan rekomendasi kursus.
-   Integrasi standar konten pembelajaran jika dibutuhkan.

## 13. Kriteria Penerimaan Produk (Product-Level Acceptance Criteria)

EduSphere dapat dinyatakan memenuhi ruang lingkup MVP apabila:

1.  Administrator dapat membuat akun pengajar/peserta, mengubah status
    akun, dan mengelola kategori.
2.  Pengajar dapat membuat kursus, menyusun modul dan pelajaran,
    menambahkan materi, dan menerbitkan kursus sesuai aturan.
3.  Pengunjung dapat menemukan kursus Published melalui katalog dan
    melihat detailnya.
4.  Peserta dapat mendaftar pada kursus gratis tanpa membuat enrollment
    ganda.
5.  Peserta dengan enrollment aktif dapat mengakses materi sesuai urutan
    dan hak akses.
6.  Sistem mencatat progres materi dan menampilkan persentase progres
    yang konsisten.
7.  Pengajar dapat membuat kuis objektif dan tugas.
8.  Peserta dapat mengerjakan kuis, mengirim tugas, serta melihat hasil
    setelah dipublikasikan.
9.  Pengajar dapat menilai tugas dan memberikan umpan balik.
10. Peserta dan pengajar dapat berdiskusi di ruang diskusi kursus dengan
    pembatasan akses yang benar.
11. Sistem menerbitkan sertifikat hanya ketika seluruh persyaratan
    kursus terpenuhi.
12. Pihak eksternal dapat memverifikasi kode sertifikat dan melihat
    status keabsahannya.
13. Dashboard menampilkan informasi sesuai peran dan tidak membocorkan
    data pengguna lain.
14. Operasi sensitif divalidasi backend dan tercatat sesuai kebutuhan
    audit.
15. Aplikasi dapat dijalankan melalui konfigurasi Docker Compose untuk
    lingkungan pengembangan.

## 14. Skenario Uji Kritis

  -----------------------------------------------------------------------
  ID                      Skenario                Hasil yang diharapkan
  ----------------------- ----------------------- -----------------------
  TC-01                   Pengguna mendaftar      Sistem menolak
                          dengan email yang sudah pendaftaran dan memberi
                          digunakan               pesan yang sesuai

  TC-02                   Peserta mencoba         Akses ditolak
                          mengakses materi kursus 
                          tanpa enrollment        

  TC-03                   Pengajar mencoba        Akses ditolak
                          mengubah kursus milik   
                          pengajar lain           

  TC-04                   Kursus Draft dibuka     Kursus tidak
                          melalui katalog publik  tampil/akses publik
                                                  ditolak

  TC-05                   Peserta mengirim        Attempt ditutup dan
                          jawaban ujian setelah   jawaban tersimpan
                          waktu habis             terakhir diproses
                                                  sesuai aturan

  TC-06                   Peserta mengirim tugas  Sistem menolak atau
                          setelah tenggat         menandai Late sesuai
                                                  konfigurasi tugas

  TC-07                   Peserta mengirim        Hanya satu hasil final
                          jawaban ujian berulang  tercatat untuk attempt
                          akibat retry jaringan   tersebut

  TC-08                   Pembayaran gagal tetapi Enrollment tidak aktif
                          peserta membuka URL     sampai pembayaran
                          sukses                  tervalidasi

  TC-09                   Peserta mencoba melihat Akses ditolak
                          nilai peserta lain      

  TC-10                   Peserta belum memenuhi  Sertifikat tidak
                          syarat kelulusan tetapi diterbitkan
                          membuka endpoint        
                          sertifikat              

  TC-11                   Kode sertifikat tidak   Halaman verifikasi
                          dikenal                 menyatakan tidak
                                                  ditemukan/tidak valid

  TC-12                   Sertifikat dibatalkan   Verifikasi menampilkan
                          administrator           status Revoked

  TC-13                   Pengguna mengunggah     Sistem menolak unggahan
                          tipe file terlarang     

  TC-14                   Administrator           Akses berikutnya
                          menonaktifkan akun yang ditolak dan sesi
                          sedang aktif            ditangani sesuai
                                                  kebijakan

  TC-15                   Pengajar mengarsipkan   Riwayat progres tetap
                          materi yang telah       konsisten dan dapat
                          memiliki progres        diaudit
                          peserta                 
  -----------------------------------------------------------------------

## 15. Asumsi, Keputusan Terbuka, dan Risiko

### 15.1 Asumsi Awal

-   EduSphere merupakan aplikasi web responsif.
-   Bahasa antarmuka awal adalah Bahasa Indonesia.
-   Peran pengguna utama adalah Administrator, Pengajar, dan Peserta
    Didik.
-   Kursus dapat disiapkan sebagai gratis atau berbayar, tetapi
    pembayaran dapat diaktifkan pada fase berikutnya.
-   Sertifikat diterbitkan secara digital oleh sistem.
-   Satu kursus memiliki satu pengajar pemilik pada MVP; co-instructor
    dapat ditambahkan kemudian.
-   Video dapat berupa file atau tautan sesuai kebijakan penyimpanan dan
    hosting.

### 15.2 Keputusan yang Harus Ditetapkan Sebelum Implementasi

  -----------------------------------------------------------------------
  Topik                   Keputusan yang          Dampak
                          dibutuhkan              
  ----------------------- ----------------------- -----------------------
  Pembayaran              Apakah MVP langsung     Enrollment, transaksi,
                          mendukung kursus        rekonsiliasi, dan
                          berbayar? Jika ya,      refund
                          payment gateway apa?    

  Penyimpanan file        Local volume, object    Biaya, keamanan,
                          storage, atau layanan   backup, dan
                          pihak ketiga?           skalabilitas

  Video                   Upload langsung atau    Pengalaman pemutar,
                          embed dari penyedia     bandwidth, dan proteksi
                          video?                  konten

  Review kursus           Apakah semua kursus     Alur publikasi dan
                          harus disetujui admin   beban operasional
                          sebelum publikasi?      

  Sertifikat              Apakah diperlukan tanda Template dan validasi
                          tangan, logo, template, sertifikat
                          atau nomor seri         
                          tertentu?               

  Penilaian               Apakah nilai akhir      Gradebook dan syarat
                          menggunakan bobot,      kelulusan
                          nilai minimum, atau     
                          keduanya?               

  Tenggat                 Apakah tugas terlambat  Aturan submission
                          diperbolehkan dan       
                          bagaimana penalti       
                          dihitung?               

  Akses pascakursus       Apakah peserta tetap    Kebijakan enrollment
                          dapat mengakses materi  dan konten
                          setelah kursus selesai? 

  Retensi data            Berapa lama data akun,  Kebijakan arsip dan
                          transaksi, tugas, dan   penghapusan
                          audit disimpan?         

  Email                   Apakah verifikasi akun  Autentikasi dan
                          dan reset password      notifikasi
                          menggunakan             
                          SMTP/provider tertentu? 
  -----------------------------------------------------------------------

### 15.3 Risiko Utama

-   **Biaya dan bandwidth video:** mitigasi melalui batas ukuran,
    kompresi/transcoding, dan layanan penyimpanan/streaming yang sesuai.
-   **Akses konten tanpa izin:** mitigasi dengan otorisasi backend dan
    URL privat/bertanda tangan.
-   **Manipulasi status pembayaran:** mitigasi dengan validasi webhook
    dan rekonsiliasi.
-   **Ketidakkonsistenan progres akibat perubahan kurikulum:** mitigasi
    dengan aturan versi/arsip materi dan snapshot progres.
-   **Sengketa nilai:** mitigasi dengan feedback, audit perubahan, dan
    riwayat penilaian.
-   **Penyalahgunaan forum:** mitigasi dengan moderasi, pelaporan, dan
    audit log.
-   **Penerbitan sertifikat yang keliru:** mitigasi dengan satu sumber
    aturan kelulusan dan validasi sebelum penerbitan.

## 16. Definisi Istilah

  -----------------------------------------------------------------------
  Istilah                             Definisi
  ----------------------------------- -----------------------------------
  LMS                                 Learning Management System,
                                      platform untuk mengelola proses
                                      pembelajaran

  Course/Kursus                       Paket pembelajaran yang memiliki
                                      kurikulum dan peserta

  Module/Modul                        Kelompok pelajaran dalam satu
                                      kursus

  Lesson/Pelajaran                    Unit pembelajaran dalam modul

  Learning Resource                   Materi atau aktivitas yang terdapat
                                      pada pelajaran

  Enrollment                          Relasi pendaftaran peserta pada
                                      kursus

  Attempt                             Satu sesi percobaan mengerjakan
                                      kuis/ujian

  Submission                          Pengumpulan jawaban atau berkas
                                      tugas

  Gradebook                           Rekap nilai peserta dalam kursus

  Completion                          Kondisi ketika seluruh persyaratan
                                      penyelesaian terpenuhi

  Certificate Verification            Proses pemeriksaan keabsahan
                                      sertifikat melalui kode unik
  -----------------------------------------------------------------------

## 17. Penutup

PRD ini menjadi baseline kebutuhan fungsional EduSphere. Sebelum
pengembangan dimulai, tim perlu memvalidasi keputusan terbuka pada
Bagian 15, menetapkan batas MVP, menyusun desain UI/UX, memfinalisasi
model data dan kontrak API, serta memecah kebutuhan menjadi user stories
dan task implementasi. Perubahan ruang lingkup setelah persetujuan PRD
perlu dicatat melalui proses change management agar konsistensi
kebutuhan, desain, implementasi, dan pengujian tetap terjaga.
