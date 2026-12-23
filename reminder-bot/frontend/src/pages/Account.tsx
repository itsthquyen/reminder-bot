import {useState} from 'react'
import {api, auth} from '../api'
import Password from './Password'
import {Loading, PageHead, useLoad, useToast, go} from '../ui'

const base = '/api/app/account'
export interface Access { pin:boolean; locked:boolean; admin:boolean; username?:string; canSetup?:boolean; used:number; quota:number; limit:number; channels:string[] }
type Row = {id:number; name:string|null; created:string; last:string|null; used:number; suspended:boolean}
type Phrase = {id:number; text:string; sentOn:string}
type Stats = {total:number; active:number; blocked:number; matched:number; users:Row[]}
const size = (b:number) => b < 1024 ? b+' B' : b<1048576 ? (b/1024).toFixed(1)+' KiB' : (b/1048576).toFixed(1)+' MiB'
const date = (s:string|null) => s ? new Date(s).toLocaleDateString('vi-VN') : 'Chưa có'
function Pin({label,value,set}:{label:string;value:string;set:(s:string)=>void}) {
  return <label className="field">{label}<input className="input" type="password" inputMode="numeric"
    autoComplete="off" maxLength={12} required pattern="[0-9]{6,12}" value={value} onChange={e=>set(e.target.value.replace(/\D/g,''))}/></label>
}

export function Unlock({done,canSetup}:{done:()=>void;canSetup:boolean}) {
  const [setup,setSetup]=useState(false)
  const [pin,setPin]=useState('')
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  if(setup) return <div className="login"><section className="card">
    <h2>Đặt mật khẩu cho tài khoản này</h2>
    <p className="hint">Nhập PIN để giữ nguyên dữ liệu và quyền hiện tại.</p>
    <Password mode="setup" pin done={done}/>
    <button className="btn" onClick={()=>setSetup(false)}>Quay lại</button>
  </section></div>
  return <div className="login"><form className="card protected" onSubmit={async e=>{
    e.preventDefault()
    setBusy(true)
    try { await api.post(base+'/unlock',{pin}); done() }
    catch(e) {setError((e as Error).message); setPin('')}
    finally {setBusy(false)}
  }}>
    <h1>Tài khoản đã khóa</h1>
    <p className="hint">Nhập PIN để mở khóa. Nếu đã chọn ghi nhớ thiết bị khi đăng nhập, bạn chỉ cần nhập một lần trong phiên này.</p>
    <Pin label="Mã PIN" value={pin} set={setPin}/>
    <p role="alert">{error}</p>
    <button className="btn primary" disabled={busy}>Mở khóa</button>
    {canSetup && <button type="button" className="btn" onClick={()=>setSetup(true)}>Đặt mật khẩu bằng PIN</button>}
    <button type="button" className="btn" onClick={async()=>{await api.post('/api/auth/logout').catch(()=>{});auth.clear();location.reload()}}>Đăng xuất</button>
    <a href="/privacy.html">Quyền riêng tư</a>
  </form></div>
}

export function Security() {
  const state=useLoad(()=>api.get<Access>(base))
  const toast=useToast()
  const [pin,setPin]=useState('')
  const [next,setNext]=useState('')
  const [again,setAgain]=useState('')
  const [confirmation,setConfirmation]=useState('')
  const [mode,setMode]=useState('')
  const [busy,setBusy]=useState(false)
  const choose=(m:string)=>{setPin('');setNext('');setAgain('');setConfirmation('');setMode(m)}
  const perform=async (work:()=>Promise<void>)=>{
    setBusy(true)
    try {await work();choose('');state.reload()}
    catch(e){toast((e as Error).message,true);setPin('')}
    finally{setBusy(false)}
  }
  async function submit() {
    if(mode==='pin'){
      if(next!==again) throw Error('Hai mã PIN mới chưa khớp.')
      await api.post(base+'/pin',{pin,next})
      toast('Đã lưu PIN và thu hồi những phiên khác.')
    } else if(mode==='erase'){
      await api.post(base+'/erase',{pin,confirmation})
      auth.clear()
      location.replace('/privacy.html#deleted')
    } else if(mode==='export'){
      const res = await fetch(base+'/export',{method:'POST',headers:{Authorization:'Bearer '+auth.token,'Content-Type':'application/json'},body:JSON.stringify({pin})})
      if(!res.ok) throw Error((await res.json()).error || 'Không xuất được dữ liệu.')
      const link = document.createElement('a')
      link.href=URL.createObjectURL(await res.blob())
      link.download='bot-nhac-viec.zip'
      link.click()
      setTimeout(()=>URL.revokeObjectURL(link.href),30000)
      toast('Đã tạo bản xuất. Hãy cất ở nơi riêng tư.')
    }
  }
  return <Loading state={state}>{s=><section className="card protected">
    <h2>Đăng nhập bằng mật khẩu</h2>
    <div>{s.username ? 'Tên đăng nhập · '+s.username : 'Đặt mật khẩu cho tài khoản hiện tại để đăng nhập trực tiếp trên web.'}</div>
    <div><button className="btn primary" onClick={()=>choose(mode==='password'?'':'password')}>{mode==='password'?'Đóng':s.username?'Đổi mật khẩu':'Đặt tên đăng nhập và mật khẩu'}</button></div>
    {mode==='password' && <Password mode={s.username?'change':'setup'} username={s.username} pin={s.pin}
      done={()=>{choose('');state.reload();toast('Đã lưu thông tin đăng nhập. Những phiên khác đã được đăng xuất.')}}/>}
    <h2>Bảo mật và dữ liệu</h2>
    <div>Ảnh đã lưu · {size(s.used)} / {size(s.quota)}</div>
    <progress max={s.quota} value={s.used} aria-label="Dung lượng ảnh"/>
    <div className="hint">Tối đa {s.limit} tin mỗi phút. <a href="/privacy.html" target="_blank" rel="noreferrer">Quyền riêng tư ↗</a></div>
    <div className="inline">
      <button className="btn primary" onClick={()=>choose('pin')}>{s.pin?'Đổi PIN':'Đặt PIN'}</button>
      {s.pin && <button className="btn" disabled={busy} onClick={()=>perform(async()=>{await api.post(base+'/lock');location.reload()})}>Khóa ngay</button>}
      {s.admin && s.pin && <button className="btn" onClick={()=>go('/admin')}>Quản trị người dùng →</button>}
    </div>
    <p className="hint">{s.pin?'Telegram chỉ khóa khi bạn nhắn /khoa hoặc bấm Khóa ngay. Các kênh khác mở trong 15 phút.':'Đặt PIN để bảo vệ dữ liệu trên web và sử dụng chức năng xuất, xóa tài khoản. Telegram vẫn hoạt động.'}</p>
    {s.pin && <div className="inline">{s.channels.map(c=><button className="btn" key={c} disabled={busy} onClick={()=>perform(async()=>{
      await api.post(base+'/chat/'+c);toast(c==='TELEGRAM'?'Đã mở Telegram đến khi bạn chủ động khóa.':'Đã mở '+c+' trong 15 phút.')
    })}>Mở chat {c}</button>)}</div>}
    <div className="inline">
      <button className="btn" disabled={!s.pin} onClick={()=>choose('export')}>Xuất dữ liệu ZIP</button>
      <button className="btn danger" disabled={!s.pin} onClick={()=>choose('erase')}>Xóa tài khoản</button>
    </div>
    {mode && mode!=='password' && <form className="protected subform" onSubmit={e=>{e.preventDefault();perform(submit)}}>
      <h3>{mode==='pin'?'Thiết lập PIN':mode==='export'?'Tải bản sao riêng tư':'Xóa vĩnh viễn tài khoản'}</h3>
      {mode==='erase' && <><p>Toàn bộ ghi chú, ảnh, lịch, sổ thu chi, mẫu và liên kết cá nhân sẽ bị xóa. Việc nhóm được giữ lại. Không thể hoàn tác.</p>
        <label className="field">Nhập XÓA TÀI KHOẢN<input className="input" required value={confirmation} onChange={e=>setConfirmation(e.target.value)}/></label></>}
      {mode==='export' && <p>ZIP chứa thông tin riêng tư và ảnh đã giải mã. Chỉ tải về máy của bạn.</p>}
      {s.pin && <Pin label="PIN hiện tại" value={pin} set={setPin}/>}
      {mode==='pin' && <><p className="hint">Dùng 6–12 chữ số. Ghi nhớ mã này vì chưa có chức năng tự khôi phục PIN. Không gửi PIN trong chat.</p>
        <Pin label="PIN mới" value={next} set={setNext}/><Pin label="Nhập lại PIN mới" value={again} set={setAgain}/></>}
      <div className="inline"><button className={'btn '+(mode==='erase'?'danger':'primary')} disabled={busy || (mode==='erase' && confirmation!=='XÓA TÀI KHOẢN')}>
        {busy?'Đang xử lý…':mode==='pin'?'Lưu PIN':mode==='export'?'Tải ZIP':'Xác nhận xóa vĩnh viễn'}</button>
        <button className="btn" type="button" disabled={busy} onClick={()=>choose('')}>Hủy</button></div>
    </form>}
  </section>}</Loading>
}

function Phrases() {
  const state=useLoad(()=>api.get<Phrase[]>(base+'/admin/phrases'),[])
  const toast=useToast()
  async function remove(id:number) {
    try{await api.del(base+'/admin/phrases/'+id);state.reload()}
    catch(e){toast((e as Error).message,true)}
  }
  return <section className="card protected"><h3>Câu người dùng gửi để dạy bot</h3>
    <div className="hint">Chỉ gồm câu người dùng tự bấm gửi. Số dài và tên riêng đã được che.</div>
    <Loading state={state}>{list=>list.length===0?<p className="sub">Chưa có câu nào.</p>:<>
      {list.map(p=><div key={p.id} className="accountRow">
        <div>{p.text}<div className="sub">{date(p.sentOn)}</div></div><span/>
        <button className="btn small" onClick={()=>remove(p.id)}>Đã xử lý</button></div>)}
    </>}</Loading></section>
}

export function Admin({self}:{self:number}) {
  const [q,setQ]=useState('')
  const [query,setQuery]=useState('')
  const [page,setPage]=useState(0)
  const [target,setTarget]=useState<Row|null>(null)
  const [busy,setBusy]=useState(false)
  const state=useLoad(()=>api.get<Stats>(base+'/admin?q='+encodeURIComponent(query)+'&page='+page),[page,query])
  const toast=useToast()
  async function change(u:Row) {
    setBusy(true)
    try{await api.post(base+'/admin/'+u.id,{suspended:!u.suspended});state.reload();setTarget(null);toast('Đã cập nhật trạng thái.')}
    catch(e){toast((e as Error).message,true)}
    finally{setBusy(false)}
  }
  return <><PageHead title="Quản trị người dùng"/>
    <Loading state={state}>{s=><div className="protected">
      <section className="adminStats">{[['Tài khoản',s.total],['Có tin trong 7 ngày',s.active],['Đang khóa',s.blocked]].map(([label,count])=>
        <div key={label} className="card"><div className="sub">{label}</div><strong>{count}</strong></div>)}</section>
      <section className="card protected">
        <form className="inline" onSubmit={e=>{e.preventDefault();setPage(0);setTarget(null);setQuery(q.trim())}}>
          <input type="search" aria-label="Tên hoặc mã" placeholder="Tên hoặc mã người dùng" className="input" value={q} onChange={e=>setQ(e.target.value)}/>
          <button className="btn primary">Tìm</button>
        </form>
        <div className="hint">{s.matched} kết quả · Chỉ hiển thị thông tin quản lý tài khoản.</div>
        {s.users.map(u=><div key={u.id} className="accountRow">
          <div><b>{u.name || 'Chưa đặt tên'} · #{u.id}</b><div className="sub">Tham gia {date(u.created)} · Tin gần nhất {date(u.last)} · Ảnh {size(u.used)}</div></div>
          <span className={'chip '+(u.suspended?'warn':'ok')}>{u.suspended?'Đã khóa':'Đang mở'}</span>
          {self===u.id?<span>Bạn</span>:<button className="btn small" onClick={()=>setTarget(u)}>{u.suspended?'Mở khóa':'Khóa'}</button>}
          {target?.id===u.id && <div className="subform protected">
            <p>{u.suspended?'Cho phép tài khoản này hoạt động trở lại?':'Khóa tài khoản, thu hồi phiên và dừng gửi nhắc riêng?'}</p>
            <div className="inline"><button disabled={busy} className="btn danger" onClick={()=>change(u)}>Xác nhận</button>
            <button className="btn" onClick={()=>setTarget(null)}>Hủy</button></div></div>}
        </div>)}
        <div className="inline"><button className="btn" disabled={!page} onClick={()=>setPage(page-1)}>‹ Trước</button>
          <span>Trang {page+1}</span><button className="btn" disabled={(page+1)*20>=s.matched} onClick={()=>setPage(page+1)}>Sau ›</button></div>
      </section>
      <Phrases/>
    </div>}</Loading></>
}

