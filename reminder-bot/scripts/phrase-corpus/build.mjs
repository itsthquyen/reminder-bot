// Ghép câu gốc tự viết (shapes/, followups.txt, outside.txt) thành 30.000 dòng, mỗi dòng một cách nói khác nhau.
// Chạy trong thư mục reminder-bot:  node scripts/phrase-corpus/build.mjs
// Chạy lại luôn ra đúng bộ cũ. Trùng khuôn câu, thiếu số lượng hay sai chỗ trống thì báo lỗi và không ghi gì.
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {Slots} from './slots.mjs'
import {capacities, share} from './quota.mjs'
import {hash, plain, random, shuffle, words} from './text.mjs'
import {FOLLOW_STYLES, OUTSIDE_STYLES, STYLES, Wrapper} from './styles.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const ROOT = path.join(HERE, '../..')
const OUT = path.join(ROOT, 'src/test/resources/corpus/phrases')
const OLD = path.join(ROOT, 'src/test/resources/corpus/features')
const REAL = path.join(HERE, '../context-corpus/real')

const SEED = 20261223
const PER_TIER = {'ngày': 350, 'vừa': 190, 'ít': 100}
const FOLLOW_UPS = 3000
const OUTSIDE_WRITTEN = 1000
const OUTSIDE_REAL = 2000
const OUTSIDE = 'none'
/** Một câu gốc đi vào tối đa tám dòng, mỗi dòng một cách nói khác. */
const MAX_PER_CORE = 8
/** Hai dòng cùng câu gốc phải khác nhau ít nhất từng này chữ, không tính tên, số, giờ. */
const MIN_DIFFERENT_WORDS = 2

const problems = []
const read = file => fs.readFileSync(path.join(HERE, file), 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith('#'))

// ── Đọc câu gốc ───────────────────────────────────────────────────────────────────
/** "xem [lịch|việc] {ngay}" → hai câu gốc. Nhánh rỗng nghĩa là chữ đó có thể bỏ. */
function expand(text) {
    const at = text.search(/\[[^\]]*\|[^\]]*\]/)
    if (at < 0) return [text.replace(/\s+/g, ' ').replace(/ ,/g, ',').trim()]
    const end = text.indexOf(']', at)
    return text.slice(at + 1, end).split('|').flatMap(option => expand(text.slice(0, at) + option + text.slice(end + 1)))
}

const TYPE = /^[!?=]/
function readShapes(intents) {
    const byIntent = new Map(intents.map(i => [i.id, []]))
    for (const file of fs.readdirSync(path.join(HERE, 'shapes')).sort()) {
        let id, part = 'chính'
        for (const line of read('shapes/' + file)) {
            if (line.startsWith('@')) { id = line.slice(1).trim(); part = 'chính'; if (!byIntent.has(id)) problems.push(`${file}: ý lạ ${id}`); continue }
            if (line.startsWith('~')) { part = line.slice(1).trim(); continue }
            const type = TYPE.test(line) ? line[0] : '', body = TYPE.test(line) ? line.slice(1) : line
            for (const text of new Set(expand(body))) byIntent.get(id).push({intent: id, part, type, text, written: `${id}:${body}`, core: `${id}:${text}`})
        }
    }
    for (const [id, list] of byIntent) if (!list.length) problems.push(`Ý ${id} chưa có câu gốc nào`)
    return byIntent
}

function readFollowUps() {
    const list = []
    let from, to
    for (const line of read('followups.txt')) {
        const head = line.match(/^@([\w.,]+) > ([\w.]+)$/)
        if (head) { from = head[1].split(','); to = head[2]; continue }
        const type = TYPE.test(line) ? line[0] : '', body = TYPE.test(line) ? line.slice(1) : line
        for (const text of new Set(expand(body))) list.push({intent: to, from, part: 'nối', type, text, written: `>${from}>${to}:${body}`, core: `>${from}>${to}:${text}`})
    }
    return list
}

function readOutside() {
    const list = []
    let kind
    for (const line of read('outside.txt')) {
        if (line.startsWith('@')) { kind = line.slice(1).trim(); continue }
        for (const text of new Set(expand(line))) list.push({intent: OUTSIDE, kind, part: 'chính', type: '', text, written: `${OUTSIDE}:${line}`, core: `${OUTSIDE}:${text}`})
    }
    return list
}

// ── Không trùng: với nhau, với bộ cũ, với câu thật dùng làm đề ─────────────────────
const symbols = s => plain(s).replace(/\d+/g, '#')
const taken = new Set(), used = new Map(), tokensOf = new Map()
const oldTexts = new Set()
for (const file of fs.existsSync(OLD) ? fs.readdirSync(OLD) : []) for (const line of fs.readFileSync(path.join(OLD, file), 'utf8').split('\n')) {
    const turns = line.split('|')[5]
    if (turns) for (const turn of turns.split('>>')) oldTexts.add(symbols(turn.replace(/^\s*\[[^\]]*\]\s*/, '')))
}
for (const line of fs.readFileSync(path.join(REAL, 'massive.tsv'), 'utf8').split('\n')) if (line) oldTexts.add(symbols(line.split('\t')[1] ?? ''))

const different = (a, b) => {
    const count = new Map()
    for (const w of a) count.set(w, (count.get(w) ?? 0) + 1)
    for (const w of b) count.set(w, (count.get(w) ?? 0) - 1)
    return [...count.values()].reduce((n, c) => n + Math.abs(c), 0)
}

/** Giữ chỗ cho một khuôn câu. Trả về false nếu khuôn đã có, hoặc quá giống dòng khác cùng câu gốc. */
function claim(core, shape, context) {
    const key = `${context} ${plain(shape)}`
    if (taken.has(key)) return false
    const siblings = tokensOf.get(core.written) ?? [], tokens = words(shape)
    if (siblings.some(other => different(other, tokens) < MIN_DIFFERENT_WORDS)) return false
    taken.add(key)
    tokensOf.set(core.written, [...siblings, tokens])
    used.set(core.core, (used.get(core.core) ?? 0) + 1)
    return true
}
function release(core, shape, context) {
    taken.delete(`${context} ${plain(shape)}`)
    tokensOf.set(core.written, tokensOf.get(core.written).slice(0, -1))
    used.set(core.core, used.get(core.core) - 1)
}

// ── Ghép ──────────────────────────────────────────────────────────────────────────
const intents = read('intents.txt').map(l => { const [id, name, mode, tier, command] = l.split('|'); return {id, name, mode, tier, command, quota: PER_TIER[tier]} })
const names = new Map(intents.map(i => [i.id, i.name]))
names.set('pick.nth', 'chọn cái thứ n').set(OUTSIDE, 'không phải việc của bot')
const slots = new Slots(read('slots.txt'), problems)
const wrapper = new Wrapper(file => read('wrap/' + file))
const shapes = readShapes(intents)

/** Lần lượt lấy câu gốc ít dùng nhất rồi khoác kiểu nói lên. Hết cách thì trả về số dòng làm được. */
function make(cores, style, want, rng, context = () => '') {
    const rows = [], fits = cores.filter(c => wrapper.fits(style, c))
    for (let round = 0, dry = 0; rows.length < want && dry < 6 && fits.length; round++) {
        const before = rows.length
        for (const core of shuffle(rng, fits).sort((a, b) => (used.get(a.core) ?? 0) - (used.get(b.core) ?? 0))) {
            if (rows.length >= want) break
            if ((used.get(core.core) ?? 0) >= MAX_PER_CORE) continue
            const shape = wrapper.wrap(style, core, rng)
            if (!shape) continue
            const from = context(core, rng)
            if (!claim(core, shape, from?.intent ?? '')) continue
            const filled = slots.fill(shape, style, core.intent, rng, from)
            if (!filled || !from && oldTexts.has(symbols(filled.text))) { release(core, shape, from?.intent ?? ''); continue }
            rows.push({intent: core.intent, style, role: wrapper.role(style, core, rng), text: filled.text, marked: filled.marked, fields: filled.fields, before: filled.before, from: from?.intent, core, shape})
        }
        dry = rows.length === before ? dry + 1 : 0
    }
    return rows
}

function singles() {
    const total = Object.fromEntries(Object.entries(STYLES))
    // Thử xem mỗi ý làm được bao nhiêu câu cho mỗi kiểu nói, rồi mới chia chỉ tiêu
    const room = capacities(intents, total, (intent, style, want) => {
        const rows = make(shapes.get(intent.id), style, want, random(hash(`thử ${intent.id} ${style}`)))
        for (const row of rows.reverse()) release(row.core, row.shape, '')
        return rows.length
    })
    const plan = share(intents, total, room, problems)
    const rows = []
    const lacking = []
    for (const intent of intents) for (const [style, want] of Object.entries(plan.get(intent.id)).sort((a, b) => room.get(intent.id)[a[0]] - room.get(intent.id)[b[0]])) {
        const made = make(shapes.get(intent.id), style, want, random(hash(`${SEED} ${intent.id} ${style}`)))
        rows.push(...made)
    }
    // Kiểu nói nào hết câu gốc thì bù bằng kiểu khác của chính ý đó
    for (const intent of intents) for (const style of ['nhờ gián tiếp', 'rào đón', 'nói bằng giọng', 'chuẩn']) {
        const missing = intent.quota - rows.filter(r => r.intent === intent.id).length
        if (missing > 0) rows.push(...make(shapes.get(intent.id), style, missing, random(hash(`${SEED} bù ${intent.id} ${style}`))))
    }
    for (const intent of intents) { const missing = intent.quota - rows.filter(r => r.intent === intent.id).length; if (missing) lacking.push(`${intent.id}: thiếu ${missing}`) }
    if (lacking.length) problems.push(`Thiếu ${24000 - rows.length} câu đơn: ${lacking.slice(0, 40).join('; ')}`)
    return rows
}

function followUps() {
    const list = readFollowUps(), rows = [], total = Object.values(FOLLOW_STYLES).reduce((a, b) => a + b)
    const context = (core, rng) => {
        const id = core.from[Math.floor(rng() * core.from.length)], options = shapes.get(id).filter(c => c.part === 'chính')
        return {intent: id, shape: options[Math.floor(rng() * options.length)].text}
    }
    for (const [style, weight] of Object.entries(FOLLOW_STYLES)) rows.push(...make(list, style, Math.round(FOLLOW_UPS * weight / total), random(hash(`${SEED} nối ${style}`)), context))
    if (rows.length < FOLLOW_UPS) rows.push(...make(list, 'chuẩn', FOLLOW_UPS - rows.length, random(hash(`${SEED} nối bù`)), context))
    if (rows.length !== FOLLOW_UPS) problems.push(`Câu nối mới được ${rows.length}/${FOLLOW_UPS}`)
    return rows
}

function outside() {
    const list = readOutside(), rows = [], total = Object.values(OUTSIDE_STYLES).reduce((a, b) => a + b)
    for (const [style, weight] of Object.entries(OUTSIDE_STYLES)) rows.push(...make(list, style, Math.round(OUTSIDE_WRITTEN * weight / total), random(hash(`${SEED} ngoài ${style}`))))
    if (rows.length !== OUTSIDE_WRITTEN) problems.push(`Câu ngoài phạm vi mới được ${rows.length}/${OUTSIDE_WRITTEN}`)
    // Câu thật của người Việt trên Tatoeba (CC BY 2.0 FR) mà bộ cũ chưa dùng. Câu trùng việc của bot đã lọc sẵn trong real-outside.txt
    const real = read('real-outside.txt').filter(text => !oldTexts.has(symbols(text)) && !taken.has(` ${plain(text)}`))
    for (const text of shuffle(random(hash(`${SEED} câu thật`)), real).slice(0, OUTSIDE_REAL)) {
        taken.add(` ${plain(text)}`)
        rows.push({intent: OUTSIDE, style: 'câu thật', role: 'người dùng Tatoeba', text, fields: {}, core: {written: `thật:${text}`, core: `thật:${text}`}, shape: text})
    }
    if (rows.length !== OUTSIDE_WRITTEN + OUTSIDE_REAL) problems.push(`Câu thật mới được ${rows.length - OUTSIDE_WRITTEN}/${OUTSIDE_REAL}`)
    return rows
}

// ── Ghi ra ────────────────────────────────────────────────────────────────────────
const parts = {'cau-don': singles(), 'cau-noi': followUps(), 'ngoai-pham-vi': outside()}
const all = Object.values(parts).flat()
const show = row => row.from ? `${row.before} >> ${row.text}` : row.text
for (const row of all) if (/[|{}[\]]/.test(show(row)) || />>.*>>/.test(show(row))) problems.push(`Còn ký hiệu lạ: ${show(row)}`)

if (process.argv.includes('--mau')) {
    const rng = random(hash(process.argv.at(-1)))
    for (const row of shuffle(rng, all.filter(r => !process.argv[3] || process.argv[3] === '--mau' || r.style === process.argv[3] || r.intent === process.argv[3])).slice(0, 60)) console.log(`${row.intent} | ${row.style} | ${show(row)} | ${Object.entries(row.fields).map(f => f.join('=')).join(', ')}`)
}
const tally = pick => Object.entries(all.reduce((t, r) => ({...t, [pick(r)]: (t[pick(r)] ?? 0) + 1}), {})).sort((a, b) => b[1] - a[1]).map(([k, n]) => `${k} ${n}`).join(' · ')
const written = new Set(all.filter(r => r.style !== 'câu thật').map(r => r.core.written)), cores = new Set(all.filter(r => r.style !== 'câu thật').map(r => r.core.core))
console.log(`${all.length} dòng, ${taken.size} khuôn câu khác nhau, từ ${written.size} câu gốc tự viết (${cores.size} khi thay từ) và ${all.filter(r => r.style === 'câu thật').length} câu thật`)
console.log(tally(r => r.style))
if (problems.length) { console.error(`\n${problems.length} lỗi:\n- ${[...new Set(problems)].slice(0, 60).join('\n- ')}`); process.exit(1) }
const marks = process.argv.indexOf('--danh-dau')
// Bản có đánh dấu chi tiết, chỉ dùng lúc dạy nên không lưu vào kho
if (marks > 0) fs.writeFileSync(process.argv[marks + 1], all.map(r => `${r.intent}\t${r.marked ?? r.text}`).join('\n'))
else if (!process.argv.includes('--mau')) {
    fs.rmSync(OUT, {recursive: true, force: true})
    fs.mkdirSync(OUT, {recursive: true})
    let number = 0
    for (const [name, rows] of Object.entries(parts)) {
        const lines = rows.map(r => [`T-${String(++number).padStart(5, '0')}`, r.intent, r.style, r.role, show(r), [...(r.from ? [['sau', r.from]] : []), ...Object.entries(r.fields)].map(f => f.join('=')).join('; ')].join('|'))
        fs.writeFileSync(path.join(OUT, `${name}.psv`), `# mã|ý|kiểu nói|vai|câu|thứ phải đọc ra\n${lines.join('\n')}\n`)
        console.log(`${name}.psv: ${rows.length} dòng`)
    }
}
