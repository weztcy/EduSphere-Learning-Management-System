<script setup lang="ts">
import { ref } from "vue";
import {
  Plus,
  FileText,
  Upload,
  ArrowUp,
  ArrowDown,
  Archive,
  Edit3,
} from "lucide-vue-next";
import { api, perform, upload, type Row } from "../lib/api";
const props = defineProps<{ course: Row }>(),
  emit = defineEmits<{ updated: [] }>();
const moduleTitle = ref(""),
  editing = ref<Row | null>(null),
  moduleId = ref(""),
  progress = ref<number | null>(null);
function addModule() {
  perform(async () => {
    await api("/courses/" + props.course.id + "/modules", "POST", {
      title: moduleTitle.value,
      position: props.course.modules.length,
    });
    moduleTitle.value = "";
    emit("updated");
  });
}
function edit(m: Row, l?: Row) {
  moduleId.value = m.id;
  editing.value = l
    ? { ...l }
    : {
        title: "",
        kind: "TEXT",
        content: "",
        url: "",
        required: true,
        downloadable: true,
        duration: 10,
        position: m.lessons.length,
        file_id: null,
      };
}
function save() {
  perform(async () => {
    const l = editing.value!;
    await api(
      l.id ? "/lessons/" + l.id : "/modules/" + moduleId.value + "/lessons",
      l.id ? "PUT" : "POST",
      l,
    );
    editing.value = null;
    emit("updated");
  }, "Materi disimpan.");
}
function move(m: Row, l: Row, delta: number) {
  const i = m.lessons.findIndex((x: Row) => x.id === l.id),
    other = m.lessons[i + delta];
  if (!other) return;
  perform(async () => {
    await api("/lessons/" + l.id, "PUT", { ...l, position: i + delta });
    await api("/lessons/" + other.id, "PUT", { ...other, position: i });
    emit("updated");
  });
}
function archive(m: Row, l?: Row) {
  if (
    !confirm(
      "Arsipkan " +
        (l ? "pelajaran" : "modul") +
        " ini? Riwayat peserta tetap disimpan.",
    )
  )
    return;
  perform(async () => {
    await api(l ? "/lessons/" + l.id : "/modules/" + m.id, "PUT", {
      ...(l || m),
      archived: true,
    });
    emit("updated");
  }, "Konten diarsipkan.");
}
function moduleEdit(m: Row) {
  const title = prompt("Nama modul:", m.title);
  if (title)
    perform(async () => {
      await api("/modules/" + m.id, "PUT", { ...m, title });
      emit("updated");
    });
}
function moveModule(m: Row, i: number, delta: number) {
  const other = props.course.modules[i + delta];
  if (!other) return;
  perform(async () => {
    await api("/modules/" + m.id, "PUT", { ...m, position: i + delta });
    await api("/modules/" + other.id, "PUT", { ...other, position: i });
    emit("updated");
  });
}
async function attach(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0];
  if (!f) return;
  progress.value = 0;
  await perform(async () => {
    const result = await upload(
      props.course.id,
      f,
      (n) => (progress.value = n),
    );
    editing.value!.file_id = result.id;
    editing.value!.file_name = result.name;
  });
  progress.value = null;
}
</script>
<template>
  <div class="panel">
    <div class="section-heading">
      <div>
        <h2>Editor kurikulum</h2>
        <p>Susun perjalanan belajar melalui modul dan pelajaran.</p>
      </div>
    </div>
    <div class="notice">
      Peserta baru mengikuti kurikulum saat pendaftaran. Perubahan dan arsip
      tidak menghapus riwayat peserta yang sudah terdaftar.
    </div>
    <form class="inline-form mt-3" @submit.prevent="addModule">
      <input
        v-model="moduleTitle"
        required
        maxlength="200"
        class="form-control"
        placeholder="Nama modul baru"
        aria-label="Nama modul baru"
      /><button class="btn btn-primary"><Plus :size="17" />Tambah modul</button>
    </form>
  </div>
  <article v-for="(m, i) in course.modules" :key="m.id" class="panel mt-3">
    <div class="section-heading">
      <h3>{{ m.title }}</h3>
      <div class="d-flex gap-1">
        <button
          class="icon-button"
          aria-label="Pindah modul ke atas"
          :disabled="i === 0"
          @click="moveModule(m, Number(i), -1)"
        >
          <ArrowUp :size="17" /></button
        ><button
          class="icon-button"
          aria-label="Pindah modul ke bawah"
          :disabled="i === course.modules.length - 1"
          @click="moveModule(m, Number(i), 1)"
        >
          <ArrowDown :size="17" /></button
        ><button
          class="icon-button"
          aria-label="Ubah modul"
          @click="moduleEdit(m)"
        >
          <Edit3 :size="17" /></button
        ><button
          class="icon-button"
          aria-label="Arsipkan modul"
          @click="archive(m)"
        >
          <Archive :size="17" />
        </button>
      </div>
    </div>
    <div v-for="(l, j) in m.lessons" :key="l.id" class="editor-lesson-row">
      <FileText :size="18" /><span
        ><strong>{{ l.title }}</strong
        ><small
          >{{ l.kind }} · {{ l.duration }} menit ·
          {{ l.required ? "Wajib" : "Opsional" }}</small
        ></span
      ><button
        class="icon-button"
        aria-label="Pindah pelajaran ke atas"
        :disabled="j === 0"
        @click="move(m, l, -1)"
      >
        <ArrowUp :size="16" /></button
      ><button
        class="icon-button"
        aria-label="Pindah pelajaran ke bawah"
        :disabled="j === m.lessons.length - 1"
        @click="move(m, l, 1)"
      >
        <ArrowDown :size="16" /></button
      ><button class="btn btn-sm btn-light" @click="edit(m, l)">Edit</button
      ><button
        class="icon-button"
        aria-label="Arsipkan pelajaran"
        @click="archive(m, l)"
      >
        <Archive :size="16" />
      </button>
    </div>
    <button class="btn btn-light mt-3" @click="edit(m)">
      <Plus :size="17" />Tambah pelajaran
    </button>
  </article>
  <div v-if="editing" class="modal-backdrop-custom">
    <section
      class="modal-surface"
      role="dialog"
      aria-modal="true"
      aria-labelledby="lesson-editor-title"
    >
      <div class="modal-heading">
        <h2 id="lesson-editor-title">
          {{ editing.id ? "Edit" : "Tambah" }} pelajaran
        </h2>
        <button
          class="icon-button"
          aria-label="Tutup editor"
          @click="editing = null"
        >
          ×
        </button>
      </div>
      <form class="form-stack" @submit.prevent="save">
        <label
          >Judul pelajaran<input
            v-model="editing.title"
            required
            maxlength="200"
            class="form-control"
        /></label>
        <div class="form-grid">
          <label
            >Jenis materi<select v-model="editing.kind" class="form-select">
              <option value="TEXT">Teks</option>
              <option value="VIDEO">Video</option>
              <option value="DOCUMENT">Dokumen</option>
              <option value="PRESENTATION">Presentasi</option>
              <option value="LINK">Tautan</option>
            </select></label
          ><label
            >Durasi (menit)<input
              v-model.number="editing.duration"
              type="number"
              min="1"
              max="10000"
              class="form-control"
              required
          /></label>
        </div>
        <label
          >Isi / deskripsi<textarea
            v-model="editing.content"
            :required="editing.kind === 'TEXT'"
            rows="7"
            maxlength="100000"
            class="form-control"
          ></textarea></label
        ><template v-if="editing.kind !== 'TEXT'"
          ><label
            >URL materi<input
              v-model="editing.url"
              type="url"
              class="form-control"
              placeholder="https://…" /></label
          ><label
            >Atau unggah berkas<input
              type="file"
              class="form-control"
              accept=".pdf,.pptx,.docx,.mp4,.webm,.txt"
              @change="attach"
            /><small>{{
              editing.file_name ||
              (editing.file_id ? "Berkas sudah terlampir" : "Maksimum 50 MB")
            }}</small></label
          >
          <div v-if="progress !== null" class="notice">
            Mengunggah {{ progress }}%
          </div>
          <button
            v-if="editing.file_id"
            type="button"
            class="btn btn-light align-self-start"
            @click="editing.file_id = null"
          >
            Lepas lampiran
          </button></template
        >
        <div class="d-flex gap-4">
          <label class="check-label"
            ><input type="checkbox" v-model="editing.required" />Materi
            wajib</label
          ><label class="check-label"
            ><input type="checkbox" v-model="editing.downloadable" />Izinkan
            unduhan</label
          >
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-light" @click="editing = null">
            Batal</button
          ><button class="btn btn-primary" :disabled="progress !== null">
            Simpan pelajaran
          </button>
        </div>
      </form>
    </section>
  </div>
</template>
