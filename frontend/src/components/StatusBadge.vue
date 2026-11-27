<script setup lang="ts">
defineProps<{ value: string }>();
const labels: Record<string, string> = {
  ACTIVE: "Aktif",
  COMPLETED: "Selesai",
  PUBLISHED: "Diterbitkan",
  DRAFT: "Draft",
  PENDING_REVIEW: "Menunggu review",
  REJECTED: "Ditolak",
  ARCHIVED: "Diarsipkan",
  SUSPENDED: "Disuspensi",
  CANCELLED: "Dibatalkan",
  BLOCKED: "Diblokir",
  INACTIVE: "Nonaktif",
  SUBMITTED: "Terkirim",
  NEEDS_REVIEW: "Perlu penilaian",
  IN_PROGRESS: "Dikerjakan",
  GRADED: "Dinilai",
  LATE: "Terlambat",
  RETURNED: "Perlu revisi",
  VALID: "Valid",
  REVOKED: "Dibatalkan",
  OPEN: "Terbuka",
  RESOLVED: "Ditangani",
};
</script>
<template>
  <span class="status-badge" :class="value.toLowerCase()">{{
    labels[value] || value
  }}</span>
</template>
