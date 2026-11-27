<script setup lang="ts">
import {
  BookOpen,
  ArrowUpRight,
  Clock,
  Users,
  Code2,
  PenTool,
  BarChart3,
  MessageCircle,
  Briefcase,
  Braces,
} from "lucide-vue-next";
import { rupiah, type Row } from "../lib/api";
defineProps<{
  course: Row;
  index?: number;
  learning?: boolean;
  manage?: boolean;
}>();
const icons = [Code2, PenTool, BarChart3, MessageCircle, Briefcase, Braces];
</script>
<template>
  <article class="course-card">
    <RouterLink
      :to="
        manage
          ? '/manage/' + course.id
          : learning
            ? '/learn/' + course.course_id
            : '/courses/' + course.id
      "
      class="course-art"
      :class="'art-' + ((index || 0) % 6)"
      tabindex="-1"
      aria-hidden="true"
    >
      <img
        v-if="course.thumbnail_id"
        :src="'/api/files/' + course.thumbnail_id"
        alt=""
      /><template v-else
        ><span class="art-orbit"></span
        ><component
          :is="icons[(index || 0) % 6]"
          :size="62"
          :stroke-width="1.5"
        /><span class="art-code">{{
          [
            "&lt; build /&gt;",
            "design.",
            "{ data }",
            "hello!",
            "grow ↗",
            "{ spring }",
          ][(index || 0) % 6]
        }}</span></template
      ><span class="art-label">{{ course.level }}</span>
    </RouterLink>
    <div class="course-body">
      <div class="eyebrow">{{ course.category_name || "PEMBELAJARAN" }}</div>
      <RouterLink
        :to="
          manage
            ? '/manage/' + course.id
            : learning
              ? '/learn/' + course.course_id
              : '/courses/' + course.id
        "
        class="course-title"
        >{{ course.title }}</RouterLink
      >
      <p class="course-teacher">
        <span class="tiny-avatar">{{
          (course.instructor_name || "P").charAt(0)
        }}</span
        >{{ course.instructor_name }}
      </p>
      <template v-if="learning"
        ><div class="d-flex justify-content-between small mb-2">
          <span>Progres belajar</span><strong>{{ course.progress }}%</strong>
        </div>
        <div class="progress">
          <div
            class="progress-bar"
            :style="{ width: course.progress + '%' }"
          ></div>
        </div>
        <RouterLink class="continue-link" :to="'/learn/' + course.course_id"
          >Lanjutkan belajar <ArrowUpRight :size="16" /></RouterLink
      ></template>
      <div v-else class="card-footer-line">
        <span
          ><Clock :size="14" />
          {{ Math.round((course.duration / 60) * 10) / 10 }} jam
          <span class="ms-2"
            ><Users :size="14" /> {{ course.students || 0 }}</span
          ></span
        ><strong>{{ rupiah(course.price) }}</strong>
      </div>
    </div>
  </article>
</template>
