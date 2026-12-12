<template>
  <n-badge :value="unread" :max="99" :show="unread > 0">
    <n-button quaternary circle :title="$t('i18n_5660bcd256')" :aria-label="$t('i18n_5660bcd256')" @click="open">
      <template #icon><BellOutlined /></template>
    </n-button>
  </n-badge>

  <n-drawer v-model:show="show" :width="380" placement="right">
    <n-drawer-content :title="$t('i18n_5660bcd256')" closable>
      <template #header-extra>
        <n-button text size="small" :disabled="unread === 0" @click="markAll">
          {{ $t('i18n_1d1a68e1b7') }}
        </n-button>
      </template>
      <n-spin :show="loading">
        <n-empty v-if="!items.length" :description="$t('i18n_b32ba3f10e')" />
        <n-list v-else hoverable clickable>
          <n-list-item v-for="item in items" :key="item.id" @click="openItem(item)">
            <n-space vertical :size="4">
              <n-space align="center" :size="6">
                <n-badge dot :show="item.readFlag === 0" type="info" />
                <span class="notification-title">{{ item.title }}</span>
              </n-space>
              <span v-if="item.content" class="notification-content">{{ item.content }}</span>
              <span class="notification-time">{{ formatTime(item.createdAt) }}</span>
            </n-space>
          </n-list-item>
        </n-list>
      </n-spin>
    </n-drawer-content>
  </n-drawer>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { BellOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import {
  listNotifications,
  readAllNotifications,
  readNotifications,
  unreadCount,
  type NotificationItem
} from '@/api/notification'

const router = useRouter()
const show = ref(false)
const loading = ref(false)
const items = ref<NotificationItem[]>([])
const unread = ref(0)
let timer: ReturnType<typeof setInterval> | null = null

const formatTime = (value: number) => (value ? dayjs(value).format('MM-DD HH:mm') : '--')

const refreshUnread = async () => {
  try {
    const res: any = await unreadCount()
    if (res.code === 200) {
      unread.value = Number(res.data || 0)
    }
  } catch {
    // 通知轮询失败不打断主流程
  }
}

const load = async () => {
  loading.value = true
  try {
    const res: any = await listNotifications({ page: 1, pageSize: 30 })
    if (res.code === 200) {
      items.value = res.data?.result || []
    }
  } finally {
    loading.value = false
  }
}

const open = async () => {
  show.value = true
  await Promise.all([load(), refreshUnread()])
}

const openItem = async (item: NotificationItem) => {
  if (item.readFlag === 0) {
    await readNotifications([item.id])
    item.readFlag = 1
    unread.value = Math.max(0, unread.value - 1)
  }
  if (item.link) {
    show.value = false
    router.push(item.link)
  }
}

const markAll = async () => {
  await readAllNotifications()
  items.value = items.value.map((item) => ({ ...item, readFlag: 1 }))
  unread.value = 0
}

onMounted(() => {
  refreshUnread()
  timer = setInterval(refreshUnread, 60_000)
})

onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped>
.notification-title {
  color: var(--v1-text-primary);
  font-size: 14px;
}
.notification-content {
  color: var(--v1-text-secondary);
  font-size: 13px;
}
.notification-time {
  color: var(--v1-text-tertiary);
  font-size: 12px;
}
</style>
