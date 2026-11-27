<script setup lang="ts">
import { ref, onMounted, watch } from "vue";
import { Search, SlidersHorizontal, ArrowUpRight } from "lucide-vue-next";
import { api, perform, type Row } from "../lib/api";
import CourseCard from "../components/CourseCard.vue";
import Pager from "../components/Pager.vue";
const q = ref(""),
  category = ref(""),
  sort = ref("newest"),
  page = ref(1),
  result = ref<Row>({ items: [], total: 0 }),
  cats = ref<Row[]>([]),
  busy = ref(true);
let sequence = 0;
async function load(p = 1) {
  page.value = p;
  busy.value = true;
  const seq = ++sequence;
  try {
    const r = await api(
      "/courses?" +
        new URLSearchParams({
          q: q.value,
          category: category.value,
          sort: sort.value,
          page: String(p),
        }),
    );
    if (seq === sequence) result.value = r;
  } finally {
    if (seq === sequence) busy.value = false;
  }
}
onMounted(() =>
  perform(async () => {
    cats.value = await api("/categories");
    await load();
  }),
);
watch([category, sort], () => perform(() => load()));
</script>
<template>
  <div class="page-heading">
    <div>
      <div class="eyebrow">FIND YOUR NEXT CHAPTER</div>
      <h1>Dunia baru untuk dijelajahi.</h1>
      <p>Pengetahuan yang relevan. Keterampilan yang membuka peluang.</p>
    </div>
    <span class="outlined-mark"><Search :size="28" /></span>
  </div>
  <section class="catalog-intro">
    <div>
      <span class="eyebrow">BELAJAR TANPA BATAS</span>
      <h2>Rasa ingin tahu membawamu<br />lebih jauh.</h2>
      <p>Temukan kursus pilihan dan mulai dengan langkah pertamamu.</p>
    </div>
    <div class="catalog-art" aria-hidden="true">
      a<span>↗</span><small>always learning.</small>
    </div>
  </section>
  <form class="catalog-toolbar" @submit.prevent="perform(() => load())">
    <div class="search-input">
      <Search :size="19" /><input
        class="form-control"
        v-model="q"
        placeholder="Cari keterampilan atau judul kursus…"
        aria-label="Cari kursus"
        maxlength="200"
      /><button class="btn btn-primary" type="submit">Cari kursus</button>
    </div>
    <select v-model="sort" aria-label="Urutkan kursus" class="form-select">
      <option value="newest">Terbaru</option>
      <option value="relevance">Relevansi</option>
    </select>
  </form>
  <div class="category-tabs">
    <button @click="category = ''" :class="{ active: !category }">
      Semua kursus</button
    ><button
      v-for="c in cats"
      :key="c.id"
      @click="category = c.id"
      :class="{ active: category === c.id }"
    >
      {{ c.name }}
    </button>
  </div>
  <div class="section-heading">
    <h2>
      Jelajahi kursus <span class="count-badge">{{ result.total }}</span>
    </h2>
    <span class="small text-muted">Dirancang untuk langkah berikutnya.</span>
  </div>
  <div v-if="busy" class="loading-state">Menemukan kursus untuk Anda…</div>
  <div v-else-if="!result.items.length" class="empty-state">
    <Search :size="35" />
    <h3>Belum ada kursus yang cocok.</h3>
    <p>Coba kata kunci atau kategori lainnya.</p>
  </div>
  <div v-else class="course-grid">
    <CourseCard
      v-for="(c, i) in result.items"
      :key="c.id"
      :course="c"
      :index="Number(i)"
    />
  </div>
  <Pager
    :page="page"
    :total="result.total"
    :size="9"
    @change="(p) => perform(() => load(p))"
  />
</template>
