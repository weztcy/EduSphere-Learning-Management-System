<script setup lang="ts">
import { ref, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  GraduationCap,
  LayoutDashboard,
  BookOpen,
  Compass,
  Award,
  Bell,
  Settings,
  ShieldCheck,
  LogOut,
  Menu,
  ChevronRight,
  Search,
  ArrowUpRight,
} from "lucide-vue-next";
import { session, alerts, api, perform } from "./lib/api";
const route = useRoute(),
  router = useRouter(),
  mobile = ref(false);
const role = computed(
  () =>
    ({
      ADMIN: "Administrator",
      INSTRUCTOR: "Pengajar",
      STUDENT: "Peserta didik",
    })[session.user?.role as string] || "Pengunjung",
);
const nav = computed(() =>
  [
    {
      to: "/dashboard",
      text: "Ringkasan",
      icon: LayoutDashboard,
      show: !!session.user,
    },
    {
      to: "/my-courses",
      text: session.user?.role === "STUDENT" ? "Kursus saya" : "Kelola kursus",
      icon: BookOpen,
      show: !!session.user,
    },
    { to: "/catalog", text: "Jelajahi kursus", icon: Compass, show: true },
    {
      to: "/certificates",
      text: "Sertifikat saya",
      icon: Award,
      show: session.user?.role === "STUDENT",
    },
    {
      to: "/notifications",
      text: "Notifikasi",
      icon: Bell,
      show: !!session.user,
    },
    {
      to: "/admin",
      text: "Administrasi",
      icon: ShieldCheck,
      show: session.user?.role === "ADMIN",
    },
  ].filter((x) => x.show),
);
const title = computed(() =>
  route.path.startsWith("/manage")
    ? "Studio pengajar"
    : route.path.startsWith("/learn")
      ? "Ruang belajar"
      : route.path === "/admin"
        ? "Administrasi"
        : route.path === "/catalog"
          ? "Jelajahi kursus"
          : "Ruang belajar Anda",
);
function logout() {
  perform(async () => {
    await api("/auth/logout", "POST");
    session.user = null;
    await router.push("/login");
  });
}
</script>
<template>
  <div class="app-layout">
    <button
      v-if="mobile"
      class="sidebar-backdrop"
      aria-label="Tutup navigasi"
      @click="mobile = false"
    ></button>
    <aside class="sidebar" :class="{ open: mobile }">
      <RouterLink to="/" class="brand"
        ><span class="brand-symbol"><GraduationCap :size="25" /></span
        ><span
          >Edu<span class="brand-blue">Sphere</span
          ><small>LEARN. GROW. GO BEYOND.</small></span
        ></RouterLink
      >
      <div class="workspace-label">
        WORKSPACE <span>{{ role }}</span>
      </div>
      <nav aria-label="Navigasi utama">
        <RouterLink
          v-for="n in nav"
          :key="n.to"
          :to="n.to"
          class="nav-item"
          @click="mobile = false"
          ><component :is="n.icon" :size="20" /><span>{{
            n.text
          }}</span></RouterLink
        >
      </nav>
      <div class="sidebar-divider"></div>
      <div class="nav-caption">LAINNYA</div>
      <RouterLink to="/verify" class="nav-item"
        ><ShieldCheck :size="19" />Verifikasi sertifikat</RouterLink
      ><RouterLink to="/profile" v-if="session.user" class="nav-item"
        ><Settings :size="19" />Pengaturan akun</RouterLink
      ><RouterLink to="/about" class="nav-item"
        ><BookOpen :size="19" />Tentang EduSphere</RouterLink
      >
      <div class="sidebar-bottom">
        <div class="help-card">
          <span class="help-icon">✦</span
          ><strong>Satu langkah lebih maju.</strong>
          <p>Temukan pengetahuan baru.<br />Wujudkan potensi terbaikmu.</p>
          <RouterLink to="/catalog"
            >Temukan kursus <ArrowUpRight :size="15"
          /></RouterLink>
        </div>
        <button v-if="session.user" @click="logout" class="nav-item logout">
          <LogOut :size="19" />Keluar akun</button
        ><RouterLink v-else to="/login" class="btn btn-primary w-100"
          >Masuk ke akun</RouterLink
        >
      </div>
    </aside>
    <div class="main-shell">
      <header class="topbar">
        <div class="d-flex align-items-center gap-3">
          <button
            class="icon-button mobile-menu"
            aria-label="Buka navigasi"
            @click="mobile = !mobile"
          >
            <Menu /></button
          ><span class="breadcrumb-text"
            >Workspace <ChevronRight :size="14" />
            <strong>{{ title }}</strong></span
          >
        </div>
        <div class="topbar-right">
          <RouterLink to="/catalog" class="icon-button" aria-label="Cari kursus"
            ><Search :size="20" /></RouterLink
          ><RouterLink
            v-if="session.user"
            to="/notifications"
            class="icon-button notification-dot"
            aria-label="Notifikasi"
            ><Bell :size="20"
          /></RouterLink>
          <div class="topbar-separator"></div>
          <RouterLink v-if="session.user" to="/profile" class="user-chip"
            ><span class="avatar">{{
              session.user.name
                .split(" ")
                .map((n: string) => n[0])
                .slice(0, 2)
                .join("")
            }}</span
            ><span
              ><strong>{{ session.user.name }}</strong
              ><small>{{ role }}</small></span
            ></RouterLink
          ><RouterLink v-else to="/register" class="btn btn-primary btn-sm"
            >Mulai belajar</RouterLink
          >
        </div>
      </header>
      <main id="main-content"><RouterView :key="route.path" /></main>
      <footer class="page-footer">
        <span
          >© {{ new Date().getFullYear() }} EduSphere. Ruang untuk terus
          bertumbuh.</span
        ><RouterLink to="/about"
          >Belajar tanpa batas <ArrowUpRight :size="13"
        /></RouterLink>
      </footer>
    </div>
    <div class="toast-stack" aria-live="polite">
      <div
        v-for="a in alerts"
        :key="a.id"
        class="app-toast"
        :class="{ error: a.error }"
      >
        {{ a.message
        }}<button
          aria-label="Tutup pesan"
          @click="alerts.splice(alerts.indexOf(a), 1)"
        >
          ×
        </button>
      </div>
    </div>
  </div>
</template>
