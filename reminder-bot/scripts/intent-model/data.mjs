// Đọc bộ câu, câu thật và các đề thi cho bộ đoán ý.
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {fold, guess} from './model.mjs'
import {groupOf} from '../phrase-corpus/styles.mjs'
import {hash, pick, random} from '../phrase-corpus/text.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const PHRASES = path.join(HERE, '../../src/test/resources/corpus/phrases')
export const OUTSIDE = 'none'

/** Nhãn của MASSIVE ứng với những ý nào của bot. Nhãn không có ở đây là việc bot không làm. */
export const REAL_INTENTS = {
    alarm_set: ['remind.add', 'remind.repeat', 'remind.before', 'remind.nag'], calendar_set: ['remind.add', 'remind.repeat', 'remind.before', 'remind.nag'],
    calendar_query: ['agenda.day', 'agenda.range', 'agenda.free'], alarm_query: ['agenda.day', 'agenda.range'],
    calendar_remove: ['remind.cancel', 'remind.clear'], alarm_remove: ['remind.cancel', 'remind.clear'], datetime_query: ['clock.now', 'clock.count'],
    weather_query: ['weather.rain', 'weather.temp'], news_query: ['news.query', 'link.digest'], qa_currency: ['price.rate'],
    lists_createoradd: ['list.add', 'list.shared'], lists_query: ['list.show', 'list.shared'], lists_remove: ['list.remove', 'list.clear', 'list.check']
}
const TOPICS = ['lich', 'tien', 'no', 'ghichu', 'cho', 'troi', 'khoe']

export function phrases() {
    const rows = []
    for (const file of fs.readdirSync(PHRASES).sort()) for (const line of fs.readFileSync(path.join(PHRASES, file), 'utf8').split('\n')) {
        if (!line || line[0] === '#') continue
        const [code, label, style, , said, facts] = line.split('|'), turns = said.split(' >> '), rng = random(hash(code)), after = facts.match(/^sau=([\w.]+)/)?.[1]
        rows.push({code, label, style, text: turns.at(-1), topic: after ? groupOf(after) : rng() < .25 ? pick(rng, TOPICS) : ''})
    }
    return rows
}
export function realTrain() {
    return fs.readFileSync(path.join(HERE, '../context-corpus/real/massive.tsv'), 'utf8').split('\n').filter(Boolean).map(l => { const [intent, text] = l.split('\t'); return {intent, text} })
}

/** Câu thật chỉ có nhãn thô: chọn ý chi tiết mà mô hình tạm thấy hợp nhất trong các ý cho phép. */
export const relabel = (model, rows) => rows.map(r => ({label: REAL_INTENTS[r.intent] ? guess(model, r.text, '').find(([l]) => REAL_INTENTS[r.intent].includes(l))[0] : OUTSIDE, text: r.text, topic: ''}))

/** Bản gõ vội của một câu: mất dấu, sót chữ, lặp chữ, dính chữ, đảo hai chữ cái. */
export function messy(text, key) {
    const rng = random(hash('gõ vội ' + key))
    let s = rng() < .7 ? fold(text) : text.toLowerCase()
    for (let slips = rng() < .45 ? 0 : 1 + Math.floor(rng() * 2); slips > 0; slips--) {
        const at = 1 + Math.floor(rng() * Math.max(1, s.length - 2)), kind = rng()
        if (kind < .3) s = s.slice(0, at) + s.slice(at + 1)
        else if (kind < .5) s = s.slice(0, at) + s[at] + s.slice(at)
        else if (kind < .75) s = s.slice(0, at) + s[at + 1] + s[at] + s.slice(at + 2)
        else s = s.replace(/ (?=\S+$)/, '')
    }
    return s
}
export {groupOf}
