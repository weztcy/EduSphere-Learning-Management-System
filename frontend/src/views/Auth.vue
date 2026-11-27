<script setup lang="ts">
import { computed, ref, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { GraduationCap, ArrowRight } from "lucide-vue-next";
import { api, session, perform, toast } from "../lib/api";
const route = useRoute(),
  router = useRouter(),
  busy = ref(false),
  done = ref(false),
  name = ref(""),
  email = ref(""),
  password = ref("");
const mode = computed(() => route.path.slice(1));
const heading = computed(
  () =>
    ({
      login: "Selamat datang kembali.",
      register: "Perjalanan hebat dimulai di sini.",
      forgot: "Lupa kata sandi?",
      reset: "Buat kata sandi baru.",
      "verify-email": "Verifikasi email Anda.",
    })[mode.value],
);
async function submit() {
  if (busy.value) return;
  busy.value = true;
  try {
    if (mode.value === "login" || mode.value === "register") {
      session.user = await api("/auth/" + mode.value, "POST", {
        name: name.value,
        email: email.value,
        password: password.value,
      });
      const next = String(route.query.next || "/dashboard");
      await router.push(
        next.startsWith("/") && !next.startsWith("//") ? next : "/dashboard",
      );
    } else if (mode.value === "forgot") {
      await api("/auth/forgot-password", "POST", { email: email.value });
      done.value = true;
    } else if (mode.value === "reset") {
      await api("/auth/reset-password", "POST", {
        token: route.query.token,
        password: password.value,
      });
      toast("Kata sandi diperbarui. Silakan masuk.");
      await router.push("/login");
    } else {
      await api("/auth/verify-email", "POST", { token: route.query.token });
      done.value = true;
    }
  } catch {
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="auth-layout">
    <section class="auth-story">
      <GraduationCap :size="45" /><span class="eyebrow text-white mt-4"
        >YOUR NEXT CHAPTER</span
      >
      <h1>Pengetahuan baru.<br />Peluang tak terbatas.</h1>
      <p>
        Bangun keterampilan, temukan inspirasi, dan bertumbuh bersama komunitas
        pembelajar.
      </p>
      <div class="auth-orb">e<span>✦</span></div>
      <small>Setiap hari adalah kesempatan untuk belajar.</small>
    </section>
    <section class="auth-form">
      <div class="eyebrow">EDUSPHERE ACCOUNT</div>
      <h2>{{ heading }}</h2>
      <p class="text-muted">
        {{
          mode === "login"
            ? "Lanjutkan langkah menuju tujuan belajarmu."
            : "Belajar dengan ritmemu, berkembang dengan caramu."
        }}
      </p>
      <div v-if="done" class="notice success">
        {{
          mode === "forgot"
            ? "Jika email terdaftar, tautan reset telah dikirim. Periksa kotak masuk Anda."
            : "Email berhasil diverifikasi."
        }}<RouterLink to="/login" class="d-block mt-3"
          >Kembali masuk →</RouterLink
        >
      </div>
      <form v-else @submit.prevent="submit" class="form-stack">
        <label v-if="mode === 'register'"
          >Nama lengkap<input
            v-model="name"
            required
            maxlength="120"
            autocomplete="name"
            class="form-control"
            placeholder="Nama lengkap Anda" /></label
        ><label v-if="['login', 'register', 'forgot'].includes(mode)"
          >Alamat email<input
            type="email"
            v-model="email"
            required
            autocomplete="email"
            class="form-control"
            placeholder="nama@email.com" /></label
        ><label v-if="['login', 'register', 'reset'].includes(mode)"
          >Kata sandi<input
            v-model="password"
            type="password"
            :minlength="mode === 'login' ? 1 : 10"
            maxlength="72"
            required
            :autocomplete="
              mode === 'login' ? 'current-password' : 'new-password'
            "
            class="form-control"
            placeholder="Minimal 10 karakter" /></label
        ><RouterLink v-if="mode === 'login'" to="/forgot" class="text-end small"
          >Lupa kata sandi?</RouterLink
        ><button class="btn btn-primary" :disabled="busy">
          {{
            busy
              ? "Memproses…"
              : mode === "login"
                ? "Masuk ke akun"
                : mode === "register"
                  ? "Buat akun gratis"
                  : mode === "verify-email"
                    ? "Verifikasi email"
                    : "Kirim"
          }}
          <ArrowRight :size="17" />
        </button>
      </form>
      <p v-if="mode === 'login'" class="small text-center mt-4">
        Belum punya akun?
        <RouterLink to="/register">Daftar sekarang</RouterLink>
      </p>
      <p v-else class="small text-center mt-4">
        Sudah punya akun? <RouterLink to="/login">Masuk</RouterLink>
      </p>
    </section>
  </div>
</template>
