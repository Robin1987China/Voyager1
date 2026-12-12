#!/usr/bin/env node
/**
 * 样式硬编码色值审计：统计 .vue <style> 块中的 hex 色值，防止新增。
 *
 * 用法：
 *   node scripts/style-audit.mjs            # 对比基线，超出则失败
 *   node scripts/style-audit.mjs --update   # 更新基线（仅在确认为修复后）
 *
 * 目标（v0.1.0）：逐步迁移到 var(--v1-*)，基线最终归零。
 */
import { readdirSync, readFileSync, statSync, writeFileSync, existsSync } from 'node:fs'
import { join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const baselineFile = join(root, '.style-audit-baseline.json')
const update = process.argv.includes('--update')

function walk(dir, out = []) {
  for (const name of readdirSync(dir)) {
    const p = join(dir, name)
    const st = statSync(p)
    if (st.isDirectory()) walk(p, out)
    else if (name.endsWith('.vue')) out.push(p)
  }
  return out
}

const hexRe = /#[0-9a-fA-F]{3,8}\b/g
// 品牌视觉/终端/语法高亮属于设计稿固定色，不走可切换主题令牌
const ALLOW_FILES = [
  'src/pages/layout/default-bg.vue',
  'src/pages/login/index.vue',
  'src/components/terminal/index.vue',
  'src/components/logView/view-pre.vue'
]
const styleRe = /<style[^>]*>([\s\S]*?)<\/style>/g
const violations = []

for (const file of walk(join(root, 'src'))) {
  if (ALLOW_FILES.some((allowed) => file.endsWith(allowed))) continue
  const content = readFileSync(file, 'utf8')
  let match
  while ((match = styleRe.exec(content))) {
    const style = match[1]
      .replace(/\/\*[\s\S]*?\*\//g, '')
      .replace(/^\s*\/\/.*$/gm, '')
    const lines = content.slice(0, match.index).split('\n').length
    style.split('\n').forEach((line, i) => {
      const hits = line.match(hexRe)
      if (hits) {
        violations.push({ file: file.slice(root.length + 1), line: lines + i, value: hits.join(',') })
      }
    })
  }
}

const baseline = existsSync(baselineFile) ? JSON.parse(readFileSync(baselineFile, 'utf8')) : { max: 0 }

if (update) {
  writeFileSync(baselineFile, JSON.stringify({ max: violations.length }, null, 2) + '\n')
  console.log(`基线已更新：${violations.length}`)
  process.exit(0)
}

if (violations.length > baseline.max) {
  console.error(`硬编码色值新增：${violations.length}（基线 ${baseline.max}）`)
  for (const v of violations.slice(0, 20)) {
    console.error(`  ${v.file}:${v.line}  ${v.value}`)
  }
  console.error('请改用 var(--v1-*) 设计令牌。')
  process.exit(1)
}

console.log(`样式审计通过：${violations.length} 处（基线 ${baseline.max}）`)
