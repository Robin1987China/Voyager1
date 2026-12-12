#!/usr/bin/env node
/**
 * v0.1.0 体验验收（零依赖 CDP）：
 * 1) 登录后检查工具栏/面包屑/通知/任务入口/标题同步
 * 2) Cmd+K 命令面板
 * 3) 3 个断点截图（overview / system-upgrade）
 * 4) 基础可访问性统计（无可见文本且无 aria-label/title 的按钮）
 *
 * 用法：node script/ux-acceptance.mjs --pwd <明文密码> [--base http://127.0.0.1:2122]
 */
import { spawn } from 'node:child_process'
import { createHash } from 'node:crypto'
import { mkdirSync, writeFileSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const REPO_ROOT = path.resolve(__dirname, '..')

const args = process.argv.slice(2)
const opt = (name, def) => {
  const i = args.indexOf(`--${name}`)
  return i >= 0 && args[i + 1] ? args[i + 1] : def
}
const BASE = opt('base', 'http://127.0.0.1:2122')
const USER = opt('user', 'admin')
const PWD = opt('pwd', '')
const CHROME = opt('chrome', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome')
const PORT = 9224
const SHOTS = path.join(REPO_ROOT, 'script', 'ui-shots')
const sha1 = (v) => createHash('sha1').update(v).digest('hex')

class CDP {
  constructor(ws) {
    this.ws = ws
    this.id = 0
    this.pending = new Map()
    this.events = []
    ws.onmessage = (e) => {
      const msg = JSON.parse(e.data)
      if (msg.id) {
        const p = this.pending.get(msg.id)
        if (p) {
          this.pending.delete(msg.id)
          msg.error ? p.reject(new Error(msg.error.message)) : p.resolve(msg.result)
        }
      } else {
        this.events.push(msg)
      }
    }
  }
  send(method, params = {}) {
    const id = ++this.id
    return new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject })
      this.ws.send(JSON.stringify({ id, method, params }))
    })
  }
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function main() {
  if (!PWD) {
    console.error('[ERROR] 缺少 --pwd')
    process.exit(2)
  }
  const login = await fetch(`${BASE}/userLogin?loginName=${USER}&userPwd=${sha1(PWD)}`, { method: 'POST' })
  const loginJson = await login.json()
  if (loginJson.code !== 200) {
    console.error(`[ERROR] 登录失败: ${loginJson.msg}`)
    process.exit(2)
  }
  const token = loginJson.data.token

  mkdirSync(SHOTS, { recursive: true })
  const profile = `/tmp/voyager1-ux-${Date.now()}`
  const chrome = spawn(CHROME, [
    '--headless=new',
    '--disable-gpu',
    '--no-sandbox',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${profile}`,
    '--no-first-run',
    'about:blank'
  ], { stdio: 'ignore' })

  try {
    await sleep(4000)
    const targets = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json()
    const page = targets.find((t) => t.type === 'page')
    if (!page) throw new Error('无头 Chrome 未启动')
    const ws = new WebSocket(page.webSocketDebuggerUrl)
    await new Promise((resolve, reject) => {
      ws.onopen = resolve
      ws.onerror = reject
    })
    const cdp = new CDP(ws)
    await cdp.send('Page.enable')
    await cdp.send('Runtime.enable')

    await cdp.send('Page.navigate', { url: `${BASE}/` })
    await sleep(3000)
    await cdp.send('Runtime.evaluate', {
      expression: `localStorage.setItem('Voyager1-Token', '${token}'); localStorage.setItem('Voyager1-Long-Term-Token', '${token}'); 'ok'`
    })

    const results = []
    const check = (name, ok, detail = '') => {
      results.push({ name, ok, detail })
      console.log(`${ok ? '[PASS]' : '[FAIL]'} ${name}${detail ? ' - ' + detail : ''}`)
    }

    const evaluate = async (expression) => {
      const r = await cdp.send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
      return r.result?.value
    }

    // 1. 工具栏 / 面包屑 / 通知 / 任务 / 标题
    await cdp.send('Page.navigate', { url: `${BASE}/#/overview` })
    await sleep(3500)
    const searchBtn = await evaluate(`!!document.querySelector('[aria-label="搜索页面"], [aria-label="Search pages"]')`)
    check('顶栏搜索入口', searchBtn === true)
    const bell = await evaluate(`!!document.querySelector('[aria-label="通知"], [aria-label="Notifications"]')`)
    check('通知入口可访问', bell === true)
    const task = await evaluate(`!!document.querySelector('[aria-label="任务中心"], [aria-label="Task center"]')`)
    check('任务中心入口', task === true)
    const title = await evaluate(`document.title`)
    check('浏览器标题同步', typeof title === 'string' && title.includes('Voyager1'), String(title))

    // 2. Cmd+K
    await evaluate(`window.dispatchEvent(new KeyboardEvent('keydown', {key:'k', metaKey:true, bubbles:true}))`)
    await sleep(600)
    const commandModal = await evaluate(`!!document.querySelector('.command-modal')`)
    check('Cmd+K 命令面板', commandModal === true)
    await evaluate(`window.dispatchEvent(new KeyboardEvent('keydown', {key:'Escape', bubbles:true}))`)
    await sleep(300)

    // 3.2 菜单分组与跳转（前端 IA 重排）
    const menuTexts = await evaluate(
      `Array.from(document.querySelectorAll('.n-menu .n-menu-item-content')).map((el) => (el.innerText || '').trim()).join('|')`
    )
    for (const label of ['交付', '资源', '运维', '成本']) {
      check(`菜单分组 ${label}`, String(menuTexts).includes(label))
    }
    const navigated = await evaluate(`(() => {
      const target = Array.from(document.querySelectorAll('.n-menu .n-menu-item-content')).find((el) => (el.innerText || '').trim() === '构建任务');
      if (!target) return false;
      target.click();
      return true;
    })()`)
    await sleep(1500)
    const hash = await evaluate(`location.hash`)
    check('菜单跳转「构建任务」', navigated === true && String(hash).includes('/build/list-info'), `hash=${hash}`)

    // 3. 可访问性：无名称按钮
    const unnamed = await evaluate(`Array.from(document.querySelectorAll('button')).filter(b => {
      const text = (b.textContent || '').trim();
      return !text && !b.getAttribute('aria-label') && !b.getAttribute('title');
    }).map(b => b.outerHTML.slice(0, 200))`)
    check('无名称按钮为 0', unnamed.length === 0, `count=${unnamed.length}`)
    if (unnamed.length) {
      unnamed.forEach((html) => console.log('  [UNNAMED]', html))
    }

    // 3.4 页面语义与指标（v0.1.0 12 页重构）
    const heroRoutes = [
      '/application/list', '/build/list-info', '/pipeline/version-list', '/environment/list',
      '/deploy/records', '/k8s/list', '/finops/list', '/system/upgrade'
    ]
    for (const route of heroRoutes) {
      await cdp.send('Page.navigate', { url: `${BASE}/#${route}` })
      await sleep(1500)
      const ok = await evaluate(`!!document.querySelector('.page-hero')`)
      check(`页面语义 ${route}`, ok === true)
    }
    await cdp.send('Page.navigate', { url: `${BASE}/#/overview` })
    await sleep(2500)
    const statCount = await evaluate(`document.querySelectorAll('.stat-card').length`)
    check('总览指标卡 >= 4', statCount >= 4, `count=${statCount}`)
    const chartCount = await evaluate(`document.querySelectorAll('.chart-card').length`)
    check('总览图表存在', chartCount >= 1, `count=${chartCount}`)

    // 3.45 指标区与图表覆盖
    const statExpectations = [
      ['/build/list-info', 3], ['/pipeline/version-list', 4], ['/environment/list', 3],
      ['/deploy/records', 4], ['/k8s/list', 4], ['/application/list', 3],
      ['/application/detail', 3], ['/system/upgrade', 3]
    ]
    for (const [route, expected] of statExpectations) {
      await cdp.send('Page.navigate', { url: `${BASE}/#${route}` })
      await sleep(1800)
      const count = await evaluate(`document.querySelectorAll('.stat-card').length`)
      check(`指标区 ${route} >= ${expected}`, count >= expected, `count=${count}`)
    }
    const chartRoutes = ['/overview', '/system/overview', '/build/list-info', '/finops/list', '/k8s/list']
    for (const route of chartRoutes) {
      await cdp.send('Page.navigate', { url: `${BASE}/#${route}` })
      await sleep(1500)
      const count = await evaluate(`document.querySelectorAll('.chart-card').length`)
      check(`图表 ${route}`, count >= 1, `count=${count}`)
    }

    // 3.5 12 个核心页容器
    const coreRoutes = [
      '/overview', '/system/overview', '/application/list', '/application/detail',
      '/build/list-info', '/pipeline/version-list', '/environment/list', '/deploy/records',
      '/k8s/list', '/finops/list', '/system/upgrade', '/login'
    ]
    for (const route of coreRoutes) {
      await cdp.send('Page.navigate', { url: `${BASE}/#${route}` })
      await sleep(1800)
      const ok = await evaluate(
        route === '/login'
          ? `!!document.querySelector('.login-card')`
          : `!!document.querySelector('.page-container')`
      )
      check(`核心页容器 ${route}`, ok === true)
    }

    // 4. 三断点截图
    const viewports = [
      { name: '1440', width: 1440, height: 900 },
      { name: '1200', width: 1200, height: 800 },
      { name: '768', width: 768, height: 900 }
    ]
    const routes = [
      { key: 'overview', hash: '/overview' },
      { key: 'upgrade', hash: '/system/upgrade' }
    ]
    for (const vp of viewports) {
      await cdp.send('Emulation.setDeviceMetricsOverride', {
        width: vp.width,
        height: vp.height,
        deviceScaleFactor: 1,
        mobile: false
      })
      for (const r of routes) {
        await cdp.send('Page.navigate', { url: `${BASE}/#${r.hash}` })
        await sleep(2500)
        const shot = await cdp.send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
        const file = path.join(SHOTS, `ux-${r.key}-${vp.name}.png`)
        writeFileSync(file, Buffer.from(shot.data, 'base64'))
        console.log(`[SHOT] ${path.relative(REPO_ROOT, file)}`)
      }
    }

    const failed = results.filter((r) => !r.ok)
    console.log(`\n=== UX 验收：PASS ${results.length - failed.length} / FAIL ${failed.length} ===`)
    process.exit(failed.length ? 1 : 0)
  } finally {
    chrome.kill('SIGKILL')
  }
}

main().catch((e) => {
  console.error('[ERROR]', e.message)
  process.exit(2)
})
