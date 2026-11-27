<script setup lang="ts">
import { ref, onMounted, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  Plus,
  Download,
  Award,
  ShieldCheck,
  Bell,
  BookOpen,
  ArrowUpRight,
  Mail,
  User,
} from "lucide-vue-next";
import { api, session, perform, refreshUser, date, type Row } from "../lib/api";
import CourseCard from "../components/CourseCard.vue";
import StatusBadge from "../components/StatusBadge.vue";
import Pager from "../components/Pager.vue";
const route = useRoute(),
  router = useRouter(),
  mode = route.path.slice(1),
  rows = ref<Row[]>([]),
  loading = ref(true),
  total = ref(0),
  page = ref(1),
  code = ref(String(route.query.code || "")),
  certificate = ref<Row | null>(null),
  notFound = ref(false),
  profile = ref<Row>({ ...session.user }),
  currentPassword = ref(""),
  password = ref("");
const title =
  (
    {
      "my-courses":
        session.user?.role === "STUDENT"
          ? "Perjalanan belajar Anda."
          : "Pengetahuan Anda, dampak mereka.",
      certificates: "Pencapaian yang patut dirayakan.",
      notifications: "Tetap terhubung.",
      profile: "Tentang diri Anda.",
      verify: "Periksa keaslian sertifikat.",
      transactions: "Riwayat transaksi.",
      about: "Belajar. Bertumbuh. Melampaui batas.",
    } as Record<string, string>
  )[mode] || "Halaman tidak ditemukan.";
async function load(p = 1) {
  page.value = p;
  loading.value = true;
  try {
    if (mode === "my-courses") {
      const r = await api(
        session.user?.role === "STUDENT"
          ? "/enrollments"
          : "/instructor/courses?page=" + p,
      );
      rows.value = Array.isArray(r) ? r : r.items;
      total.value = Array.isArray(r) ? r.length : r.total;
    } else if (mode === "certificates") rows.value = await api("/certificates");
    else if (mode === "notifications") {
      const r = await api("/notifications?page=" + p);
      rows.value = r.items;
      total.value = r.total;
    } else if (mode === "transactions") {
      const r = await api("/payments");
      rows.value = r.items;
    }
  } finally {
    loading.value = false;
  }
}
onMounted(() => {
  perform(() => load());
  if (mode === "verify" && code.value) verify();
});
async function verify() {
  notFound.value = false;
  certificate.value = null;
  try {
    certificate.value = await api(
      "/certificates/verify/" + encodeURIComponent(code.value.trim()),
      "GET",
      undefined,
      true,
    );
  } catch {
    notFound.value = true;
  }
}
function read(n: Row) {
  perform(async () => {
    await api("/notifications/" + n.id + "/read", "POST");
    await router.push(n.link);
  });
}
</script>
<template>
  <div class="page-heading">
    <div>
      <div class="eyebrow">
        {{ mode === "verify" ? "TRUST & AUTHENTICITY" : "YOUR EDUSPHERE" }}
      </div>
      <h1>{{ title }}</h1>
      <p>
        {{
          mode === "my-courses"
            ? "Setiap pelajaran membuka cara pandang baru."
            : "Semua yang Anda butuhkan untuk melangkah lebih jauh."
        }}
      </p>
    </div>
    <RouterLink
      v-if="mode === 'my-courses' && session.user?.role !== 'STUDENT'"
      to="/manage/new"
      class="btn btn-primary"
      ><Plus :size="17" />Buat kursus</RouterLink
    >
  </div>
  <template v-if="mode === 'my-courses'"
    ><div v-if="loading" class="loading-state">Memuat kursus…</div>
    <div v-else-if="!rows.length" class="empty-state">
      <BookOpen :size="35" />
      <h3>Mulai bab berikutnya.</h3>
      <p>
        {{
          session.user?.role === "STUDENT"
            ? "Belum ada kursus yang diikuti."
            : "Belum ada kursus yang dibuat."
        }}
      </p>
      <RouterLink
        :to="session.user?.role === 'STUDENT' ? '/catalog' : '/manage/new'"
        class="btn btn-primary"
        >{{
          session.user?.role === "STUDENT"
            ? "Jelajahi katalog"
            : "Buat kursus pertama"
        }}</RouterLink
      >
    </div>
    <div class="course-grid">
      <div v-for="(c, i) in rows" :key="c.id">
        <CourseCard
          :course="c"
          :index="i"
          :learning="session.user?.role === 'STUDENT'"
          :manage="session.user?.role !== 'STUDENT'"
        />
        <div class="mt-2"><StatusBadge :value="c.status" /></div>
      </div>
    </div>
    <Pager
      v-if="session.user?.role !== 'STUDENT'"
      :page="page"
      :total="total"
      :size="20"
      @change="(p) => perform(() => load(p))"
  /></template>
  <template v-else-if="mode === 'certificates'"
    ><div v-if="!rows.length && !loading" class="empty-state">
      <Award :size="40" />
      <h3>Pencapaian berikutnya menantimu.</h3>
      <p>Selesaikan materi dan evaluasi wajib untuk memperoleh sertifikat.</p>
      <RouterLink to="/my-courses" class="btn btn-primary"
        >Lanjutkan belajar</RouterLink
      >
    </div>
    <div class="certificate-grid">
      <article v-for="c in rows" :key="c.id" class="certificate-card">
        <Award :size="42" />
        <div class="eyebrow mt-4">CERTIFICATE OF COMPLETION</div>
        <h2>{{ c.course_title }}</h2>
        <p>{{ c.student_name }}</p>
        <StatusBadge :value="c.status" /><small class="d-block mt-3"
          >Terbit {{ date(c.issued_at) }}</small
        ><code class="d-block mt-2">{{ c.code }}</code>
        <div class="d-flex gap-2 mt-4">
          <a
            v-if="c.status === 'VALID'"
            :href="'/api/certificates/' + c.id + '/download'"
            class="btn btn-primary"
            ><Download :size="16" />Unduh PDF</a
          ><RouterLink :to="'/verify?code=' + c.code" class="btn btn-light"
            >Verifikasi</RouterLink
          >
        </div>
      </article>
    </div></template
  >
  <template v-else-if="mode === 'notifications'"
    ><div class="panel">
      <div
        v-for="n in rows"
        :key="n.id"
        class="notification-item"
        :class="{ unread: !n.is_read }"
      >
        <span class="stat-icon"><Bell :size="19" /></span>
        <div>
          <strong>{{ n.message }}</strong
          ><small>{{ date(n.created_at) }}</small>
        </div>
        <button class="btn btn-light btn-sm" @click="read(n)">
          {{ n.is_read ? "Buka" : "Baca & buka" }} <ArrowUpRight :size="15" />
        </button>
      </div>
      <div v-if="!rows.length" class="empty-state">
        <Bell />
        <h3>Anda sudah mengikuti kabar terbaru.</h3>
      </div>
    </div>
    <Pager
      :page="page"
      :total="total"
      :size="20"
      @change="(p) => perform(() => load(p))"
  /></template>
  <template v-else-if="mode === 'profile'"
    ><div class="profile-columns">
      <section class="panel">
        <h2>Profil Anda</h2>
        <form
          class="form-stack mt-4"
          @submit.prevent="
            perform(async () => {
              await api('/users/me', 'PATCH', {
                name: profile.name,
                bio: profile.bio,
              });
              await refreshUser();
            }, 'Profil diperbarui.')
          "
        >
          <label
            >Nama lengkap<input
              v-model="profile.name"
              required
              class="form-control"
              maxlength="120" /></label
          ><label
            >Email<input
              :value="session.user?.email"
              disabled
              class="form-control" /></label
          ><label
            >Bio<textarea
              v-model="profile.bio"
              maxlength="3000"
              rows="4"
              class="form-control"
              placeholder="Ceritakan sedikit tentang diri Anda…"
            ></textarea></label
          ><button class="btn btn-primary align-self-start">
            Simpan profil
          </button>
        </form>
        <div v-if="!session.user?.verified" class="notice mt-4">
          Email belum diverifikasi.
          <button
            class="btn btn-link"
            @click="
              perform(
                () => api('/auth/resend-verification', 'POST'),
                'Email verifikasi dikirim.',
              )
            "
          >
            Kirim ulang verifikasi
          </button>
        </div>
      </section>
      <section class="panel">
        <h2>Ubah kata sandi</h2>
        <p class="text-muted">Perubahan mengakhiri semua sesi akun Anda.</p>
        <form
          class="form-stack"
          @submit.prevent="
            perform(async () => {
              await api('/users/me/password', 'POST', {
                current_password: currentPassword,
                password,
              });
              session.user = null;
              await router.push('/login');
            }, 'Kata sandi diperbarui.')
          "
        >
          <label
            >Kata sandi saat ini<input
              type="password"
              v-model="currentPassword"
              required
              autocomplete="current-password"
              class="form-control" /></label
          ><label
            >Kata sandi baru<input
              type="password"
              v-model="password"
              required
              minlength="10"
              maxlength="72"
              autocomplete="new-password"
              class="form-control" /></label
          ><button class="btn btn-primary align-self-start">
            Ubah kata sandi
          </button>
        </form>
      </section>
    </div></template
  >
  <template v-else-if="mode === 'verify'"
    ><section class="panel verification-panel">
      <ShieldCheck :size="45" />
      <h2 class="mt-4">Pencapaian yang bisa dipercaya.</h2>
      <p class="text-muted">
        Masukkan kode unik yang tercantum pada sertifikat EduSphere.
      </p>
      <form @submit.prevent="verify" class="inline-form my-4">
        <input
          v-model="code"
          required
          maxlength="40"
          class="form-control"
          placeholder="EDU-…"
          aria-label="Kode verifikasi"
        /><button class="btn btn-primary">Verifikasi</button>
      </form>
      <div v-if="notFound" class="notice danger">
        Sertifikat tidak ditemukan atau kode tidak valid.
      </div>
      <div
        v-if="certificate"
        class="verified-result"
        :class="{ revoked: certificate.status === 'REVOKED' }"
      >
        <StatusBadge :value="certificate.status" />
        <h3 class="mt-3">
          {{
            certificate.status === "VALID"
              ? "Sertifikat ini valid."
              : "Sertifikat ini telah dibatalkan."
          }}
        </h3>
        <dl>
          <dt>Nama peserta</dt>
          <dd>{{ certificate.student_name }}</dd>
          <dt>Kursus</dt>
          <dd>{{ certificate.course_title }}</dd>
          <dt>Pengajar</dt>
          <dd>{{ certificate.instructor_name }}</dd>
          <dt>Tanggal terbit</dt>
          <dd>{{ date(certificate.issued_at) }}</dd>
        </dl>
      </div>
    </section></template
  >
  <div v-else-if="mode === 'transactions'" class="panel empty-state">
    <h2>Belajar dimulai tanpa biaya.</h2>
    <p>
      Pembayaran dinonaktifkan. Riwayat transaksi akan tersedia setelah gateway
      pembayaran dikonfigurasi.
    </p>
  </div>
  <div v-else-if="mode === 'about'" class="panel about-panel">
    <div class="brand-symbol"><BookOpen :size="25" /></div>
    <h2 class="mt-4">Ruang untuk rasa ingin tahu.</h2>
    <p>
      EduSphere menghubungkan peserta, pengajar, dan pengetahuan dalam satu
      pengalaman pembelajaran. Dari materi terstruktur, evaluasi, hingga
      diskusi, setiap langkah dirancang untuk membantu Anda berkembang.
    </p>
    <div class="form-grid three mt-4">
      <div>
        <h3>Belajar dengan arah.</h3>
        <p>Kurikulum modular dan progres yang jelas.</p>
      </div>
      <div>
        <h3>Praktikkan pemahaman.</h3>
        <p>Kuis, ujian, tugas, dan umpan balik pengajar.</p>
      </div>
      <div>
        <h3>Rayakan pencapaian.</h3>
        <p>Sertifikat digital dengan verifikasi publik.</p>
      </div>
    </div>
    <RouterLink to="/catalog" class="btn btn-primary mt-3"
      >Temukan kursus Anda <ArrowUpRight :size="17"
    /></RouterLink>
  </div>
  <div v-else class="empty-state">
    <h2>Halaman tidak ditemukan.</h2>
    <RouterLink to="/">Kembali ke beranda</RouterLink>
  </div>
</template>
