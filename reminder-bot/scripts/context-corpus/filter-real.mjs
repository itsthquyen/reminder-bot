// Lọc câu thật từ dữ liệu tải về (xem NGUON.md) thành real/*.tsv:  node scripts/context-corpus/filter-real.mjs <thư mục tải về> scripts/context-corpus/real
import fs from 'node:fs'
const B='(?<![\\p{L}\\d])',E='(?![\\p{L}\\d])'
const fix=r=>new RegExp(r.source.replace(/^((?:\^.*?)?)\\b/,'$1'+B).replace(/\\b/g,(m,i,t)=>{const n=t[i+2];return n===undefined||/[\/)|\s.$]/.test(n)?E:B}),[...new Set((r.flags+'u').split(''))].join(''))
const [,,RAW,OUT]=process.argv
const J=f=>fs.readFileSync(`${RAW}/${f}.jsonl`,'utf8').split('\n').filter(Boolean).map(l=>{try{return JSON.parse(l)}catch{return null}}).filter(Boolean)
const clean=s=>s.normalize('NFC').replace(/[\u200b\u00a0]/g,' ').replace(/\s+/g,' ').replace(/\s+([,.?!])/g,'$1').trim()
const BAD=fix(/\b(giết|chết|máu|sex|tình dục|hiếp|dâm|địt|đụ|lồn|cặc|buồi|đéo|vãi|chó đẻ|khốn nạn|đồ ngốc|đĩ|ma túy|tự tử|bom|súng|khủng bố|hitler|đảng|chủ tịch|chính trị|tôn giáo|chúa|phật|đánh nhau|ngu|khùng|điên|cướp|ung thư|xác chết|thuốc phiện|vú|khỏa thân|say rượu|béo|xấu xí|do thái|da đen|ly dị|biên giới|chiến tranh|quân đội|hận|căm thù|nô lệ|phá thai|ngoại tình|mại dâm|cờ bạc|khỏa|trần truồng|sát hại|ám sát|thủ tiêu|bắt cóc|tử hình|điếm|gái bán|mang bầu|hở hang|ngủ với|ngủ cùng|lên giường|quần lót|tù|đâm|nổ|tát|đấm|bắn|trộm|bóp cổ|thiến|hôn|tình nhân|nghiện|phân biệt|trọng nam|đồng tính|nhà thổ|tra tấn|thủ dâm|mông|ngực trần|phản động|biểu tình|cho vay)\b/iu)
const PII=/\d{6,}|@|https?:|www\.|\.com|\.vn/i
const NAMES=fix(/(?:^|[^.?!]\s)(?!(?:Việt Nam|Hà Nội|Tiếng Anh|Sài Gòn|Nhật Bản|Hàn Quốc|Trung Quốc)\b)\p{Lu}\p{Ll}+ \p{Lu}\p{Ll}+/u)
const put=(file,map)=>{const L=[];for(const [k,v] of Object.entries(map)){const u=[...new Map(v.map(x=>[x.toLowerCase().replace(/[^\p{L}\d ]/gu,''),x])).values()];console.log(file,k,u.length);for(const x of u)L.push(k+'\t'+x)}fs.writeFileSync(`${OUT}/${file}.tsv`,L.join('\n')+'\n')}
const ok=x=>x&&!x.includes('|')&&!x.includes('>>')&&!/[{}]/.test(x)&&!BAD.test(x)&&!PII.test(x)
// MASSIVE: chỉ tập train. test và validation đang là thước đo cất riêng nên không đụng tới
const m={};for(const r of J('massive')){const x=clean(r.text);if(ok(x)&&x.length<140&&x.split(' ').length>1)(m[r.label_text||r.label]??=[]).push(x)}
const use=['alarm_set','alarm_remove','alarm_query','calendar_set','calendar_query','calendar_remove','weather_query','news_query','datetime_query','transport_traffic','transport_taxi','lists_createoradd','lists_remove','lists_query','qa_currency','qa_stock','qa_definition','qa_factoid','qa_maths','general_quirky','general_joke','email_sendemail','social_post','recommendation_locations','recommendation_events','takeaway_order','takeaway_query','audio_volume_mute','audio_volume_up','audio_volume_down','iot_hue_lightoff','iot_cleaning','iot_coffee','play_music']
put('massive',Object.fromEntries(use.map(k=>[k,m[k]??[]])))
// Tatoeba
const v=fs.readFileSync(`${RAW}/vie.tsv`,'utf8').split('\n').map(l=>clean(l.split('\t')[2]||'')).filter(x=>ok(x)&&x.length>=12&&x.length<=80&&!NAMES.test(x))
const story=/^(Tôi|Anh ấy|Anh ta|Cô ấy|Cô ta|Chị ấy|Họ|Chúng tôi|Chúng ta|Ông ấy|Bà ấy|Mẹ|Bố|Cha|Em|Nó|Tom|Mary|Con|Trời|Đó|Đây|Mọi người|Cái)/
const TRIG=fix(/\d|nhắc|ghi|lịch|hẹn|báo|mua|bán|tiền|đô|giá|trả|nợ|vay|mượn|thuốc|bác sĩ|giờ|phút|ngày|tuần|tháng|hôm|mai|tối|sáng|chiều|trưa|thời tiết|mưa|nắng|danh sách|ghi chú|nhớ|quên|xóa|bỏ|hủy|thêm|đổi|sửa|xem|gửi|đọc|viết|học|ở đâu|để|cất|cân|nặng|huyết|uống|ăn|xe|nhà|phòng|chọn|quỹ|ví|thẻ|ôn|nghe|nói|giọng|tập trung|bao nhiêu|ngân hàng|\bai\b|xong|đúng|được|không|đi$|có thể|hãy|xin|làm ơn/i)
const t={'chuyen-phiem':v.filter(x=>story.test(x)&&!TRIG.test(x)&&!x.endsWith('?')),
 'tien':v.filter(x=>fix(/\b(tiền|đô la|nợ|đắt|rẻ|tiết kiệm|tiêu xài|nghèo|giàu)\b/iu).test(x)&&story.test(x)&&!/\d/.test(x)&&!fix(/\b(cho .* (vay|mượn)|nợ|mượn|vay)\b/iu).test(x)),
 'gia-dinh':v.filter(x=>fix(/\b(vợ|chồng|gia đình|con trai|con gái|anh trai|em gái)\b/iu).test(x)&&story.test(x)&&!/\d|tiền|mượn|vay|nợ/i.test(x)),
 'nha-phong':v.filter(x=>fix(/\b(phòng|căn hộ|thuê nhà|hàng xóm|điện|nước)\b/iu).test(x)&&story.test(x)&&!/\d|tiền|nợ|điện thoại/i.test(x)),
 'xe':v.filter(x=>fix(/\b(xe đạp|xe máy|xe hơi|ô tô|xe buýt|lái xe|chiếc xe|xe của)\b/iu).test(x)&&!/\d|tiền|mượn|đô|\?$/i.test(x)&&story.test(x)),
 'thuoc':v.filter(x=>fix(/\b(thuốc|bác sĩ|bị ốm|đau đầu|đau bụng|cảm lạnh|sốt|bệnh viện|đau răng)\b/iu).test(x)&&!/\d|hút|thuốc lá|tiền/i.test(x)&&story.test(x)),
 'suc-khoe':v.filter(x=>fix(/\b(mệt|ngủ|cân|chạy bộ|tập thể dục|khỏe|đau|uống nước|bơi)\b/iu).test(x)&&!/\d|tiền|\?$/i.test(x)&&story.test(x)),
 'tam-trang':v.filter(x=>/^(Tôi|Hôm nay|Trời)/.test(x)&&fix(/\b(vui|buồn|mệt|cảm thấy|thích|yêu|lo|sợ|hạnh phúc|nhớ|cô đơn|tuyệt|may mắn|thất vọng|tự hào|bận|ngủ|gặp|chơi|giúp)\b/iu).test(x)&&!/\d|nhắc|tiền|mua|\?$/i.test(x)),
 'o-dau':v.filter(x=>fix(/\bở đâu\b/iu).test(x)&&!/\d/.test(x)),
 'hoc':v.filter(x=>fix(/\b(học|trường|giáo viên|tiếng Anh|bài tập|từ điển|thi|lớp)\b/iu).test(x)&&!/\d|\?$|tiền/i.test(x)&&story.test(x)),
 'an-gi':v.filter(x=>fix(/\b(ăn|nhà hàng|món|ngon|đói|cơm|bánh)\b/iu).test(x)&&!/\d|tiền|mua/i.test(x)),
 'nghe-noi':v.filter(x=>fix(/\b(nói|nghe|giọng|hát|ồn|im lặng|âm nhạc)\b/iu).test(x)&&!/\d|tiền|\?$/i.test(x)&&story.test(x)),
 'mua':v.filter(x=>fix(/\b(mưa|tuyết|gió|lạnh|nóng|nắng)\b/iu).test(x)&&!/\d|tiền|mua|\?$/i.test(x)),
 'may-tinh':v.filter(x=>fix(/\b(máy tính|điện thoại|mạng|phần mềm|trang web|máy ảnh|ti vi)\b/iu).test(x)&&!/\d|tiền|mượn/i.test(x))}
put('tatoeba',t)
// WildChat: lời người dùng thật
const turns=J('wild');const w1=turns.flat().map(clean).filter(x=>ok(x)&&x.length>=8&&x.length<=95&&/[à-ỹđ]/i.test(x)&&!NAMES.test(x)&&!/[;=<>\[\]\\#*_`]/.test(x))
const later=turns.flatMap(c=>c.slice(1)).map(clean).filter(x=>ok(x)&&x.length>=5&&x.length<=80&&/[à-ỹđ]/i.test(x)&&!NAMES.test(x)&&!/[;=<>\[\]\\#*_`]|code|python|java|hàm|sql|html|css/i.test(x))
put('wildchat',{'ngoai-pham-vi':w1.filter(x=>!fix(/nhắc|lịch|chi tiêu|tiền|giá|nợ|thời tiết|ghi chú|danh sách|tóm tắt|viết|dịch|soạn|mua|\b(?:triệu|nghìn|ngàn)\b|\d ?(k|tr|h)\b/i).test(x)&&fix(/\b(là gì|như thế nào|thế nào|tại sao|vì sao|cách|phân tích|giải thích|là ai|bao nhiêu|có phải|kể|nêu|trình bày|hãy|làm sao|bạn)\b/iu).test(x)),
 'sua-ban-viet':later.filter(x=>/^(viết lại|viết|ngắn|dài|thêm|tiếp|chi tiết|bỏ|đổi|dịch|sửa|rút gọn|làm lại|cái khác|khác|hay hơn|cho|bạn có thể (?:viết|sửa|thêm|làm)|tôi muốn)/i.test(x)&&x.length<=45&&!/từ khóa|bảng|file|link|^viết bài|^cho tôi|cho vay|poster|^khác nhau/i.test(x)),
 'soan-tin':w1.filter(x=>/^(?:hãy |bạn hãy |giúp tôi |tôi muốn |hãy giúp tôi )*(?:viết|soạn)(?!\p{L})/iu.test(x)&&!/code|chương trình|hàm|python|java|sql|web|thuật toán|c\+\+|html|đoạn mã|\/n|cho vay/i.test(x)),
 'tom-tat':w1.filter(x=>/tóm tắt|rút gọn|ý chính/i.test(x)),
 'ky-thuat':w1.filter(x=>fix(/\b(cài|máy tính|điện thoại|trang web|website|phần mềm|ứng dụng|windows|chrome|android|iphone|wifi)\b/iu).test(x))})
// SMS thật: thay chỗ che bằng giá trị giả
const fake={MONEY:'500.000d',TIME:'5 phut',DATE:'20/12',NAME:'NGUYEN VAN A',NUMBER:'0000',POINT:'50 diem',CODE:'000000'}
const sms=J('sms').map(r=>clean(r.message||'').replace(/\[(\w+)\]/g,(a,b)=>fake[b]??'...').replace(/\d{5,}/g,'000000').replace(/(chủ TK|chu TK|Nguoi nhan:?) \p{Lu}[\p{Lu}\p{Ll} .-]*/gu,'$1 NGUYEN VAN A').replace(fix(/https?:\S+|\b\S+\.(?:vn|com|net|cc|me|info|xyz|top|vip)\S*|\b[\w-]+\.[a-z]{2,}\/\S+/gi),'(link)')).filter(x=>x.length>20&&x.length<=230&&!/w88|casino|nổ hũ|no hu|\bbet|lô đề|gái|the thao|sòng|cá cược|ca cuoc|game bai|vay|zalo\.me/i.test(x)&&!/[|{}]|>>/.test(x))
put('sms',{'otp':sms.filter(x=>/otp|ma xac|mã xác/i.test(x)),'ngan-hang':sms.filter(x=>!/otp/i.test(x)&&fix(/so du|số dư|giao dich|giao dịch|chuyen khoan|tai khoan|tài khoản|\bTK\b/i).test(x)&&fix(/bank|ngan hang|ngân hàng|vcb|momo|the\b/i).test(x)),'quang-cao':sms.filter(x=>/\(QC\)|\[QC\]|uu dai|ưu đãi|khuyen mai|khuyến mại/i.test(x)&&!/otp/i.test(x))})
// VietMed: lời nói thật về bệnh và thuốc, đã được cắt đoạn
const vm=fs.readFileSync(`${RAW}/vietmed.txt`,'utf8').split('\n').map(clean).filter(x=>ok(x)&&x.length>=25&&x.length<=120&&!/<|unk/i.test(x))
put('vietmed',{'thuoc':vm.filter(x=>fix(/\b(thuốc|viên|liều|uống)\b/iu).test(x)),'suc-khoe':vm.filter(x=>fix(/\b(huyết áp|cân nặng|ngủ|đau|tập|bệnh)\b/iu).test(x)&&!/thuốc/i.test(x))})
