// Điền tên, số tiền, ngày giờ vào chỗ trống, theo đúng cách viết của từng kiểu nói.
import {chance, pick, spell, tidy} from './text.mjs'

const NAME = /\{(\w+?)(\d?)\}/g
const MONEY = {t: [5, 25, 5], s: [25, 150, 5], m: [150, 1500, 50], l: [1500, 20000, 500], d: [50, 5000, 50], rent: [1500, 6000, 100], fund: [50, 500, 50], gift: [100, 2000, 100], plan: [500, 10000, 500]}
const MONEY_OF_GROUP = {debt: 'd', wallet: 'd', qr: 'd', household: 's', rent: 'rent', fund: 'fund', gift: 'gift', budget: 'plan'}
const VOICE = 'nói bằng giọng', SHORT = 'viết tắt', ENGLISH = 'trộn tiếng Anh', SOUTH = 'miền Nam', CENTRAL = 'miền Trung'

const DAYS = [['hôm nay', 4], ['mai', 5], ['ngày mai', 4], ['ngày kia', 1], ['sáng mai', 3], ['chiều nay', 3], ['tối nay', 3], ['chiều mai', 2], ['tối mai', 2], ['trưa nay', 1], ['thứ 2', 1], ['thứ 3', 1], ['thứ 4', 1], ['thứ 5', 1], ['thứ 6', 2], ['thứ 7', 2], ['chủ nhật', 2], ['cuối tuần', 2], ['thứ 7 này', 1], ['chiều thứ 6', 1], ['sáng chủ nhật', 1], ['thứ 2 tuần sau', 1], ['ngày 20/3', 1], ['ngày 15', 1]]
const DAY_PICKS = DAYS.flatMap(([d, n]) => Array(n).fill(d))
const PARTS = {sáng: [5, 10], trưa: [11, 13], chiều: [13, 17], tối: [18, 22]}

// Cách nói ngày giờ của từng vùng, từng kiểu gõ
const DIALECT = {
    [SOUTH]: [['hôm nay', 'bữa nay'], ['ngày kia', 'mốt'], ['ngày mai', 'mai'], ['hôm qua', 'bữa qua'], ['hôm kia', 'bữa kia'], ['mỗi ngày', 'ngày nào cũng'], ['tháng rồi', 'tháng rồi']],
    [CENTRAL]: [['hôm nay', 'bữa ni'], ['ngày kia', 'bữa tê'], ['tuần này', 'tuần ni'], ['tháng này', 'tháng ni'], ['năm nay', 'năm ni'], ['sáng nay', 'sáng ni'], ['trưa nay', 'trưa ni'], ['chiều nay', 'chiều ni'], ['tối nay', 'tối ni'], ['thứ 7 này', 'thứ 7 ni'], ['cuối tuần này', 'cuối tuần ni'], ['quý này', 'quý ni'], ['hôm qua', 'bữa qua']],
    [SHORT]: [['hôm nay', 'hnay'], ['ngày mai', 'mai'], ['hôm qua', 'hqua'], ['chủ nhật', 'cn'], ['thứ ', 't'], ['tháng này', 'thg này'], ['tháng trước', 'thg trc'], ['tuần trước', 'tuần trc'], ['cuối tuần', 'cuối tuần']],
    [ENGLISH]: [['hôm nay', 'today'], ['ngày mai', 'tomorrow'], ['cuối tuần', 'weekend'], ['tuần sau', 'next week'], ['tháng này', 'this month'], ['tuần này', 'this week']]
}
const DIALECT_CHANCE = {[SOUTH]: .7, [CENTRAL]: .85, [SHORT]: .8, [ENGLISH]: .4}

/** Chi tiết phải nhặt ra khỏi câu, đánh dấu bằng ký tự riêng để dạy bộ nhặt chi tiết. */
export const PARTS_OF_SPEECH = ['WHAT', 'WHO', 'WHEN', 'WHERE', 'MONEY', 'AMOUNT']
const KIND = {nguoi: 'WHO', khi: 'WHEN', ngay: 'WHEN', ky: 'WHEN', tuan: 'WHEN', gio: 'WHEN', lap: 'WHEN', ngaythang: 'WHEN', ngaycu: 'WHEN', buoi: 'WHEN', hocthu: 'WHEN', buoithuoc: 'WHEN', cho: 'WHERE', noi: 'WHERE', nuoc: 'WHERE', tien: 'MONEY', tiennh: 'MONEY', giadien: 'MONEY', gianuoc: 'MONEY',
    truoc: 'AMOUNT', phut: 'AMOUNT', kg: 'AMOUNT', ha: 'AMOUNT', km: 'AMOUNT', coc: 'AMOUNT', lieu: 'AMOUNT', stk: 'AMOUNT', sodien: 'AMOUNT', sonuoc: 'AMOUNT', sotinh: 'AMOUNT', nhietdo: 'AMOUNT', ca: 'AMOUNT'}
const FIRST_MARK = 0xE001, CLOSE = '\uE000'
const mark = name => String.fromCharCode(FIRST_MARK + PARTS_OF_SPEECH.indexOf(KIND[name] ?? 'WHAT'))
/** Đánh dấu theo loại, cho bộ câu của 30 tính năng. */
export const marked = (kind, text) => text && String.fromCharCode(FIRST_MARK + PARTS_OF_SPEECH.indexOf(kind)) + text + CLOSE
export const unmark = s => s.replace(/[\uE000-\uE00F]/g, '')

export class Slots {
    constructor(lines, problems) {
        this.problems = problems
        this.lists = new Map(lines.map(l => {
            const at = l.indexOf('=')
            return [l.slice(1, at), l.slice(at + 1).split('|').map(v => { const [show, value, range] = v.split('~'); return {show, value: value ?? show, range} })]
        }))
    }

    /** Điền một khuôn câu. {@code from} là câu trước của câu nối, dùng chung kiểu nói thường. */
    fill(shape, style, intent, rng, from) {
        const chosen = new Map(), fields = {}
        const put = (text, voice, keep) => text.replace(NAME, (_, name, index) => {
            const key = name + index
            if (!chosen.has(key)) chosen.set(key, this.choose(name, index, voice, intent, rng, chosen))
            const value = chosen.get(key)
            if (keep) fields[key] = value.value
            return value.show && mark(name) + value.show + CLOSE
        })
        const before = from ? tidy(put(from.shape, 'chuẩn', false)) : undefined
        chosen.clear()
        let text = tidy(put(shape, style, true))
        if (style === VOICE) text = spoken(text)
        return {text: tidy(unmark(text)), marked: text, fields, before: before && unmark(before)}
    }

    choose(name, index, style, intent, rng, chosen) {
        if (name === 'tien') return money(this.range(index, intent, chosen, rng), style, rng)
        if (name === 'gio') return clock(style, rng)
        if (name === 'khi') return moment(style, rng)
        if (name === 'ngay') return said(pick(rng, DAY_PICKS), style, rng)
        if (name === 'mon' && !index) {
            const items = []
            const count = 1 + Math.floor(rng() * 3)
            while (items.length < count) { const v = pick(rng, this.lists.get('mon1')).show; if (!items.includes(v)) items.push(v) }
            return {show: items.join(pick(rng, [', ', ' và ', ' với ', ', '])), value: items.join(', ')}
        }
        const list = this.lists.get(name === 'mon' ? 'mon1' : name)
        if (!list) { this.problems.push(`Không có danh sách {${name}}`); return {show: '', value: ''} }
        const others = [...chosen].filter(([k]) => k.replace(/\d$/, '') === name).map(([, v]) => v.value)
        const free = list.filter(v => !others.includes(v.value))
        const value = pick(rng, free.length ? free : list)
        const timed = ['ky', 'tuan', 'lap', 'ngaycu', 'buoi'].includes(name)
        return {...(timed ? said(value.show, style, rng) : value), range: value.range}
    }

    range(index, intent, chosen, rng) {
        const near = chosen.get('mua' + index) ?? chosen.get('thu' + index)
        if (near?.range) return MONEY[near.range]
        return MONEY[MONEY_OF_GROUP[intent.split('.')[0]] ?? pick(rng, ['s', 's', 'm'])]
    }
}

// ── Tiền ──────────────────────────────────────────────────────────────────────────
function money([low, high, step], style, rng) {
    const thousand = low + Math.floor(rng() * ((high - low) / step + 1)) * step
    return {show: style === VOICE || chance(rng, .03) ? spellMoney(thousand, rng) : style === SHORT || chance(rng, .5) ? shortMoney(thousand) : longMoney(thousand, rng), value: String(thousand * 1000)}
}
function shortMoney(k) {
    if (k < 1000) return `${k}k`
    const rest = k % 1000
    return `${Math.floor(k / 1000)}tr${rest ? rest % 100 ? String(rest).padStart(3, '0') : rest / 100 : ''}`
}
function longMoney(k, rng) {
    const dotted = (k * 1000).toLocaleString('de-DE')
    if (k < 1000) return pick(rng, [`${k} nghìn`, `${k} ngàn`, `${dotted}đ`, dotted, `${k}K`])
    const million = String(k / 1000).replace('.', ',')
    return pick(rng, [`${million} triệu`, `${dotted}đ`, dotted, `${million}tr`])
}
function spellMoney(k, rng) {
    const unit = pick(rng, ['nghìn', 'ngàn'])
    if (k < 1000) return `${spell(k)} ${unit}`
    const rest = k % 1000, whole = `${spell(Math.floor(k / 1000))} triệu`
    return !rest ? whole : rest === 500 && chance(rng, .5) ? `${whole} rưỡi` : `${whole} ${spell(rest)} ${unit}`
}

// ── Ngày giờ ──────────────────────────────────────────────────────────────────────
function said(show, style, rng) {
    if (!DIALECT[style] || !chance(rng, DIALECT_CHANCE[style])) return {show, value: show}
    const rule = DIALECT[style].find(([from]) => show.includes(from))
    return {show: rule ? show.replace(rule[0], rule[1]) : show, value: show}
}
function clockIn(part, style, rng) {
    const [low, high] = PARTS[part], hour = low + Math.floor(rng() * (high - low + 1)), minute = pick(rng, [0, 0, 0, 0, 30, 30, 15, 45])
    const h = hour > 12 ? hour - 12 : hour
    const show = style === VOICE ? `${spell(h)} giờ${minute === 30 ? ' rưỡi' : minute ? ' ' + spell(minute) : ''}`
        : minute === 30 ? pick(rng, [`${h}h30`, `${h} giờ rưỡi`, `${h} rưỡi`]) : minute ? `${h}h${minute}` : pick(rng, [`${h}h`, `${h} giờ`, `${h}h`])
    return {show, value: `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`}
}
function clock(style, rng) {
    const part = pick(rng, Object.keys(PARTS)), at = clockIn(part, style, rng)
    return {show: `${at.show} ${part}`, value: at.value}
}
function moment(style, rng) {
    if (chance(rng, .1)) {
        const [n, unit] = pick(rng, [[10, 'phút'], [15, 'phút'], [30, 'phút'], [2, 'tiếng'], [1, 'tiếng'], [20, 'phút']])
        return {show: `${style === VOICE ? spell(n) : n} ${unit} nữa`, value: `+${n} ${unit}`}
    }
    const part = pick(rng, Object.keys(PARTS)), day = pick(rng, ['nay', 'mai', 'mai', 'mai', 'thứ 5', 'thứ 7', 'chủ nhật', 'thứ 2 tuần sau', 'ngày 20/3', 'thứ 6'])
    const when = said(`${part} ${day}`, style, rng).show, at = clockIn(part, style, rng), value = `${day} ${at.value}`
    if (chance(rng, .12)) return {show: when, value: `${part} ${day}`}
    return {show: pick(rng, [`${at.show} ${when}`, `${when} lúc ${at.show}`, `${when} ${at.show}`, `${at.show} ${when}`]), value}
}

/** Tin nhắn thoại chép ra chữ: không dấu câu, số đọc thành chữ. */
function spoken(text) {
    return tidy(text.toLowerCase().replace(/(?<![\w./:])(\d{1,3})(?![\w./:%])/g, (_, n) => spell(Number(n))).replace(/[,.!?;:](?=\s|$)/g, ''))
}
