<script setup lang="ts">
import { ref } from "vue";
import { Plus, Trash2, ClipboardList } from "lucide-vue-next";
import { api, perform, iso, upload, type Row } from "../lib/api";
const props = defineProps<{
    courseId: string;
    mode: "assessments" | "assignments";
    items: Row[];
  }>(),
  emit = defineEmits<{ updated: [] }>();
const open = ref(false),
  busy = ref(false),
  form = ref<Row>({}),
  options = ref<Row>({});
function newQuestion() {
  return {
    text: "",
    type: "SINGLE",
    weight: 1,
    options: ["", ""],
    correct: [0],
    explanation: "",
  };
}
function create() {
  form.value = {
    title: "",
    instructions: "",
    kind: "QUIZ",
    duration: 20,
    max_attempts: 3,
    min_score: 70,
    required: true,
    weight: 50,
    opens_at: "",
    closes_at: "",
    randomize: false,
    reveal: "IMMEDIATE",
    questions: [newQuestion()],
    due_at: "",
    allow_late: false,
    penalty: 0,
    format: "BOTH",
    max_size: 10485760,
    extensions: "pdf,docx,pptx,txt,zip",
  };
  open.value = true;
}
function changeType(q: Row) {
  q.options = q.type === "BOOLEAN" ? ["Benar", "Salah"] : ["", ""];
  q.correct = [0];
}
function choose(q: Row, i: number) {
  if (q.type === "MULTIPLE")
    q.correct = q.correct.includes(i)
      ? q.correct.filter((x: number) => x !== i)
      : [...q.correct, i];
  else q.correct = [i];
}
async function save() {
  busy.value = true;
  await perform(async () => {
    const b = { ...form.value };
    for (const k of ["opens_at", "closes_at", "due_at"]) b[k] = iso(b[k]);
    await api("/courses/" + props.courseId + "/" + props.mode, "POST", b);
    open.value = false;
    emit("updated");
  }, "Aktivitas evaluasi dibuat.");
  busy.value = false;
}
function archive(item: Row) {
  if (
    confirm(
      "Arsipkan aktivitas untuk enrollment baru? Riwayat peserta tetap disimpan.",
    )
  )
    perform(async () => {
      await api("/" + props.mode + "/" + item.id, "DELETE");
      emit("updated");
    }, "Aktivitas diarsipkan.");
}
</script>
<template>
  <div class="panel">
    <div class="section-heading">
      <div>
        <h2>
          {{ mode === "assessments" ? "Kuis & ujian" : "Tugas pembelajaran" }}
        </h2>
        <p>
          Jumlah seluruh bobot evaluasi dan tugas harus 100% saat publikasi.
        </p>
      </div>
      <button class="btn btn-primary" @click="create">
        <Plus :size="17" />{{
          mode === "assessments" ? "Buat evaluasi" : "Buat tugas"
        }}
      </button>
    </div>
    <div v-for="item in items" :key="item.id" class="editor-lesson-row">
      <ClipboardList :size="21" /><span
        ><strong>{{ item.title }}</strong
        ><small
          >Bobot {{ item.weight }}% · Nilai minimum {{ item.min_score }} ·
          {{ item.required ? "Wajib" : "Opsional" }}</small
        ></span
      ><button class="btn btn-light btn-sm" @click="archive(item)">
        Arsipkan
      </button>
    </div>
    <div v-if="!items.length" class="empty-state">
      <ClipboardList />
      <h3>Rancang aktivitas pertama.</h3>
      <p>Berikan kesempatan peserta untuk menerapkan pemahamannya.</p>
    </div>
  </div>
  <div v-if="open" class="modal-backdrop-custom">
    <section
      class="modal-surface wide"
      role="dialog"
      aria-modal="true"
      aria-labelledby="evaluation-title"
    >
      <div class="modal-heading">
        <h2 id="evaluation-title">
          {{ mode === "assessments" ? "Buat kuis / ujian" : "Buat tugas" }}
        </h2>
        <button
          class="icon-button"
          @click="open = false"
          aria-label="Tutup editor"
        >
          ×
        </button>
      </div>
      <form class="form-stack" @submit.prevent="save">
        <label
          >Judul<input
            v-model="form.title"
            required
            maxlength="200"
            class="form-control" /></label
        ><label
          >Instruksi<textarea
            v-model="form.instructions"
            rows="3"
            class="form-control"
            :required="mode === 'assignments'"
          ></textarea>
        </label>
        <div class="form-grid three">
          <label
            >Bobot (%)<input
              v-model.number="form.weight"
              type="number"
              min="0"
              max="100"
              required
              class="form-control" /></label
          ><label
            >Nilai minimum<input
              v-model.number="form.min_score"
              type="number"
              min="0"
              max="100"
              required
              class="form-control" /></label
          ><label class="check-label"
            ><input type="checkbox" v-model="form.required" />Aktivitas
            wajib</label
          >
        </div>
        <template v-if="mode === 'assessments'"
          ><div class="form-grid three">
            <label
              >Jenis<select v-model="form.kind" class="form-select">
                <option value="QUIZ">Kuis</option>
                <option value="EXAM">Ujian</option>
              </select></label
            ><label
              >Durasi (menit)<input
                v-model.number="form.duration"
                required
                type="number"
                min="1"
                max="240"
                class="form-control" /></label
            ><label
              >Batas percobaan<input
                v-model.number="form.max_attempts"
                type="number"
                min="1"
                max="100"
                required
                class="form-control"
            /></label>
          </div>
          <div class="form-grid">
            <label
              >Dibuka pada<input
                v-model="form.opens_at"
                type="datetime-local"
                class="form-control" /></label
            ><label
              >Ditutup pada<input
                v-model="form.closes_at"
                type="datetime-local"
                class="form-control"
            /></label>
          </div>
          <div class="form-grid">
            <label
              >Publikasi hasil<select v-model="form.reveal" class="form-select">
                <option value="IMMEDIATE">Setelah submit</option>
                <option value="AFTER_END">Setelah jadwal berakhir</option>
                <option value="NEVER">Tidak ditampilkan</option>
              </select></label
            ><label class="check-label"
              ><input type="checkbox" v-model="form.randomize" />Acak soal dan
              pilihan</label
            >
          </div>
          <section
            v-for="(q, i) in form.questions"
            :key="i"
            class="question-editor"
          >
            <div class="d-flex justify-content-between mb-3">
              <strong>Soal {{ Number(i) + 1 }}</strong
              ><button
                type="button"
                class="icon-button"
                :disabled="form.questions.length === 1"
                aria-label="Hapus soal"
                @click="form.questions.splice(i, 1)"
              >
                <Trash2 :size="17" />
              </button>
            </div>
            <div class="form-grid">
              <label
                >Tipe soal<select
                  v-model="q.type"
                  class="form-select"
                  @change="changeType(q)"
                >
                  <option value="SINGLE">Pilihan tunggal</option>
                  <option value="MULTIPLE">Pilihan jamak</option>
                  <option value="BOOLEAN">Benar / Salah</option>
                  <option value="SHORT">Jawaban singkat (manual)</option>
                </select></label
              ><label
                >Bobot poin<input
                  v-model.number="q.weight"
                  type="number"
                  min="1"
                  max="100"
                  class="form-control"
                  required
              /></label>
            </div>
            <label class="w-100 mt-3"
              >Pertanyaan<textarea
                v-model="q.text"
                required
                rows="2"
                class="form-control"
              ></textarea></label
            ><template v-if="q.type !== 'SHORT'"
              ><p class="small text-muted mt-3">
                Centang kunci jawaban yang benar.
              </p>
              <div
                v-for="(_, j) in q.options"
                :key="j"
                class="inline-form mb-2"
              >
                <input
                  type="checkbox"
                  :checked="q.correct.includes(j)"
                  :aria-label="'Jawaban benar opsi ' + (Number(j) + 1)"
                  @change="choose(q, Number(j))"
                /><input
                  v-model="q.options[j]"
                  required
                  maxlength="1000"
                  class="form-control"
                  :aria-label="'Pilihan ' + (Number(j) + 1)"
                />
              </div>
              <button
                v-if="q.type !== 'BOOLEAN' && q.options.length < 10"
                type="button"
                class="btn btn-light btn-sm"
                @click="q.options.push('')"
              >
                Tambah pilihan
              </button></template
            ><label class="w-100 mt-3"
              >Pembahasan<textarea
                v-model="q.explanation"
                class="form-control"
                rows="2"
              ></textarea>
            </label>
          </section>
          <button
            type="button"
            class="btn btn-light align-self-start"
            @click="form.questions.push(newQuestion())"
          >
            <Plus :size="17" />Tambah soal
          </button></template
        >
        <template v-else
          ><label
            >Lampiran instruksi (opsional)<input
              type="file"
              class="form-control"
              accept=".pdf,.docx,.pptx,.txt,.zip"
              @change="
                (e) =>
                  perform(async () => {
                    const f = (e.target as HTMLInputElement).files?.[0];
                    if (f) {
                      const r = await upload(courseId, f);
                      form.attachment_id = r.id;
                    }
                  })
              "
            /><small v-if="form.attachment_id"
              >Lampiran telah diunggah.</small
            ></label
          >
          <div class="form-grid">
            <label
              >Tenggat<input
                v-model="form.due_at"
                type="datetime-local"
                class="form-control" /></label
            ><label
              >Format pengumpulan<select
                v-model="form.format"
                class="form-select"
              >
                <option value="BOTH">Teks dan berkas</option>
                <option value="TEXT">Teks</option>
                <option value="FILE">Berkas</option>
              </select></label
            >
          </div>
          <div class="form-grid">
            <label class="check-label"
              ><input type="checkbox" v-model="form.allow_late" />Izinkan
              terlambat</label
            ><label
              >Penalti keterlambatan (poin)<input
                v-model.number="form.penalty"
                type="number"
                min="0"
                max="100"
                class="form-control"
            /></label>
          </div>
          <div class="form-grid">
            <label
              >Ekstensi yang diizinkan<input
                v-model="form.extensions"
                class="form-control"
                placeholder="pdf,docx,txt" /></label
            ><label
              >Batas berkas (byte)<input
                v-model.number="form.max_size"
                type="number"
                min="1"
                max="52428800"
                class="form-control"
            /></label></div
        ></template>
        <div class="modal-actions">
          <button type="button" class="btn btn-light" @click="open = false">
            Batal</button
          ><button class="btn btn-primary" :disabled="busy">
            {{ busy ? "Menyimpan…" : "Simpan aktivitas" }}
          </button>
        </div>
      </form>
    </section>
  </div>
</template>
