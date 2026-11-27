<script setup lang="ts">
const prompt = window.prompt.bind(window),
  confirm = window.confirm.bind(window);
import { ref, onMounted, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { Save, Send, Eye, Plus, Download } from "lucide-vue-next";
import {
  api,
  apiAllPages,
  session,
  perform,
  toast,
  upload,
  date,
  type Row,
} from "../lib/api";
import CurriculumEditor from "../components/CurriculumEditor.vue";
import EvaluationEditor from "../components/EvaluationEditor.vue";
import DiscussionPanel from "../components/DiscussionPanel.vue";
import StatusBadge from "../components/StatusBadge.vue";
import Pager from "../components/Pager.vue";
const route = useRoute(),
  router = useRouter(),
  cid = String(route.params.id),
  isNew = cid === "new",
  course = ref<Row | null>(null),
  room = ref<Row>({ assessments: [], assignments: [] }),
  cats = ref<Row[]>([]),
  catalog = ref<Row[]>([]),
  prerequisites = ref<string[]>([]),
  tab = ref("Informasi"),
  queue = ref<Row>({ submissions: [], attempts: [] }),
  participants = ref<Row>({ items: [], total: 0 }),
  participantPage = ref(1),
  analytics = ref<Row>({}),
  busy = ref(false),
  grading = ref<Row | null>(null),
  attemptReview = ref<Row | null>(null);
async function load() {
  if (isNew) {
    course.value = {
      title: "",
      summary: "",
      description: "",
      objectives: "",
      category_id: cats.value[0]?.id || "",
      level: "Pemula",
      language: "Bahasa Indonesia",
      duration: 60,
      price: 0,
      min_score: 70,
      sequential: false,
    };
    return;
  }
  course.value = await api("/courses/" + cid);
  prerequisites.value = course.value!.prerequisites.map((p: Row) => p.id);
  room.value = await api("/learning/" + cid);
}
async function loadQueue() {
  queue.value = await api("/courses/" + cid + "/review-queue");
}
async function loadParticipants(p = 1) {
  participantPage.value = p;
  participants.value = await api("/courses/" + cid + "/participants?page=" + p);
}
onMounted(() =>
  perform(async () => {
    [cats.value, catalog.value] = await Promise.all([
      api("/categories"),
      isNew ? [] : apiAllPages<Row>("/courses?size=50"),
    ]);
    await load();
  }),
);
async function save() {
  busy.value = true;
  await perform(async () => {
    const r = await api(
      isNew ? "/instructor/courses" : "/instructor/courses/" + cid,
      isNew ? "POST" : "PUT",
      course.value,
    );
    if (isNew) {
      await router.replace("/manage/" + r.id);
    } else {
      await api("/instructor/courses/" + cid + "/prerequisites", "PUT", {
        ids: prerequisites.value,
      });
      await load();
    }
  }, "Kursus disimpan.");
  busy.value = false;
}
function status(value: string) {
  let reason = "";
  if (value === "REJECTED") {
    reason = prompt("Alasan penolakan:") || "";
    if (!reason) return;
  }
  perform(async () => {
    await api("/instructor/courses/" + cid + "/status", "POST", {
      status: value,
      reason,
    });
    await load();
  }, "Status kursus diperbarui.");
}
function changeTab(t: string) {
  tab.value = t;
  if (t === "Penilaian") perform(loadQueue);
  if (t === "Peserta") {
    perform(async () => {
      [analytics.value] = await Promise.all([
        api("/courses/" + cid + "/analytics"),
        loadParticipants(),
      ]);
    });
  }
}
function grade(s: Row, kind: string) {
  grading.value = {
    ...s,
    kind,
    score: s.score ?? 0,
    reason: "Penilaian berdasarkan hasil pekerjaan",
    feedback: s.feedback || "",
    status: "GRADED",
  };
}
async function review(t: Row) {
  await perform(async () => {
    attemptReview.value = await api("/attempts/" + t.id);
  });
}
function saveGrade() {
  perform(async () => {
    const g = grading.value!;
    await api(
      "/" +
        (g.kind === "submission" ? "submissions" : "attempts") +
        "/" +
        g.id +
        "/grade",
      "POST",
      g,
    );
    grading.value = null;
    await loadQueue();
    await load();
  }, "Penilaian dipublikasikan.");
}
async function thumbnail(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0];
  if (f)
    perform(async () => {
      const file = await upload(cid, f);
      course.value!.thumbnail_id = file.id;
      toast("Thumbnail terunggah. Simpan informasi kursus untuk menerapkan.");
    });
}
</script>
<template>
  <div v-if="!course" class="loading-state">Memuat studio pengajar…</div>
  <template v-else
    ><RouterLink to="/my-courses" class="back-link">← Kelola kursus</RouterLink>
    <div class="page-heading">
      <div>
        <div class="eyebrow">INSTRUCTOR STUDIO</div>
        <h1>{{ isNew ? "Bagikan pengetahuan Anda." : course.title }}</h1>
        <p>
          {{
            isNew
              ? "Mulai dengan informasi dasar, lalu susun kurikulum pembelajaran."
              : "Bangun pengalaman belajar yang terstruktur dan bermakna."
          }}
        </p>
      </div>
      <StatusBadge v-if="!isNew" :value="course.status" />
    </div>
    <div v-if="course.review_note" class="notice">
      Catatan review: {{ course.review_note }}
    </div>
    <div v-if="!isNew" class="page-tabs">
      <button
        v-for="t in [
          'Informasi',
          'Kurikulum',
          'Evaluasi',
          'Tugas',
          'Penilaian',
          'Peserta',
          'Diskusi',
        ]"
        :key="t"
        :class="{ active: tab === t }"
        @click="changeTab(t)"
      >
        {{ t }}
      </button>
    </div>
    <section v-if="tab === 'Informasi'" class="panel">
      <form class="form-stack" @submit.prevent="save">
        <div class="section-heading">
          <h2>Informasi kursus</h2>
          <button class="btn btn-primary" :disabled="busy">
            <Save :size="16" />{{ busy ? "Menyimpan…" : "Simpan kursus" }}
          </button>
        </div>
        <label
          >Judul kursus<input
            v-model="course.title"
            required
            maxlength="200"
            class="form-control"
            placeholder="Apa yang akan Anda ajarkan?" /></label
        ><label
          >Ringkasan<input
            v-model="course.summary"
            maxlength="500"
            class="form-control" /></label
        ><label
          >Deskripsi<textarea
            v-model="course.description"
            rows="5"
            maxlength="30000"
            class="form-control"
          ></textarea></label
        ><label
          >Tujuan pembelajaran (satu per baris)<textarea
            v-model="course.objectives"
            rows="3"
            maxlength="5000"
            class="form-control"
          ></textarea>
        </label>
        <div class="form-grid three">
          <label
            >Kategori<select
              v-model="course.category_id"
              required
              class="form-select"
            >
              <option v-for="c in cats" :value="c.id" :key="c.id">
                {{ c.name }}
              </option>
            </select></label
          ><label
            >Tingkat<select v-model="course.level" class="form-select">
              <option>Pemula</option>
              <option>Menengah</option>
              <option>Lanjutan</option>
            </select></label
          ><label
            >Bahasa<input
              v-model="course.language"
              required
              maxlength="40"
              class="form-control"
          /></label>
        </div>
        <div class="form-grid three">
          <label
            >Estimasi durasi (menit)<input
              v-model.number="course.duration"
              type="number"
              min="1"
              max="100000"
              required
              class="form-control" /></label
          ><label
            >Harga (Rp; 0 = gratis)<input
              v-model.number="course.price"
              type="number"
              min="0"
              max="1000000000"
              class="form-control"
              required
            /><small>Pembayaran belum diaktifkan.</small></label
          ><label
            >Nilai minimum kursus<input
              v-model.number="course.min_score"
              type="number"
              min="0"
              max="100"
              class="form-control"
              required
          /></label>
        </div>
        <label class="check-label"
          ><input v-model="course.sequential" type="checkbox" />Wajib
          menyelesaikan materi secara berurutan</label
        ><template v-if="!isNew"
          ><label
            >Thumbnail kursus<input
              type="file"
              accept="image/png,image/jpeg"
              class="form-control"
              @change="thumbnail" /><img
              v-if="course.thumbnail_id"
              :src="'/api/files/' + course.thumbnail_id"
              class="thumbnail-preview"
              alt="Thumbnail kursus" /></label
          ><label
            >Kursus prasyarat<select
              multiple
              v-model="prerequisites"
              class="form-select"
            >
              <option
                v-for="c in catalog.filter((c) => c.id !== cid)"
                :key="c.id"
                :value="c.id"
              >
                {{ c.title }}
              </option></select
            ><small
              >Gunakan Ctrl / Cmd untuk memilih lebih dari satu.</small
            ></label
          ></template
        >
      </form>
    </section>
    <div v-if="tab === 'Informasi' && !isNew" class="panel mt-4">
      <h2>Publikasi & review</h2>
      <p class="text-muted">
        Simpan perubahan sebelum mengajukan review. Metadata, kurikulum, dan
        bobot penilaian akan diperiksa backend.
      </p>
      <div class="d-flex flex-wrap gap-2">
        <RouterLink :to="'/learn/' + cid" class="btn btn-light"
          ><Eye :size="17" />Pratinjau</RouterLink
        ><button class="btn btn-primary" @click="status('PENDING_REVIEW')">
          <Send :size="16" />Ajukan review</button
        ><button
          v-if="course.can_publish"
          class="btn btn-success"
          @click="status('PUBLISHED')"
        >
          {{
            session.user?.role === "ADMIN"
              ? "Setujui & terbitkan"
              : "Terbitkan kursus"
          }}</button
        ><button
          v-if="session.user?.role === 'ADMIN'"
          class="btn btn-outline-danger"
          @click="status('REJECTED')"
        >
          Tolak kursus</button
        ><button class="btn btn-light" @click="status('ARCHIVED')">
          Arsipkan</button
        ><button class="btn btn-light" @click="status('DRAFT')">
          Kembalikan ke draft
        </button>
      </div>
    </div>
    <CurriculumEditor
      v-if="tab === 'Kurikulum'"
      :course="course"
      @updated="perform(load)"
    /><EvaluationEditor
      v-if="tab === 'Evaluasi'"
      :course-id="cid"
      mode="assessments"
      :items="room.assessments"
      @updated="perform(load)"
    /><EvaluationEditor
      v-if="tab === 'Tugas'"
      :course-id="cid"
      mode="assignments"
      :items="room.assignments"
      @updated="perform(load)"
    />
    <section v-if="tab === 'Penilaian'" class="panel">
      <h2>Penilaian & umpan balik</h2>
      <h3 class="mt-4">Pengumpulan tugas</h3>
      <div v-if="!queue.submissions.length" class="quiet-state">
        Belum ada tugas yang dikumpulkan.
      </div>
      <article v-for="s in queue.submissions" :key="s.id" class="review-card">
        <div class="section-heading">
          <div>
            <strong>{{ s.name }} · {{ s.title }}</strong
            ><small class="d-block text-muted">{{
              date(s.submitted_at)
            }}</small>
          </div>
          <StatusBadge :value="s.status" />
        </div>
        <p class="pre-line">{{ s.content }}</p>
        <a
          v-if="s.file_id"
          :href="'/api/files/' + s.file_id + '?download=true'"
          class="resource-link"
          ><Download :size="16" />Unduh lampiran</a
        ><button
          class="btn btn-primary btn-sm mt-2"
          @click="grade(s, 'submission')"
        >
          {{ s.score === null ? "Beri nilai" : "Koreksi nilai" }}
        </button>
      </article>
      <h3 class="mt-4">Hasil evaluasi</h3>
      <div v-if="!queue.attempts.length" class="quiet-state">
        Belum ada evaluasi yang dikirim.
      </div>
      <article v-for="t in queue.attempts" :key="t.id" class="attempt-row">
        <span>{{ t.name }} · {{ t.title }} #{{ t.number }}</span
        ><StatusBadge :value="t.status" /><strong>{{ t.score ?? "—" }}</strong
        ><button class="btn btn-light btn-sm" @click="review(t)">
          Tinjau jawaban</button
        ><button class="btn btn-primary btn-sm" @click="grade(t, 'attempt')">
          Nilai
        </button>
      </article>
    </section>
    <section v-if="tab === 'Peserta'" class="panel">
      <div class="section-heading">
        <h2>Peserta & hasil belajar</h2>
        <a
          :href="'/api/courses/' + cid + '/analytics?csv=true'"
          class="btn btn-light"
          ><Download :size="16" />Ekspor CSV</a
        >
      </div>
      <div class="stats-grid">
        <article class="stat-card">
          <div>
            <span>Peserta terdaftar</span
            ><strong>{{ analytics.total || 0 }}</strong>
          </div>
        </article>
        <article class="stat-card">
          <div>
            <span>Lulusan</span><strong>{{ analytics.completed || 0 }}</strong>
          </div>
        </article>
        <article class="stat-card">
          <div>
            <span>Tingkat penyelesaian</span
            ><strong>{{ analytics.completion_rate || 0 }}%</strong>
          </div>
        </article>
        <article class="stat-card">
          <div>
            <span>Rata-rata evaluasi</span
            ><strong>{{
              analytics.average_score == null
                ? "—"
                : Number(analytics.average_score || 0).toFixed(1)
            }}</strong>
          </div>
        </article>
      </div>
      <div class="table-responsive">
        <table class="table">
          <thead>
            <tr>
              <th>Peserta</th>
              <th>Status</th>
              <th>Progres</th>
              <th>Nilai akhir</th>
              <th v-if="session.user?.role === 'ADMIN'">Tindakan</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in participants.items" :key="p.id">
              <td>
                {{ p.name
                }}<small class="d-block text-muted">{{ p.email }}</small>
              </td>
              <td><StatusBadge :value="p.status" /></td>
              <td>{{ p.summary.progress }}%</td>
              <td>
                {{
                  p.summary.final_score === null
                    ? "Menunggu"
                    : Number(p.summary.final_score).toFixed(1)
                }}
              </td>
              <td v-if="session.user?.role === 'ADMIN'">
                <button
                  v-if="p.status !== 'COMPLETED'"
                  class="btn btn-light btn-sm"
                  @click="
                    perform(async () => {
                      const reason = prompt('Alasan perubahan enrollment');
                      if (reason) {
                        await api('/admin/enrollments/' + p.id, 'PATCH', {
                          status:
                            p.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE',
                          reason,
                        });
                        await loadParticipants(participantPage);
                      }
                    })
                  "
                >
                  {{ p.status === "ACTIVE" ? "Suspensi" : "Aktifkan" }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <Pager
        :page="participantPage"
        :total="participants.total"
        :size="20"
        @change="(p) => perform(() => loadParticipants(p))"
      />
    </section>
    <DiscussionPanel v-if="tab === 'Diskusi'" :course-id="cid" manager />
    <div v-if="grading" class="modal-backdrop-custom">
      <section
        class="modal-surface"
        role="dialog"
        aria-modal="true"
        aria-labelledby="grading-title"
      >
        <div class="modal-heading">
          <h2 id="grading-title">Penilaian — {{ grading.name }}</h2>
          <button
            class="icon-button"
            @click="grading = null"
            aria-label="Tutup penilaian"
          >
            ×
          </button>
        </div>
        <form @submit.prevent="saveGrade" class="form-stack">
          <label
            >Nilai (0–100)<input
              v-model.number="grading.score"
              required
              type="number"
              min="0"
              max="100"
              class="form-control" /></label
          ><label v-if="grading.kind === 'submission'"
            >Tindakan<select v-model="grading.status" class="form-select">
              <option value="GRADED">Publikasikan nilai</option>
              <option value="RETURNED">Kembalikan untuk revisi</option>
            </select></label
          >
          <div v-if="grading.late" class="notice">
            Penalti keterlambatan {{ grading.penalty }} poin akan dikurangi
            otomatis.
          </div>
          <label
            >Umpan balik<textarea
              v-model="grading.feedback"
              class="form-control"
              rows="4"
            ></textarea></label
          ><label
            >Alasan penilaian / koreksi<input
              v-model="grading.reason"
              required
              class="form-control"
              maxlength="2000" /></label
          ><button class="btn btn-primary">Simpan penilaian</button>
        </form>
      </section>
    </div>
    <div v-if="attemptReview" class="modal-backdrop-custom">
      <section
        class="modal-surface wide"
        role="dialog"
        aria-modal="true"
        aria-label="Tinjauan jawaban"
      >
        <div class="modal-heading">
          <h2>{{ attemptReview.title }}</h2>
          <button
            class="icon-button"
            @click="attemptReview = null"
            aria-label="Tutup tinjauan"
          >
            ×
          </button>
        </div>
        <div
          v-for="(q, i) in attemptReview.questions"
          :key="q.id"
          class="question-editor"
        >
          <h3>{{ Number(i) + 1 }}. {{ q.text }}</h3>
          <div v-if="q.type === 'SHORT'" class="pre-line">
            {{ attemptReview.answers[q.id] || "(Tidak dijawab)" }}
          </div>
          <div v-else>
            <p>
              Jawaban:
              {{
                (attemptReview.answers[q.id] || [])
                  .map((n: number) => q.options[n])
                  .join(", ") || "(Tidak dijawab)"
              }}
            </p>
            <p class="text-success">
              Kunci: {{ q.correct.map((n: number) => q.options[n]).join(", ") }}
            </p>
          </div>
        </div>
      </section>
    </div></template
  >
</template>
