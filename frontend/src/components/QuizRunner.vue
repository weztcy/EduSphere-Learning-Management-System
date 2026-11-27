<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from "vue";
import { Clock, CheckCircle2, X } from "lucide-vue-next";
import { api, perform, type Row } from "../lib/api";
import StatusBadge from "./StatusBadge.vue";
const props = defineProps<{ attemptId: string }>(),
  emit = defineEmits<{ close: []; updated: [] }>();
const attempt = ref<Row | null>(null),
  answers = ref<Row>({}),
  remaining = ref(0),
  busy = ref(false),
  saved = ref("");
let timer: ReturnType<typeof setInterval>;
let saveChain = Promise.resolve();
let closing = false;
const active = computed(() => attempt.value?.status === "IN_PROGRESS");
const time = computed(
  () =>
    Math.floor(remaining.value / 60) +
    ":" +
    String(remaining.value % 60).padStart(2, "0"),
);
onMounted(() =>
  perform(async () => {
    attempt.value = await api("/attempts/" + props.attemptId);
    answers.value = attempt.value!.answers;
    tick();
    timer = setInterval(tick, 1000);
  }),
);
onUnmounted(() => clearInterval(timer));
function tick() {
  if (!attempt.value || !active.value) return;
  remaining.value = Math.max(
    0,
    Math.ceil(
      (new Date(attempt.value.expires_at).getTime() - Date.now()) / 1000,
    ),
  );
  if (remaining.value === 0 && !busy.value) finish();
}
function choose(q: Row, index: number) {
  if (!active.value) return;
  if (q.type === "MULTIPLE") {
    const list: number[] = answers.value[q.id] || [];
    answers.value[q.id] = list.includes(index)
      ? list.filter((x) => x !== index)
      : [...list, index];
  } else answers.value[q.id] = [index];
  save();
}
function save() {
  const snapshot = JSON.parse(JSON.stringify(answers.value));
  saved.value = "Menyimpan…";
  saveChain = saveChain.then(async () => {
    if (closing) return;
    try {
      const value = await api(
        "/attempts/" + props.attemptId + "/answers",
        "PUT",
        { answers: snapshot },
      );
      if (value.status !== "IN_PROGRESS") {
        attempt.value = value;
        emit("updated");
      }
      saved.value = "Tersimpan";
    } catch {
      saved.value = "Gagal menyimpan. Coba pilih jawaban kembali.";
    }
  });
}
async function finish() {
  if (busy.value || !active.value) return;
  busy.value = true;
  await saveChain;
  closing = true;
  try {
    attempt.value = await api(
      "/attempts/" + props.attemptId + "/submit",
      "POST",
      { answers: answers.value },
    );
    emit("updated");
  } catch {
    closing = false;
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="modal-backdrop-custom">
    <section
      class="modal-surface quiz-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="quiz-title"
    >
      <div class="modal-heading">
        <div>
          <div class="eyebrow">EVALUASI PEMBELAJARAN</div>
          <h2 id="quiz-title">{{ attempt?.title || "Memuat evaluasi…" }}</h2>
        </div>
        <button
          class="icon-button"
          aria-label="Tutup evaluasi; jawaban tersimpan"
          @click="emit('close')"
        >
          <X />
        </button>
      </div>
      <template v-if="attempt"
        ><div class="quiz-toolbar">
          <StatusBadge :value="attempt.status" /><span
            v-if="active"
            class="timer"
            ><Clock :size="17" />{{ time }}</span
          ><span class="small text-muted">{{ saved }}</span>
        </div>
        <div v-if="!active" class="notice success">
          <strong v-if="attempt.score !== null"
            >Nilai: {{ attempt.score }} / 100</strong
          ><strong v-else>{{
            attempt.status === "NEEDS_REVIEW"
              ? "Jawaban menunggu penilaian pengajar."
              : "Jawaban telah diterima. Nilai mengikuti jadwal publikasi."
          }}</strong>
        </div>
        <div
          v-for="(q, i) in attempt.questions"
          :key="q.id"
          class="quiz-question"
        >
          <h3>
            <span>{{ Number(i) + 1 }}.</span> {{ q.text }}
          </h3>
          <small class="text-muted"
            >Bobot {{ q.weight }} ·
            {{
              q.type === "MULTIPLE"
                ? "Pilih semua jawaban yang benar"
                : q.type === "SHORT"
                  ? "Jawaban dinilai pengajar"
                  : "Pilih satu jawaban"
            }}</small
          ><textarea
            v-if="q.type === 'SHORT'"
            v-model="answers[q.id]"
            @change="save"
            :disabled="!active"
            class="form-control mt-3"
            rows="4"
            maxlength="10000"
            aria-label="Jawaban singkat"
          ></textarea>
          <div v-else class="answer-options">
            <button
              v-for="(o, j) in q.options"
              :key="j"
              :disabled="!active"
              @click="choose(q, Number(j))"
              :class="{
                selected: (answers[q.id] || []).includes(j),
                correct: q.correct?.includes(j),
              }"
            >
              <span class="option-letter">{{
                String.fromCharCode(65 + Number(j))
              }}</span
              >{{ o
              }}<CheckCircle2
                v-if="(answers[q.id] || []).includes(j)"
                :size="18"
              />
            </button>
          </div>
          <p v-if="q.explanation" class="notice mt-3">{{ q.explanation }}</p>
        </div>
        <div class="modal-actions">
          <button class="btn btn-light" @click="emit('close')">
            {{ active ? "Simpan & tutup" : "Tutup hasil" }}</button
          ><button
            v-if="active"
            class="btn btn-primary"
            @click="finish"
            :disabled="busy"
          >
            {{ busy ? "Mengirim…" : "Kirim jawaban akhir" }}
          </button>
        </div></template
      >
    </section>
  </div>
</template>
