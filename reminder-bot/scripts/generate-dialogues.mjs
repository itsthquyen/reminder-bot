// Synthetic dialogues. Each template is a whole conversation, kept in just one split.
import {writeFileSync} from 'node:fs'
const groups={dialogues:[],contrast:[]}
const unique=new Set()
const people=['Nam','Lan','Bình','chị Hồng','Huy','anh Tú','Hà','Trâm','Lâm','Sơn','Phúc','Khánh','Thảo','Duy','Quỳnh','Ngọc','Thu','Bảo','Đức','Vinh','Phương','Thủy','An','Hải']
const jobs=['đón bé','gửi báo cáo','gọi cho mẹ','họp nhóm','mua thuốc','nộp học phí','đặt vé','in tài liệu','tưới cây','đi khám','đóng tiền nhà','nấu cơm','học bài','mang áo mưa','lấy bánh','dọn phòng','đón khách','kiểm tra đơn','thay dầu xe','gọi cho bố','tập đàn','đi chợ','nhận hàng','trả sách']
for(let i=0;i<people.length;i++){
 const a=people[i],b=people[(i+5)%24],job=jobs[i],n=31+i,x=n+'k',v=n*1000,h=7+i%13
 const fmt=num=>num.toLocaleString('de-DE')+' đ'
 function family(group,examples,make){
  if(examples.length%5)throw Error(group)
  examples.forEach((ex,j)=>{
   let turns=make(ex,j)
   const id=group+'-'+j+'-'+i
   const key=turns.map(t=>t.text).join('|')
   if(unique.has(key))throw Error(id+' '+key)
   unique.add(key)
   groups[j%5===4?'contrast':'dialogues'].push({id,turns})
  })
 }
 // Values are cumulative; omitted fields inherit the last expected state.
 const step=(text,expect={},reply=null)=>({text,expect,reply})
 family('edit',[
 'à không, phải là '+x,'í nhầm, '+x+' mới đúng','ủa ghi lộn, '+x+' nha','sửa số tiền thành '+x,'đổi giá thành '+x,
 'cái vừa nãy là '+x+' thôi','khoản hồi nãy chỉ '+x,'nhập lộn rồi, sửa thành '+x,'ý mình là '+x,'nhầm mất, '+x+' cơ',
 'đính chính lại '+x,'đổi khoản vừa rồi thành '+x,'sửa cái mới ghi thành '+x,'chỉnh số tiền còn '+x,'giá đúng là '+x
 ],(phrase,j)=>[step('ăn trưa 90k',{out:90000}),step(phrase,{},fmt(v)),step(['chốt đi','đồng ý','ok','xác nhận','oke'][j%5],{out:v}),step('tổng chi hôm nay',{},fmt(v))])
 family('cancel',[
 'thôi giữ số cũ','khỏi sửa nữa','bỏ qua lần này','đừng đổi nữa','không sửa đâu',
 'thôi thôi','giữ y như cũ','hủy giúp mình','huỷ đi','thôi khỏi ghi'
 ],phrase=>[step('taxi '+x,{out:v}),step('sửa thành 99k',{},'99.000 đ'),step(phrase,{},'hủy'),step('đồng ý'),step('tổng chi hôm nay',{},fmt(v))])
 family('negative',[
 'chưa hề ăn phở '+x,'đang phân vân mua áo '+x,'tính chi '+x+' mà thôi','quên chưa mua sách '+x,'giá mà mua được bánh '+x,
 'có nên bỏ '+x+' mua sách không','định xài '+x+' thôi','dự trù ăn sáng '+x,'chưa có trả '+a+' '+x,'mới hỏi giá taxi '+x,
 'suýt mua áo '+x,'tính ra mua vé '+x+' có đáng không','khỏi ghi khoản ăn '+x,'mua trà sữa '+x+' à?','ăn trưa '+x+' là mắc không',
 'hình như đã trả '+a+' '+x,'không nhớ đã trả '+a+' '+x+' chưa','mai chắc mua đồ '+x,'ước chừng đi taxi '+x,'đừng tính tiền ăn '+x+' vào sổ'
 ],phrase=>[step('tôi nợ '+a+' 1tr',{owe:1000000}),step(phrase),step('thu chi hôm nay',{},'0 khoản'),step('tôi nợ ai?',{},'1.000.000 đ')])
 family('pay',[
 'mình gửi trả '+a+' '+x+' rồi','đã trả cho '+a+' '+x,'tui mới trả bớt '+a+' '+x,'vừa thanh toán cho '+a+' '+x+' tiền nợ','đã trả '+a+' được '+x,
 'tui trả '+a+' '+x+' rùi','vừa gửi lại cho '+a+' '+x+' tiền nợ','mới chuyển trả '+a+' '+x,'đã ck trả '+a+' '+x,'mình trả nợ cho '+a+' '+x+' rồi'
 ],phrase=>[step('tôi nợ '+a+' 2tr',{owe:2000000}),step(phrase,{owe:2000000-v},fmt(2000000-v)),step('còn nhiêu nữa vậy?',{},fmt(2000000-v))])
 family('collect',[
 a+' mới trả mình '+x,a+' đưa lại mình '+x+' rồi',a+' trả lại cho tôi '+x,a+' mới gửi trả tui '+x,a+' vừa chuyển trả mình '+x,
 a+' trả bớt cho mình '+x,a+' gửi lại cho tôi '+x+' tiền nợ',a+' đã trả cho tui '+x,a+' vừa hoàn nợ cho mình '+x,a+' tra lai cho toi '+x
 ],phrase=>[step(a+' nợ tôi 800k',{due:800000}),step(phrase,{due:800000-v},fmt(800000-v)),step('ai còn nợ mình vậy?',{},fmt(800000-v))])
 family('region',[
 'bữa ni tui xài hết bao nhiêu rứa?','hôm ni hết mấy đồng rồi?','nay mình tiêu nhiêu tiền ta','bữa nay tui xài nhiêu dzậy','nay tốn hết nhiêu rồi ha?',
 'hôm nay chi hết nhiêu z','nay xài hết bn zạ','hnay tiêu tổng bn vậy bot','nay mình đã xài bao nhiêu ta?','hôm ni tui tiêu nhiêu tiền rồi',
 'hôm qua thì răng?','còn bữa hôm qua thì sao ta','vậy còn hôm qua nữa','hôm qua nhiêu z','thế qua thì sao'
 ],(phrase,j)=>[step('hôm qua ăn bún 15k',{out:15000}),step('taxi '+x,{out:v+15000}),step('tổng chi hôm nay',{},fmt(v)),step(phrase,{},fmt(j<10?v:15000))])
 family('schedule',[
 'nhắc tui giùm','nhớ nhắc mình','nhắc dùm em','nhắc hộ t','bot ơi nhắc giùm tui',
 'nhắc tớ với','nhắc dùm mình','nhắc mình nha','nhớ nhắc t','nhắc giúp em'
 ],(lead,j)=>[step(lead+' mai '+h+'h '+job,{hour:h,content:job}),step(['dời sang ','đổi qua ','chuyển giờ sang ','lùi giờ thành ','dời lịch này sang '][j%5]+(h+1)+'h',{hour:h+1}),step('/list',{},String(h+1).padStart(2,'0')+':00')])
 family('people',[
 'còn '+b+' thì sao?','thế '+b+' thì sao?','còn bên '+b+' thì sao','vậy còn '+b+'?','còn '+b+' nhiêu vậy?'
 ],phrase=>[step('tôi nợ '+b+' '+x,{owe:v}),step('tôi nợ '+a+' 1tr',{owe:1000000+v}),step(phrase,{},fmt(v)),step('còn bao nhiêu?',{},fmt(v))])
 const prices=[['mười nghìn',10000],['mười lăm ngàn',15000],['hai mươi mốt nghìn',21000],['ba mươi tư nghìn',34000],['bốn mươi lăm ngàn',45000],['năm mươi nghìn',50000],['một trăm lẻ năm nghìn',105000],['một trăm linh tám nghìn',108000],['hai trăm rưỡi',250000],['ba trăm năm mươi nghìn',350000],['chín trăm nghìn',900000],['một triệu',1000000],['một triệu rưỡi',1500000],['hai củ',2000000],['hai triệu sáu mươi nghìn',2060000],['ba triệu hai trăm nghìn',3200000],['ba triệu tám trăm lẻ năm nghìn',3805000],['năm triệu đồng',5000000],['sáu triệu rưỡi',6500000],['mười hai triệu',12000000]]
 family('spoken',prices,([words,price])=>[step('tôi nợ '+a+' '+words,{owe:price}),step('tôi nợ ai?',{},fmt(price)),step('tổng chi hôm nay',{},'0 khoản')])
 family('food',[
 'bánh mì chảo','bún riêu','hủ tiếu','cơm tấm','bún bò Huế',
 'mì Quảng','phở cuốn','cà phê sữa đá','bánh tráng trộn','trà sữa trân châu'
 ],dish=>[step(dish+' '+x,{out:v}),step('nay ăn uống bao nhiêu?',{},fmt(v)),step('còn hôm qua?',{},'0 khoản')])
}
for(const [name,rows] of Object.entries(groups)){
 writeFileSync(new URL('../src/test/resources/corpus/'+name+'.jsonl',import.meta.url),rows.map(r=>JSON.stringify(r)).join('\n')+'\n')
 console.log(name,rows.length,rows.reduce((n,r)=>n+r.turns.length,0))
}
