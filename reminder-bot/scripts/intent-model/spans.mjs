// Bộ nhặt chi tiết: xem từng chữ trong câu thuộc việc gì, ai, lúc nào, ở đâu hay bao nhiêu. Phải giống hệt SpanTagger.java.
import fs from 'node:fs'
import path from 'node:path'
import {best, fit, fold, Hasher} from './model.mjs'
import {PARTS_OF_SPEECH} from '../phrase-corpus/slots.mjs'
import {hash, pick, random} from '../phrase-corpus/text.mjs'

export const NOTHING = 'O'
const EDGE = '_'
const NAMES = 'An Anh Ánh Bảo Bích Bình Châu Chi Chiến Công Cúc Cường Danh Diễm Diệu Dung Duy Duyên Dương Đào Đạt Điệp Đức Giang Hạnh Hằng Hân Hậu Hiền Hiếu Hiệp Hòa Hoàng Hồng Huệ Huy Huyền Hương Hưng Hường Khánh Khôi Kiên Kiều Kim Lâm Lệ Liên Linh Loan Lộc Lợi Ly Mạnh Mỹ My Nga Ngân Nghĩa Nguyên Nguyệt Nhân Nhung Như Oanh Phong Phú Phương Phượng Quang Quốc Quý Quyên Quỳnh Sang Sinh Sơn Tâm Tân Thái Thanh Thành Thắm Thịnh Thơm Thu Thùy Thủy Thư Tiến Toàn Trâm Trí Trinh Trung Trúc Tú Tùng Tuyết Uyên Vân Việt Vinh Vũ Xuân Bin Bi Tom Mai Lan Hoa'.split(' ')
const TITLES = ['', '', '', 'anh ', 'chị ', 'em ', 'cô ', 'chú ', 'bác ', 'thằng ', 'con ', 'bạn ', 'sếp ', 'ông ', 'bà ', 'dì ', 'cậu ']
const PLACES = 'An Giang|Bà Rịa|Bạc Liêu|Bắc Giang|Bắc Ninh|Bến Tre|Bình Định|Bình Phước|Bình Thuận|Cà Mau|Cao Bằng|Đắk Lắk|Điện Biên|Đồng Nai|Đồng Tháp|Gia Lai|Hà Giang|Hà Nam|Hà Tĩnh|Hải Dương|Hòa Bình|Hưng Yên|Khánh Hòa|Kiên Giang|Kon Tum|Lai Châu|Lạng Sơn|Lào Cai|Long An|Nam Định|Nghệ An|Ninh Bình|Ninh Thuận|Phú Thọ|Phú Yên|Quảng Bình|Quảng Nam|Quảng Ngãi|Quảng Ninh|Quảng Trị|Sóc Trăng|Sơn La|Tây Ninh|Thái Bình|Thái Nguyên|Tiền Giang|Trà Vinh|Tuyên Quang|Vĩnh Long|Vĩnh Phúc|Yên Bái|Tam Đảo|Côn Đảo|Mũi Né|Pleiku|Đồng Hới|Tuy Hòa|Thủ Đức|quận 7|Gò Vấp|Cầu Giấy|Lào|Campuchia|Bali'.split('|')

/** Tách chữ theo khoảng trắng, nhớ chỗ có dấu phẩy. */
export function tokens(text) {
    return text.normalize('NFC').trim().split(/\s+/).map(raw => ({word: raw.replace(/^[,.!?;:"“”()]+|[,.!?;:"“”()]+$/g, ''), stop: /[,.!?;:]$/.test(raw)})).filter(t => t.word)
}
const shape = w => fold(w).replace(/\d+/g, '#')

export function features(hasher, list, i, intent, before) {
    const at = j => list[j] ? shape(list[j].word) : EDGE, [a, b, c, d, e] = [at(i - 2), at(i - 1), at(i), at(i + 1), at(i + 2)]
    const cut = (list[i - 1]?.stop ? 'P' : '') + (list[i].stop ? 'N' : '')
    const capital = i > 0 && /^\p{Lu}/u.test(list[i].word) ? 'Y' : 'n', next = /^\p{Lu}/u.test(list[i + 1]?.word ?? '') ? 'Y' : 'n'
    return Int32Array.from(new Set(['capital ' + capital + next, 'capital-1 ' + capital + ' ' + b, 'capital before ' + capital + ' ' + before, 'capital intent ' + capital + ' ' + intent, '0 ' + c, '0w ' + list[i].word.toLowerCase(), '-1 ' + b, '-2 ' + a, '1 ' + d, '2 ' + e, '-10 ' + b + ' ' + c, '01 ' + c + ' ' + d, '-11 ' + b + ' ' + d, '-2-1 ' + a + ' ' + b, '12 ' + d + ' ' + e, 'cut ' + cut, 'cut before ' + cut + ' ' + before, 'intent ' + intent, 'intent-1 ' + intent + ' ' + b, 'intent0 ' + intent + ' ' + c, 'intent1 ' + intent + ' ' + d, 'before ' + before, 'before0 ' + before + ' ' + c, 'before-1 ' + before + ' ' + b, 'beforei ' + before + ' ' + intent].map(s => hasher.of(s))))
}

/** "\uE001họp với khách\uE000 lúc" → chữ kèm nhãn. */
export function labelled(marked) {
    const list = [], pieces = marked.split(/([\uE001-\uE006][^\uE000]*\uE000)/)
    for (const piece of pieces) {
        const label = /^[\uE001-\uE006]/.test(piece) ? PARTS_OF_SPEECH[piece.charCodeAt(0) - 0xE001] : NOTHING, inner = piece.replace(/[\uE000-\uE006]/g, '')
        if (list.length && /^[,.!?;:]/.test(inner)) list.at(-1).stop = true
        for (const t of tokens(inner)) list.push({...t, label})
    }
    return list
}

export function tag(model, text, intent) {
    const list = tokens(text)
    let before = EDGE
    for (let i = 0; i < list.length; i++) before = list[i].label = best(model, features(model.hasher, list, i, intent, before))[0]
    return list
}

/** Thay phần "việc gì" bằng cụm từ thật bất kỳ, để máy học vị trí trong câu chứ không học thuộc 60 việc mẫu. */
export function borrowed({intent, marked}, real, key) {
    const rng = random(hash('mượn ' + key))
    const phrase = () => { const w = pick(rng, real).split(' '), n = 1 + Math.floor(rng() * 4), at = Math.floor(rng() * Math.max(1, w.length - n)); return w.slice(at, at + n).join(' ') }
    const name = () => { const full = pick(rng, TITLES) + pick(rng, NAMES); return rng() < .25 ? full.toLowerCase() : full }
    const place = () => { const full = pick(rng, PLACES); return rng() < .25 ? full.toLowerCase() : full }
    const swap = {[PARTS_OF_SPEECH.indexOf('WHAT')]: phrase, [PARTS_OF_SPEECH.indexOf('WHO')]: name, [PARTS_OF_SPEECH.indexOf('WHERE')]: intent.startsWith('place.') ? phrase : place}
    return {intent, marked: marked.replace(/([\uE001-\uE006])([^\uE000]*)\uE000/g, (_, m, old) => m + (swap[m.charCodeAt(0) - 0xE001]?.() ?? old) + '\uE000')}
}

export function trainSpans(rows, options) {
    const hasher = new Hasher(options.bits), all = []
    for (const {intent, marked} of rows) {
        const list = labelled(marked)
        let before = EDGE
        for (let i = 0; i < list.length; i++) { all.push({x: features(hasher, list, i, intent, before), label: list[i].label}); before = list[i].label }
    }
    return fit(hasher, all, options)
}
export const readMarked = file => fs.readFileSync(file, 'utf8').split('\n').map(l => { const [intent, marked] = l.split('\t'); return {intent, marked} })
