import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import { openRequestedPage, telegramApp } from './telegram'
import { ToastProvider } from './ui'
import './styles.css'

openRequestedPage()
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ToastProvider>
      <App />
    </ToastProvider>
  </StrictMode>,
)

// Cài được như ứng dụng. Trong Telegram thì không cần, và khi chạy thử (npm run dev) thì không bật để khỏi giữ bản cũ.
if (import.meta.env.PROD && 'serviceWorker' in navigator && !telegramApp()?.initData) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/app/sw.js', { scope: '/app/' }).catch(() => undefined)
  })
}
