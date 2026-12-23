// Lọc câu thật của người Việt trên Tatoeba thành câu "không phải việc của bot": bỏ câu bộ cũ đã dùng và câu có thể là việc của bot.
// Chạy trong thư mục reminder-bot:  node scripts/phrase-corpus/filter-outside.mjs
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {hash, plain, random, shuffle} from './text.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const OLD = path.join(HERE, '../../src/test/resources/corpus/features')
const KEEP = 2600
const OURS = /(?<!\p{L})(?:mấy giờ|giờ là|hôm nay là|thứ mấy|ngày mấy|ngày bao nhiêu|thời tiết|mưa|nắng|độ|nhắc|nhớ|quên|tiền|nợ|mượn|vay|mua|trả|chi|tiêu|giá|đô|lương|ví|ở đâu|đâu rồi|chìa khóa|để đâu|cảm ơn|cám ơn|xin chào|chào|tạm biệt|chúc|thuốc|cân nặng|ký|đúng|sai|phải rồi|vâng|ừ|được rồi|đồng ý|thôi|dừng|hủy|lịch|hẹn|họp|báo|tin tức|đánh thức|tìm|ghi|lưu|xóa|danh sách|học|viết|giúp|làm ơn|đọc|xong|mật khẩu|số điện thoại|địa chỉ|sinh nhật|xăng|xe|rảnh|bận|tóm tắt|cút|giết|chết|địt|đụ|ngu)(?!\p{L})/iu
const MIN_WORDS = 3, MAX_WORDS = 14

const used = new Set()
for (const file of fs.readdirSync(OLD)) for (const line of fs.readFileSync(path.join(OLD, file), 'utf8').split('\n')) for (const turn of (line.split('|')[5] ?? '').split('>>')) used.add(plain(turn))
const seen = new Set(), kept = []
for (const line of fs.readFileSync(path.join(HERE, '../context-corpus/real/tatoeba.tsv'), 'utf8').split('\n')) {
    const text = (line.split('\t')[1] ?? '').normalize('NFC').trim(), key = plain(text), length = key.split(' ').length
    if (!text || seen.has(key) || used.has(key) || length < MIN_WORDS || length > MAX_WORDS || /[|{}[\]>]/.test(text) || OURS.test(text)) continue
    seen.add(key)
    kept.push(text)
}
fs.writeFileSync(path.join(HERE, 'real-outside.txt'), `# Câu tiếng Việt từ tatoeba.org, giấy phép CC BY 2.0 FR, bộ cũ chưa dùng\n${shuffle(random(hash('tatoeba')), kept).slice(0, KEEP).join('\n')}\n`)
console.log(`${kept.length} câu hợp lệ, giữ ${Math.min(KEEP, kept.length)}`)
