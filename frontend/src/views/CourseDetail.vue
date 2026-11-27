<script setup lang="ts">
import { ref, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  ArrowRight,
  Clock,
  BookOpen,
  Users,
  CheckCircle2,
  Globe,
  ShieldCheck,
} from "lucide-vue-next";
import { api, session, perform, rupiah, type Row } from "../lib/api";
const route = useRoute(),
  router = useRouter(),
  course = ref<Row | null>(null),
  enrollment = ref<Row | null>(null),
  busy = ref(false);
onMounted(() =>
  perform(async () => {
    course.value = await api("/courses/" + route.params.id);
    if (session.user) {
      const es = await api("/enrollments");
      enrollment.value = es.find((e: Row) => e.course_id === route.params.id);
    }
  }),
);
async function enroll() {
  if (!session.user) {
    await router.push({ path: "/login", query: { next: route.fullPath } });
    return;
  }
  busy.value = true;
  await perform(async () => {
    await api("/enrollments", "POST", { course_id: route.params.id });
    await router.push("/learn/" + route.params.id);
  }, "Pendaftaran berhasil. Selamat belajar!");
  busy.value = false;
}
</script>
<template>
  <div v-if="!course" class="loading-state">Memuat detail kursus…</div>
  <template v-else
    ><RouterLink to="/catalog" class="back-link"
      >← Kembali ke katalog</RouterLink
    >
    <div class="detail-hero">
      <span class="eyebrow"
        >{{ course.category_name }} · {{ course.level }}</span
      >
      <h1>{{ course.title }}</h1>
      <p>{{ course.summary }}</p>
      <div class="detail-meta">
        <span
          ><span class="tiny-avatar">{{
            course.instructor_name.charAt(0)
          }}</span
          >{{ course.instructor_name }}</span
        ><span><Clock :size="16" />{{ course.duration }} menit</span
        ><span><Users :size="16" />{{ course.students }} peserta</span
        ><span><Globe :size="16" />{{ course.language }}</span>
      </div>
    </div>
    <div class="detail-columns">
      <div>
        <section class="panel mb-4">
          <h2>Tentang kursus ini</h2>
          <p class="pre-line mt-3">{{ course.description }}</p>
          <h3 class="mt-4">Yang akan Anda pelajari</h3>
          <div class="objectives">
            <div
              v-for="o in course.objectives.split('\n').filter(Boolean)"
              :key="o"
            >
              <CheckCircle2 :size="19" />{{ o }}
            </div>
          </div>
          <template v-if="course.prerequisites.length"
            ><h3 class="mt-4">Prasyarat</h3>
            <RouterLink
              v-for="p in course.prerequisites"
              :key="p.id"
              :to="'/courses/' + p.id"
              class="d-block"
              >{{ p.title }} →</RouterLink
            ></template
          >
        </section>
        <section class="panel">
          <h2>Kurikulum pembelajaran</h2>
          <details
            v-for="(m, i) in course.modules"
            :key="m.id"
            class="curriculum-module"
            :open="i === 0"
          >
            <summary>
              {{ m.title }} <small>{{ m.lessons.length }} pelajaran</small>
            </summary>
            <div v-for="l in m.lessons" :key="l.id" class="lesson-summary">
              <BookOpen :size="16" /><span>{{ l.title }}</span
              ><small>{{ l.duration }} menit</small>
            </div>
          </details>
        </section>
      </div>
      <aside>
        <div class="enroll-panel panel">
          <div class="enroll-art">
            <BookOpen :size="60" :stroke-width="1.2" /><span
              >your next chapter.</span
            >
          </div>
          <div class="enroll-price">{{ rupiah(course.price) }}</div>
          <p class="small text-muted">Investasikan waktu untuk masa depanmu.</p>
          <RouterLink
            v-if="enrollment"
            :to="'/learn/' + course.id"
            class="btn btn-primary w-100"
            >Lanjutkan belajar <ArrowRight :size="17" /></RouterLink
          ><button
            v-else-if="!session.user || session.user.role === 'STUDENT'"
            class="btn btn-primary w-100"
            :disabled="busy || course.price > 0"
            @click="enroll"
          >
            {{
              course.price > 0
                ? "Pembayaran belum tersedia"
                : busy
                  ? "Mendaftarkan…"
                  : "Daftar & mulai belajar"
            }}
            <ArrowRight :size="17" /></button
          ><RouterLink
            v-if="
              session.user &&
              (session.user.role === 'ADMIN' ||
                session.user.id === course.instructor_id)
            "
            :to="'/manage/' + course.id"
            class="btn btn-light w-100 mt-2"
            >Kelola kursus</RouterLink
          >
          <div class="enroll-benefits">
            <span><BookOpen :size="17" />Materi terstruktur dan praktis</span
            ><span><Users :size="17" />Forum diskusi pembelajaran</span
            ><span><ShieldCheck :size="17" />Sertifikat setelah lulus</span
            ><span><Clock :size="17" />Belajar sesuai ritmemu</span>
          </div>
        </div>
      </aside>
    </div></template
  >
</template>
