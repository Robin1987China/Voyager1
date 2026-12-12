<template>
  <n-card size="small" class="stat-card" :bordered="true" hoverable @click="onClick">
    <n-skeleton v-if="loading" text :repeat="2" />
    <template v-else>
      <div class="stat-card__label">{{ label }}</div>
      <div class="stat-card__value">
        {{ value ?? '--' }}<span v-if="suffix" class="stat-card__suffix">{{ suffix }}</span>
      </div>
      <div v-if="hint" class="stat-card__hint">{{ hint }}</div>
    </template>
  </n-card>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const props = defineProps<{
  label: string
  value?: string | number | null
  suffix?: string
  hint?: string
  loading?: boolean
  to?: string
}>()
const router = useRouter()
const onClick = () => {
  if (props.to) router.push(props.to)
}
</script>

<style scoped>
.stat-card {
  cursor: pointer;
}
.stat-card__label {
  color: var(--v1-text-secondary);
  font-size: 13px;
}
.stat-card__value {
  margin-top: 6px;
  color: var(--v1-text-primary);
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
}
.stat-card__suffix {
  margin-left: 4px;
  font-size: 13px;
  font-weight: 400;
  color: var(--v1-text-tertiary);
}
.stat-card__hint {
  margin-top: 4px;
  font-size: 12px;
  color: var(--v1-text-tertiary);
}
</style>
