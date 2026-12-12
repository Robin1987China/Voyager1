/**
 * 前端菜单分组（表现层重排，不改后端菜单数据/权限）。
 * 7 个后端分组 → 「总览」+ 交付 / 资源 / 运维 / 成本 四组。
 */

export interface MenuSection {
  key: string
  titleKey: string
  titles: string[]
}

/** 顺序即侧栏展示顺序 */
export const MENU_SECTIONS: MenuSection[] = [
  {
    key: 'section-delivery',
    titleKey: 'i18n_de78900caa',
    titles: ['应用', '构建任务', '版本管理', '环境管理', '部署记录']
  },
  {
    key: 'section-resource',
    titleKey: 'i18n_eee83a9211',
    titles: ['节点', '项目', 'SSH 终端', '命令管理', '节点授权', 'Docker 容器', 'Docker 集群', '云账号', 'K8s 集群']
  },
  {
    key: 'section-ops',
    titleKey: 'i18n_60eec86da0',
    titles: ['监控列表', '操作日志', '脚本', '环境变量', '文件', '静态文件', '证书管理', '网络工具', 'Cron 表达式']
  },
  {
    key: 'section-cost',
    titleKey: 'i18n_7e237e9459',
    titles: ['成本管理']
  }
]

/** 子项图标（与 Icon.ts 的 key 对应） */
export const MENU_ITEM_ICONS: Record<string, string> = {
  应用: 'project',
  构建任务: 'build',
  版本管理: 'file-text',
  环境管理: 'apartment',
  部署记录: 'rocket',
  节点: 'desktop',
  项目: 'folder',
  'SSH 终端': 'code',
  命令管理: 'tool',
  节点授权: 'gateway',
  'Docker 容器': 'hdd',
  'Docker 集群': 'cluster',
  云账号: 'cloud',
  'K8s 集群': 'cluster',
  成本管理: 'save',
  监控列表: 'monitor',
  操作日志: 'file-text',
  脚本: 'code',
  环境变量: 'setting',
  文件: 'folder',
  静态文件: 'file',
  证书管理: 'alert',
  网络工具: 'gateway',
  'Cron 表达式': 'setting'
}

export const HOME_MENU_TITLE = '总览'
