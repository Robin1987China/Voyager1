/**
 * Voyager1 设计令牌（Design Tokens）—— light / dark 双主题的唯一权威来源。
 *
 * 约定：
 * - 页面与组件不再直接写 hex，统一引用 `var(--v1-*)` 或 `useThemeTokens()`；
 * - Naive UI 主题覆盖由 `theme/naive.ts` 从这里取值生成；
 * - `--dsh-*` 保留为兼容别名，指向同名 `--v1-*`。
 */

export type ThemeMode = 'light' | 'dark'

export interface ThemeTokens {
  /** 背景层次 */
  bgBase: string
  bgLayer1: string
  bgLayer2: string
  bgLayer3: string
  /** 描边 / 分隔 */
  border: string
  borderStrong: string
  divider: string
  /** 文字 */
  textPrimary: string
  textSecondary: string
  textTertiary: string
  textDisabled: string
  /** 品牌色 */
  primary: string
  primaryHover: string
  primaryPressed: string
  /** 用于文字/链接的品牌色（保证对比度 >= 4.5） */
  primaryText: string
  /** 语义色 */
  success: string
  warning: string
  danger: string
  info: string
  /** 交互覆盖层 */
  hoverOverlay: string
  activeOverlay: string
  /** 阴影 */
  shadow: string
}

export const darkTokens: ThemeTokens = {
  bgBase: '#151517',
  bgLayer1: '#1b1b1c',
  bgLayer2: '#232324',
  bgLayer3: '#2c2c2e',
  border: '#353638',
  borderStrong: '#4a4c50',
  divider: '#2c2c2e',
  textPrimary: '#f9fafb',
  textSecondary: '#a3a8b0',
  textTertiary: '#8b9099',
  textDisabled: '#5a5e65',
  primary: '#3f6fd8',
  primaryHover: '#5583e6',
  primaryPressed: '#3560bd',
  primaryText: '#7ba0f5',
  success: '#3fae6a',
  warning: '#d8a13f',
  danger: '#e05a5a',
  info: '#4aa3df',
  hoverOverlay: '#ffffff14',
  activeOverlay: '#ffffff1f',
  shadow: '0 12px 32px rgba(0, 0, 0, 0.45)'
}

export const lightTokens: ThemeTokens = {
  bgBase: '#f5f6f8',
  bgLayer1: '#ffffff',
  bgLayer2: '#ffffff',
  bgLayer3: '#f0f2f5',
  border: '#dfe3e8',
  borderStrong: '#c4cad3',
  divider: '#eceef2',
  textPrimary: '#111827',
  textSecondary: '#4b5563',
  textTertiary: '#6b7280',
  textDisabled: '#9ca3af',
  primary: '#2f5fc4',
  primaryHover: '#3f6fd8',
  primaryPressed: '#264fa6',
  primaryText: '#2f5fc4',
  success: '#1f8a4c',
  warning: '#a86a12',
  danger: '#c0392b',
  info: '#1f6fa8',
  hoverOverlay: '#0000000a',
  activeOverlay: '#00000014',
  shadow: '0 12px 32px rgba(15, 23, 42, 0.12)'
}

export const themeTokens: Record<ThemeMode, ThemeTokens> = {
  light: lightTokens,
  dark: darkTokens
}

/** 4px 基准间距 */
export const spacing = {
  xxs: '4px',
  xs: '8px',
  sm: '12px',
  md: '16px',
  lg: '24px',
  xl: '32px',
  xxl: '48px'
} as const

/** 圆角 */
export const radius = {
  sm: '4px',
  md: '6px',
  lg: '8px',
  xl: '12px',
  pill: '999px'
} as const

/** 字号阶梯 */
export const fontSize = {
  caption: '12px',
  small: '13px',
  body: '14px',
  title: '16px',
  heading: '20px',
  display: '24px',
  hero: '32px'
} as const

export const fontWeight = {
  regular: '400',
  medium: '500',
  semibold: '600',
  bold: '700'
} as const

export const motion = {
  fast: '120ms',
  base: '180ms',
  slow: '280ms',
  easing: 'cubic-bezier(0.2, 0, 0, 1)'
} as const

export const breakpoints = {
  xl: 1440,
  lg: 1200,
  md: 992,
  sm: 768
} as const
