// Ghép tình huống tự soạn (frames/) với câu thật có giấy phép mở (real/) thành bộ hội thoại cho 30 tính năng.
// Chạy trong thư mục reminder-bot:  node scripts/context-corpus/build.mjs
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const OUT = path.join(HERE, '../../src/test/resources/corpus/features')
const TARGET_PER_FEATURE = 1100
const MIN_PER_FEATURE = 1000
const MAX_REAL_DIRECT = 250
const INTERRUPTED = 200
const HELD_OUT_PERCENT = 20

// ── Ngẫu nhiên có hạt giống: chạy lại luôn ra đúng bộ cũ ──────────────────────────
const hash = s => { let h = 2166136261; for (const c of s) { h ^= c.codePointAt(0); h = Math.imul(h, 16777619) } return h >>> 0 }
const random = seed => () => { seed |= 0; seed = seed + 0x6D2B79F5 | 0; let t = Math.imul(seed ^ seed >>> 15, 1 | seed); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296 }
const pick = (rng, list) => list[Math.floor(rng() * list.length)]
const shuffle = (rng, list) => { const a = [...list]; for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(rng() * (i + 1)); [a[i], a[j]] = [a[j], a[i]] } return a }

// ── Đọc tình huống ────────────────────────────────────────────────────────────────
const SLOT = /\{([a-z]+\d?)(\d)(#?)\}/g
const slotsOf = text => new Set([...text.matchAll(SLOT)].map(m => m[1] + m[2]))
const problems = []

function readFrames() {
    const shared = {}, features = []
    let feature, group
    for (const file of fs.readdirSync(path.join(HERE, 'frames')).sort()) {
        for (const line of fs.readFileSync(path.join(HERE, 'frames', file), 'utf8').split(/\r?\n/)) {
            const head = line.match(/^#(\d\d) ([a-z0-9-]+) \| (.+)$/)
            if (head) { features.push(feature = {id: head[1], slug: head[2], title: head[3], slots: {}, groups: []}); continue }
            if (line.startsWith('$')) {
                const [name, values] = [line.slice(1, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]
                ;(feature ? feature.slots : shared)[name] = values.split('|').map(v => { const [show, value] = v.split('~'); return {show, value: value ?? show} })
            } else if (line.startsWith('## ')) feature.groups.push(group = {name: line.slice(3), openers: [], frames: []})
            else if (line.startsWith('@ ')) group.openers.push(line.slice(2))
            else if (line.startsWith('- ')) {
                const at = line.lastIndexOf(' => ')
                if (at < 0) { problems.push(`${feature.id}: thiếu đáp án: ${line}`); continue }
                group.frames.push({text: line.slice(2, at), expect: line.slice(at + 4)})
            }
        }
    }
    for (const f of features) f.slots = {...shared, ...f.slots}
    return features
}

function fill(feature, rng, ...texts) {
    const chosen = {}
    for (const text of texts) for (const m of text.matchAll(SLOT)) {
        const values = feature.slots[m[1]]
        if (!values) { problems.push(`${feature.id}: không có danh sách {${m[1]}}`); return null }
        const key = m[1] + m[2]
        if (chosen[key]) continue
        const used = Object.entries(chosen).filter(([k]) => k.slice(0, -1) === m[1]).map(([, v]) => v.show)
        const free = values.filter(v => !used.includes(v.show))
        if (!free.length) { problems.push(`${feature.id}: {${m[1]}} không đủ giá trị khác nhau`); return null }
        chosen[key] = pick(rng, free)
    }
    return texts.map(t => t.replace(SLOT, (_, name, i, raw) => raw ? chosen[name + i].value : chosen[name + i].show))
}

// ── Kiểu gõ đời thường ────────────────────────────────────────────────────────────
const fold = s => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D')
const SHORT = [['không', 'ko'], ['được', 'dc'], ['mình', 'mk'], ['bao nhiêu', 'bn'], ['rồi', 'r'], ['với', 'vs'], ['hôm nay', 'hnay'], ['những', 'nhg'], ['cho', 'cho'], ['tháng', 'thg'], ['gì', 'j'], ['người', 'ng']]
const TAIL = ['nhé', 'nha', 'nghen', 'nhá', 'nhe']
const ORDER_TAIL = ['giùm cái', 'giúp mình', 'nghe bot']
const ORDER = /^(?:thêm|đổi|tạo|gửi|cho|xóa|bỏ|tắt|bật|đọc|ghi|lưu|nhắc|sửa|dời|dừng|chốt|mời|xuất)(?!\p{L})/u
const ASKING = /QUERY|REPORT|HELP|STATUS|LIST|SHOW|STOCK|COMPARE|BALANCE|EXPLAIN|^NONE|^ASK/
const HEAD = ['ê', 'ờ', 'à', 'bot ơi', 'này', 'ừm']
const word = w => new RegExp(`(?<![\\p{L}\\d])${w}(?![\\p{L}\\d])`, 'gu')
/** Chỉ đổi cách gõ, không đổi ý. Sự kiện (~), tệp ([gửi file]) và đường dẫn giữ nguyên. */
function style(turn, rng, asking) {
    if (/^~|\[gửi file|https?:|file:|=/.test(turn)) return [turn, 'chuẩn']
    const r = rng(), tag = turn.match(/^(\[[^\]]+\] )?(.*)$/)
    const [lead, body] = [tag[1] ?? '', tag[2]]
    if (r < .5) return [turn, 'chuẩn']
    if (r < .68) return [lead + fold(body), 'không dấu']
    if (r < .82) { let s = body; for (const [a, b] of SHORT) s = s.replace(word(a), b); return [lead + s, s === body ? 'chuẩn' : 'viết tắt'] }
    if (r < .93 && !asking && !/(?:nhé|nha|đi|ạ|không|gì|chưa|nào|sao|rồi|thôi|nhỉ|vậy|\?|\d)$/u.test(body)) return [`${lead}${body} ${pick(rng, ORDER.test(body) ? [...TAIL, ...ORDER_TAIL] : TAIL)}`, 'thêm từ đệm']
    if (r < .97 && !/^(?:à|ờ|ê|ừ|ok)/u.test(body)) return [`${lead}${pick(rng, HEAD)} ${body}`, 'thêm từ đệm']
    return [turn, 'chuẩn']
}

// ── Câu thật ──────────────────────────────────────────────────────────────────────
/** real/<nguồn>.tsv: chủ đề <tab> câu. Xem giấy phép trong NGUON.md. */
const real = {}
for (const file of fs.readdirSync(path.join(HERE, 'real')).filter(f => f.endsWith('.tsv'))) {
    const source = file.replace('.tsv', '')
    for (const line of fs.readFileSync(path.join(HERE, 'real', file), 'utf8').split(/\r?\n/)) {
        const [topic, text] = line.split('\t')
        if (text) (real[`${source}:${topic}`] ??= []).push(text)
    }
}
const intents = JSON.parse(fs.readFileSync(path.join(HERE, 'real', 'mapping.json'), 'utf8'))

function realDirect(feature, rng, taken) {
    const wanted = (intents[feature.id] ?? []).map(({pool, expect, share = 1, part = 0, group}) => {
        const list = (real[pool] ?? []).filter(t => hash(t) % share === part)
        if (!list.length) problems.push(`${feature.id}: nguồn ${pool} trống`)
        return {pool, expect, group, list: shuffle(rng, list)}
    })
    const rows = []
    for (let i = 0; rows.length < MAX_REAL_DIRECT && wanted.some(w => w.list.length > i); i++) for (const w of wanted) {
        const text = w.list[i]
        if (!text || rows.length >= MAX_REAL_DIRECT || taken.has(text)) continue
        taken.add(text)
        const home = feature.groups[w.group ?? 0], filled = fill(feature, rng, pick(rng, home.openers))
        if (!filled) continue
        const inGroup = home.openers[0].startsWith('[nhóm]') ? `[${pick(rng, feature.slots.ten).show}] ` : ''
        const expect = w.expect.replace('$TEXT', text)
        rows.push({group: home.name, source: w.pool, held: hash(text) % 100 < HELD_OUT_PERCENT, style: 'câu thật', turns: `${filled[0]} >> ${inGroup}${text}`, expect})
    }
    return rows
}

// ── Ghép ──────────────────────────────────────────────────────────────────────────
function build(feature) {
    const rng = random(hash(feature.slug)), seen = new Set(), taken = new Set(), rows = realDirect(feature, rng, taken)
    const frames = feature.groups.flatMap(g => g.frames.map((f, i) => {
        const need = [...slotsOf(f.expect)].filter(s => !slotsOf(f.text).has(s))
        const openers = g.openers.filter(o => need.every(s => slotsOf(o).has(s)))
        if (!openers.length) problems.push(`${feature.id}: đáp án dùng ${need} nhưng không câu mở đầu nào có: ${f.text}`)
        return {...f, group: g.name, openers, held: false, key: g.name + f.text, made: 0}
    })).filter(f => f.openers.length)
    // Cất riêng theo CẢ tình huống, để câu cất đi không phải là bản chép của câu mở
    ;[...frames].sort((a, b) => hash(a.key) - hash(b.key)).slice(0, Math.round(frames.length * HELD_OUT_PERCENT / 100)).forEach(f => f.held = true)
    const chat = shuffle(rng, real['tatoeba:chuyen-phiem']).concat(shuffle(rng, real['wildchat:ngoai-pham-vi']))
    const add = (frame, interruption) => {
        for (let attempt = 0; attempt < 25; attempt++) {
            // Bot vừa hỏi thì câu kế tiếp là câu trả lời, không chen chuyện khác vào được
            const openers = interruption ? frame.openers.filter(o => !o.split(' >> ').at(-1).startsWith('~')) : frame.openers
            if (!openers.length) return false
            const filled = fill(feature, rng, openers[(frame.made + attempt) % openers.length], frame.text, frame.expect)
            if (!filled) return false
            const [opener, follow, expect] = filled
            const plain = [opener, interruption, follow].filter(Boolean).join(' >> ')
            if (seen.has(plain)) continue
            seen.add(plain)
            const turns = follow.split(' >> '), styles = turns.map(t => style(t, rng, ASKING.test(expect)))
            const inGroup = opener.startsWith('[nhóm]') && interruption ? `[${pick(rng, feature.slots.ten).show}] ` : ''
            rows.push({group: frame.group, source: interruption ? 'tự soạn + ' + interruption.source : 'tự soạn', held: frame.held,
                style: styles.find(s => s[1] !== 'chuẩn')?.[1] ?? 'chuẩn',
                turns: [opener, interruption && inGroup + interruption.text, ...styles.map(s => s[0])].filter(Boolean).join(' >> '), expect})
            frame.made++
            return true
        }
        return false
    }
    // Chen ngang: đang nói việc này thì buông một câu không liên quan, rồi nói tiếp
    let interrupted = 0
    for (let i = 0; interrupted < INTERRUPTED && i < 3000; i++) {
        const fromChat = i % 4 === 3 ? 'wildchat:ngoai-pham-vi' : 'tatoeba:chuyen-phiem', pool = real[fromChat]
        const frame = frames[i % frames.length]
        if (/^\[|^~/.test(frame.text)) continue
        if (add(frame, {text: pool[(hash(feature.slug) + i * 37) % pool.length], source: fromChat.split(':')[0], toString() { return this.text }})) interrupted++
    }
    let live = [...frames]
    while (rows.length < TARGET_PER_FEATURE && live.length) live = live.filter(f => rows.length >= TARGET_PER_FEATURE || add(f))
    return {rows, frames}
}

// ── Kiểm tra và ghi ───────────────────────────────────────────────────────────────
fs.mkdirSync(OUT, {recursive: true})
const report = []
let grand = 0
for (const feature of readFrames()) {
    const {rows, frames} = build(feature)
    const texts = new Map()
    rows.forEach((r, i) => {
        const where = `${feature.id}-${String(i + 1).padStart(4, '0')}`
        if (/\{|\}|undefined|\|/.test(r.turns + r.expect)) problems.push(`${where}: còn chỗ trống hoặc dấu | : ${r.turns}`)
        if (/(?<!\d)0\d{9}(?!\d)|[\w.]+@[a-z]+\.[a-z]{2,}/i.test(r.turns)) problems.push(`${where}: giống số điện thoại hoặc email: ${r.turns}`)
        if (texts.has(r.turns) && texts.get(r.turns) !== r.expect) problems.push(`${where}: một đoạn hai đáp án: ${r.turns}`)
        texts.set(r.turns, r.expect)
    })
    if (texts.size < MIN_PER_FEATURE) problems.push(`${feature.id} ${feature.title}: mới có ${texts.size} đoạn khác nhau`)
    const unique = [...new Map(rows.map(r => [r.turns, r])).values()]
    const body = unique.map((r, i) => [`${feature.id}-${String(i + 1).padStart(4, '0')}`, r.group, r.source, r.held ? 'cất riêng' : 'mở', r.style, r.turns, r.expect].join('|'))
    fs.writeFileSync(path.join(OUT, `${feature.id}-${feature.slug}.psv`),
        `# ${feature.id} · ${feature.title}. Tạo bằng scripts/context-corpus/build.mjs, đừng sửa tay. Nguồn và giấy phép: NGUON.md\n# mã|nhóm|nguồn|tập|kiểu gõ|các lượt ngăn bằng >> (~ là bot hoặc hệ thống báo)|việc phải làm sau lượt cuối\n${body.join('\n')}\n`)
    const count = test => unique.filter(test).length
    report.push({id: feature.id, title: feature.title, total: unique.length, frames: frames.length, openers: feature.groups.reduce((n, g) => n + g.openers.length, 0),
        written: count(r => r.source === 'tự soạn'), interrupted: count(r => r.source.startsWith('tự soạn +')), real: count(r => !r.source.startsWith('tự soạn')),
        held: count(r => r.held), three: count(r => r.turns.split(' >> ').length >= 3), none: count(r => /^(?:NONE|ASK|ACK)/.test(r.expect)),
        most: Math.max(...frames.map(f => f.made))})
    grand += unique.length
}
fs.writeFileSync(path.join(OUT, 'THONG-KE.json'), JSON.stringify(report, null, 1))
console.log('Tổng', grand, 'đoạn,', report.reduce((n, r) => n + r.frames, 0), 'tình huống tự soạn')
if (problems.length) { console.log('LỖI', problems.length); console.log([...new Set(problems)].slice(0, 60).join('\n')); process.exitCode = 1 }
