import { useEffect, useRef, useState } from 'react'
import { api, auth } from '../api'
import Password from './Password'

export default function Login({ token, onLoggedIn }: { token: string | null; onLoggedIn: () => void }) {
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(!!token)
  const tried = useRef(false)
  const [signup,setSignup] = useState(false)

  useEffect(() => {
    if (!token || tried.current) return
    tried.current = true // link chỉ dùng được 1 lần — không gửi 2 lần (StrictMode)
    api.post<{ token: string }>('/api/auth/login', { token })
      .then((r) => {
        auth.set(r.token)
        window.history.replaceState(null, '', window.location.pathname) // xóa token khỏi thanh địa chỉ
        onLoggedIn()
      })
      .catch((e: Error) => {
        setError(e.message)
        setBusy(false)
      })
  }, [token, onLoggedIn])

  return (
    <div className="login">
      <div className="card">
        <div className="logo">⏰</div>
        <h1 style={{ margin: '8px 0 4px' }}>Bot Nhắc Việc</h1>
        <p className="hint">Quản lý lịch nhắc, ghi chú và thu chi của bạn</p>
        {busy ? (
          <div className="spinner" />
        ) : (
          <>
            {error && <p style={{ color: 'var(--bad)' }}>⚠️ {error}</p>}
            <h2>{signup?'Tạo tài khoản mới':'Đăng nhập'}</h2>
            {signup && <p className="hint">Tài khoản mới có dữ liệu riêng và chưa có kênh nhận thông báo. Nếu đã dùng bot, hãy đặt mật khẩu trong Cài đặt của tài khoản cũ.</p>}
            <Password key={String(signup)} mode={signup?'register':'login'} done={onLoggedIn}/>
            <button className="btn small" style={{margin:'16px 0'}} onClick={()=>setSignup(!signup)}>{signup?'Quay lại đăng nhập':'Tạo tài khoản mới'}</button>
            <details className="hint"><summary>Đã có dữ liệu nhưng chưa đặt mật khẩu?</summary>
              <p>Trên trình duyệt đã đăng nhập, mở Cài đặt → Đăng nhập bằng mật khẩu. Nếu đã hết phiên, dùng liên kết /dangnhap một lần để xác minh tài khoản cũ.</p>
            </details>
            <p><a href="/privacy.html">Quyền riêng tư và xóa tài khoản</a></p>
          </>
        )}
      </div>
    </div>
  )
}
