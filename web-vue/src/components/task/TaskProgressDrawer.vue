<template>
  <n-drawer :show="show" :width="480" placement="right" @update:show="onUpdateShow">
    <n-drawer-content :title="$t('i18n_7baf47953f')" closable>
      <n-spin :show="loading">
        <template v-if="task">
          <n-space vertical :size="12">
            <n-space align="center" justify="space-between">
              <span class="task-title">{{ task.title }}</span>
              <n-tag :type="statusType(task.status)" size="small">{{ $t(statusKey(task.status)) }}</n-tag>
            </n-space>
            <n-progress :percentage="task.progress || 0" :status="progressStatus(task.status)" />
            <n-alert v-if="task.error" type="error" :show-icon="true">{{ task.error }}</n-alert>
            <n-alert v-else-if="task.result" type="success" :show-icon="true">{{ task.result }}</n-alert>

            <div class="section-title">{{ $t('i18n_059094ea05') }}</div>
            <n-empty v-if="!steps.length" :description="$t('i18n_0589e591b5')" size="small" />
            <n-timeline v-else>
              <n-timeline-item
                v-for="step in steps"
                :key="step.id"
                :type="stepType(step.status)"
                :title="step.name"
                :content="step.message || ''"
              />
            </n-timeline>
          </n-space>
        </template>
        <n-empty v-else :description="$t('i18n_0589e591b5')" />
      </n-spin>

      <template #footer>
        <n-space justify="end">
          <n-button
            v-if="task && (task.status === 'RUNNING' || task.status === 'PENDING')"
            type="warning"
            @click="cancel"
          >
            {{ $t('i18n_d926e2f58e') }}
          </n-button>
          <n-button @click="onUpdateShow(false)">{{ $t('i18n_b15d91274e') }}</n-button>
        </n-space>
      </template>
    </n-drawer-content>
  </n-drawer>
</template>

<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { cancelTask, getTask, type AsyncTask } from '@/api/task'

const props = defineProps<{ show: boolean; taskId: string }>()
const emit = defineEmits<{ (e: 'update:show', value: boolean): void }>()

interface TaskStep {
  id: string
  name: string
  status: string
  message?: string
}

const task = ref<AsyncTask | null>(null)
const steps = ref<TaskStep[]>([])
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

const statusKey = (status: string) => {
  const map: Record<string, string> = {
    PENDING: 'i18n_46e3867956',
    RUNNING: 'i18n_46e3867956',
    CANCELING: 'i18n_46e3867956',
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

const progressStatus = (status: string) =>
  status === 'FAILED' ? 'error' : status === 'SUCCEEDED' ? 'success' : 'default'

const stepType = (status: string) => {
  if (status === 'SUCCEEDED') return 'success'
  if (status === 'FAILED') return 'error'
  return 'info'
}

const load = async () => {
  if (!props.taskId) return
  loading.value = true
  try {
    const res: any = await getTask(props.taskId)
    if (res.code === 200 && res.data) {
      task.value = res.data.task
      steps.value = res.data.steps || []
      if (['SUCCEEDED', 'FAILED', 'CANCELED'].includes(task.value?.status || '')) {
        stop()
      }
    }
  } finally {
    loading.value = false
  }
}

const stop = () => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

const start = () => {
  stop()
  load()
  timer = setInterval(load, 1000)
}

const cancel = async () => {
  if (!props.taskId) return
  await cancelTask(props.taskId)
  await load()
}

const onUpdateShow = (value: boolean) => {
  emit('update:show', value)
}

watch(
  () => props.show,
  (visible) => {
    if (visible) start()
    else stop()
  }
)

watch(() => props.taskId, () => {
  if (props.show) start()
})

onBeforeUnmount(stop)
</script>

<style scoped>
.task-title {
  color: var(--v1-text-primary);
  font-weight: 500;
}
.section-title {
  margin-top: 8px;
  color: var(--v1-text-secondary);
  font-size: 13px;
}
</style>
