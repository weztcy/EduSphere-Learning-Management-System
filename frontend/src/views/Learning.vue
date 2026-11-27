<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRoute } from "vue-router";
import {
  BookOpen,
  CheckCircle2,
  PlayCircle,
  Lock,
  ArrowLeft,
  ArrowRight,
  Download,
  ExternalLink,
  Clock,
  ClipboardList,
  MessageCircle,
  Award,
} from "lucide-vue-next";
import { api, perform, date, upload, type Row } from "../lib/api";
import QuizRunner from "../components/QuizRunner.vue";
import DiscussionPanel from "../components/DiscussionPanel.vue";
import StatusBadge from "../components/StatusBadge.vue";
const route = useRoute(),
  cid = String(route.params.id),
  data = ref<Row | null>(null),
  tab = ref("Materi"),
  selected = ref(""),
  attempt = ref(""),
  forms = ref<Row>({}),
  uploading = ref<Row>({}),
  busy = ref(false);
const lessons = computed<Row[]>(
    () => data.value?.modules.flatMap((m: Row) => m.lessons) || [],
  ),
  lesson = computed(() => lessons.value.find((l) => l.id === selected.value)),
  index = computed(() =>
    lessons.value.findIndex((l) => l.id === selected.value),
  ),
  completed = computed(
    () =>
      new Set(data.value?.completed_lessons.map((x: Row) => x.lesson_id) || []),
  );
async function load() {
  data.value = await api("/learning/" + cid);
  if (!selected.value)
    selected.value =
      data.value!.enrollment?.last_lesson_id ||
      lessons.value.find((l) => !completed.value.has(l.id))?.id ||
      lessons.value[0]?.id;
  for (const s of data.value!.submissions)
    if (!forms.value[s.assignment_id])
      forms.value[s.assignment_id] = { content: s.content, file_id: s.file_id };
}
onMounted(() => perform(load));
function complete() {
  if (!lesson.value || busy.value) return;
  busy.value = true;
  perform(async () => {
    await api(
      "/learning/" + cid + "/lessons/" + lesson.value!.id + "/complete",
      "POST",
    );
    await load();
    if (index.value < lessons.value.length - 1)
      selected.value = lessons.value[index.value + 1].id;
  }, "Progres belajar disimpan.").finally(() => (busy.value = false));
}
function start(a: Row) {
  perform(async () => {
    const t = await api("/assessments/" + a.id + "/attempts", "POST");
    attempt.value = t.id;
  });
}
function form(id: string) {
  return forms.value[id] || (forms.value[id] = { content: "", file_id: null });
}
function submitted(id: string) {
  return data.value?.submissions.find((s: Row) => s.assignment_id === id);
}
async function attach(e: Event, id: string) {
  const file = (e.target as HTMLInputElement).files?.[0];
  if (!file) return;
  uploading.value[id] = 0;
  await perform(async () => {
    const f = await upload(cid, file, (n) => (uploading.value[id] = n));
    form(id).file_id = f.id;
    form(id).file_name = f.name;
  }, "Berkas terunggah. Kirim tugas untuk menyelesaikan pengumpulan.");
  delete uploading.value[id];
}
function submit(a: Row) {
  perform(async () => {
    await api("/assignments/" + a.id + "/submissions", "POST", form(a.id));
    await load();
  }, "Tugas berhasil dikirim.");
}
</script>
<template>
  <div v-if="!data" class="loading-state">Menyiapkan ruang belajar…</div>
  <template v-else
    ><RouterLink to="/my-courses" class="back-link">← Kursus saya</RouterLink>
    <div class="page-heading">
      <div>
        <div class="eyebrow">YOUR LEARNING JOURNEY</div>
        <h1 class="course-page-title">{{ data.title }}</h1>
        <p>{{ data.instructor_name }} · {{ data.language }}</p>
      </div>
      <div v-if="data.enrollment" class="learning-progress">
        <strong>{{ data.summary.progress }}%</strong
        ><span>perjalanan selesai</span>
        <div class="progress">
          <div
            class="progress-bar"
            :style="{ width: data.summary.progress + '%' }"
          ></div>
        </div>
      </div>
    </div>
    <div v-if="!data.enrollment" class="notice">
      Mode pratinjau pengajar. Enrollment peserta diperlukan untuk mengerjakan
      evaluasi.
    </div>
    <div v-if="data.summary.eligible" class="notice success">
      <Award :size="22" /> Selamat! Anda telah memenuhi seluruh persyaratan
      kelulusan. <RouterLink to="/certificates">Lihat sertifikat →</RouterLink>
    </div>
    <div class="page-tabs">
      <button
        v-for="t in ['Materi', 'Evaluasi', 'Tugas', 'Diskusi', 'Nilai']"
        :key="t"
        :class="{ active: tab === t }"
        @click="tab = t"
      >
        {{ t }}
      </button>
    </div>
    <div v-if="tab === 'Materi'" class="learning-columns">
      <aside class="panel lesson-navigation">
        <div class="eyebrow mb-3">KURIKULUM KURSUS</div>
        <div v-for="m in data.modules" :key="m.id">
          <h3>{{ m.title }}</h3>
          <button
            v-for="l in m.lessons"
            :key="l.id"
            :class="{ selected: selected === l.id, done: completed.has(l.id) }"
            @click="selected = l.id"
          >
            <CheckCircle2 v-if="completed.has(l.id)" :size="18" /><Lock
              v-else-if="l.locked"
              :size="18"
            /><BookOpen v-else :size="18" /><span
              >{{ l.title
              }}<small
                >{{ l.duration }} menit ·
                {{ l.required ? "Wajib" : "Opsional" }}</small
              ></span
            >
          </button>
        </div>
      </aside>
      <section class="panel lesson-content" v-if="lesson">
        <div class="eyebrow">
          PELAJARAN {{ index + 1 }} / {{ lessons.length }}
        </div>
        <h2>{{ lesson.title }}</h2>
        <div v-if="lesson.locked" class="empty-state">
          <Lock />
          <h3>Materi masih terkunci.</h3>
          <p>Selesaikan pelajaran wajib sebelumnya untuk melanjutkan.</p>
        </div>
        <template v-else
          ><p v-if="lesson.content" class="pre-line lesson-text">
            {{ lesson.content }}
          </p>
          <video
            v-if="lesson.kind === 'VIDEO'"
            controls
            preload="metadata"
            :src="lesson.file_id ? '/api/files/' + lesson.file_id : lesson.url"
            class="lesson-video"
          >
            <track kind="captions" /></video
          ><iframe
            v-if="lesson.file_id && lesson.kind === 'DOCUMENT'"
            :src="'/api/files/' + lesson.file_id"
            title="Dokumen pelajaran"
            class="document-frame"
          ></iframe
          ><a
            v-if="lesson.url && lesson.kind !== 'VIDEO'"
            :href="lesson.url"
            target="_blank"
            rel="noopener noreferrer"
            class="resource-link"
            ><ExternalLink :size="18" />Buka sumber pembelajaran</a
          ><a
            v-if="lesson.file_id && lesson.downloadable"
            :href="'/api/files/' + lesson.file_id + '?download=true'"
            class="resource-link"
            ><Download :size="18" />Unduh
            {{ lesson.kind === "PRESENTATION" ? "presentasi" : "materi" }}</a
          >
          <div class="lesson-actions">
            <button
              class="btn btn-light"
              :disabled="index === 0"
              @click="selected = lessons[index - 1].id"
            >
              <ArrowLeft :size="16" />Sebelumnya</button
            ><button
              v-if="data.enrollment"
              class="btn btn-primary"
              :disabled="busy"
              @click="complete"
            >
              <CheckCircle2 :size="18" />{{
                completed.has(lesson.id)
                  ? "Lanjutkan ke materi berikutnya"
                  : "Tandai selesai & lanjutkan"
              }}</button
            ><button
              v-else
              class="btn btn-light"
              :disabled="index === lessons.length - 1"
              @click="selected = lessons[index + 1].id"
            >
              Berikutnya <ArrowRight :size="16" />
            </button></div
        ></template>
      </section>
    </div>
    <section v-if="tab === 'Evaluasi'">
      <div v-if="!data.assessments.length" class="empty-state">
        <ClipboardList />
        <h3>Belum ada evaluasi.</h3>
      </div>
      <article v-for="a in data.assessments" :key="a.id" class="panel mb-3">
        <div class="section-heading">
          <div>
            <div class="eyebrow">
              {{ a.kind === "EXAM" ? "UJIAN" : "KUIS" }} · BOBOT {{ a.weight }}%
            </div>
            <h2>{{ a.title }}</h2>
            <p>{{ a.instructions }}</p>
          </div>
          <button
            v-if="data.enrollment"
            class="btn btn-primary"
            @click="start(a)"
          >
            Mulai / lanjutkan <ArrowRight :size="16" />
          </button>
        </div>
        <div class="detail-meta">
          <span><Clock :size="16" />{{ a.duration }} menit</span
          ><span>{{ a.max_attempts }} percobaan</span
          ><span>Nilai lulus {{ a.min_score }}</span
          ><span>{{ a.question_count }} soal</span>
        </div>
        <p v-if="a.opens_at || a.closes_at" class="small text-muted mt-3">
          Dibuka: {{ date(a.opens_at) }} · Ditutup: {{ date(a.closes_at) }}
        </p>
        <div
          class="attempt-row"
          v-for="t in data.attempts.filter(
            (t: Row) => t.assessment_id === a.id,
          )"
          :key="t.id"
        >
          <span>Percobaan {{ t.number }}</span
          ><StatusBadge :value="t.status" /><strong>{{
            t.score !== null ? t.score + "/100" : "—"
          }}</strong
          ><button class="btn btn-light btn-sm" @click="attempt = t.id">
            {{ t.status === "IN_PROGRESS" ? "Lanjutkan" : "Lihat hasil" }}
          </button>
        </div>
      </article>
    </section>
    <section v-if="tab === 'Tugas'">
      <div v-if="!data.assignments.length" class="empty-state">
        <ClipboardList />
        <h3>Belum ada tugas.</h3>
      </div>
      <article v-for="a in data.assignments" :key="a.id" class="panel mb-4">
        <div class="section-heading">
          <div>
            <div class="eyebrow">TUGAS · BOBOT {{ a.weight }}%</div>
            <h2>{{ a.title }}</h2>
          </div>
          <StatusBadge v-if="submitted(a.id)" :value="submitted(a.id).status" />
        </div>
        <p class="pre-line">{{ a.instructions }}</p>
        <a
          v-if="a.attachment_id"
          :href="'/api/files/' + a.attachment_id + '?download=true'"
          class="resource-link"
          >Unduh lampiran instruksi</a
        >
        <div class="notice">
          <Clock :size="17" />{{ date(a.due_at) }} ·
          {{
            a.allow_late
              ? "Keterlambatan diizinkan, penalti " + a.penalty + " poin"
              : "Pengumpulan setelah tenggat ditolak"
          }}
        </div>
        <div v-if="submitted(a.id)" class="small text-muted my-3">
          Dikirim {{ date(submitted(a.id).submitted_at) }}
          <div
            v-if="submitted(a.id).score !== null || submitted(a.id).feedback"
            class="grade-feedback"
          >
            <strong v-if="submitted(a.id).score !== null">
              Nilai {{ submitted(a.id).score }}/100
            </strong>
            <p v-if="submitted(a.id).feedback">{{ submitted(a.id).feedback }}</p>
          </div>
        </div>
        <form
          v-if="data.enrollment && submitted(a.id)?.status !== 'GRADED'"
          @submit.prevent="submit(a)"
          class="form-stack"
        >
          <label v-if="a.format !== 'FILE'"
            >Jawaban Anda<textarea
              class="form-control"
              v-model="form(a.id).content"
              rows="5"
              required
              maxlength="100000"
            ></textarea></label
          ><label v-if="a.format !== 'TEXT'"
            >Berkas tugas
            <small
              >({{ a.extensions }} · maks
              {{ Math.round(a.max_size / 1048576) }} MB)</small
            ><input
              type="file"
              class="form-control"
              :accept="
                a.extensions
                  .split(',')
                  .map((x: string) => '.' + x)
                  .join(',')
              "
              @change="(e) => attach(e, a.id)"
            /><span class="small text-muted">{{
              form(a.id).file_name ||
              (form(a.id).file_id
                ? "Berkas sudah terunggah"
                : "Pilih berkas untuk diunggah.")
            }}</span></label
          >
          <div v-if="uploading[a.id] !== undefined" class="notice">
            Mengunggah {{ uploading[a.id] }}%
          </div>
          <button
            class="btn btn-primary align-self-start"
            :disabled="uploading[a.id] !== undefined"
          >
            {{ submitted(a.id) ? "Kirim revisi tugas" : "Kirim tugas" }}
          </button>
        </form>
      </article>
    </section>
    <DiscussionPanel
      v-if="tab === 'Diskusi'"
      :course-id="cid"
      :manager="!data.enrollment" />
    <section v-if="tab === 'Nilai'" class="panel">
      <h2>Hasil belajar Anda</h2>
      <p class="text-muted">
        Nilai akhir dihitung setelah seluruh komponen berbobot dinilai dan
        dipublikasikan.
      </p>
      <div class="table-responsive">
        <table class="table">
          <thead>
            <tr>
              <th>Komponen</th>
              <th>Bobot</th>
              <th>Nilai</th>
              <th>Status</th>
              <th>Umpan balik</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="g in data.summary.grades" :key="g.id">
              <td>{{ g.title }}</td>
              <td>{{ g.weight }}%</td>
              <td>{{ g.score ?? "Menunggu" }}</td>
              <td>
                {{
                  g.score === null
                    ? "Belum tersedia"
                    : g.passed
                      ? "Lulus"
                      : "Belum lulus"
                }}
              </td>
              <td>{{ g.feedback || "—" }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="notice">
        Nilai akhir:
        <strong>{{
          data.summary.final_score === null ||
          data.summary.final_score === undefined
            ? "Belum tersedia"
            : Number(data.summary.final_score).toFixed(1) + "/100"
        }}</strong>
        · Ambang kelulusan {{ data.min_score }}
      </div>
    </section>
    <QuizRunner
      v-if="attempt"
      :attempt-id="attempt"
      @close="
        attempt = '';
        perform(load);
      "
      @updated="perform(load)"
  /></template>
</template>
