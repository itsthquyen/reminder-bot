// Telegram Mini App: khi mở dashboard bên trong Telegram, script telegram-web-app.js tạo window.Telegram.WebApp.

type HomeStatus = 'unsupported' | 'unknown' | 'added' | 'missed'

interface TgWebApp {
  initData: string
  colorScheme?: 'light' | 'dark'
  ready(): void
  expand(): void
  isVersionAtLeast?(version: string): boolean
  checkHomeScreenStatus?(done: (status: HomeStatus) => void): void
  addToHomeScreen?(): void
}

export function telegramApp(): TgWebApp | null {
  const w = window as unknown as { Telegram?: { WebApp?: TgWebApp } }
  const app = w.Telegram?.WebApp
  return app && app.initData ? app : null
}

/** Nút trong chat mở /app/?go=/finance. Telegram chiếm phần sau dấu # nên trang cần mở nằm ở ?go=. */
export function openRequestedPage() {
  const page = new URLSearchParams(window.location.search).get('go')
  if (!page) return
  const valid = /^\/[a-z]{1,20}$/.test(page)
  window.history.replaceState(null, '', window.location.pathname + (valid ? '#' + page : window.location.hash))
}

const FIRST_USED = 'bnv_first_used'
const ASKED = 'bnv_home_asked'
const WEEK = 7 * 24 * 60 * 60 * 1000

/** Dùng được một tuần thì hỏi đúng một lần có muốn thêm bot ra màn hình chính. */
export function askHomeScreen(now: number, ask: () => void) {
  const app = telegramApp()
  if (!app?.addToHomeScreen || !app.checkHomeScreenStatus || !app.isVersionAtLeast?.('8.0') || localStorage.getItem(ASKED)) return
  const first = Number(localStorage.getItem(FIRST_USED))
  if (!first) {
    localStorage.setItem(FIRST_USED, String(now))
    return
  }
  if (now - first < WEEK) return
  app.checkHomeScreenStatus((status) => {
    if (status === 'missed') ask()
  })
}

export function homeScreenAnswered(add: boolean) {
  localStorage.setItem(ASKED, '1')
  if (add) telegramApp()?.addToHomeScreen?.()
}
