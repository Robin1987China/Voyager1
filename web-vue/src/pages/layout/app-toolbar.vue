<template>
  <div class="app-toolbar">
    <n-breadcrumb class="app-toolbar__crumbs">
      <n-breadcrumb-item v-for="(crumb, index) in crumbs" :key="index">{{ crumb }}</n-breadcrumb-item>
    </n-breadcrumb>
    <n-button size="small" quaternary class="app-toolbar__search" @click="openSearch">
      <template #icon><SearchOutlined /></template>
      <span class="app-toolbar__search-text">{{ $t('i18n_d84ee221be') }}</span>
      <kbd class="app-toolbar__kbd">⌘K</kbd>
    </n-button>

    <n-modal v-model:show="searchVisible" preset="card" class="command-modal" :bordered="false">
      <n-input
        ref="searchInput"
        v-model:value="keyword"
        :placeholder="$t('i18n_d84ee221be')"
        clearable
        @keydown.esc="searchVisible = false"
      />
      <n-list v-if="results.length" class="command-list" hoverable clickable>
        <n-list-item v-for="item in results" :key="item.id + item.path" @click="go(item)">
          <n-space align="center" justify="space-between">
            <span>{{ item.title }}</span>
            <span class="command-path">{{ item.path }}</span>
          </n-space>
        </n-list-item>
      </n-list>
      <n-empty v-else :description="$t('i18n_b32ba3f10e')" />
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { SearchOutlined } from '@ant-design/icons-vue'
import { useAllMenuStore } from '@/stores/menu2'

const props = defineProps<{ mode: string }>()

const menuStore = useAllMenuStore()
const router = useRouter()
const route = useRoute()

const keyword = ref('')
const searchVisible = ref(false)
const searchInput = ref()
const tabs = computed(() => menuStore.getTabList(props.mode) || [])
const activeKey = computed(() => menuStore.getActiveTabKey(props.mode))
const currentTab = computed(() => tabs.value.find((tab: any) => tab.key === activeKey.value))

const menus = computed(() => menuStore.getMenus(props.mode) || [])
const flatMenus = computed(() => {
  const list: any[] = []
  for (const menu of menus.value) {
    if (menu.path) {
      list.push({ id: menu.id, title: menu.title, path: menu.path, parentId: undefined })
    }
    for (const child of menu.childs || []) {
      if (child.path) {
        list.push({ id: child.id, title: child.title, path: child.path, parentId: menu.id })
      }
    }
  }
  return list
})

const crumbs = computed(() => {
  const tab = currentTab.value
  if (!tab) {
    return ['Voyager1']
  }
  const parent = flatMenus.value.find((item) => item.id === tab.parentId)
  return parent ? [parent.title, tab.title] : [tab.title]
})

const results = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  const list = key
    ? flatMenus.value.filter(
        (item) => item.title.toLowerCase().includes(key) || item.path.toLowerCase().includes(key)
      )
    : flatMenus.value
  return list.slice(0, 30)
})

const openSearch = () => {
  searchVisible.value = true
  nextTick(() => searchInput.value?.focus())
}

const go = (item: any) => {
  searchVisible.value = false
  keyword.value = ''
  router.push({ path: item.path, query: { ...route.query, sPid: item.parentId, sId: item.id } })
}

const onKeydown = (event: KeyboardEvent) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    openSearch()
  }
}

onMounted(() => window.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))

// 同步浏览器标题
watch(
  () => currentTab.value?.title,
  (title) => {
    document.title = title ? `${title} · Voyager1` : 'Voyager1'
  },
  { immediate: true }
)
</script>

<style scoped>
.app-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 16px 0;
  min-height: 32px;
}
.app-toolbar__crumbs :deep(.n-breadcrumb-item) {
  color: var(--v1-text-secondary);
}
.app-toolbar__search {
  color: var(--v1-text-secondary);
}
.app-toolbar__search-text {
  margin: 0 8px;
}
.app-toolbar__kbd {
  border: 1px solid var(--v1-border);
  border-radius: 4px;
  padding: 0 4px;
  font-size: 11px;
  color: var(--v1-text-tertiary);
}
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
