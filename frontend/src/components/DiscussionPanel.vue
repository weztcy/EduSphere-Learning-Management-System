<script setup lang="ts">
const prompt = window.prompt.bind(window),
  confirm = window.confirm.bind(window);
import { ref, onMounted } from "vue";
import { MessageCircle, Send, Pin, Lock, Flag, EyeOff } from "lucide-vue-next";
import { api, session, perform, date, type Row } from "../lib/api";
import Pager from "./Pager.vue";
const props = defineProps<{ courseId: string; manager?: boolean }>(),
  threads = ref<Row>({ items: [], total: 0 }),
  page = ref(1),
  title = ref(""),
  content = ref(""),
  replies = ref<Row>({});
async function load(p = page.value) {
  page.value = p;
  threads.value = await api(
    "/courses/" + props.courseId + "/discussions?page=" + p,
  );
}
onMounted(() => perform(() => load()));
function create() {
  perform(async () => {
    await api("/courses/" + props.courseId + "/discussions", "POST", {
      title: title.value,
      content: content.value,
    });
    title.value = "";
    content.value = "";
    await load(1);
  }, "Topik diskusi diterbitkan.");
}
function reply(t: Row) {
  perform(async () => {
    await api("/discussions/" + t.id + "/posts", "POST", {
      content: replies.value[t.id],
    });
    replies.value[t.id] = "";
    await load();
  });
}
function moderate(t: Row, key: string) {
  const reason = prompt("Alasan tindakan moderasi:");
  if (!reason) return;
  perform(async () => {
    await api("/discussions/" + t.id, "PATCH", { [key]: !t[key], reason });
    await load();
  }, "Status diskusi diperbarui.");
}
function report(t: Row) {
  const reason = prompt("Jelaskan alasan pelaporan:");
  if (reason)
    perform(
      () => api("/discussions/" + t.id + "/report", "POST", { reason }),
      "Laporan dikirim.",
    );
}
function edit(t: Row, post = false) {
  const value = prompt("Ubah isi kiriman:", t.content);
  if (value)
    perform(async () => {
      await api((post ? "/posts/" : "/discussions/") + t.id, "PATCH", {
        content: value,
        title: t.title,
      });
      await load();
    });
}
</script>
<template>
  <div class="panel">
    <div class="section-heading">
      <div>
        <h2>Ruang diskusi</h2>
        <p>Ajukan pertanyaan dan saling berbagi pemahaman.</p>
      </div>
      <MessageCircle :size="24" />
    </div>
    <form class="form-stack" @submit.prevent="create">
      <input
        v-model="title"
        class="form-control"
        placeholder="Apa yang ingin Anda diskusikan?"
        aria-label="Judul diskusi"
        required
        maxlength="200"
      /><textarea
        v-model="content"
        class="form-control"
        rows="3"
        placeholder="Tulis pertanyaan atau ide Anda…"
        aria-label="Isi diskusi"
        required
        maxlength="20000"
      ></textarea
      ><button class="btn btn-primary align-self-start">
        <Send :size="16" />Terbitkan topik
      </button>
    </form>
  </div>
  <article
    v-for="t in threads.items"
    :key="t.id"
    class="panel discussion-thread"
  >
    <div class="d-flex justify-content-between gap-3">
      <div>
        <div class="small text-muted">
          {{ t.author }} · {{ date(t.created_at) }}
        </div>
        <h3 class="mt-2">
          <Pin v-if="t.pinned" :size="17" /><Lock
            v-if="t.locked"
            :size="17"
          />{{ t.title }}
          <small v-if="t.hidden" class="text-danger">Disembunyikan</small>
        </h3>
      </div>
      <div class="d-flex gap-1 align-items-start">
        <button
          v-if="manager || session.user?.id === t.user_id"
          class="btn btn-sm btn-light"
          @click="edit(t)"
        >
          Edit</button
        ><button
          v-if="manager"
          class="icon-button"
          title="Sematkan"
          aria-label="Sematkan diskusi"
          @click="moderate(t, 'pinned')"
        >
          <Pin :size="16" /></button
        ><button
          v-if="manager"
          class="icon-button"
          aria-label="Kunci diskusi"
          @click="moderate(t, 'locked')"
        >
          <Lock :size="16" /></button
        ><button
          v-if="manager"
          class="icon-button"
          aria-label="Sembunyikan diskusi"
          @click="moderate(t, 'hidden')"
        >
          <EyeOff :size="16" /></button
        ><button
          class="icon-button"
          aria-label="Laporkan diskusi"
          @click="report(t)"
        >
          <Flag :size="16" />
        </button>
      </div>
    </div>
    <p class="pre-line">{{ t.content }}</p>
    <div v-for="p in t.posts" :key="p.id" class="discussion-reply">
      <div class="small">
        <strong>{{ p.author }}</strong> · {{ date(p.created_at) }}
        <span v-if="p.hidden">(Disembunyikan)</span
        ><button
          v-if="manager || session.user?.id === p.user_id"
          class="btn btn-link btn-sm"
          @click="edit(p, true)"
        >
          Edit</button
        ><button
          v-if="manager"
          class="btn btn-link btn-sm"
          @click="
            perform(async () => {
              const reason = prompt('Alasan moderasi');
              if (reason) {
                await api('/posts/' + p.id, 'PATCH', {
                  hidden: !p.hidden,
                  reason,
                });
                await load();
              }
            })
          "
        >
          {{ p.hidden ? "Tampilkan" : "Sembunyikan" }}
        </button>
      </div>
      <p class="pre-line mb-0 mt-2">{{ p.content }}</p>
    </div>
    <form
      v-if="!t.locked && !t.hidden"
      @submit.prevent="reply(t)"
      class="reply-form"
    >
      <input
        v-model="replies[t.id]"
        required
        class="form-control"
        maxlength="20000"
        aria-label="Tulis balasan"
        placeholder="Tambahkan balasan…"
      /><button class="btn btn-light"><Send :size="17" /></button>
    </form>
  </article>
  <div v-if="!threads.items.length" class="empty-state">
    <MessageCircle :size="30" />
    <h3>Mulai percakapan pertama.</h3>
    <p>Pertanyaan Anda bisa membantu peserta lainnya.</p>
  </div>
  <Pager
    :page="page"
    :total="threads.total"
    :size="20"
    @change="(p) => perform(() => load(p))"
  />
</template>
