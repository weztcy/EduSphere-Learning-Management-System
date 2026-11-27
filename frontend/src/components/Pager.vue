<script setup lang="ts">
defineProps<{ page: number; total: number; size: number }>();
defineEmits<{ change: [number] }>();
</script>
<template>
  <div class="pager" v-if="total > size">
    <button
      class="btn btn-light"
      :disabled="page === 1"
      @click="$emit('change', page - 1)"
    >
      Sebelumnya</button
    ><span>Halaman {{ page }} dari {{ Math.ceil(total / size) }}</span
    ><button
      class="btn btn-light"
      :disabled="page * size >= total"
      @click="$emit('change', page + 1)"
    >
      Berikutnya
    </button>
  </div>
</template>
