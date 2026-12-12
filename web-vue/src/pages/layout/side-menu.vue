<template>
  <div>
    <n-menu
      v-model:value="selectedKeys"
      :theme="theme"
      :options="menuOptions"
      class="menu"
      :default-expanded-keys="sectionKeys"
      @update:value="handleMenuClick"
    />
  </div>
</template>
<script>
import { h } from 'vue'
import { mapState } from 'pinia'
import Icon from '@/components/Icon'
import { useAllMenuStore } from '@/stores/menu2'
import { useGuideStore } from '@/stores/guide'
import { useAppStore } from '@/stores/app'
import { MENU_SECTIONS, MENU_ITEM_ICONS, HOME_MENU_TITLE } from '@/config/menu-sections'
export default {
  components: {
    Icon
  },
  props: {
    mode: {
      type: String,
      default: ''
    },
    theme: {
      type: String,
      default: ''
    }
  },
  data() {
    return {}
  },
  computed: {
    ...mapState(useGuideStore, ['getGuideCache']),
    ...mapState(useAppStore, ['getCollapsed']),
    selectedKeys: {
      get() {
        // naive n-menu 的 value 是单值（string | number | null），不是数组
        return useAllMenuStore().getActiveMenuKey(this.mode)
      },
      set() {}
    },
    getMenus() {
      return useAllMenuStore().getMenus(this.mode)
    },
    sectionKeys() {
      return MENU_SECTIONS.map((section) => section.key)
    },
    menuMultipleFlag() {
      return this.getGuideCache.menuMultipleFlag === undefined ? true : this.getGuideCache.menuMultipleFlag
    },
    menuOptions() {
      const icon = (type, size = '18px') =>
        type ? () => h(Icon, { type, style: { fontSize: size } }) : undefined
      const toItem = (menu) => ({
        key: String(menu.id),
        label: menu.title,
        icon: icon(MENU_ITEM_ICONS[menu.title], '16px')
      })

      // 后端菜单 → 前端分组（表现层重排）
      const byTitle = new Map()
      for (const group of this.getMenus || []) {
        for (const child of group.childs || []) {
          byTitle.set(child.title, child)
        }
      }
      const options = []
      const home = (this.getMenus || []).find((menu) => menu.title === HOME_MENU_TITLE)
      if (home) {
        options.push({
          key: String(home.id),
          label: home.title,
          icon: icon(home.icon_v3)
        })
      }
      const sectionIcons = {
        'section-delivery': 'rocket',
        'section-resource': 'cloud-server',
        'section-ops': 'monitor',
        'section-cost': 'save'
      }
      for (const section of MENU_SECTIONS) {
        const children = section.titles.map((title) => byTitle.get(title)).filter(Boolean).map(toItem)
        if (!children.length) continue
        options.push({
          key: section.key,
          label: this.$t(section.titleKey),
          icon: icon(sectionIcons[section.key] || 'folder'),
          children
        })
      }
      return options
    }
  },
  created() {
    useAllMenuStore().menuOpenKeys(this.mode, this.$route.query.sPid || '')
  },
  beforeUnmount() {},
  methods: {
    // 点击菜单（n-menu @update:value 传 key，映射回菜单项）
    handleMenuClick(key) {
      const findMenu = (menus, id) => {
        for (const m of menus) {
          if (String(m.id) === String(key)) return m
          if (m.childs && m.childs.length) {
            const found = findMenu(m.childs, id)
            if (found) return found
          }
        }
        return null
      }
      const menu = findMenu(this.getMenus, key)
      if (menu) this.handleClick(menu)
    },
    // 菜单打开
    openChange(keys) {
      if (keys.length && !this.menuMultipleFlag) {
        // 保留一个打开
        keys = [keys[keys.length - 1]]
      }

      useAllMenuStore().menuOpenKeys(this.mode, keys)
    },
    // 点击菜单
    handleClick(subMenu) {
      // 如果路由不存在
      if (!subMenu.path) {
        $notification.error({
          message: this.$t('i18n_130318a2a1')
        })
        return false
      }
      // 如果跳转路由跟当前一致
      if (this.$route.path === subMenu.path) {
        // $notification({
        //   message: "已经在当前页面了",
        // });
        return false
      }
      // 跳转路由
      this.$router.push({
        query: {
          ...this.$route.query,
          sPid: subMenu.parent?.id,
          sId: subMenu.id
        },
        path: subMenu.path
      })
      // this.$router.push()
    }
  }
}
</script>
<style scoped>
.menu {
  border-inline-end: 0 !important;
}
</style>

<style scoped>
.menu :deep(.n-menu-item-content) {
  height: 36px;
  line-height: 36px;
  border-radius: 6px;
  margin: 1px 8px;
}
.menu :deep(.n-menu-item-content-header) {
  font-size: 14px;
}
.menu :deep(.n-submenu > .n-menu-item-content .n-menu-item-content-header) {
  font-weight: 500;
  color: var(--v1-text-secondary);
}
.menu :deep(.n-menu-item-content--selected) {
  position: relative;
}
.menu :deep(.n-menu-item-content--selected::before) {
  content: '';
  position: absolute;
  left: -8px;
  top: 8px;
  bottom: 8px;
  width: 3px;
  border-radius: 2px;
  background: var(--v1-primary-text);
}
</style>
