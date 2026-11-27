<script setup lang="ts">
import { ref, onMounted } from "vue";
import { RouterLink } from "vue-router";
import {
  ArrowUpRight,
  ArrowRight,
  BookOpen,
  TrendingUp,
  Award,
  Clock,
  CalendarDays,
  Sparkles,
  CheckCircle2,
} from "lucide-vue-next";
import { api, session, perform, date, type Row } from "../lib/api";
import CourseCard from "../components/CourseCard.vue";
const data = ref<Row | null>(null),
  courses = ref<Row[]>([]),
  recommended = ref<Row[]>([]);
const student = session.user?.role === "STUDENT";
onMounted(() =>
  perform(async () => {
    const results = await Promise.all([
      api("/dashboard"),
      api(student ? "/enrollments" : "/instructor/courses"),
      api("/courses?size=3"),
    ]);
    data.value = results[0];
    courses.value = student ? results[1] : results[1].items;
    recommended.value = results[2].items;
  }),
);
</script>
<template>
  <div class="page-heading">
    <div>
      <div class="eyebrow">MY LEARNING SPACE</div>
      <h1>
        Halo, {{ session.user?.name.split(" ")[0] }} <span class="wave">✦</span>
      </h1>
      <p>
        {{
          student
            ? "Selangkah lebih dekat dengan versi terbaik dirimu."
            : "Mari ciptakan pengalaman belajar yang berdampak."
        }}
      </p>
    </div>
    <span class="date-chip"
      ><CalendarDays :size="16" />{{
        new Intl.DateTimeFormat("id-ID", { dateStyle: "long" }).format(
          new Date(),
        )
      }}</span
    >
  </div>
  <section class="welcome-banner">
    <div>
      <span class="banner-kicker"
        ><span class="live-dot"></span> LEARN SOMETHING NEW TODAY</span
      >
      <h2>Langkah kecil hari ini.<br />Peluang besar esok hari.</h2>
      <p>
        Teruskan rasa ingin tahumu. Masa depan dimulai dari apa<br
          class="d-none d-lg-block"
        />
        yang kamu pelajari hari ini.
      </p>
      <RouterLink
        :to="student ? '/catalog' : '/manage/new'"
        class="btn btn-white"
        >{{ student ? "Jelajahi kursus" : "Buat kursus baru" }}
        <ArrowUpRight :size="18"
      /></RouterLink>
    </div>
    <div class="banner-visual" aria-hidden="true">
      <div class="orbit orbit-one"></div>
      <div class="orbit orbit-two"></div>
      <div class="floating-tile tile-book">
        <BookOpen :size="50" :stroke-width="1.4" />
      </div>
      <div class="floating-tile tile-spark"><Sparkles :size="25" /></div>
      <div class="floating-note">
        <span class="note-check"><CheckCircle2 :size="20" /></span>
        <div>
          <strong>Investasi terbaik?</strong><small>Dirimu sendiri.</small>
        </div>
      </div>
      <span class="visual-cross">✦</span>
    </div>
  </section>
  <div v-if="!data" class="loading-state">Memuat ruang belajar Anda…</div>
  <template v-else
    ><section class="stats-grid">
      <article
        v-for="(value, key, i) in data.stats"
        :key="key"
        class="stat-card"
      >
        <span class="stat-icon" :class="'stat-' + i"
          ><component
            :is="[BookOpen, CheckCircle2, TrendingUp, Award][Number(i) % 4]"
            :size="21"
        /></span>
        <div>
          <span>{{ key }}</span
          ><strong
            >{{ value
            }}<small>{{ Number(i) === 0 ? "kursus" : "" }}</small></strong
          >
        </div>
      </article>
    </section>
    <div class="dashboard-columns">
      <div>
        <div class="section-heading">
          <div>
            <h2>
              {{ student ? "Lanjutkan belajarmu" : "Kursus yang Anda kelola" }}
            </h2>
            <p>
              {{
                student
                  ? "Sedikit kemajuan setiap hari, hasil besar di kemudian hari."
                  : "Kelola materi, peserta, dan hasil belajar di satu tempat."
              }}
            </p>
          </div>
          <RouterLink to="/my-courses"
            >Lihat semua <ArrowRight :size="16"
          /></RouterLink>
        </div>
        <div class="course-grid two">
          <CourseCard
            v-for="(c, i) in courses.slice(0, 2)"
            :key="c.id"
            :course="c"
            :index="i"
            :learning="student"
            :manage="!student"
          />
        </div>
        <div v-if="!courses.length" class="empty-state">
          <BookOpen :size="35" />
          <h3>Bab pertama menantimu.</h3>
          <p>
            {{
              student
                ? "Pilih kursus dan mulai perjalanan belajar Anda."
                : "Buat kursus pertama Anda dan bagikan pengetahuan."
            }}
          </p>
          <RouterLink
            :to="student ? '/catalog' : '/manage/new'"
            class="btn btn-primary"
            >{{ student ? "Temukan kursus" : "Buat kursus" }}</RouterLink
          >
        </div>
      </div>
      <aside class="dashboard-aside">
        <div class="panel">
          <div class="section-heading compact">
            <h2>Agenda belajar</h2>
            <CalendarDays :size="19" />
          </div>
          <template v-if="data.deadlines.length"
            ><RouterLink
              v-for="d in data.deadlines"
              :key="d.id"
              :to="'/learn/' + d.course_id"
              class="agenda-item"
              ><span class="agenda-marker"><Clock :size="18" /></span>
              <div>
                <strong>{{ d.title }}</strong
                ><small>{{ d.course_title }}</small
                ><span>{{ date(d.due_at) }}</span>
              </div></RouterLink
            ></template
          >
          <div v-else class="quiet-state">
            <span>☀</span><strong>Ruang untuk berkembang</strong>
            <p>
              Tidak ada tugas yang mendekati tenggat. Waktu yang tepat untuk
              belajar hal baru.
            </p>
          </div>
        </div>
        <div class="quote-card">
          <span>“</span>
          <p>
            Hal indah tentang belajar adalah tidak ada yang bisa mengambilnya
            darimu.
          </p>
          <small>— B. B. King</small>
        </div>
      </aside>
    </div>
    <div class="section-heading mt-4">
      <div>
        <div class="eyebrow">EXPAND YOUR HORIZONS</div>
        <h2>Temukan minat berikutnya</h2>
      </div>
      <RouterLink to="/catalog"
        >Jelajahi katalog <ArrowRight :size="16"
      /></RouterLink>
    </div>
    <div class="course-grid">
      <CourseCard
        v-for="(c, i) in recommended"
        :key="c.id"
        :course="c"
        :index="i + 2"
      /></div
  ></template>
</template>
