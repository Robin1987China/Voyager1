<template>
  <n-card size="small" class="chart-card" :bordered="true">
    <template #header>
      <div class="chart-card__header">
        <span>{{ title }}</span>
        <slot name="extra" />
      </div>
    </template>
    <n-skeleton v-if="loading" text :repeat="5" style="height: 180px" />
    <n-empty v-else-if="empty" :description="emptyText" style="height: 180px; display: flex; align-items: center" />
    <div v-else ref="chartEl" class="chart-card__body" :style="{ height }" />
  </n-card>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = withDefaults(
  defineProps<{
    title: string
    option: Record<string, unknown>
    height?: string
    loading?: boolean
    empty?: boolean
    emptyText?: string
  }>(),
  { height: '220px', loading: false, empty: false, emptyText: '暂无数据' }
)

const chartEl = ref<HTMLElement>()
let chart: echarts.ECharts | null = null
let observer: ResizeObserver | null = null

const resolveCssVars = (value: unknown): unknown => {
  if (typeof value === 'string') {
    const match = value.match(/^var\((--[\w-]+)\)$/)
    if (match) {
      const resolved = getComputedStyle(document.documentElement).getPropertyValue(match[1]).trim()
      return resolved || value
    }
    return value
  }
  if (Array.isArray(value)) return value.map(resolveCssVars)
  if (value && typeof value === 'object') {
    const result: Record<string, unknown> = {}
    for (const [key, item] of Object.entries(value as Record<string, unknown>)) {
      result[key] = resolveCssVars(item)
    }
    return result
  }
  return value
}

const render = async () => {
  await nextTick()
  if (!chartEl.value) return
  if (!chart) {
    chart = echarts.init(chartEl.value, undefined, { renderer: 'canvas' })
    observer = new ResizeObserver(() => chart?.resize())
    observer.observe(chartEl.value)
  }
  chart.setOption({ ...(resolveCssVars(props.option) as Record<string, unknown>), backgroundColor: 'transparent' }, true)
}

onMounted(render)
watch(() => props.option, render, { deep: true })
watch(
  () => [props.empty, props.loading],
  () => {
    if (!props.empty && !props.loading) render()
  }
)

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.chart-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--v1-text-primary);
  font-weight: 500;
}
.chart-card__body {
  width: 100%;
}
</style>
