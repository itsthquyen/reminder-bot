// Gọi API của bot. Token phiên lưu trong localStorage, gửi qua header Authorization.

const TOKEN_KEY = 'bnv_token'

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message)
  }
}

export const auth = {
  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY)
  },
  set(token: string) {
    localStorage.setItem(TOKEN_KEY, token)
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
  },
}

let onUnauthorized: () => void = () => {}
export function setUnauthorizedHandler(fn: () => void) {
  onUnauthorized = fn
}

async function request<T>(method: string, path: string, body?: unknown, key?:string): Promise<T> {
  const headers: Record<string, string> = {}
  if (key) headers["Idempotency-Key"]=key
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth.token) headers['Authorization'] = `Bearer ${auth.token}`
  const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  if (res.status === 423) window.dispatchEvent(new Event('pin-required'))
  if (res.status === 401 && path.startsWith('/api/app')) {
    auth.clear()
    onUnauthorized()
  }
  if (!res.ok) {
    let msg = `Lỗi ${res.status}`
    try {
      const j = await res.json()
      if (j?.error) msg = j.error
    } catch {
      /* không có nội dung JSON */
    }
    throw new ApiError(res.status, msg)
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

export const api = {
  postOnce: <T>(p:string,b:unknown,key:string)=>request<T>("POST",p,b,key),
  get: <T>(p: string) => request<T>('GET', p),
  post: <T>(p: string, b?: unknown) => request<T>('POST', p, b ?? {}),
  put: <T>(p: string, b?: unknown) => request<T>('PUT', p, b ?? {}),
  del: <T>(p: string) => request<T>('DELETE', p),
  /** Tải tệp (Excel…) cần header Authorization nên dùng fetch rồi cho trình duyệt lưu từ URL tạm. */
  async download(path: string, fallbackName: string): Promise<void> {
    const res = await fetch(path, { headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : {} })
    if (res.status === 423) window.dispatchEvent(new Event('pin-required'))
    if (!res.ok) {
      let msg = `Lỗi ${res.status}`
      try { const j = await res.json(); if (j?.error) msg = j.error } catch { /* không có JSON */ }
      throw new ApiError(res.status, msg)
    }
    const name = /filename="?([^";]+)"?/.exec(res.headers.get('Content-Disposition') ?? '')?.[1] ?? fallbackName
    const url = URL.createObjectURL(await res.blob())
    const a = document.createElement('a')
    a.href = url
    a.download = name
    document.body.appendChild(a)
    a.click()
    a.remove()
    setTimeout(() => URL.revokeObjectURL(url), 10000)
  },
  /** Ảnh cần header Authorization nên tải bằng fetch rồi tạo URL tạm. */
  async photoUrl(noteId: number): Promise<string> {
    const res = await fetch(`/api/app/notes/${noteId}/photo`, {
      headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : {},
    })
    if (!res.ok) throw new ApiError(res.status, 'Không tải được ảnh')
    return URL.createObjectURL(await res.blob())
  },
}

// ------------------------------------------------------------------ kiểu dữ liệu

export interface Me { id: number; name: string; timezone: string; aiEnabled: boolean; botUsername: string | null }

export interface Reminder {
  id: number; content: string; at: string; when: string; recurring: boolean
  recurrence: string | null; remindBefore: string | null; status: string
}

export interface CalendarEvent { type: 'reminder' | 'task'; id: number; title: string; start: string; status: string; group: string | null }

export interface Note { id: number; kind: 'TEXT' | 'PHOTO'; content: string | null; aiText: string | null; createdAt: string; photo: boolean }

export interface Task {
  id: number; title: string; assigneeId: number | null; assignee: string; deadline: string | null
  deadlineAt: string | null; status: 'open' | 'overdue' | 'done'; group: string; groupId: number
}

export interface GroupSummary { id: number; name: string; role: string; open: number; overdue: number; done7: number }
export interface Member { userId: number; name: string; role: string }
export interface GroupDetail { id: number; name: string; role: string; members: Member[]; tasks: Task[] }

export interface Overview {
  me: Me; today: Reminder[]; upcoming: Reminder[]; myTasks: Task[]; recentNotes: Note[]
  pendingCount: number; noteCount: number; groupCount: number
}

/** Việc cài điện thoại chuyển tin ngân hàng. lastAt và now tính bằng giây. */
export interface PhoneSetup { available: boolean; made: boolean; lastAt: number | null; unread: boolean; auto: boolean; now: number }

export interface Account { channel: string; username: string | null; dmOpen: boolean; primary: boolean }
export interface Settings {
  name: string | null; timezone: string; digestTime: string | null; quietFrom: string | null; quietTo: string | null
  plan: string; aiEnabled: boolean; aiModel: string | null; accounts: Account[]
}

export interface AskResult { texts: string[]; photos: number[] }
