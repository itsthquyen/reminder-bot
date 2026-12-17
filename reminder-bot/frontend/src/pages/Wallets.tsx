import {useState} from 'react'
import {api} from '../api'
import {useToast,useLoad} from '../ui'

export type Wallet={id:number;name:string;opening:number;balance:number;primary:boolean;archived:boolean}
type Overview={wallets:Wallet[];transfers:string;bills:string;ai:boolean}
type Preview={token:string;text:string}
type Mode='Thêm ví'|'Chuyển ví'|'Chia hóa đơn'|'Ứng hộ'|'Phân tích AI'|'Đặt mặc định'|'Đổi tên'|'Lưu trữ'|'Hoàn tác ứng hộ'
const path='/api/app/wallets'
const money=(n:number)=>n.toLocaleString('vi-VN')+' đ'

export function WalletSelect({wallets,value,onChange,empty=false,label='Ví giao dịch'}:{
  wallets:Wallet[];value:number;onChange:(n:number)=>void;empty?:boolean;label?:string
}){
  return <label className="field">{label}
    <select className="input" value={value} onChange={e=>onChange(Number(e.target.value))} required>
      {empty&&<option value={0}>Chưa gắn ví</option>}
      {wallets.filter(w=>!w.archived).map(w=><option key={w.id} value={w.id}>{w.name} · {money(w.balance)}{w.primary?' (mặc định)':''}</option>)}
    </select>
  </label>
}

function Form({mode,active,initial,ai,close,refresh}:{
  mode:Mode;active:Wallet[];initial:number;ai:boolean;close:()=>void;refresh:()=>void
}){
  const [source,setSource]=useState(initial)
  const [dest,setDest]=useState(active.find(w=>w.id!==initial)?.id||0)
  const [amount,setAmount]=useState('')
  const [fee,setFee]=useState('')
  const [name,setName]=useState('')
  const [text,setText]=useState('')
  const [self,setSelf]=useState(true)
  const [preview,setPreview]=useState<Preview|null>(null)
  const [error,setError]=useState('')
  const [busy,setBusy]=useState(false)
  const split=mode==='Chia hóa đơn',advance=mode==='Ứng hộ',analysis=mode==='Phân tích AI'
  function command(){
    switch(mode){
      case 'Hoàn tác ứng hộ':return 'hoàn tác ứng hộ #'+amount
      case 'Thêm ví':return 'tạo ví '+name.trim()+' '+(amount||'0')+'đ'
      case 'Chuyển ví':return 'chuyển '+amount+'đ từ ví #'+source+' sang ví #'+dest+(fee?' phí '+fee+'đ':'')
      case 'Đặt mặc định':return 'dùng ví #'+source
      case 'Đổi tên':return 'đổi tên ví #'+source+' thành '+name.trim()
      case 'Lưu trữ':return 'lưu trữ ví #'+source
      case 'Chia hóa đơn':return 'tôi trả '+amount+'đ '+(name.trim()||'hóa đơn chung')+' chia đều '+(self?'tôi, ':'')+text.trim()
      case 'Ứng hộ':return 'ứng hộ '+text.trim()
      case 'Phân tích AI':return '/ai '+text.trim()
    }
  }
  async function submit(){
    if(busy)return
    setBusy(true);setError('')
    try{
      if(preview){
        await api.post(path+'/'+preview.token+'/confirm')
        refresh();close()
      }else{
        setPreview(await api.post<Preview>(path+'/preview',{text:command(),walletId:source||null}))
      }
    }catch(e){setError((e as Error).message)}
    finally{setBusy(false)}
  }
  function cancel(back=false){
    if(busy)return
    if(preview) void api.del(path+'/'+preview.token).catch(()=>{})
    if(back){setError('');setPreview(null)}else close()
  }
  return <dialog ref={el=>{if(el&&!el.open)el.showModal()}} onCancel={e=>{e.preventDefault();cancel()}} className="card cash-dialog wallet-form" aria-label={mode}>
    <form className="protected" onSubmit={e=>{e.preventDefault();void submit()}}>
      <h2>{preview?'Xác nhận giao dịch':mode}</h2>
      {preview?<><div className="wallet-preview">{preview.text}</div>
        <small className="hint">Chưa ghi. Kiểm tra các số tiền và người nhận trước khi xác nhận trong 5 phút.</small></>:<>
        {mode==='Hoàn tác ứng hộ'&&<label className="field">Mã hóa đơn chung (bỏ dấu #)<input className="input" required pattern="[1-9][0-9]*" maxLength={18} value={amount} onChange={e=>setAmount(e.target.value)}/></label>}
        {mode!=='Thêm ví' && mode!=='Hoàn tác ứng hộ' && active.length>0 && <WalletSelect wallets={active} value={source} onChange={setSource} label={mode==='Chuyển ví'?'Ví nguồn':'Ví giao dịch'}/>}
        {mode==='Chuyển ví' && <WalletSelect wallets={active} value={dest} onChange={setDest} label="Ví đích"/>}
        {(mode==='Thêm ví'||mode==='Đổi tên'||split)&&<label className="field">{split?'Nội dung hóa đơn':'Tên ví'}
          <input className="input" required={!split} maxLength={40} value={name} onChange={e=>setName(e.target.value)} placeholder={split?'Ăn tối':'Tiền mặt'}/></label>}
        {(mode==='Thêm ví'||mode==='Chuyển ví'||split)&&<label className="field">{mode==='Thêm ví'?'Số dư đầu (đồng)':'Tổng tiền (đồng)'}
          <input className="input" inputMode="numeric" maxLength={12} pattern={mode==='Thêm ví'?'[0-9]+':'[1-9][0-9]*'} required={mode!=='Thêm ví'} placeholder="0" value={amount} onChange={e=>setAmount(e.target.value)}/>
          <small>{money(Number(amount)||0)}</small></label>}
        {mode==='Chuyển ví'&&<label className="field">Phí chuyển (đồng)<input className="input" inputMode="numeric" maxLength={12} pattern="[0-9]+" value={fee} placeholder="0" onChange={e=>setFee(e.target.value)}/></label>}
        {split&&<label><input type="checkbox" checked={self} onChange={e=>setSelf(e.target.checked)}/> Tính cả phần của tôi</label>}
        {(split||advance||analysis)&&<label className="field">{analysis?'Câu giao dịch':advance?'Tên và số tiền đã ứng cho từng người':'Tên những người khác'}
          <textarea required className="input" maxLength={800} rows={3} value={text} onChange={e=>setText(e.target.value)}
            placeholder={analysis?'Ăn sáng 30k, nhận thưởng 2tr':advance?'Nam 200k, Lan 100k':'Nam, Lan'}/></label>}
        {analysis&&<small className="hint">{ai?'Claude nhận nội dung đã thay số tiền bằng mã. Không nhập thông tin riêng tư.':'AI đang tắt. Bộ đọc cục bộ hỗ trợ các khoản cách nhau bằng dấu chấm phẩy.'}</small>}
        {mode==='Thêm ví'&&<small className="hint">Số dư đầu không tính vào thu nhập. Giao dịch cũ được giữ nguyên.</small>}
      </>}
      {error&&<div role="alert" className="outflow">{error}</div>}
      <div className="inline">
        <button type="button" className="btn" disabled={busy} onClick={()=>cancel()}>Hủy</button>
        {preview&&<button type="button" className="btn" disabled={busy} onClick={()=>cancel(true)}>Chỉnh lại</button>}
        <button className="btn primary" disabled={busy||(!preview&&mode==='Chuyển ví'&&source===dest)}>{busy?'Đang xử lý…':preview?'Xác nhận ghi':'Xem trước'}</button>
      </div>
    </form>
  </dialog>
}

export default function Wallets({rows,refresh}:{rows:Wallet[];refresh:()=>void}){
  const info=useLoad(()=>api.get<Overview>(path),[rows])
  const toast=useToast()
  const active=rows.filter(w=>!w.archived)
  const [form,setForm]=useState<{mode:Mode;id:number}|null>(null)
  function open(mode:Mode,id=active[0]?.id||0){setForm({mode,id})}
  return <section className="card wallet-book">
    <h2>Ví của tôi <span>{money(rows.reduce((sum,w)=>sum+w.balance,0))}</span></h2>
    {!active.length&&<p className="hint">Thêm ví đầu tiên để theo dõi số tiền thực có. Giao dịch chưa gắn ví được loại khỏi số dư.</p>}
    <div className="wallet-grid">{active.map(w=><div key={w.id} className="wallet-item">
      <b>{w.name}</b>{w.primary&&<small> · Mặc định</small>}
      <strong className={w.balance<0?'outflow':''}>{money(w.balance)}</strong>
      <small>Số dư đầu {money(w.opening)}</small>
      <details><summary>Quản lý ví</summary><div className="inline">
        {!w.primary&&<button className="btn small" onClick={()=>open('Đặt mặc định',w.id)}>Đặt mặc định</button>}
        <button className="btn small" onClick={()=>open('Đổi tên',w.id)}>Đổi tên</button>
        {!w.primary&&w.balance===0&&<button className="btn small" onClick={()=>open('Lưu trữ',w.id)}>Lưu trữ</button>}
      </div></details>
    </div>)}</div>
    <div className="inline">
      {(['Thêm ví','Chuyển ví','Chia hóa đơn','Ứng hộ','Phân tích AI'] as Mode[]).map(mode=>
      <button key={mode} className="btn small" disabled={mode==='Chuyển ví'&&active.length<2} onClick={()=>open(mode)}>{mode}</button>)}
    </div>
    <details><summary>Lịch sử chuyển ví và ứng hộ</summary>
      <button className="btn small" onClick={()=>open('Hoàn tác ứng hộ')}>Hoàn tác ứng hộ</button>
      <div className="wallet-preview">{info.error||info.data?.transfers}{'\n\n'}{info.data?.bills}</div>
    </details>
    {form&&<Form mode={form.mode} initial={form.id} active={active} ai={!!info.data?.ai} close={()=>setForm(null)}
      refresh={()=>{refresh();toast('Đã ghi sổ')}}/>}
  </section>
}
