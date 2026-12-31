import { useEffect, useState } from 'react'
import { api, auth, setUnauthorizedHandler, type Me } from './api'
import { askHomeScreen, homeScreenAnswered, telegramApp } from './telegram'
import { go, Spinner, useRoute } from './ui'
import Login from './pages/Login'
import Overview from './pages/Overview'
import Reminders from './pages/Reminders'
import Calendar from './pages/Calendar'
import Notes from './pages/Notes'
import Ask from './pages/Ask'
import Groups from './pages/Groups'
import GroupDetail from './pages/GroupDetail'
import Settings from './pages/Settings'
import Finance from './pages/Finance'
import Organizer from './pages/Organizer'
import Phone from './pages/Phone'
import { Admin, Unlock, type Access } from './pages/Account'

const NAV = [
  { path: '/', ico: '🏠', label: 'Tổng quan', short: 'Tổng quan' },
  { path: '/finance', ico: '💰', label: 'Thu chi', short: 'Thu chi' },
  { path: '/organizer', ico: '📒', label: 'Sổ cá nhân', short: 'Sổ cá nhân' },
  { path: '/reminders', ico: '⏰', label: 'Nhắc việc', short: 'Nhắc' },
  { path: '/calendar', ico: '📅', label: 'Lịch', short: 'Lịch' },
  { path: '/notes', ico: '🗂️', label: 'Ghi chú & ảnh', short: 'Ghi chú' },
  { path: '/ask', ico: '🧠', label: 'Hỏi trợ lý', short: 'Trợ lý' },
  { path: '/groups', ico: '👥', label: 'Nhóm', short: 'Nhóm' },
  { path: '/settings', ico: '⚙️', label: 'Cài đặt', short: 'Cài đặt' },
]

type Theme = 'light' | 'dark'

function initialTheme(): Theme {
  const saved = localStorage.getItem('bnv_theme') as Theme | null
  if (saved) return saved
  const tg = telegramApp()
  if (tg?.colorScheme) return tg.colorScheme
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

export default function App() {
  const route = useRoute()
  const [me, setMe] = useState<Me | null>(null)
  const [authed, setAuthed] = useState<boolean | null>(auth.token ? null : false)
  const [theme, setTheme] = useState<Theme>(initialTheme)
  const [locked,setLocked] = useState(false)
  const [canSetup,setCanSetup] = useState(false)
  const [isAdmin,setAdmin] = useState(false)
  const [more,setMore]=useState(false)
  const [askHome,setAskHome]=useState(false)
  useEffect(()=>{if(me)askHomeScreen(Date.now(),()=>setAskHome(true))},[me])
  const answerHome=(add:boolean)=>{setAskHome(false);homeScreenAnswered(add)}
  useEffect(()=>setMore(false),[route.path,authed])

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('bnv_theme', theme)
  }, [theme])

  useEffect(() => {
    const lock = () => {setMe(null);setLocked(true)}
    window.addEventListener('pin-required',lock)
    const check = () => {
      if (auth.token && authed && !locked) api.get<Access>('/api/app/account')
        .then(a=>{if(a.locked){setCanSetup(!!a.canSetup);lock()}else setAdmin(a.admin && a.pin)}).catch(()=>{})
    }
    const timer = window.setInterval(check,30000)
    window.addEventListener('focus',check)
    return () => {window.clearInterval(timer);window.removeEventListener('focus',check);window.removeEventListener('pin-required',lock)}
  },[authed,locked])

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setLocked(false)
      setAuthed(false)
      setMe(null)
    })
    const tg = telegramApp()
    tg?.ready()
    tg?.expand()
    // Mở trong Telegram mà chưa đăng nhập → đăng nhập tự động
    if (!auth.token && tg) {
      api.post<{ token: string }>('/api/auth/telegram', { initData: tg.initData })
        .then((r) => {
          auth.set(r.token)
          setAuthed(null)
        })
        .catch(() => setAuthed(false))
    }
  }, [])

  useEffect(() => {
    if (authed === null && auth.token) {
      api.get<Access>('/api/app/account')
        .then(a=>{
          if(a.locked){setCanSetup(!!a.canSetup);setLocked(true);setAuthed(true);return null}
          setAdmin(a.admin && a.pin)
          return api.get<Me>('/api/app/me')
        })
        .then((m) => {
          if(!m) return
          setMe(m)
          setAuthed(true)
        })
        .catch(() => setAuthed(false))
    }
  }, [authed])

  if ((route.path === '/login' && route.params.has('t')) || authed === false) {
    return <Login token={route.params.get('t')} onLoggedIn={() => { setLocked(false);setMe(null);setAuthed(null); go('/') }} />
  }
  if (locked) return <Unlock canSetup={canSetup} done={()=>{setLocked(false);setAuthed(null);if(route.path==='/login')go('/')}}/>
  if (authed === null || !me) return <Spinner />

  const logout = async () => {
    await api.post('/api/auth/logout').catch(() => {})
    auth.clear()
    setAuthed(false)
  }

  const active = (p: string) => (p === '/' ? route.path === '/' : route.path.startsWith(p))
  const links = isAdmin ? [...NAV,{path:'/admin',ico:'🛡️',label:'Quản trị',short:'Admin'}] : NAV
  const mainPaths=['/','/finance','/reminders','/settings']
  const extra=links.filter(n=>!mainPaths.includes(n.path))
  let page
  if (route.path.startsWith('/groups/')) page = <GroupDetail id={Number(route.path.split('/')[2])} me={me} />
  else
    switch (route.path) {
      case '/organizer': page = <Organizer/>; break
      case '/finance': page = <Finance/>; break
      case '/reminders': page = <Reminders />; break
      case '/calendar': page = <Calendar />; break
      case '/notes': page = <Notes />; break
      case '/ask': page = <Ask me={me} />; break
      case '/groups': page = <Groups />; break
      case '/settings': page = <Settings onLogout={logout} />; break
      case '/phone': page = <Phone />; break
      case '/admin': page = <Admin self={me.id} />; break
      default: page = <Overview />
    }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand"><div className="logo">⏰</div>Bot Nhắc Việc</div>
        <nav className="nav">
          {links.map((n) => (
            <a key={n.path} href={'#' + n.path} className={active(n.path) ? 'active' : ''}>
              <span className="ico">{n.ico}</span>{n.label}
            </a>
          ))}
        </nav>
        <div className="foot">
          <div>👋 {me.name}</div>
          <button className="btn small" onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>
            {theme === 'dark' ? '☀️ Giao diện sáng' : '🌙 Giao diện tối'}
          </button>
        </div>
      </aside>
      <main className="main">
        {askHome && <div className="card">
          <b>Thêm bot ra màn hình chính?</b>
          <p className="hint">Mở sổ thu chi và lịch bằng một lần bấm. Mình chỉ hỏi một lần.</p>
          <button className="btn primary" onClick={()=>answerHome(true)}>Thêm</button>{' '}
          <button className="btn" onClick={()=>answerHome(false)}>Không cần</button>
        </div>}
        {page}
      </main>
      {more && <nav className="mobile-more" id="more-links">
        {extra.map(n=><a key={n.path} href={'#'+n.path} onClick={()=>setMore(false)}>{n.ico} {n.label}</a>)}
        <button className="btn" onClick={()=>setTheme(theme==='dark'?'light':'dark')}>{theme==='dark'?'Giao diện sáng':'Giao diện tối'}</button>
      </nav>}
      <nav className="tabbar">
        {links.filter(n=>mainPaths.includes(n.path)).map((n) => (
          <a key={n.path} href={'#' + n.path} className={active(n.path) ? 'active' : ''} onClick={()=>setMore(false)}>
            <span className="ico">{n.ico}</span>{n.short}
          </a>
        ))}
        <button aria-expanded={more} aria-controls="more-links" className={extra.some(n=>active(n.path))?'active':''}
          onClick={()=>setMore(!more)}><span className="ico">•••</span>Thêm</button>
      </nav>
    </div>
  )
}
