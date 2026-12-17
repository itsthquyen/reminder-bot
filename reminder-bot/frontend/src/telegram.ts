// Telegram Mini App: khi mở dashboard bên trong Telegram, script telegram-web-app.js tạo window.Telegram.WebApp.

interface TgWebApp {
  initData: string
  colorScheme?: 'light' | 'dark'
  ready(): void
  expand(): void
}

export function telegramApp(): TgWebApp | null {
  const w = window as unknown as { Telegram?: { WebApp?: TgWebApp } }
  const app = w.Telegram?.WebApp
  return app && app.initData ? app : null
}
