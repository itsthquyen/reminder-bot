// Synthetic Vietnamese dialogue fixtures. Run with node scripts/generate-vietnamese.mjs.
import {writeFileSync} from 'node:fs'
const rows={practice:[],challenge:[]}
const names=['Hồng','Nam','chị Hạnh','anh Hải','Dũng','Linh','Tâm','Duyên','Ngọc','Bảo','Mai Anh','Trúc','Hoàng','chị Vy','Minh Khang']
const jobs=['đón bé','đi họp','đóng tiền nhà','gọi cho mẹ','đưa xe đi bảo dưỡng','đổ xăng','ăn sáng','đọc sách','học tiếng Anh','uống thuốc','nộp báo cáo','đi chợ','gửi quà','làm bài','mang áo mưa']
const unique=new Set()
for(let i=0;i<15;i++){
 const name=names[i],job=jobs[i],n=24+i,x=n+'k',v=n*1000,h=6+i
 function group(key,examples){
  if(examples.length%5)throw Error(key)
  examples.forEach(([turns,intent,amount=0,writes=1,extra={}],j)=>{
   const r={id:key+'-'+j+'-'+i,turns:[turns].flat(),intent,slots:{amount,...extra},writes}
   const phrase=JSON.stringify(r.turns)
   if(unique.has(phrase)) throw Error(phrase)
   unique.add(phrase)
   rows[j%5===4?'challenge':'practice'].push(r)
  })
 }
 group('expense',[
 'bot ơi, ăn phở '+x+' nha','tui xài '+x+' rồi','mình vừa xài '+x,'mất toi '+x,'tớ tiêu mất '+x+' rùi',
 'hqua ăn bánh '+x,'bữa nay đi taxi '+x,'hôm wa mua hoa '+x,'hnay đổ xăng '+x,'hqa đổ xg '+x,
 'cà fê '+x,'cfe '+x+' hen','cà fe '+x+' nghen','cf '+x+' r','càfé '+x,
 'ghi dùm mình khoản chi '+x,'ghi giúp tôi chi '+x,'ghi hộ t chi '+x,'ghi giùm tui chi '+x,'ghi giúp mình chi '+x+' nhé',
 'grabbike '+x,'xe ôm công nghệ '+x,'xe công nghệ '+x,'grab bike '+x,'bot ơi đổ xăg '+x
 ].map(t=>[t,'expense',v]))
 group('income',[
 'lương đã về '+x,'bot ơi, vừa lĩnh lương '+x,'thực lãnh '+x,'lãnh lương '+x,'mới nhận lương '+x+' rùi',
 'ghi giùm tui thu '+x,'ghi hộ t thu '+x,'ghi dùm mình thu '+x,'ghi giúp tôi khoản thu '+x,'lương về rồi '+x+' nha'
 ].map(t=>[t,'income',v]))
 group('negative',[
 'khum có ăn cơm '+x,'hok mua đồ '+x,'hổng chi '+x,'hông đổ xăng '+x,'khôm mua sách '+x,
 'chưa hề mua '+x,'đâu có ăn sáng '+x,'tui đâu đã trả '+name+' '+x,'mình chả có chi '+x,'khoan ghi mua sách '+x,
 'đang tính mua áo '+x,'định mua quà '+x,'giả dụ mua bánh '+x,'lỡ như mua sách '+x,'dự định đi taxi '+x,
 'ăn cơm '+x+' đúng k','cafe '+x+' phải ko','mua hoa '+x+' hay sao','mua đồ '+x+' được không','trả '+name+' '+x+' chưa nhỉ',
 'ko mua đồ '+x,'chưa trả nợ '+name+' '+x,'khg nhận lương '+x,'k0 đi taxi '+x,'hem ăn tối '+x
 ].map(t=>[t,'unchanged',0,0]))
 group('debt',[
 'tui đang còn nợ ','tớ vẫn nợ ','mình vẫn còn nợ ','em đang còn nợ ','t vẫn còn nợ ',
 'bot ơi, tôi nợ ','mình đang nợ ','tui còn nợ ','toi dang con no ','tớ còn nợ '
 ].map(t=>[t+name+' '+x+' nhé','debt',v,1,{person:name}]))
 group('repay',[
 'đã trả cho ','vừa mới trả cho ','mới vừa trả lại cho ','tui mới trả nợ cho ','mình vừa thanh toán nợ ',
 'tui vừa ck trả ','em đã chuyển khoản trả ','t vừa trả cho ','tôi vừa mới trả cho ','vua tra cho '
 ].map(t=>[['nợ '+name+' 1tr',t+name+' '+x+' rồi'],'debt',1000000-v,2,{person:name}]))
 group('report',[
 'hnay xài bn?','bữa nay tiêu hết bao nhiu','nay chi bnhiu','homnay tieu bnh','bot ơi, nay tốn bao nhiêu vậy?',
 'hqua xài bn','hôm wa tiêu bn','hqa chi hết mấy tiền','h qua tiêu bao nhiêu','bữa qua xài bao nhiu',
 'thế hqua?','còn hôm wa?','vậy hqa thì sao?','h qua sao?','thế bữa qua?',
 'tháng trc thì sao?','thế tháng rồi?','còn tháng vừa rồi?','vậy tháng trc?','thế tháng trước thì sao?'
 ].map((t,j)=>[['ăn sáng '+x,'tổng chi hôm nay',t],'expense',v,1,{answer:j<5?n+'.000 đ':'0 khoản'}]))
 group('remind',[
 ['nhắc giùm mình mai '+h+'h ',1],['nhắc dùm tui mai '+h+'h ',1],['nhắc giúp tôi mai '+h+'h ',1],['nhắc hộ tớ mai '+h+'h ',1],['bot ơi nhắc dùm em mai '+h+'h ',1],
 ['nhắc tôi bữa mốt '+h+'h ',2],['nhắc tui ngày mốt '+h+'h ',2],['nhắc t ngay mot '+h+'h ',2],['bot ơi nhắc mình mốt '+h+'h ',2],['nhắc tôi ngày kia '+h+'g ',2],
 ['nhắc tôi '+n+' phút sau ',0],['nhắc t '+n+'p sau ',0],['nhắc tui '+n+'ph sau ',0],['nhắc em '+n+' phut sau ',0],['nhắc tớ '+n+' p sau ',0]
 ].map(([lead,days])=>[lead+job,'schedule',0,1,{days,hour:days?h:10,minute:days?0:n}]))
 group('fix',['chốt','chốt luôn','đúng rồi','oke','oki'].map(t=>[['taxi 90k','sửa thành '+x,t],'expense',v]))
}
for(const [key,data] of Object.entries(rows)) {
 writeFileSync(new URL('../src/test/resources/corpus/'+key+'.jsonl',import.meta.url),data.map(row=>JSON.stringify(row)).join('\n')+'\n')
 console.log(key,data.length)
}
