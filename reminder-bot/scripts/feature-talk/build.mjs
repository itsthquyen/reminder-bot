// 60.000 dòng cho 30 tính năng: mỗi tính năng 2.000 cách nói khác nhau, có câu mở đầu làm ngữ cảnh.
// Chạy trong thư mục reminder-bot:  node scripts/feature-talk/build.mjs
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {heldFrames, readFrames} from '../context-corpus/frames.mjs'
import {expand, readShapes} from './shapes.mjs'
import {fold, hash, pick, plain, random, shuffle, spell, tidy, words} from '../phrase-corpus/text.mjs'
import {STYLES, Wrapper} from '../phrase-corpus/styles.mjs'
import {marked, unmark} from '../phrase-corpus/slots.mjs'
import {kindOf} from './slot-kinds.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const OUT = path.join(HERE, '../../src/test/resources/corpus/feature-phrases')
const PER_FEATURE = 2000
const MAX_PER_CORE = 20
const MIN_DIFFERENT_WORDS = 2
/** Một phần mười câu gốc không dùng để dạy, chỉ để đo. */
const MEASURED_ONE_IN = 10
const VOICE = 'nói bằng giọng'
const STORIES = {'01': 'lich', '02': 'hoc', '03': 'troi', '04': 'lich', '05': 'xe', '06': 'hoc', '07': 'tien', '08': 'vi', '09': 'vi', 10: 'tien', 11: 'tien', 12: 'vi', 13: 'tro', 14: 'vi', 15: 'khoe', 16: 'khoe', 17: 'hoc', 18: 'cho', 19: 'cho', 20: 'ghichu', 21: 'hoc', 22: 'troi', 23: 'troi', 24: 'bot', 25: 'bot', 26: 'nhom', 27: 'nhom', 28: 'bot', 29: 'bot', 30: 'tien'}
const ASKING = /QUERY|REPORT(?!_SET|_OFF|_SKIP)|HELP|STATUS|LIST$|EXPLAIN|HISTORY|RESULT|COMPARE|BALANCE|CHECK$|WHAT_IF|DAILY|SUGGEST|AVERAGE|LARGEST|CHART|STOCK$|COST/
const ORDER = /^(?:thêm|đổi|tạo|gửi|cho|xóa|bỏ|tắt|bật|đọc|ghi|lưu|nhắc|sửa|dời|dừng|chốt|mời|xuất|hủy|chuyển|đặt|tính|xem|chia|mở|đóng|báo|hoãn|để|giao|theo dõi|viết|làm|lấy|gỡ|ngưng|khóa|in|tải|cài|vẽ|liệt kê|thôi|đừng|khỏi)(?!\p{L})/u
const SLOT = /\{([a-z]+\d?)(\d)(#?)\}/g
/** "[Lan] " đứng đầu câu trong nhóm, và các lượt trước lượt cuối: giữ nguyên, chỉ khoác kiểu nói lên lượt cuối. */
const LEAD = /^((?:.* >> )?(?:\[[^\]|]+\] )?)(.*)$/

const problems = []
const wrapper = new Wrapper(file => fs.readFileSync(path.join(HERE, '../phrase-corpus/wrap', file), 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith('#')))
const typeOf = (action, text) => ORDER.test(text) ? '!' : ASKING.test(action) ? '?' : '='

function coresOf(feature, written) {
    const held = heldFrames(feature), sealed = new Set(), cores = []
    const add = (group, action, raw, expect, old) => {
        for (const full of new Set(expand(raw))) {
            const [, lead, text] = full.match(LEAD), key = `${group.name} ${raw}`
            if (!/^[~[]/.test(text)) cores.push({intent: `f${feature.id}.${action}`, action, expect, group: STORIES[feature.id], home: group, part: 'chính', type: typeOf(action, text), lead, text, old, written: key, core: `${group.name} ${full}`, measured: !old && hash(key) % MEASURED_ONE_IN === 0})
        }
    }
    for (const g of feature.groups) for (const f of g.frames) held.has(g.name + f.text) ? sealed.add(fold(plain(f.text.match(LEAD)[2]))) : add(g, f.expect.split(' ')[0], f.text, f.expect, true)
    for (const w of written) feature.groups[w.group] ? add(feature.groups[w.group], w.action, w.text, w.action, false) : problems.push(`${feature.id}: không có nhóm @${w.group}`)
    // Trùng với phần đề cất riêng thì bỏ, không in ra là câu nào
    return cores.filter(c => !sealed.has(fold(plain(c.text))))
}

const spoken = s => tidy(s.toLowerCase().replace(/(?<![\w./:])(\d{1,3})(?![\w./:%])/g, (_, n) => spell(Number(n))).replace(/[,.!?;](?=\s|$)/g, ''))
function fill(feature, core, body, style, rng) {
    const chosen = {}
    const put = text => text.replace(SLOT, (_, name, index, raw) => {
        const values = feature.slots[name], key = name + index
        if (!values) { problems.push(`${feature.id}: không có {${name}${index}} trong "${core.text}"`); return '' }
        if (!chosen[key]) {
            const used = Object.entries(chosen).filter(([k]) => k.slice(0, -1) === name).map(([, v]) => v.show), free = values.filter(v => !used.includes(v.show))
            chosen[key] = pick(rng, free.length ? free : values)
        }
        return raw ? chosen[key].value : marked(kindOf(name, feature.id), chosen[key].show)
    })
    const opener = put(pick(rng, core.home.openers)), lead = put(core.lead), last = style === VOICE ? spoken(put(body)) : put(body)
    return {turns: unmark(`${opener} >> ${lead}${last}`), marks: last, expect: unmark(put(core.expect))}
}

const different = (a, b) => { const n = new Map(); for (const w of a) n.set(w, (n.get(w) ?? 0) + 1); for (const w of b) n.set(w, (n.get(w) ?? 0) - 1); return [...n.values()].reduce((x, c) => x + Math.abs(c), 0) }

function build(feature, written) {
    const cores = coresOf(feature, written), taken = new Set(cores.filter(c => c.old).map(c => plain(c.lead + c.text))), used = new Map(), siblings = new Map(), rows = []
    const make = (style, want) => {
        const rng = random(hash(`tính năng ${feature.id} ${style} ${rows.length}`)), fits = cores.filter(c => wrapper.fits(style, c))
        for (let dry = 0, made = 0; made < want && dry < 8 && fits.length;) {
            const before = made
            for (const core of shuffle(rng, fits).sort((a, b) => (used.get(a.core) ?? 0) - (used.get(b.core) ?? 0))) {
                if (made >= want) break
                if ((used.get(core.core) ?? 0) >= MAX_PER_CORE) continue
                const body = wrapper.wrap(style, core, rng)
                if (!body) continue
                const key = plain(core.lead + body), own = siblings.get(core.written) ?? [], tokens = words(body)
                if (taken.has(key) || own.some(o => different(o, tokens) < MIN_DIFFERENT_WORDS)) continue
                const {turns, marks, expect} = fill(feature, core, body, style, rng)
                taken.add(key)
                siblings.set(core.written, [...own, tokens])
                used.set(core.core, (used.get(core.core) ?? 0) + 1)
                rows.push({feature: feature.id, action: core.action, set: core.measured ? 'đo' : 'dạy', style, role: wrapper.role(style, core, rng), turns, marks, expect, written: `${feature.id}${core.written}`, old: core.old})
                made++
            }
            dry = made === before ? dry + 1 : 0
        }
    }
    const all = Object.values(STYLES).reduce((a, b) => a + b)
    // Kiểu khó ghép làm trước, khi câu gốc còn nhiều lượt
    for (const style of ['đảo trật tự', 'trộn tiếng Anh', 'nhờ gián tiếp', 'viết tắt', 'miền Trung', 'miền Nam', 'dài, kể chuyện', VOICE, 'chuẩn', 'rào đón']) make(style, Math.round(PER_FEATURE * STYLES[style] / all))
    for (const style of ['rào đón', 'dài, kể chuyện', VOICE, 'miền Nam', 'miền Trung', 'viết tắt', 'chuẩn']) if (rows.length < PER_FEATURE) make(style, Math.min(PER_FEATURE - rows.length, 150))
    for (const style of ['dài, kể chuyện', 'rào đón', VOICE]) if (rows.length < PER_FEATURE) make(style, PER_FEATURE - rows.length)
    if (rows.length < PER_FEATURE) problems.push(`${feature.id} ${feature.title}: ${rows.length}/${PER_FEATURE} dòng, ${cores.length} câu gốc sau khi thay từ`)
    return rows.slice(0, PER_FEATURE)
}

const written = readShapes(path.join(HERE, 'shapes'), problems), all = []
const files = readFrames().map(feature => { const rows = build(feature, written.get(feature.id) ?? []); all.push(...rows); return {feature, rows} })
for (const r of all) if (/[|{}]|undefined/.test(r.turns + r.expect)) problems.push(`Còn ký hiệu lạ: ${r.turns}`)
const count = pickKey => Object.entries(all.reduce((t, r) => { t[pickKey(r)] = (t[pickKey(r)] ?? 0) + 1; return t }, {})).sort((a, b) => b[1] - a[1]).map(([k, n]) => `${k} ${n}`).join(' · ')
console.log(`${all.length} dòng từ ${new Set(all.filter(r => !r.old).map(r => r.written)).size} câu gốc mới và ${new Set(all.filter(r => r.old).map(r => r.written)).size} câu gốc cũ nói lại · để đo ${all.filter(r => r.set === 'đo').length}`)
console.log(count(r => r.style))
if (process.argv[2] === '--mau') for (const r of shuffle(random(hash(process.argv[3] ?? '1')), all).slice(0, 60)) console.log(`${r.feature} ${r.action} · ${r.style} · ${r.turns}`)
if (problems.length) { console.error(`${problems.length} lỗi:\n- ${[...new Set(problems)].slice(0, 50).join('\n- ')}`); process.exit(1) }
// Bản có đánh dấu chi tiết, chỉ dùng lúc dạy nên không lưu vào kho
if (process.argv[2] === '--danh-dau') fs.writeFileSync(process.argv[3], all.map(r => [r.feature, r.action, r.set, r.marks, r.turns].join('\t')).join('\n'))
else if (process.argv[2] !== '--mau') {
    fs.rmSync(OUT, {recursive: true, force: true})
    fs.mkdirSync(OUT, {recursive: true})
    let n = 0
    for (const {feature, rows} of files) fs.writeFileSync(path.join(OUT, `${feature.id}-${feature.slug}.psv`), `# ${feature.id} · ${feature.title}. Tạo bằng scripts/feature-talk/build.mjs, đừng sửa tay\n# mã|tập|kiểu nói|vai|các lượt ngăn bằng >> (~ là bot hoặc hệ thống báo)|việc phải làm sau lượt cuối\n${rows.map(r => [`K-${String(++n).padStart(5, '0')}`, r.set, r.style, r.role, r.turns, r.expect].join('|')).join('\n')}\n`)
}
