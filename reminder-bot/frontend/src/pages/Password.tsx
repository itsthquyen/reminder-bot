import { useState } from 'react'
import { api, auth } from '../api'

type Props = { mode: 'login'|'register'|'setup'|'change'; username?: string; pin?:boolean; done:()=>void }
export default function Password({mode,username='',pin=false,done}:Props) {
  const [name,setName]=useState(username)
  const [current,setCurrent]=useState('')
  const [password,setPassword]=useState('')
  const [repeat,setRepeat]=useState('')
  const [code,setCode]=useState('')
  const [remember,setRemember]=useState(false)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  const login=mode==='login'
  const submit=async()=>{
    setError('')
    if(!login && password!==repeat){ setError('Hai mật khẩu chưa khớp.');return }
    setBusy(true)
    try {
      const body={username:name.trim(),password,currentPassword:current,pin:code,remember}
      if(login || mode==='register'){
        const r=await api.post<{token:string}>('/api/auth/'+(login?'password':'register'),body)
        auth.set(r.token)
      } else {
        await api.post('/api/app/account/password',body)
      }
      setCurrent('');setPassword('');setRepeat('');setCode('')
      done()
    } catch(e) {setError((e as Error).message)}
    finally{setBusy(false)}
  }
  return <form className="credentials" onSubmit={e=>{e.preventDefault();submit()}}>
    <label className="field">Tên đăng nhập<input className="input" autoComplete="username" autoCapitalize="none" autoCorrect="off"
      required minLength={3} maxLength={40} value={name} onChange={e=>setName(e.target.value)}/></label>
    {!login && <small className="hint">3–40 ký tự, gồm chữ không dấu, số, dấu chấm, gạch ngang hoặc gạch dưới.</small>}
    {mode==='change' && <label className="field">Mật khẩu hiện tại<input className="input" autoComplete="current-password" type="password" required value={current} onChange={e=>setCurrent(e.target.value)}/></label>}
    <label className="field">{login?'Mật khẩu':'Mật khẩu mới'}<input className="input" autoComplete={login?'current-password':'new-password'} type="password" required
      minLength={login?1:12} maxLength={256} placeholder={login?'':'Tối thiểu 12 ký tự'} value={password} onChange={e=>setPassword(e.target.value)}/></label>
    {!login && <label className="field">Nhập lại mật khẩu<input className="input" type="password" required autoComplete="new-password" value={repeat} onChange={e=>setRepeat(e.target.value)}/></label>}
    {pin && <label className="field">PIN hiện tại<input className="input" type="password" inputMode="numeric" required autoComplete="off" pattern="[0-9]{6,12}" value={code} onChange={e=>setCode(e.target.value)}/></label>}
    <label><input type="checkbox" checked={remember} onChange={e=>setRemember(e.target.checked)}/> Ghi nhớ thiết bị này trong 30 ngày</label>
    <small className="hint">Sau khi mở PIN, thiết bị được ghi nhớ sẽ không hỏi lại PIN đến khi khóa, đăng xuất hoặc hết phiên. Chỉ chọn trên máy riêng.</small>
    {error && <div role="alert" style={{color:'var(--bad)'}}>{error}</div>}
    <button disabled={busy} className="btn primary">{busy?'Đang xử lý…':login?'Đăng nhập':mode==='register'?'Đăng ký':'Lưu thông tin đăng nhập'}</button>
  </form>
}
