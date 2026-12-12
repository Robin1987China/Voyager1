<template>
  <div class="page-hero">
    <div class="page-hero__main">
      <h1 class="page-hero__title">{{ title }}</h1>
      <div v-if="description" class="page-hero__desc">{{ description }}</div>
      <div v-if="$slots.tags" class="page-hero__tags"><slot name="tags" /></div>
    </div>
    <div v-if="$slots.actions" class="page-hero__actions"><slot name="actions" /></div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ title: string; description?: string }>()
</script>

<style scoped>
.page-hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 4px 0 16px;
}
.page-hero__title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--v1-text-primary);
}
.page-hero__desc {
  margin-top: 6px;
  font-size: 13px;
  color: var(--v1-text-secondary);
}
.page-hero__tags {
  margin-top: 8px;
}
.page-hero__actions {
  flex-shrink: 0;
  display: flex;
  gap: 8px;
  align-items: center;
}
</style>
