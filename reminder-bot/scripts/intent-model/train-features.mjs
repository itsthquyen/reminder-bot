// Dạy 30 bộ đoán nhỏ, mỗi tính năng một bộ, và gom các câu chuẩn để đổi câu đoán được thành câu tính năng chắc chắn hiểu.
import {execFileSync} from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {heldFrames, readFrames} from '../context-corpus/frames.mjs'
import {kindOf} from '../feature-talk/slot-kinds.mjs'
import {messy} from './data.mjs'
import {featureRows, labelOf, OTHER} from './feature-data.mjs'
import {fit, guess, Hasher} from './model.mjs'
import {block, shrink, write, zip} from './pack.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url)), ROOT = path.join(HERE, '../..')
const MODEL = path.join(ROOT, 'src/main/resources/model/feature-actions.bin.gz'), TEMPLATES = path.join(ROOT, 'src/main/resources/model/feature-commands.tsv'), PARITY = path.join(ROOT, 'src/test/resources/model/feature-parity.tsv')
const OPTIONS = {bits: 13, epochs: 5}
const MESSY_WEIGHT = .5, OTHER_WEIGHT = .15, HEAVIEST = 6
const PARITY_EACH = 10
/** Mã trong kế hoạch 17 → tên trong FeatureKind.java. */
export const KINDS = {'01': 'nag', '02': 'timetable', '03': 'weather-rule', '04': 'calendar-feed', '05': 'vehicle', '06': 'pomodoro', '07': 'money-report', '08': 'transfer-qr', '09': 'bank-statement', 10: 'daily-allowance', 11: 'unusual-spending', 12: 'household', 13: 'rent', 14: 'bank-feed', 15: 'medicine', 16: 'health-metric', 17: 'journal', 18: 'shopping', 19: 'shared-list', 20: 'keeping-place', 21: 'flashcard', 22: 'market-price', 23: 'rain-alert', 24: 'link-digest', 25: 'message-draft', 26: 'team-poll', 27: 'team-fund', 28: 'web-app', 29: 'voice-reply', 30: 'ai-help'}

/** Việc ít câu thì mỗi câu nặng hơn; câu của việc khác nhẹ đi để không lấn át. */
function weights(rows) {
    const count = {}
    for (const r of rows) count[r.label] = (count[r.label] ?? 0) + 1
    const mean = rows.length / Object.keys(count).length
    return label => Math.min(HEAVIEST, Math.sqrt(mean / count[label])) * (label === OTHER ? OTHER_WEIGHT : 1)
}

/** Câu trả lời cho lượt ngay trước, tách riêng ra thì vô nghĩa. */
const REPLY = /^(?:à|ừ|ờ|nhầm|đúng|chắc|ok|không|đồng ý|ngày kia|còn thiếu)(?!\p{L})/u
/** "cứ {phut1} phút nhắc lại" → "cứ {AMOUNT} phút nhắc lại". Đoạn nhiều lượt thì lấy lượt cuối; bỏ câu trong nhóm. */
function templates() {
    const lines = []
    for (const f of readFrames()) {
        const held = heldFrames(f), seen = new Set()
        for (const g of f.groups) for (const x of g.frames) {
            const action = labelOf(f.id, x.expect.split(' ')[0])
            const parts = x.text.split(' >> '), last = parts.at(-1)
            if (held.has(g.name + x.text) || action === OTHER || /^[~[]/.test(last) || parts.length > 1 && REPLY.test(last)) continue
            const used = {}, text = last.replace(/\{([a-z]+\d?)\d#?\}/g, (_, name) => { const kind = kindOf(name, f.id); used[kind] = (used[kind] ?? 0) + 1; return `{${kind}${used[kind] > 1 ? used[kind] : ''}}` })
            if (!seen.has(action + text) && /\p{L}{2,}/u.test(text.replace(/\{\w+\}/g, ''))) { seen.add(action + text); lines.push([KINDS[f.id], action, text].join('\t')) }
        }
    }
    return lines
}

/** Câu có đánh dấu chi tiết, để dạy thêm cho bộ nhặt chi tiết. */
export function featureLines() {
    const file = path.join(os.tmpdir(), 'feature-marks.tsv')
    execFileSync(process.execPath, [path.join(HERE, '../feature-talk/build.mjs'), '--danh-dau', file])
    const rows = fs.readFileSync(file, 'utf8').split('\n').map(l => l.split('\t')).filter(c => c[2] === 'dạy' && /[\uE001-\uE006]/.test(c[3])).map(c => ({intent: `${KINDS[c[0]]}.${c[1]}`, marked: c[3]}))
    fs.rmSync(file)
    return rows
}

export function trainFeatures(exam) {
    const hasher = new Hasher(OPTIONS.bits), blocks = [], parity = []
    for (const [id, set] of featureRows()) {
        const weight = weights(set.learn), key = Buffer.from(KINDS[id], 'utf8'), head = Buffer.alloc(4)
        const model = shrink({...fit(hasher, set.learn.flatMap((r, i) => [{x: hasher.features(r.text), label: r.label, weight: weight(r.label)}, {x: hasher.features(messy(r.text, id + i)), label: r.label, weight: MESSY_WEIGHT * weight(r.label)}]), OPTIONS), hasher})
        head.writeInt32BE(key.length)
        blocks.push(head, key, block(model))
        for (let i = 0; i < PARITY_EACH; i++) { const {text} = set.measure[i * 7 % set.measure.length], [[label, sure]] = guess(model, text, ''); parity.push([KINDS[id], text, label, sure.toFixed(4)].join('|')) }
        exam?.(id, model, set)
    }
    const count = Buffer.alloc(4)
    count.writeInt32BE(Object.keys(KINDS).length)
    write(MODEL, zip(Buffer.concat([count, ...blocks])))
    write(TEMPLATES, templates().join('\n') + '\n')
    write(PARITY, '# tính năng|câu|việc chắc nhất|độ chắc\n' + parity.join('\n') + '\n')
    console.log(`30 bộ đoán tính năng, ${(fs.statSync(MODEL).size / 1e6).toFixed(1)} MB, ${templates().length} câu chuẩn`)
}
