// Tạo đoạn hội thoại ngữ cảnh. Chạy trong thư mục reminder-bot:
//   node scripts/context-talk/build.mjs [số đoạn, mặc định 20000]           bộ 1, dialogues.psv
//   node scripts/context-talk/build.mjs 50000 --bo2                         bộ 2, dialogues-2.psv, không trùng bộ 1
//   node scripts/context-talk/build.mjs 100000 --bo3                        bộ 3, dialogues-3.psv, không trùng bộ 1 và 2
import fs from 'node:fs'
import path from 'node:path'
import {hash, pick, plain, random, shuffle} from '../phrase-corpus/text.mjs'
import {FOLLOW_STYLES, Wrapper} from '../phrase-corpus/styles.mjs'
import {filler, HERE_DIR, readSituations, readValues, setOf} from './situations.mjs'

const OUT = path.join(HERE_DIR, '../../src/test/resources/corpus/context-talk')
const SET = process.argv.includes('--bo3') ? 3 : process.argv.includes('--bo2') ? 2 : 1, args = process.argv.slice(2).filter(a => !a.startsWith('--'))
const WANT = Number(args[0] ?? 20000), MARKS = args[1], FILE = path.join(OUT, SET > 1 ? `dialogues-${SET}.psv` : 'dialogues.psv')
const ASKING = /^(?:report|agenda|budget\.query|debt\.query|place\.query|weather\.ask|note\.ask|med\.query|list\.show|focus\.left)/
const {all, problems} = readSituations(SET), values = readValues(SET)
const wrapper = new Wrapper(file => fs.readFileSync(path.join(HERE_DIR, '../phrase-corpus/wrap', file), 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith('#')))
const styles = Object.entries(FOLLOW_STYLES).flatMap(([s, n]) => Array(n).fill(s))

/** Mỗi câu gốc trong mỗi tình huống là một ô; chia đều số đoạn cho các ô. */
const cells = all.flatMap(s => s.acts.flatMap(act => act.phrases.map(phrase => ({s, act, phrase, set: setOf(phrase), made: 0}))))
/** Câu gốc mà mỗi hoàn cảnh phải làm một việc khác: được dùng nhiều gấp ba. */
const meanings = cells.reduce((m, c) => m.set(plain(c.phrase), (m.get(plain(c.phrase)) ?? new Set()).add(c.act.label)), new Map())
const contrast = new Set([...meanings].filter(([, v]) => v.size > 1).map(([k]) => k))
const rows = [], marked = [], taken = new Set()
if (SET > 1) {
    const first = ['dialogues.psv', 'dialogues-2.psv'].slice(0, SET - 1).flatMap(f => fs.readFileSync(path.join(OUT, f), 'utf8').split('\n')).filter(l => l && l[0] !== '#').map(l => l.split('|'))
    first.forEach(c => taken.add(plain(c[6])))
    // Cặp tình huống và câu đã có ở bộ trước thì chỉ góp một lượt
    const old = new Set(readSituations(SET - 1).all.flatMap(s => s.acts.flatMap(a => a.phrases.map(p => `${s.id} ${a.label} ${p}`))))
    for (const c of cells) c.old = old.has(`${c.s.id} ${c.act.label} ${c.phrase}`)
}
for (let round = 0, dry = 0; rows.length < WANT && dry < 6; round++) {
    const before = rows.length
    for (const cell of shuffle(random(hash('vòng ' + round)), round % 3 ? cells.filter(c => !c.old && contrast.has(plain(c.phrase))) : cells.filter(c => !c.old || round === 3))) {
        if (rows.length >= WANT) break
        const {s, act, phrase} = cell, rng = random(hash(`${s.id} ${act.label} ${phrase} ${round}`)), put = filler(values, rng)
        const turns = s.before.map(options => put(pick(rng, options)))
        const core = {text: phrase, type: ASKING.test(act.label) ? '?' : '', part: 'nối', intent: act.label}
        // Vòng đầu giữ nguyên câu gốc, các vòng sau khoác kiểu nói
        const style = round === 0 ? 'chuẩn' : pick(rng, styles)
        const said = round === 0 ? phrase : wrapper.wrap(style, core, rng)
        if (!said) continue
        const talk = [...turns, put(said)].join(' >> '), key = plain(talk)
        if (taken.has(key)) continue
        taken.add(key)
        cell.made++
        marked.push([cell.set, s.id, act.label, put(said, false, true)])
        rows.push([cell.set, s.id, act.label, act.kind, style, talk, put(act.state), put(act.reply, true)])
    }
    dry = rows.length === before ? dry + 1 : 0
}
for (const r of rows) if (/[{}]|undefined/.test(r.slice(0, 7).join(''))) problems.push('Còn ký hiệu lạ: ' + r.join('|'))
if (problems.length) { console.error([...new Set(problems)].slice(0, 30).join('\n')); process.exit(1) }

const cores = new Set(cells.map(c => plain(c.phrase)))
console.log(`${rows.length} đoạn · ${all.length} tình huống · ${cells.length} cặp tình huống và câu · ${cores.size} câu gốc · ${rows.filter(r => r[0] === 'dạy').length} dạy, ${rows.filter(r => r[0] === 'đo').length} đo, ${rows.filter(r => r[0] === 'khóa').length} khóa`)
console.log(`${contrast.size} câu gốc phải làm việc khác nhau tùy ngữ cảnh, chiếm ${cells.filter(c => contrast.has(plain(c.phrase))).reduce((n, c) => n + c.made, 0)} đoạn`)
if (MARKS) { fs.writeFileSync(MARKS, marked.map(r => r.join('\t')).join('\n')); process.exit(0) }
fs.mkdirSync(OUT, {recursive: true})
fs.writeFileSync(FILE, '# Tạo bằng scripts/context-talk/build.mjs, đừng sửa tay\n# mã|tập|tình huống|việc|kiểu ngữ cảnh|kiểu nói|các lượt (~ tới giờ, + phút trôi qua)|dữ liệu sau câu cuối|chữ phải có trong câu trả lời\n' + rows.map((r, i) => [`${'CDE'[SET - 1]}-${String(i + 1).padStart(5, '0')}`, ...r].join('|')).join('\n') + '\n')
