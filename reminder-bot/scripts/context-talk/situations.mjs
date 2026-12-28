// Đọc tình huống ngữ cảnh và điền giá trị giả. Dùng chung cho build.mjs và check.mjs.
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {fold, hash, plain} from '../phrase-corpus/text.mjs'
import {PARTS_OF_SPEECH} from '../phrase-corpus/slots.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url))
export const HERE_DIR = HERE

/** "[a|b] c" → "a c", "b c". */
export function expand(text) {
    const m = text.match(/\[([^\[\]]*)\]/)
    return m ? m[1].split('|').flatMap(o => expand(text.slice(0, m.index) + o + text.slice(m.index + m[0].length))) : [text.replace(/\s+/g, ' ').trim()]
}
const choices = line => line.split(' / ').flatMap(expand).filter(Boolean)
/** Mẫu câu gốc của từng cách nói: mọi biến thể “[a|b]” của một mẫu phải nằm chung một tập. */
const origins = new Map()
/** Bộ trước đã chia tập xong; bộ sau không được chuyển câu khóa sang tập dạy. */
let frozen = new Map()
/** Một mẫu nhiều lựa chọn có thể sinh hàng trăm câu; giữ ít để mẫu nào cũng được nghe như nhau. */
const PER_PATTERN = 12
const some = (raw, list) => [...new Set(list)].sort((a, b) => hash(raw + a) - hash(raw + b)).slice(0, PER_PATTERN)
const spoken = line => line.split(' / ').flatMap(raw => { const texts = some(raw, expand(raw).filter(Boolean)), kept = texts.map(t => frozen.get(shapeOf(t))).find(c => c !== undefined); return texts.map(text => {
    const key = shapeOf(text), code = frozen.get(key) ?? kept ?? hash('mẫu ' + shapeOf(raw))
    if (!origins.has(key) || !frozen.has(key) && origins.get(key) > code) origins.set(key, code)
    return text
}) })
const shapeOf = text => plain(text.replace(/\{(\w+?)\d+\}/g, '{$1}'))
/** Hỏi lại bằng đúng câu gọn này cũng là hiểu. */
const ASKED = {'remind.weekly': 'lap lai moi tuan', 'remind.daily': 'lap lai moi ngay', 'expense.again': 'lan nua', 'draft.shorter': 'ngan hon', 'draft.polite': 'lich su hon', 'draft.softer': 'nhe nhang thoi', 'journal.read': 'doc lai nhat ky', 'place.before': 'truoc de dau', 'rain.off': 'bo di', 'price.dollar': 'con do la', 'price.gold': 'con vang', 'rent.paid': 'minh dong cho chu roi', 'med.stop': 'ngung thuoc nay', 'metric.trend': 'thang nay the nao',
    'agenda.range': 'xem lich', 'agenda.ask': 'may gio ay nhi', 'report.day': 'chi tiet thu chi thang nay', 'report.compare': 'so voi thang truoc', 'report.total': 'hom nay chi bao nhieu', 'report.total#nay': 'hom nay chi bao nhieu', 'report.total#truoc': 'thang truoc chi bao nhieu',
    'budget.query': 'ngan sach', 'debt.query': 'cong no', 'list.show': 'xem danh sach di cho', 'place.query': 'xem ghi chu vua roi', 'note.ask': 'xem ghi chu vua roi', 'med.query': 'xem danh sach thuoc', 'med.taken': 'uong thuoc roi', 'focus.left': 'con bao lau', 'focus.stop': 'dung',
    'remind.done': 'xong roi', 'remind.nag': 'nhac dai cai nay', 'debt.repaid': 'tra roi', 'debt.repay': 'tra roi', 'expense.delete': 'xoa khoan', 'note.delete': 'xoa ghi chu vua roi', 'agenda.day': 'ngay kia co lich gi', 'weather.ask#ngay': 'thoi tiet ngay kia', 'bot.stop': 'thoi'}

/** Bộ 1 chỉ đọc situations, bộ 2 đọc thêm situations-2 và values-2.txt, bộ 3 đọc thêm situations-3 và values-3.txt. */
const DIRS = {1: ['situations'], 2: ['situations', 'situations-2'], 3: ['situations', 'situations-2', 'situations-3']}

export function readValues(set = 1) {
    const out = {}
    for (const line of ['values.txt', ...[2, 3].filter(n => n <= set).map(n => `values-${n}.txt`)].flatMap(f => fs.readFileSync(path.join(HERE, f), 'utf8').split(/\r?\n/))) {
        if (line[0] !== '$') continue
        const cut = line.indexOf('=')
        out[line.slice(1, cut)] = line.slice(cut + 1).split('|').map(v => { const [show, value] = v.split('~'); return {show, value} })
    }
    return out
}

/** Mỗi tình huống: mã, nhóm việc, các lượt mở đầu, và các việc có thể xảy ra ở câu cuối. */
export function readSituations(set = 1) {
    if (set > 1) { readSituations(set - 1); frozen = new Map(origins) } else { origins.clear(); frozen = new Map() }
    const all = [], problems = [], extra = []
    for (const file of DIRS[set].flatMap(d => fs.readdirSync(path.join(HERE, d)).filter(f => f.endsWith('.txt')).sort().map(f => d + '/' + f))) {
        let now, act
        fs.readFileSync(path.join(HERE, file), 'utf8').split(/\r?\n/).forEach((line, i) => {
            const at = `${file}:${i + 1}`
            if (!line.trim() || line[0] === '#') return
            if (line.startsWith('++ ')) { const [act_, where] = line.slice(3).split(' | '); extra.push(act = {tag: act_.trim(), where: where.trim().split(' '), phrases: [], at}); now = null }
            else if (line.startsWith('@@ ')) { const [id, area] = line.slice(3).split('|').map(s => s.trim()); all.push(now = {id, area, before: [], acts: []}); act = null }
            else if (line.startsWith('> ')) now.before.push(choices(line.slice(2)))
            else if (line.startsWith('<< ')) act.from = line.slice(3).trim().split(' ')
            else if (line.startsWith(':: ')) {
                const parts = line.slice(3).replace(/ \|\s*$/, ' | ').split(' | ').map(s => s.trim())
                if (parts.length < 3) problems.push(`${at}: thiếu cột`)
                now.acts.push(act = {tag: parts[0], label: parts[0], kind: parts[1], state: parts[2], reply: parts.slice(3).join(' | ').replace(/ ?\|$/, ''), phrases: []})
            } else if (act) act.phrases.push(...spoken(line)); else problems.push(`${at}: câu nằm ngoài việc`)
        })
    }
    // Câu dùng chung cho nhiều tình huống: “++ việc#thẻ | tình huống 1 tình huống 2”
    for (const e of extra) for (const id of e.where) {
        const [where, tag = e.tag] = id.split(':'), acts = all.find(s => s.id === where)?.acts.filter(a => a.tag === tag) ?? []
        if (acts.length !== 1) problems.push(`${e.at}: ${id} có ${acts.length} việc ${e.tag}`)
        for (const a of acts) a.phrases.push(...e.phrases)
    }
    // “<< tình huống” dùng lại mọi cách nói của việc cùng tên ở tình huống kia, sau khi đã gom câu dùng chung
    for (const s of all) for (const a of s.acts) for (const id of a.from ?? []) {
        const [where, tag = a.tag] = id.split(':'), found = all.find(x => x.id === where)?.acts.find(x => x.tag === tag)
        if (found) a.phrases.push(...found.phrases); else problems.push(`${s.id} ${a.tag}: không thấy ${id}`)
    }
    for (const s of all) for (const a of s.acts) { const asked = ASKED[a.label]; if (asked && a.reply) a.reply = `?${a.reply.replace(/^\?/, '')}|y ban la “${asked}`; a.label = a.label.replace(/#.*/, ''); a.phrases = [...new Set(a.phrases)] }
    const seen = new Set()
    for (const s of all) { if (seen.has(s.id)) problems.push(`trùng mã ${s.id}`); seen.add(s.id); for (const a of s.acts) if (!a.phrases.length) problems.push(`${s.id} ${a.label}: không có câu`) }
    return {all, problems}
}

/** Câu mà bộ đoán phải đứng ngoài, xem viec-khac.txt. */
export const readOthers = () => fs.readFileSync(path.join(HERE, 'viec-khac.txt'), 'utf8').split(/\r?\n/).filter(l => l && l[0] !== '#').flatMap(choices)

/** Một cách nói ở mọi tình huống đều nằm chung một tập, nếu không thì chỉ cần nhớ mặt câu. */
export const setOf = phrase => { const n = (origins.get(shapeOf(phrase)) ?? 5) % 10; return n === 0 ? 'khóa' : n === 1 ? 'đo' : 'dạy' }

/** Chi tiết phải nhặt ra khỏi câu cuối. */
const KIND = {ngay: 'WHEN', gio: 'WHEN', truoc: 'AMOUNT', hoan: 'AMOUNT', phut: 'AMOUNT', tien: 'MONEY', lon: 'MONEY', noi: 'WHERE', thanh: 'WHERE', nguoi: 'WHO'}
const CLOSE = '\uE000', mark = kind => String.fromCharCode(0xE001 + PARTS_OF_SPEECH.indexOf(kind))
/** Chữ viết sẵn trong câu mà cũng là chi tiết: ngày,. */
const DAY_WORDS = /(?<!\p{L})(?:hôm nay|hôm qua|hôm kia|ngày kia|tháng trước|tuần trước|tháng này|tuần này|tuần sau|cuối tuần)(?!\p{L})/gu
const markWords = text => text.replace(DAY_WORDS, w => mark('WHEN') + w + CLOSE)
const money = v => Number(v).toLocaleString('de-DE')
const escape = s => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
/** Điền {ten1}, {ten1#} (máy so), {ten1~} (không dấu), {ten1.} (số tiền có dấu chấm). Các ô cùng loại luôn khác nhau. */
export function filler(values, rng) {
    const chosen = new Map()
    const get = (name, index) => {
        const key = name + index
        if (!chosen.has(key)) {
            const like = [...chosen].filter(([k]) => k.replace(/\d+$/, '') === name || name === 'lon' && /^tien/.test(k)).map(([, v]) => v.value)
            const free = values[name].filter(v => !like.includes(v.value) && !(name === 'gio' && index > 1 && /^(?:\d|1[01])h(?:30)?$/.test(v.show)))
            chosen.set(key, free[Math.floor(rng() * free.length)])
        }
        return chosen.get(key)
    }
    const put = (text, regex = false, marks = false) => (marks ? markWords(text) : text).replace(/\{([a-z]+)(\d+)([#~.]?)\}/g, (_, name, index, mode) => {
        // {hieu12}, {cong12}: lon1 bớt đi hay cộng thêm tien2
        if (name === 'hieu' || name === 'cong') { const n = Number(get('lon', index[0]).value) + (name === 'cong' ? 1 : -1) * Number(get('tien', index[1]).value); return mode === '#' ? String(n) : escape(money(n)) }
        if (name === 'tong') return escape(money([...index].reduce((n, i) => n + Number(get('tien', i).value), 0)))
        const v = get(name, index)
        const s = mode === '#' && regex && /^\d\d:\d\d$/.test(v.value) ? null : mode === '#' ? v.value : mode === '~' ? fold(v.show).toLowerCase() : mode === '.' && regex ? null : mode === '.' ? money(v.value) : v.show
        // Bot nhắc lại giờ theo kiểu máy trong câu trả lời, hoặc theo chữ người dùng trong nút để bấm
        if (s === null) return `(?:${escape(mode === '.' ? money(v.value) : v.value)}|${escape(fold(v.show).toLowerCase())}(?!\\d))`
        if (mode === '' && !regex && marks) return mark(KIND[name] ?? 'WHAT') + s + CLOSE
        return regex ? escape(s) : s
    })
    return put
}
