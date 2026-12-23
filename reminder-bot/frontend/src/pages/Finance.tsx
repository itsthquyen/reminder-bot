import {useEffect, useState} from 'react'
import {api} from '../api'
import {Empty, Loading, PageHead, useAction, useLoad, useToast} from '../ui'
import Wallets,{WalletSelect,type Wallet} from './Wallets'
import {DailyChart,TrendCard,dailyExpense} from './Charts'
import './finance.css'

type Part={label:string;amount:number;category:string;subcategory:string}
type Entry=Part & {id:number;walletId:number|null;day:string;income:boolean;tripId:number|null;revision:number;linked:boolean;refundOf:number|null;parts:Part[]}
type Trip={id:number; title:string; active:boolean}
type Report={expenseCategories:string[];wallets:Wallet[];advanced:number;from:string;to:string;today:string;expense:number;income:number;repayments:number;collections:number;budgets:{id:number;category:string;amount:number;spent:number}[];entries:Entry[];trips:Trip[]}
type Filter={from:string;to:string;trip:string}
type Draft={id?:number;walletId?:number|null;revision?:number;label:string;day:string;amount:string;income:boolean;trip:string}
const endpoint='/api/app/finance'
const currency=new Intl.NumberFormat('vi-VN',{style:'currency',currency:'VND'})
const money=(n:number)=>currency.format(n)
const date=(s:string)=>s.split('-').reverse().join('/')
const stamp=(d:Date)=>d.toISOString().slice(0,10)

type Debt={id:number;name:string;amount:number;revision:number;receivable:boolean}
type DebtEvent={id:number;kind:string;day:string|null;beforeVnd:number;afterVnd:number}
const debtPath='/api/app/debts'
const events:Record<string,string>={ADVANCE:'Ứng hộ',VOID_ADVANCE:'Hoàn tác ứng hộ',OPENING:'Số dư đầu',PAY:'Trả nợ',UNDO:'Hoàn tác',CORRECT:'Sửa khoản trả',BORROW:'Vay thêm',SET:'Đổi số dư'}

function DebtHistory({id,revision,refresh,receivable}:{id:number;revision:number;receivable:boolean;refresh:()=>void}){
  const {busy,run}=useAction()
  async function undo(event:DebtEvent) {
    if(busy||!window.confirm('Hoàn tác khoản trả và khôi phục số dư '+money(event.beforeVnd)+'?')) return
    await run(()=>api.postOnce('/api/app/debt-events/'+event.id+'/reverse',{expectedVersion:revision},crypto.randomUUID()),'Đã hoàn tác')
    refresh()
  }
  const history=useLoad(()=>api.get<DebtEvent[]>(debtPath+'/'+id+'/events'),[id,revision])
  return <Loading state={history}>{items=><div className="debt-history">
    {items.map((item,i)=><div key={item.id} className="cashrow">
      <span>{receivable&&item.kind==="PAY"?"Nhận lại":receivable&&item.kind==="BORROW"?"Cho vay thêm":events[item.kind]} · {item.day?date(item.day):'Trước khi nâng cấp'}</span>
      <span>{money(item.beforeVnd)} → {money(item.afterVnd)}</span>
      {i===0 && item.kind==="PAY" && <button className="btn small" disabled={busy} onClick={()=>undo(item)}>Hoàn tác</button>}
    </div>)}
    {items.length===50 && <small>Hiển thị 50 thay đổi gần nhất.</small>}
  </div>}</Loading>
}

function DebtPanel({refresh,wallets}:{refresh:()=>void;wallets:Wallet[]}){
  const debts=useLoad(()=>api.get<Debt[]>(debtPath),[wallets])
  const [selected,select]=useState<number|null>(null)
  const [opening,setOpening]=useState<{name:string;amount:string;receivable:boolean}|null>(null)
  async function createDebt(){
    if(!opening || busy) return
    const ok=await run(()=>api.post(debtPath,{name:opening.name.trim(),amountVnd:Number(opening.amount),receivable:opening.receivable}),'Đã ghi số dư nợ')
    if(ok){setOpening(null);debts.reload()}
  }
  const [payment,setPayment]=useState<{debt:Debt;amount:string;key:string;walletId?:number}|null>(null)
  const {busy,run}=useAction()
  useEffect(()=>{
    const reload=()=>debts.reload()
    window.addEventListener('focus',reload)
    return ()=>window.removeEventListener('focus',reload)
  },[debts.reload])
  async function submit(){
    if(!payment || busy) return
    const {debt,amount,key}=payment
    if(!window.confirm((debt.receivable?'Ghi nhận đã nhận lại từ ':'Ghi nhận đã trả ')+debt.name+' '+money(Number(amount))+'? Còn lại '+money(debt.amount-Number(amount))+'.')) return
    const ok=await run(()=>api.postOnce(debtPath+'/'+debt.id+'/repayments',
        {expectedVersion:debt.revision,amountVnd:Number(amount),walletId:payment.walletId},key),debt.receivable?'Đã ghi nhận tiền trả lại':'Đã ghi trả nợ')
    debts.reload()
    refresh()
    if(ok) {setPayment(null);select(debt.id)}
  }
  return <section className="card"><Loading state={debts}>{rows=><>
    <h2>Sổ nợ cá nhân <span className="hint">Còn nợ {money(rows.filter(d=>!d.receivable).reduce((n,d)=>n+d.amount,0))}</span></h2>
    <div className="hint">Phải thu <strong>{money(rows.filter(d=>d.receivable).reduce((n,d)=>n+d.amount,0))}</strong></div>
    <div className="inline"><span className="hint">Số dư hiện tại, độc lập với bộ lọc chuyến.</span>
      <button className="btn small" onClick={()=>setOpening({name:'',amount:'',receivable:false})}>＋ Thêm khoản nợ</button>
    </div>
    {rows.map(d=><div key={d.id}>
      <div className="cashrow">
        <b>{d.name} <small className="hint">#{d.id} · {d.receivable?"Phải thu":"Phải trả"}</small></b>
        <strong>{d.amount?money(d.amount):'Đã trả hết'}</strong>
        <div className="inline">
          <button className="btn small" aria-expanded={selected===d.id} onClick={()=>select(selected===d.id?null:d.id)}>Lịch sử</button>
          {d.amount>0 && <button className="btn small primary" onClick={()=>setPayment({debt:d,walletId:wallets.find(w=>w.primary)?.id||wallets.find(w=>!w.archived)?.id,amount:'',key:crypto.randomUUID()})}>{d.receivable?"Ghi nhận lại":"Ghi trả nợ"}</button>}
        </div>
      </div>
      {selected===d.id && <DebtHistory receivable={d.receivable} id={d.id} revision={d.revision} refresh={()=>{debts.reload();refresh()}}/>}
    </div>)}
  </>}</Loading>
  {opening && <dialog className="card cash-dialog" aria-label="Thêm khoản nợ" ref={e=>{if(e&&!e.open)e.showModal()}} onCancel={()=>setOpening(null)}>
    <form className="protected" onSubmit={e=>{e.preventDefault();void createDebt()}}>
      <h2>Thêm khoản nợ</h2>
      <div className="kind">{[false,true].map(side=><button key={String(side)} type="button" aria-pressed={opening.receivable===side} onClick={()=>setOpening({...opening,receivable:side})}>{side?"Người khác nợ tôi":"Tôi đang nợ"}</button>)}</div>
      <label className="field">{opening.receivable?"Người vay":"Người cho vay"}<input className="input" required autoFocus maxLength={100}
        value={opening.name} onChange={e=>setOpening({...opening,name:e.target.value})}/></label>
      <label className="field">Số còn nợ (đồng)<input className="input" required inputMode="numeric" pattern="[1-9][0-9]*" maxLength={12}
        value={opening.amount} onChange={e=>setOpening({...opening,amount:e.target.value})}/></label>
      <span role="status">{money(Number(opening.amount||0))} · Không tính vào thu chi</span>
      <div className="inline">
        <button type="button" className="btn" disabled={busy} onClick={()=>setOpening(null)}>Hủy</button>
        <button className="btn primary" disabled={busy}>Lưu khoản nợ</button>
      </div>
    </form>
  </dialog>}
  {payment && <dialog className="card cash-dialog" aria-label="Ghi trả nợ" ref={e=>{if(e&&!e.open)e.showModal()}} onCancel={()=>setPayment(null)}>
    <form className="protected" onSubmit={e=>{e.preventDefault();void submit()}}>
      <h2>{payment.debt.receivable?"Nhận lại từ ":"Trả "}{payment.debt.name}</h2>
      <div className="hint">Còn nợ {money(payment.debt.amount)}. Thao tác này chỉ ghi sổ.</div>
      <label className="field">{payment.debt.receivable?"Số nhận lại (đồng)":"Số đã trả (đồng)"}<input className="input" required autoFocus inputMode="numeric" pattern="[1-9][0-9]*" maxLength={12}
        value={payment.amount} disabled={busy} onChange={e=>setPayment({...payment,amount:e.target.value,key:crypto.randomUUID()})}/></label>
      {wallets.some(w=>!w.archived)&&<WalletSelect wallets={wallets} value={payment.walletId||0} onChange={walletId=>setPayment({...payment,walletId,key:crypto.randomUUID()})}/>}
      <span role="status">{Number(payment.amount)>payment.debt.amount?'Vượt số nợ': 'Sau khi trả còn '+money(payment.debt.amount-Number(payment.amount||0))}</span>
      <div className="inline">
        <button type="button" className="btn" disabled={busy} onClick={()=>setPayment(null)}>Hủy</button>
        <button type="button" className="btn" disabled={busy} onClick={()=>setPayment({...payment,amount:String(payment.debt.amount),key:crypto.randomUUID()})}>Trả hết</button>
        <button className="btn primary" disabled={busy||Number(payment.amount)>payment.debt.amount}>Ghi sổ</button>
      </div>
    </form>
  </dialog>}
  </section>
}

function BudgetEditor({r,refresh}:{r:Report;refresh:()=>void}){
  const [edit,setEdit]=useState<{category:string;value:string;id:number;month:string}|null>(null)
  const {busy,run}=useAction()
  function choose(category:string){
    const row=r.budgets.find(b=>b.category===category)
    setEdit({category,value:row?String(row.amount):'',id:row?.id||0,month:r.today.slice(0,8)+'01'})
  }
  async function save(amount:number){
    if(!edit||busy) return
    if(!window.confirm((amount?'Đặt hạn mức '+money(amount):'Bỏ hạn mức')+' cho '+edit.category+' trong tháng này?')) return
    const ok=await run(()=>api.put(endpoint+'/budget',{category:edit.category,month:edit.month,expectedId:edit.id,amount}),'Đã cập nhật ngân sách')
    if(ok) setEdit(null)
    refresh()
  }
  return <>
    <button className="btn small" onClick={()=>choose('Tất cả')}>Đặt hạn mức</button>
    {edit && <dialog className="card cash-dialog" ref={el=>{if(el&&!el.open)el.showModal()}} onCancel={()=>setEdit(null)} aria-label="Ngân sách tháng">
      <form className="protected" onSubmit={e=>{e.preventDefault();void save(Number(edit.value))}}>
        <strong>Ngân sách tháng {edit.month.slice(5,7)}/{edit.month.slice(0,4)}</strong>
        <label className="field">Danh mục<select className="input" value={edit.category} onChange={e=>choose(e.target.value)}>
          {['Tất cả',...r.expenseCategories].map(c=><option key={c}>{c}</option>)}
        </select></label>
        <label className="field">Hạn mức (đồng)<input required className="input" maxLength={12} inputMode="numeric" pattern="[1-9][0-9]*"
          value={edit.value} onChange={e=>setEdit({...edit,value:e.target.value})}/></label>
        <small className="hint">Gồm mọi chuyến và khoản cá nhân, sau khi trừ tiền hoàn.</small>
        <div className="inline">
          <button className="btn" type="button" disabled={busy} onClick={()=>setEdit(null)}>Hủy</button>
          {edit.id>0&&<button type="button" className="btn danger" disabled={busy} onClick={()=>save(0)}>Bỏ hạn mức</button>}
          <button className="btn primary" disabled={busy}>Lưu hạn mức</button>
        </div>
      </form>
    </dialog>}
  </>
}

function Totals({r}:{r:Report}){
  return <div className="totals">
    <div><span>↙ Tổng thu</span><strong className="inflow">{money(r.income)}</strong></div>
    <div><span>↗ Tổng chi</span><strong className="outflow">{money(r.expense)}</strong></div>
    <div><span>Chênh lệch</span><strong>{money(r.income-r.expense)}</strong></div>
  </div>
}

export function FinancePreview(){
  const state=useLoad(()=>api.get<Report>(endpoint))
  return <section className="card finance preview">
    <h2>💰 Thu chi tháng này<a className="more" href="#/finance">Mở sổ thu chi →</a></h2>
    <Loading state={state}>{r=><Totals r={r}/>}</Loading>
  </section>
}

function Editor({draft,trips,today,close,saved,wallets}:{wallets:Wallet[];draft:Draft;trips:Trip[];today:string;close:()=>void;saved:(d:Draft)=>void}){
  const [d,set]=useState(draft)
  const {busy,run}=useAction()
  const amount=Number(d.amount)
  async function save(){
    const body={walletId:d.walletId??0,revision:d.revision,label:d.label.trim(),tripId:d.trip?Number(d.trip):null,day:d.day,amount,income:d.income}
    const success=await run(()=>d.id?api.put(endpoint+'/'+d.id,body):api.post(endpoint,body),d.id?'Đã cập nhật giao dịch':'Đã ghi giao dịch')
    if(success) saved(d)
  }
  return <dialog ref={el=>{if(el&&!el.open) el.showModal()}} onCancel={close} className="card cash-dialog" aria-label="Giao dịch">
    <form className="protected" onSubmit={e=>{e.preventDefault();save()}}>
      <h2>{d.id?'Sửa giao dịch #'+d.id:'Thêm giao dịch'}<button className="btn small" type="button" disabled={busy} onClick={close}>Đóng</button></h2>
      <div className="kind">{[false,true].map(income=><button key={String(income)} type="button" aria-pressed={income===d.income}
        onClick={()=>set({...d,income})} className={income?'inflow':'outflow'}>{income?'↙ Khoản thu':'↗ Khoản chi'}</button>)}</div>
      <label className="field">Số tiền (đồng)
        <input className="input" inputMode="numeric" autoFocus required pattern="[0-9]+" maxLength={12} value={d.amount}
          onChange={e=>set({...d,amount:e.target.value.replace(/[.,\s]/g,'')})} placeholder="Ví dụ 50000"/>
        {amount>0 && <small>{money(amount)}</small>}
      </label>
      <label className="field">Nội dung<input className="input" required maxLength={250} value={d.label} placeholder={d.income?'Ví dụ Lương tháng này':'Ví dụ Ăn trưa'}
        onChange={e=>set({...d,label:e.target.value})}/></label>
      <label className="field">Ngày giao dịch<input className="input" type="date" min="0001-01-01" max={today} required value={d.day} onChange={e=>set({...d,day:e.target.value})}/></label>
      {!!wallets.length&&<WalletSelect empty wallets={wallets} value={d.walletId||0} onChange={walletId=>set({...d,walletId})}/>}
      <label className="field">Ghi vào<select className="input" value={d.trip} onChange={e=>set({...d,trip:e.target.value})}>
        <option value="">Cá nhân</option>{trips.map(t=><option key={t.id} value={t.id}>{t.title}</option>)}</select></label>
      <button className="btn primary" disabled={busy || !(amount>0) || !d.label.trim()}>{busy?'Đang lưu…':'Lưu giao dịch'}</button>
    </form>
  </dialog>
}

export default function Finance(){
  const empty={from:'',to:'',trip:''}
  const [filter,setFilter]=useState<Filter>(empty)
  const [fields,setFields]=useState<Filter>(empty)
  const [draft,setDraft]=useState<Draft|null>(null)
  const [search,setSearch]=useState('')
  const [kind,setKind]=useState('')
  const [limit,setLimit]=useState(30)
  const toast=useToast()
  const {busy,run}=useAction()
  const query=new URLSearchParams(Object.entries(filter).filter(([,v])=>v)).toString()
  const state=useLoad(()=>api.get<Report>(endpoint+'?'+query),[query])
  const data=state.data
  useEffect(()=>{
    if(data) setFields({from:data.from,to:data.to,trip:filter.trip})
  },[data,filter.trip])
  useEffect(()=>{
    const refresh=()=>state.reload()
    window.addEventListener('focus',refresh)
    return ()=>window.removeEventListener('focus',refresh)
  },[state.reload])
  function apply(next:Filter){
    if(next.from>next.to){toast('Ngày đầu phải trước hoặc bằng ngày cuối.',true);return}
    setFields(next);setFilter(next);setSearch('');setKind('');setLimit(30)
    state.reload()
  }
  function quick(period:string,today:string){
    const d=new Date(today+'T00:00:00Z')
    let from=today,to=today
    if(period==='Tháng này') from=today.slice(0,8)+'01'
    if(period==='Tháng trước'){d.setUTCDate(0);to=stamp(d);from=to.slice(0,8)+'01'}
    if(period==='7 ngày'){d.setUTCDate(d.getUTCDate()-6);from=stamp(d)}
    apply({from,to,trip:fields.trip})
  }
  function saved(d:Draft){
    setDraft(null)
    const differentTrip=filter.trip && filter.trip!==(d.trip||'0')
    const outside=data && (d.day<data.from || d.day>data.to)
    apply({trip:differentTrip?'':filter.trip,from:outside?d.day:filter.from,to:outside?d.day:filter.to})
  }
  async function remove(row:Entry){
    if(!window.confirm('Xóa “'+row.label+'” · '+money(row.amount)+' ngày '+date(row.day)+'?')) return
    if(await run(()=>api.del(endpoint+'/'+row.id+'?revision='+row.revision),'Đã xóa giao dịch')) state.reload()
  }
  return <div className="finance">
    <PageHead title="Thu chi" sub="Sổ giao dịch cá nhân và các chuyến đi">
      <button className="btn no-print" disabled={!data||busy} onClick={()=>run(()=>api.download(endpoint+'/export.xlsx?'+query,'thu-chi.xlsx'),'Đã tải tệp Excel')}>⬇ Xuất Excel</button>
      <button className="btn no-print" disabled={!data} onClick={()=>window.print()}>🖨 In / lưu PDF</button>
      <button className="btn primary no-print" disabled={!data} onClick={()=>{
        if(!data) return
        const trip=filter.trip==='0'?'':filter.trip||String(data.trips.find(t=>t.active)?.id||'')
        setDraft({walletId:data.wallets.find(w=>w.primary)?.id,label:'',amount:'',income:false,day:data.today,trip})
      }}>＋ Thêm giao dịch</button>
    </PageHead>
    <section className="card">
      <div className="inline">{['Hôm nay','7 ngày','Tháng này','Tháng trước'].map(k=>
        <button type="button" className="btn small" key={k} disabled={!data} onClick={()=>data&&quick(k,data.today)}>{k}</button>)}</div>
      <form className="period" onSubmit={e=>{e.preventDefault();apply(fields)}}>
        <label className="field">Từ ngày<input className="input" required type="date" value={fields.from} onChange={e=>setFields({...fields,from:e.target.value})}/></label>
        <label className="field">Đến ngày<input className="input" required type="date" value={fields.to} onChange={e=>setFields({...fields,to:e.target.value})}/></label>
        <label className="field">Phạm vi<select className="input" value={fields.trip} onChange={e=>setFields({...fields,trip:e.target.value})}>
          <option value="">Tất cả giao dịch</option><option value="0">Chỉ cá nhân</option>
          {data?.trips.map(t=><option key={t.id} value={t.id}>{t.title}{t.active?' · Đang mở':''}</option>)}</select></label>
        <button className="btn primary">Áp dụng</button>
      </form>
    </section>
    <Loading state={state}>{r=>{
      const match=(s:string)=>s.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replaceAll('đ','d')
      const tag=(p:Part)=>p.subcategory?p.category+' › '+p.subcategory:p.category
      const entries=r.entries.filter(e=>(!kind||e.income===(kind==='in'))&&match(e.label+' '+(e.parts.length?e.parts.map(p=>p.label+' '+tag(p)).join(" "):tag(e))).includes(match(search.trim())))
      const categories=new Map<string,number>()
      const items=new Map<string,Map<string,number>>()
      for(const e of r.entries) if(!e.income) for(const part of e.parts.length?e.parts:[e]) {
        categories.set(part.category,(categories.get(part.category)||0)+part.amount)
        const children=items.get(part.category)??new Map<string,number>()
        const name=part.subcategory||'Khác'
        children.set(name,(children.get(name)||0)+part.amount)
        items.set(part.category,children)
      }
      const tripName=(id:number|null)=>r.trips.find(t=>t.id===id)?.title||'Cá nhân'
      return <>
        <Wallets rows={r.wallets} refresh={state.reload}/>
        <section className="card">
          <h2>{date(r.from)} – {date(r.to)}<span className="hint">{r.entries.length} giao dịch</span></h2>
          <Totals r={r}/>
          <p>Thu hồi nợ {money(r.collections)} · Trả nợ gốc {money(r.repayments)} · Ứng hộ {money(r.advanced)} · Tiền ra sau hoàn {money(r.expense+r.repayments+r.advanced)}</p>
          <div className="hint">Chênh lệch là tổng thu trừ tổng chi trong kỳ, chưa tính số dư đầu kỳ.</div>
        </section>
        {(()=>{
          const days=dailyExpense(r.entries,r.from,r.to)
          return days.length>1&&days.length<=62&&<section className="card">
            <h2>Chi theo ngày<span className="hint">{date(r.from)} – {date(r.to)}</span></h2>
            <DailyChart days={days}/>
          </section>
        })()}
        <TrendCard/>
        <section className="card">
          <div className="inline"><h2>Ngân sách tháng {r.today.slice(5,7)}/{r.today.slice(0,4)}</h2><BudgetEditor r={r} refresh={state.reload}/></div>
          <div className="hint">Gồm cá nhân và mọi chuyến. Để đặt hạn mức, nhắn “đặt ngân sách ăn uống 3tr”.</div>
          {r.budgets.map(b=><div className="cashcat" key={b.category}>
            <div><b>{b.category}</b><span className={b.spent>b.amount?'outflow':''}>
              {b.spent>b.amount?'Vượt ':'Còn '}{money(Math.abs(b.amount-b.spent))}</span></div>
            <progress max={b.amount} value={Math.max(0,Math.min(b.spent,b.amount))} aria-label={'Ngân sách '+b.category}/>
            <small className="hint">{money(b.spent)} / {money(b.amount)}</small>
          </div>)}
        </section>
        <DebtPanel wallets={r.wallets} refresh={state.reload}/>
        <div className="ledger">
          <section className="card">
            <h2>Lịch sử giao dịch<button className="btn small" onClick={state.reload}>Làm mới</button></h2>
            <div className="inline"><input className="input" aria-label="Tìm giao dịch" type="search" placeholder="Tìm nội dung, danh mục" value={search} onChange={e=>setSearch(e.target.value)}/>
              <select className="input" aria-label="Loại giao dịch" value={kind} onChange={e=>setKind(e.target.value)}>
                <option value="">Thu và chi</option><option value="in">Chỉ thu</option><option value="out">Chỉ chi</option></select></div>
            {!entries.length && <Empty icon="🧾">{r.entries.length?'Không tìm thấy giao dịch phù hợp.':'Chưa có giao dịch trong kỳ này.'}</Empty>}
            {entries.slice(0,limit).map((e,i)=><div key={e.id}>
              {entries[i-1]?.day!==e.day && <h3 className="cashdate">{date(e.day)}</h3>}
              <div className="cashrow">
                <div><b>{e.refundOf?"Hoàn · ":""}{e.label}</b>{e.parts.map((p,i)=><div key={i} className="hint">{p.label} · {tag(p)} · {money(p.amount)}</div>)}<div className="hint">{e.parts.length?'Đã tách':tag(e)} · {tripName(e.tripId)} · {r.wallets.find(w=>w.id===e.walletId)?.name||'Chưa gắn ví'} · #{e.id}</div></div>
                <strong className={e.income?'inflow':'outflow'}>{e.income||e.refundOf?'+':'−'}{money(Math.abs(e.amount))}</strong>
                {e.linked?<small className="hint">Đã liên kết</small>:<div className="inline"><button className="btn small" onClick={()=>setDraft({...e,amount:String(e.amount),trip:String(e.tripId||'')})}>Sửa</button>
                  <button className="btn small danger" disabled={busy} onClick={()=>remove(e)}>Xóa</button></div>}
              </div>
            </div>)}
            {entries.length>limit && <button className="btn" onClick={()=>setLimit(limit+30)}>Xem thêm</button>}
          </section>
          <aside className="card"><h2>Chi theo danh mục</h2>
            {!r.expense && <p className="hint">Chưa có khoản chi.</p>}
            {Array.from(categories).sort((a,b)=>b[1]-a[1]).map(([name,n])=><div key={name} className="cashcat">
              <div><button className="btn small" onClick={()=>{setSearch(name);setKind('out');setLimit(30)}}>{name}</button><b>{money(n)}</b></div>
              {r.expense>0 && n>=0 && n<=r.expense && <><progress max={r.expense} value={n} aria-label={name}/>
              <small className="hint">{Math.round(n*100/r.expense)}% tổng chi</small></>}
              {Array.from(items.get(name)??[]).sort((a,b)=>b[1]-a[1]).map(([child,value])=>
                <div className="hint" key={child}><span>{child}</span><span>{money(value)}</span></div>)}
            </div>)}
          </aside>
        </div>
        {draft && <Editor wallets={r.wallets} draft={draft} trips={r.trips} today={r.today} close={()=>setDraft(null)} saved={saved}/>}
      </>
    }}</Loading>
  </div>
}
