<script setup lang="ts">
const prompt = window.prompt.bind(window),
  confirm = window.confirm.bind(window);
import { ref, onMounted } from "vue";
import { Plus, Search, Download, ShieldCheck } from "lucide-vue-next";
import { api, apiAllPages, perform, date, type Row } from "../lib/api";
import StatusBadge from "../components/StatusBadge.vue";
import Pager from "../components/Pager.vue";
const tab = ref("Pengguna"),
  rows = ref<Row[]>([]),
  total = ref(0),
  page = ref(1),
  size = ref(20),
  q = ref(""),
  loading = ref(false),
  creating = ref(false),
  user = ref<Row>({ name: "", email: "", password: "", role: "STUDENT" }),
  settings = ref<Row>({}),
  cats = ref<Row[]>([]),
  categoryName = ref(""),
  filters = ref<Row>({
    from: "",
    to: "",
    course: "",
    category: "",
    status: "",
    user: "",
  }),
  courses = ref<Row[]>([]);
const paths: Record<string, string> = {
  Pengguna: "/admin/users",
  Kursus: "/instructor/courses",
  Kategori: "/admin/categories",
  Sertifikat: "/admin/certificates",
  Moderasi: "/admin/moderation",
  Laporan: "/admin/reports",
  Audit: "/admin/audit",
  Pengaturan: "/admin/settings",
  Transaksi: "/payments",
};
function params(csv = false) {
  const p = new URLSearchParams({ page: String(page.value), q: q.value });
  if (tab.value === "Laporan" || tab.value === "Audit")
    for (const [k, v] of Object.entries(filters.value))
      if (v)
        p.set(
          k,
          k === "from" || k === "to"
            ? new Date(
                String(v) + (k === "to" ? "T23:59:59" : "T00:00:00"),
              ).toISOString()
            : String(v),
        );
  if (csv) p.set("csv", "true");
  return p.toString();
}
async function load(p = 1) {
  page.value = p;
  loading.value = true;
  try {
    const r = await api(paths[tab.value] + "?" + params());
    if (tab.value === "Pengaturan") {
      settings.value = r;
      rows.value = [];
    } else {
      rows.value = Array.isArray(r) ? r : r.items || [];
      total.value = Array.isArray(r) ? r.length : r.total || 0;
      size.value = r.size || 20;
    }
  } finally {
    loading.value = false;
  }
}
onMounted(() =>
  perform(async () => {
    cats.value = await api("/admin/categories");
    courses.value = await apiAllPages<Row>("/instructor/courses");
    await load();
  }),
);
function change(t: string) {
  tab.value = t;
  q.value = "";
  perform(() => load());
}
function changeUser(u: Row, key: string, value: string) {
  perform(async () => {
    await api("/admin/users/" + u.id, "PATCH", { [key]: value });
    await load(page.value);
  }, "Hak akses pengguna diperbarui.");
}
function categoryEdit(c: Row, archive = false) {
  const name = archive ? c.name : prompt("Nama kategori:", c.name);
  if (name)
    perform(async () => {
      await api("/admin/categories/" + c.id, "PATCH", {
        name,
        archived: archive ? !c.archived : c.archived,
      });
      await load();
    }, "Kategori diperbarui.");
}
function revoke(c: Row) {
  const reason = prompt("Alasan pembatalan sertifikat:");
  if (reason)
    perform(async () => {
      await api("/admin/certificates/" + c.id + "/revoke", "POST", { reason });
      await load();
    }, "Sertifikat dibatalkan.");
}
function moderate(r: Row) {
  const reason = prompt("Alasan menyembunyikan diskusi:");
  if (reason)
    perform(async () => {
      await api("/discussions/" + r.thread_id, "PATCH", {
        hidden: true,
        reason,
      });
      await load();
    }, "Diskusi disembunyikan.");
}
</script>
<template>
  <div class="page-heading">
    <div>
      <div class="eyebrow">PLATFORM OPERATIONS</div>
      <h1>Kelola ruang bertumbuh.</h1>
      <p>Pengguna, konten, dan aktivitas platform dalam satu tempat.</p>
    </div>
    <ShieldCheck :size="34" class="text-primary" />
  </div>
  <div class="page-tabs">
    <button
      v-for="t in Object.keys(paths)"
      :key="t"
      :class="{ active: tab === t }"
      @click="change(t)"
    >
      {{ t }}
    </button>
  </div>
  <section class="panel">
    <div class="section-heading">
      <h2>{{ tab }}</h2>
      <button
        v-if="tab === 'Pengguna'"
        class="btn btn-primary"
        @click="creating = true"
      >
        <Plus :size="17" />Tambah pengguna</button
      ><RouterLink
        v-if="tab === 'Kursus'"
        to="/manage/new"
        class="btn btn-primary"
        ><Plus :size="17" />Buat kursus</RouterLink
      ><a
        v-if="tab === 'Laporan'"
        :href="'/api/admin/reports?' + params(true)"
        class="btn btn-primary"
        ><Download :size="17" />Ekspor CSV</a
      >
    </div>
    <form
      v-if="tab === 'Pengguna' || tab === 'Audit'"
      class="inline-form my-3"
      @submit.prevent="perform(() => load())"
    >
      <input
        v-model="q"
        class="form-control"
        :placeholder="
          tab === 'Audit'
            ? 'Cari aktor atau tindakan…'
            : 'Cari nama atau email…'
        "
        aria-label="Cari data"
      /><button class="btn btn-light"><Search :size="17" />Cari</button>
    </form>
    <form
      v-if="tab === 'Laporan' || tab === 'Audit'"
      class="report-filters"
      @submit.prevent="perform(() => load())"
    >
      <label
        >Dari tanggal<input
          v-model="filters.from"
          type="date"
          class="form-control" /></label
      ><label
        >Sampai tanggal<input
          v-model="filters.to"
          type="date"
          class="form-control" /></label
      ><template v-if="tab === 'Laporan'"
        ><label
          >Kursus<select class="form-select" v-model="filters.course">
            <option value="">Semua</option>
            <option v-for="c in courses" :key="c.id" :value="c.id">
              {{ c.title }}
            </option>
          </select></label
        ><label
          >Kategori<select class="form-select" v-model="filters.category">
            <option value="">Semua</option>
            <option v-for="c in cats" :key="c.id" :value="c.id">
              {{ c.name }}
            </option>
          </select></label
        ><label
          >Status<select class="form-select" v-model="filters.status">
            <option value="">Semua</option>
            <option>ACTIVE</option>
            <option>COMPLETED</option>
            <option>SUSPENDED</option>
            <option>CANCELLED</option>
          </select></label
        ><label
          >Peserta<input
            v-model="filters.user"
            class="form-control"
            placeholder="Nama atau email" /></label></template
      ><button class="btn btn-primary">Terapkan filter</button>
    </form>
    <form
      v-if="tab === 'Kategori'"
      class="inline-form mb-4"
      @submit.prevent="
        perform(async () => {
          await api('/admin/categories', 'POST', { name: categoryName });
          categoryName = '';
          await load();
        }, 'Kategori dibuat.')
      "
    >
      <input
        v-model="categoryName"
        required
        maxlength="100"
        class="form-control"
        placeholder="Nama kategori baru"
        aria-label="Nama kategori"
      /><button class="btn btn-primary">Tambah kategori</button>
    </form>
    <div v-if="loading" class="loading-state">Memuat data operasional…</div>
    <div v-else class="table-responsive">
      <table v-if="tab === 'Pengguna'" class="table">
        <thead>
          <tr>
            <th>Pengguna</th>
            <th>Peran</th>
            <th>Status</th>
            <th>Terdaftar</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in rows" :key="u.id">
            <td>
              <strong>{{ u.name }}</strong
              ><small class="d-block text-muted">{{ u.email }}</small>
            </td>
            <td>
              <select
                :value="u.role"
                @change="
                  (e) =>
                    changeUser(u, 'role', (e.target as HTMLSelectElement).value)
                "
                class="form-select form-select-sm"
                :aria-label="'Peran ' + u.name"
              >
                <option value="STUDENT">Peserta</option>
                <option value="INSTRUCTOR">Pengajar</option>
                <option value="ADMIN">Admin</option>
              </select>
            </td>
            <td>
              <select
                :value="u.status"
                @change="
                  (e) =>
                    changeUser(
                      u,
                      'status',
                      (e.target as HTMLSelectElement).value,
                    )
                "
                class="form-select form-select-sm"
                :aria-label="'Status ' + u.name"
              >
                <option value="ACTIVE">Aktif</option>
                <option value="INACTIVE">Nonaktif</option>
                <option value="BLOCKED">Blokir</option>
              </select>
            </td>
            <td>{{ date(u.created_at) }}</td>
          </tr>
        </tbody>
      </table>
      <table v-else-if="tab === 'Kursus'" class="table">
        <thead>
          <tr>
            <th>Kursus</th>
            <th>Pengajar</th>
            <th>Status</th>
            <th>Peserta</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in rows" :key="c.id">
            <td>
              {{ c.title
              }}<small class="d-block text-muted">{{ c.category_name }}</small>
            </td>
            <td>{{ c.instructor_name }}</td>
            <td><StatusBadge :value="c.status" /></td>
            <td>{{ c.students }}</td>
            <td>
              <RouterLink :to="'/manage/' + c.id" class="btn btn-light btn-sm"
                >Tinjau & kelola</RouterLink
              >
            </td>
          </tr>
        </tbody>
      </table>
      <table v-else-if="tab === 'Kategori'" class="table">
        <thead>
          <tr>
            <th>Kategori</th>
            <th>Kursus</th>
            <th>Status</th>
            <th>Tindakan</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in rows" :key="c.id">
            <td>{{ c.name }}</td>
            <td>{{ c.courses }}</td>
            <td>{{ c.archived ? "Diarsipkan" : "Aktif" }}</td>
            <td>
              <button
                class="btn btn-light btn-sm me-2"
                @click="categoryEdit(c)"
              >
                Edit</button
              ><button
                class="btn btn-light btn-sm me-2"
                @click="categoryEdit(c, true)"
              >
                {{ c.archived ? "Aktifkan" : "Arsipkan" }}</button
              ><button
                v-if="!Number(c.courses)"
                class="btn btn-outline-danger btn-sm"
                @click="
                  perform(async () => {
                    if (confirm('Hapus kategori?')) {
                      await api('/admin/categories/' + c.id, 'DELETE');
                      await load();
                    }
                  })
                "
              >
                Hapus
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <table v-else-if="tab === 'Sertifikat'" class="table">
        <thead>
          <tr>
            <th>Penerima</th>
            <th>Kursus</th>
            <th>Kode</th>
            <th>Status</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in rows" :key="c.id">
            <td>{{ c.student_name }}</td>
            <td>{{ c.course_title }}</td>
            <td>
              <RouterLink :to="'/verify?code=' + c.code">{{
                c.code
              }}</RouterLink>
            </td>
            <td><StatusBadge :value="c.status" /></td>
            <td>
              <button
                v-if="c.status === 'VALID'"
                class="btn btn-outline-danger btn-sm"
                @click="revoke(c)"
              >
                Batalkan
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <table v-else-if="tab === 'Laporan'" class="table">
        <thead>
          <tr>
            <th>Peserta</th>
            <th>Kursus</th>
            <th>Kategori</th>
            <th>Status</th>
            <th>Terdaftar</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in rows" :key="r.id">
            <td>
              {{ r.name
              }}<small class="d-block text-muted">{{ r.email }}</small>
            </td>
            <td>{{ r.title }}</td>
            <td>{{ r.category }}</td>
            <td><StatusBadge :value="r.status" /></td>
            <td>{{ date(r.created_at) }}</td>
          </tr>
        </tbody>
      </table>
      <table v-else-if="tab === 'Audit'" class="table">
        <thead>
          <tr>
            <th>Waktu</th>
            <th>Aktor</th>
            <th>Tindakan</th>
            <th>Detail</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in rows" :key="r.id">
            <td>{{ date(r.created_at) }}</td>
            <td>{{ r.actor || "Sistem" }}</td>
            <td>
              <code>{{ r.action }}</code>
            </td>
            <td>
              <details>
                <summary>Lihat detail</summary>
                <pre class="audit-detail">{{
                  JSON.stringify(JSON.parse(r.detail), null, 2)
                }}</pre>
              </details>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else-if="tab === 'Moderasi'">
        <article v-for="r in rows" :key="r.id" class="review-card">
          <div class="section-heading">
            <h3>{{ r.title }}</h3>
            <StatusBadge :value="r.status" />
          </div>
          <p>{{ r.reason }}</p>
          <small class="text-muted"
            >Dilaporkan oleh {{ r.name }} · {{ date(r.created_at) }}</small
          >
          <div class="d-flex gap-2 mt-3">
            <button
              v-if="r.status === 'OPEN'"
              class="btn btn-outline-danger"
              @click="moderate(r)"
            >
              Sembunyikan diskusi</button
            ><RouterLink :to="'/manage/' + r.course_id" class="btn btn-light"
              >Buka kursus</RouterLink
            >
          </div>
        </article>
      </div>
      <form
        v-else-if="tab === 'Pengaturan'"
        class="form-stack"
        @submit.prevent="
          perform(
            () => api('/admin/settings', 'PUT', settings),
            'Pengaturan disimpan.',
          )
        "
      >
        <label class="check-label"
          ><input type="checkbox" v-model="settings.require_review" />Kursus
          wajib melalui review administrator</label
        >
        <div class="notice">
          Pembayaran dinonaktifkan. SMTP, penyimpanan, dan verifikasi email
          dikonfigurasi melalui environment backend.
        </div>
        <button class="btn btn-primary align-self-start">
          Simpan pengaturan
        </button>
      </form>
      <div v-else-if="tab === 'Transaksi'" class="notice">
        Belum ada transaksi. Integrasi gateway pembayaran belum diaktifkan.
      </div>
      <div
        v-if="!rows.length && !['Pengaturan', 'Transaksi'].includes(tab)"
        class="empty-state"
      >
        <h3>Belum ada data.</h3>
        <p>Aktivitas akan tampil di sini saat platform digunakan.</p>
      </div>
    </div>
    <Pager
      v-if="['Pengguna', 'Kursus', 'Sertifikat', 'Laporan', 'Audit'].includes(tab)"
      :page="page"
      :total="total"
      :size="size"
      @change="(p) => perform(() => load(p))"
    />
  </section>
  <div v-if="creating" class="modal-backdrop-custom">
    <section
      class="modal-surface"
      role="dialog"
      aria-modal="true"
      aria-labelledby="new-user-title"
    >
      <div class="modal-heading">
        <h2 id="new-user-title">Tambah pengguna</h2>
        <button
          class="icon-button"
          aria-label="Tutup formulir"
          @click="creating = false"
        >
          ×
        </button>
      </div>
      <form
        class="form-stack"
        @submit.prevent="
          perform(async () => {
            await api('/admin/users', 'POST', user);
            creating = false;
            user = { name: '', email: '', password: '', role: 'STUDENT' };
            await load();
          }, 'Pengguna dibuat.')
        "
      >
        <label
          >Nama<input
            v-model="user.name"
            required
            maxlength="120"
            class="form-control" /></label
        ><label
          >Email<input
            v-model="user.email"
            type="email"
            required
            class="form-control" /></label
        ><label
          >Kata sandi awal<input
            v-model="user.password"
            type="password"
            required
            minlength="10"
            maxlength="72"
            autocomplete="new-password"
            class="form-control" /></label
        ><label
          >Peran<select v-model="user.role" class="form-select">
            <option value="STUDENT">Peserta</option>
            <option value="INSTRUCTOR">Pengajar</option>
            <option value="ADMIN">Administrator</option>
          </select></label
        ><button class="btn btn-primary">Buat pengguna</button>
      </form>
    </section>
  </div>
</template>
