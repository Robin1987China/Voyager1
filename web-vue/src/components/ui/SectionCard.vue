<template>
  <n-card size="small" class="section-card" :bordered="true">
    <template #header>
      <div class="section-card__header">
        <div>
          <span class="section-card__title">{{ title }}</span>
          <span v-if="subtitle" class="section-card__subtitle">{{ subtitle }}</span>
        </div>
        <slot name="extra" />
      </div>
    </template>
    <slot />
  </n-card>
</template>

<script setup lang="ts">
defineProps<{ title: string; subtitle?: string }>()
</script>

<style scoped>
.section-card + .section-card {
  margin-top: 12px;
}
.section-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.section-card__title {
  color: var(--v1-text-primary);
  font-weight: 500;
}
.section-card__subtitle {
  margin-left: 8px;
  color: var(--v1-text-tertiary);
  font-size: 12px;
}
</style>
