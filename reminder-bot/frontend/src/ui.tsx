import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api } from './api'

// ------------------------------------------------------------------ định tuyến bằng # (không cần cấu hình server)

export interface Route { path: string; params: URLSearchParams }

function parseHash(): Route {
  const h = window.location.hash.replace(/^#/, '') || '/'
  const [path, query] = h.split('?')
  return { path: path || '/', params: new URLSearchParams(query ?? '') }
}

export function useRoute(): Route {
  const [route, setRoute] = useState(parseHash)
  useEffect(() => {
    const on = () => setRoute(parseHash())
    window.addEventListener('hashchange', on)
    return () => window.removeEventListener('hashchange', on)
  }, [])
  return route
}

export function go(path: string) {
  window.location.hash = path
}

// ------------------------------------------------------------------ thông báo nhỏ

interface Toast { id: number; text: string; err?: boolean }
const ToastCtx = createContext<(text: string, err?: boolean) => void>(() => {})

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const push = useCallback((text: string, err?: boolean) => {
    const id = Date.now() + Math.random()
    setToasts((t) => [...t, { id, text, err }])
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), err ? 5000 : 3000)
  }, [])
  return (
    <ToastCtx.Provider value={push}>
      {children}
      <div className="toasts">
        {toasts.map((t) => (
          <div key={t.id} className={'toast' + (t.err ? ' err' : '')}>{t.text}</div>
        ))}
      </div>
    </ToastCtx.Provider>
  )
}

export const useToast = () => useContext(ToastCtx)

// ------------------------------------------------------------------ tải dữ liệu

export function useLoad<T>(load: () => Promise<T>, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [tick, setTick] = useState(0)
  useEffect(() => {
    let alive = true
    load()
      .then((d) => alive && (setData(d), setError(null)))
      .catch((e: Error) => alive && setError(e.message))
    return () => {
      alive = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick])
  return { data, error, reload: () => setTick((t) => t + 1) }
}

// ------------------------------------------------------------------ thành phần dùng chung

export function Spinner() {
  return <div className="spinner" />
}

export function Empty({ icon, children }: { icon: string; children: ReactNode }) {
  return (
    <div className="empty">
      <div className="big">{icon}</div>
      {children}
    </div>
  )
}

export function PageHead({ title, sub, children }: { title: string; sub?: string; children?: ReactNode }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {sub && <p>{sub}</p>}
      </div>
      {children}
    </div>
  )
}

export function Loading<T>({ state, children }: { state: { data: T | null; error: string | null }; children: (d: T) => ReactNode }) {
  if (state.error) return <div className="card empty">⚠️ {state.error}</div>
  if (state.data === null) return <Spinner />
  return <>{children(state.data)}</>
}

/** Ảnh của ghi chú (tải kèm token đăng nhập). */
export function NotePhoto({ id, className, onOpen }: { id: number; className?: string; onOpen?: (url: string) => void }) {
  const [url, setUrl] = useState<string | null>(null)
  const [failed, setFailed] = useState(false)
  useEffect(() => {
    let u: string | null = null
    api.photoUrl(id).then((x) => setUrl((u = x))).catch(() => setFailed(true))
    return () => {
      if (u) URL.revokeObjectURL(u)
    }
  }, [id])
  if (failed) return <div className={className} style={{ display: 'grid', placeItems: 'center' }}>🖼️</div>
  if (!url) return <div className={className} />
  return <img src={url} className={className} alt={`Ảnh #${id}`} onClick={() => onOpen?.(url)} />
}

export function Lightbox({ url, onClose }: { url: string | null; onClose: () => void }) {
  if (!url) return null
  return (
    <div className="lightbox" onClick={onClose}>
      <img src={url} alt="" />
    </div>
  )
}

/** Hành động có trạng thái chờ + thông báo lỗi. */
export function useAction() {
  const toast = useToast()
  const [busy, setBusy] = useState(false)
  const run = useCallback(
    async (fn: () => Promise<unknown>, ok?: string) => {
      setBusy(true)
      try {
        await fn()
        if (ok) toast(ok)
        return true
      } catch (e) {
        toast((e as Error).message, true)
        return false
      } finally {
        setBusy(false)
      }
    },
    [toast],
  )
  return { busy, run }
}
