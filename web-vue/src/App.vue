<template>
  <n-config-provider :theme="naiveTheme" :theme-overrides="themeOverrides">
    <n-message-provider>
      <n-dialog-provider>
        <n-notification-provider>
          <n-spin
            :show="globalLoadingProps.show"
            :description="globalLoadingProps.description"
            :size="globalLoadingProps.size"
            :delay="globalLoadingProps.delay"
            content-class="globalLoading"
          >
            <router-view v-if="routerActivation" />
            <div v-if="pageloading" class="pageLoading"></div>
            <n-back-top />
          </n-spin>
        </n-notification-provider>
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>
<script lang="ts" setup>
import {
  NConfigProvider,
  NMessageProvider,
  NDialogProvider,
  NNotificationProvider,
  darkTheme,
  lightTheme
} from 'naive-ui'
import { onMounted, onUnmounted } from 'vue'
import { changeLang } from './i18n'
import { useI18n } from 'vue-i18n'
import { syncDiscreteTheme } from '@/d.ts/global/global'
import { createThemeOverrides, installDshCssVars } from '@/theme/dsh'
const routerActivation = ref(true)
const useGuideStore = guideStore()
const i18nHook = useI18n()
const t = i18nHook.t

const themeMode = computed<'light' | 'dark'>(() => (useGuideStore.getThemeView() === 'dark' ? 'dark' : 'light'))
const naiveTheme = computed(() => (themeMode.value === 'dark' ? darkTheme : lightTheme))
const themeOverrides = computed(() => createThemeOverrides(themeMode.value))

// 注入 --v1-* / --dsh-* CSS 变量，并随主题切换刷新
watch(
  themeMode,
  (mode) => installDshCssVars(mode),
  { immediate: true }
)

// 同步主题到离散弹层（$message/$notification/$confirm）
watch(
  naiveTheme,
  (t) => {
    syncDiscreteTheme(t === darkTheme ? 'dark' : 'light')
  },
  { immediate: true }
)

const nowLang = computed(() => {
  return useGuideStore.getLocale()
})

// 监听系统主题模式
const onMatchMediaChange = (e: MediaQueryListEvent) => {
  useGuideStore.setSystemIsDark(e.matches)
}
const changeI18n = (lang: string) => {
  changeLang(lang)
}
onMounted(() => {
  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', onMatchMediaChange)
  changeI18n(nowLang.value)
})

onUnmounted(() => {
  window.matchMedia('(prefers-color-scheme: dark)').removeEventListener('change', onMatchMediaChange)
})

const pageloading = ref(true)
const pageLoadingTimeout = ref()

const useAppStore = appStore()

const pageLoadingStore = computed(() => {
  return useAppStore.loading
})
watch(pageLoadingStore, (newValue) => {
  //
  if (newValue === 2) {
    clearTimeout(pageLoadingTimeout.value)
    globalLoading(false)
    pageloading.value = false
  } else {
    pageLoadingTimeout.value = setTimeout(() => {
      pageloading.value = true
      globalLoading({
        spinning: true,
        tip: t('i18n_6ad02e7a1b')
      })
    }, 500)
  }
})
// 打包后无效
// useAppStore.$subscribe((mutation, state) => {
//   const events: any = mutation.events
//   if (events && events.key === 'loading') {
//     if (events.newValue === 2) {
//       clearTimeout(pageLoadingTimeout.value)
//       globalLoading(false)
//       pageloading.value = false
//     } else {
//       pageLoadingTimeout.value = setTimeout(() => {
//         pageloading.value = true
//         globalLoading({
//           spinning: true,
//           tip: '页面资源加载中....'
//         })
//       }, 500)
//     }
//   }
// })

const reload = () => {
  routerActivation.value = false
  nextTick(() => {
    // const menuStore = useMenuStore()
    // 刷新菜单
    // menuStore.restLoadSystemMenus()
    routerActivation.value = true
  })
}

const globalLoadingProps = ref({
  show: false,
  description: t('i18n_26b5bd4947'),
  size: 'large' as const,
  delay: 500
})

/**
 * 全局 loading（兼容 Ant 的 spinning/tip 参数）
 * @param props 参数
 */
const globalLoading = (props: boolean | string | Record<string, any>) => {
  let newProps: any = {}
  if (typeof props === 'boolean') {
    newProps = { show: props }
  } else if (typeof props === 'string') {
    newProps = { description: props }
  } else if (Object.prototype.toString.call(props) === '[object Object]') {
    // 适配 Ant 的 spinning/tip 字段
    if ('spinning' in props) newProps.show = props.spinning
    if ('tip' in props) newProps.description = props.tip
    if ('size' in props) newProps.size = props.size
    if ('delay' in props) newProps.delay = props.delay
  } else {
    console.error(t('i18n_74955e648d'), props, Object.prototype.toString.call(props))
  }
  globalLoadingProps.value = { ...globalLoadingProps.value, ...newProps }
}

provide('reload', reload)
provide('globalLoading', globalLoading)
</script>
<style lang="less">
#app {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Helvetica Neue', Helvetica, Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  margin: 0;
  padding: 0;
}

.globalLoading {
  z-index: 99999;
  height: 100vh;
  // 注意：此处是 n-spin 内容容器（content-class），不要设置常驻背景/透明度——
  // 否则所有页面都会被一层"薄纱"罩住；真正的加载遮罩由 n-spin 在 show=true 时自行渲染。
}
</style>
<style scoped>
.pageLoading {
  position: absolute;
  display: flex;
  justify-content: center;
  align-items: center;
  flex-direction: column;
  min-height: 100vh;
  height: 100%;
  flex: 1;
}
</style>
