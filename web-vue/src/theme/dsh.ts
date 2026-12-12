/**
 * DSH 主题适配层：把设计令牌映射为 Naive UI 主题覆盖与 CSS 变量。
 *
 * - 明暗两套令牌来自 `theme/tokens.ts`（唯一权威）；
 * - `createThemeOverrides(mode)` 供 `n-config-provider` 使用；
 * - `installDshCssVars(mode)` 把令牌注入 `:root`，页面样式统一引用 `var(--v1-*)`；
 * - `--dsh-*` 保留为兼容别名。
 */

import { darkTokens, lightTokens, themeTokens, type ThemeMode } from './tokens'

/** 兼容旧引用：暗色调色板 */
export const dshPalette = darkTokens

/** 字体栈（唯一权威来源） */
export const dshFontFamily =
  "-apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Helvetica Neue', Helvetica, Arial, sans-serif"
export const dshFontFamilyMono =
  "'SFMono-Regular', 'SF Mono', Menlo, Consolas, 'Liberation Mono', 'Courier New', monospace"

/** 明暗模式的 Naive UI 覆盖 */
export function createThemeOverrides(mode: ThemeMode) {
  const t = themeTokens[mode]
  return {
    common: {
      bodyColor: t.bgBase,
      cardColor: t.bgLayer2,
      modalColor: t.bgLayer2,
      popoverColor: t.bgLayer3,
      tableColor: t.bgBase,
      tableHeaderColor: t.bgLayer1,
      inputColor: t.bgLayer1,
      inputColorDisabled: t.bgLayer2,
      actionColor: t.bgLayer2,
      hoverColor: t.hoverOverlay,
      borderColor: t.border,
      dividerColor: t.divider,
      textColorBase: t.textPrimary,
      textColor1: t.textPrimary,
      textColor2: t.textSecondary,
      textColor3: t.textTertiary,
      textColorDisabled: t.textDisabled,
      primaryColor: t.primary,
      primaryColorHover: t.primaryHover,
      primaryColorPressed: t.primaryPressed,
      primaryColorSuppl: t.primary,
      successColor: t.success,
      warningColor: t.warning,
      errorColor: t.danger,
      infoColor: t.info,
      borderRadius: '6px',
      borderRadiusSmall: '4px',
      fontFamily: dshFontFamily,
      fontFamilyMono: dshFontFamilyMono
    },
    Card: {
      borderColor: t.divider,
      borderRadius: '8px'
    },
    DataTable: {
      thColor: t.bgLayer1,
      tdColor: t.bgBase,
      borderColor: t.divider,
      thTextColor: t.textSecondary,
      tdTextColor: t.textPrimary,
      thFontWeight: '500'
    },
    Dialog: {
      color: t.bgLayer2
    },
    Input: {
      color: t.bgLayer1,
      borderColor: t.border,
      borderRadius: '6px'
    },
    Tabs: {
      tabBorderColor: t.divider
    },
    Tag: {
      borderColor: t.border
    },
    Menu: {
      itemColorHover: t.hoverOverlay,
      itemColorActive: `${t.primary}26`,
      itemTextColorActive: mode === 'dark' ? t.primaryText : t.primary
    }
  }
}

/** 暗色默认覆盖（兼容旧引用） */
export const dshThemeOverrides = createThemeOverrides('dark')

const CSS_VAR_KEYS: Array<[string, keyof typeof darkTokens]> = [
  ['bg-base', 'bgBase'],
  ['bg-layer1', 'bgLayer1'],
  ['bg-layer2', 'bgLayer2'],
  ['bg-layer3', 'bgLayer3'],
  ['border', 'border'],
  ['border-strong', 'borderStrong'],
  ['divider', 'divider'],
  ['text-primary', 'textPrimary'],
  ['text-secondary', 'textSecondary'],
  ['text-tertiary', 'textTertiary'],
  ['text-disabled', 'textDisabled'],
  ['primary', 'primary'],
  ['primary-hover', 'primaryHover'],
  ['primary-pressed', 'primaryPressed'],
  ['primary-text', 'primaryText'],
  ['success', 'success'],
  ['warning', 'warning'],
  ['danger', 'danger'],
  ['info', 'info'],
  ['hover', 'hoverOverlay'],
  ['active', 'activeOverlay']
]

/** 把调色板注入为 :root CSS 变量（--v1-* 与兼容别名 --dsh-*） */
export function installDshCssVars(mode: ThemeMode = 'dark') {
  const tokens = mode === 'light' ? lightTokens : darkTokens
  const style = document.documentElement.style
  for (const [name, key] of CSS_VAR_KEYS) {
    const value = tokens[key] as string
    style.setProperty(`--v1-${name}`, value)
    style.setProperty(`--dsh-${name}`, value)
  }
  style.setProperty('--v1-font-family', dshFontFamily)
  style.setProperty('--v1-font-mono', dshFontFamilyMono)
  style.setProperty('--dsh-font-family', dshFontFamily)
  style.setProperty('--dsh-font-mono', dshFontFamilyMono)
  style.setProperty('--v1-shadow', tokens.shadow)
  document.documentElement.setAttribute('data-theme', mode)
}
