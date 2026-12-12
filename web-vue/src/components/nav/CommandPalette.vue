<template>
  <n-button quaternary circle :title="$t('i18n_d84ee221be')" :aria-label="$t('i18n_d84ee221be')" @click="open">
    <template #icon><SearchOutlined /></template>
  </n-button>

  <n-modal v-model:show="visible" preset="card" class="command-modal" :bordered="false">
    <n-input
      ref="searchInput"
      v-model:value="keyword"
      :placeholder="$t('i18n_d84ee221be')"
      clearable
      @keydown.esc="visible = false"
    />
    <n-list v-if="results.length" class="command-list" hoverable clickable>
      <n-list-item v-for="item in results" :key="item.id" @click="go(item)">
        <n-space align="center" justify="space-between">
          <span>{{ item.title }}</span>
          <span class="command-path">{{ item.group }}</span>
        </n-space>
      </n-list-item>
    </n-list>
    <n-empty v-else :description="$t('i18n_d818e0524a')" />
  </n-modal>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { SearchOutlined } from '@ant-design/icons-vue'
import { useAllMenuStore } from '@/stores/menu2'

const props = defineProps<{ mode: string }>()
const router = useRouter()
const route = useRoute()
const menuStore = useAllMenuStore()

const visible = ref(false)
const keyword = ref('')
const searchInput = ref()
const menus = computed(() => menuStore.getMenus(props.mode) || [])
const flatMenus = computed(() => {
  const list: any[] = []
  for (const menu of menus.value) {
    if (menu.path) list.push({ id: menu.id, title: menu.title, path: menu.path, group: '', parentId: undefined })
    for (const child of menu.childs || []) {
      if (child.path) list.push({ id: child.id, title: child.title, path: child.path, group: menu.title, parentId: menu.id })
    }
  }
  return list
})
const results = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  const list = key
    ? flatMenus.value.filter((item) => item.title.toLowerCase().includes(key) || item.path.toLowerCase().includes(key))
    : flatMenus.value
  return list.slice(0, 30)
})

const open = () => {
  visible.value = true
  nextTick(() => searchInput.value?.focus())
}
const go = (item: any) => {
  visible.value = false
  keyword.value = ''
  router.push({ path: item.path, query: { ...route.query, sPid: item.parentId, sId: item.id } })
}
const onKeydown = (event: KeyboardEvent) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    open()
  }
}
onMounted(() => window.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<style scoped>
.command-modal {
  width: min(92vw, 560px);
}
.command-list {
  margin-top: 12px;
  max-height: 50vh;
  overflow: auto;
}
.command-path {
  color: var(--v1-text-tertiary);
  font-size: 12px;
}
</style>
