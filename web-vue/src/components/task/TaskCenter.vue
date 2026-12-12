<template>
  <n-popover trigger="click" placement="bottom-end" :width="360">
    <template #trigger>
      <n-badge :value="runningCount" :max="99" :show="runningCount > 0" type="warning">
        <n-button quaternary circle :title="$t('i18n_2488f57714')" :aria-label="$t('i18n_2488f57714')">
          <template #icon><ThunderboltOutlined /></template>
        </n-button>
      </n-badge>
    </template>

    <div class="task-center">
      <div class="task-center__header">
        <span>{{ $t('i18n_2488f57714') }}</span>
        <n-button text size="tiny" @click="load">{{ $t('i18n_e5f71fc31e') }}</n-button>
      </div>
      <n-spin :show="loading">
        <n-empty v-if="!tasks.length" :description="$t('i18n_0589e591b5')" size="small" />
        <div v-for="task in tasks" :key="task.id" class="task-item">
          <div class="task-item__row">
            <span class="task-item__title">{{ task.title }}</span>
            <n-tag size="tiny" :type="statusType(task.status)">{{ $t(statusText(task.status)) }}</n-tag>
          </div>
          <n-progress
            v-if="task.status === 'RUNNING' || task.status === 'CANCELING'"
            :percentage="task.progress || 0"
            :height="4"
            :show-indicator="false"
            status="info"
          />
          <div class="task-item__row task-item__meta">
            <span>{{ formatTime(task.createdAt) }}</span>
            <n-button
              v-if="task.status === 'RUNNING' || task.status === 'PENDING'"
              text
              size="tiny"
              type="warning"
              @click="cancel(task)"
            >
              {{ $t('i18n_d926e2f58e') }}
            </n-button>
          </div>
        </div>
      </n-spin>
    </div>
  </n-popover>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ThunderboltOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { cancelTask, listTasks, type AsyncTask } from '@/api/task'

const tasks = ref<AsyncTask[]>([])
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

const runningCount = computed(
  () => tasks.value.filter((task) => ['RUNNING', 'CANCELING', 'PENDING'].includes(task.status)).length
)

const formatTime = (value: number) => (value ? dayjs(value).format('MM-DD HH:mm') : '--')

const statusText = (status: string) => {
  const map: Record<string, string> = {
    PENDING: 'i18n_d679aea3aa',
    RUNNING: 'i18n_d679aea3aa',
    CANCELING: 'i18n_d679aea3aa',
    SUCCEEDED: 'i18n_330363dfc5',
    FAILED: 'i18n_acd5cb847a',
    CANCELED: 'i18n_2111ccbb19'
  }
  return map[status] || status
}

const statusType = (status: string) => {
  if (status === 'SUCCEEDED') return 'success'
  if (status === 'FAILED') return 'error'
  if (status === 'CANCELED') return 'default'
  return 'info'
}

const load = async () => {
  loading.value = true
  try {
    const res: any = await listTasks({ page: 1, pageSize: 10 })
    if (res.code === 200) {
      tasks.value = res.data?.result || []
    }
  } finally {
    loading.value = false
  }
}

const cancel = async (task: AsyncTask) => {
  await cancelTask(task.id)
  await load()
}

onMounted(() => {
  load()
  timer = setInterval(load, 10_000)
})

onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped>
.task-center {
  min-height: 80px;
}
.task-center__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  color: var(--v1-text-primary);
  font-weight: 500;
}
.task-item {
  padding: 8px 0;
  border-bottom: 1px solid var(--v1-divider);
}
.task-item:last-child {
  border-bottom: none;
}
.task-item__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.task-item__title {
  color: var(--v1-text-primary);
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.task-item__meta {
  margin-top: 4px;
  color: var(--v1-text-tertiary);
  font-size: 12px;
}
</style>
