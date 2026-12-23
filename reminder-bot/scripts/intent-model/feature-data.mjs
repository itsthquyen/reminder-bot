// Dữ liệu dạy bộ đoán việc trong từng tính năng: 60.000 dòng, bộ 33.000 đoạn cũ (phần mở) và câu của việc khác làm phản ví dụ.
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {hash, random, shuffle} from '../phrase-corpus/text.mjs'
import {phrases} from './data.mjs'

const CORPUS = path.join(path.dirname(fileURLToPath(import.meta.url)), '../../src/test/resources/corpus')
export const OTHER = 'other'
/** Việc do phần lõi của bot làm, tính năng không cần nhận. */
const CORE = new Set(['NONE', 'ASK', 'ACK', 'UNSUPPORTED', 'NOTE_OR_NONE', 'JOURNAL_OR_ASK', 'EXPENSE_ADD', 'INCOME_ADD', 'REMINDER_ADD', 'NOTE_ADD', 'NOTE_QUERY', 'DEBT_ADD', 'DEBT_PAY', 'DEBT_QUERY', 'AGENDA_QUERY', 'REPORT_TOTAL', 'EXPORT', 'EXPENSE_EDIT', 'EXPENSE_DELETE', 'EXPENSE_CATEGORY', 'EXPENSE_LABEL', 'NEWS_QUERY', 'DATE_COUNT', 'WEATHER_QUERY:03', 'QR_CREATE:13', 'QR_CREATE:25', 'SHOPPING_ADD:17', 'MEDICINE_STOCK:10', 'WALLET_BALANCE:10', 'TASK_ASSIGN', 'AI_SUGGEST', 'WEATHER_QUERY:09', 'WEATHER_QUERY:17', 'CLOCK_QUERY', 'BUDGET_SET:11'])
/** “Cất vào ghi chú luôn” khi đang viết nhật ký là việc của nhật ký, không phải bài viết. */
const OWN = new Set(['NOTE_ADD:17'])
export const labelOf = (feature, action) => OWN.has(`${action}:${feature}`) ? action : CORE.has(action) || CORE.has(`${action}:${feature}`) || /^LIST_/.test(action) ? OTHER : action
/** Ý chung trong bộ 30.000 dòng trùng với tính năng thì không được làm phản ví dụ. */
const SAME = {'01': 'remind', '02': 'slot', '03': 'weather', '04': 'calendar', '05': 'car', '06': 'focus', '07': 'budget report', '08': 'qr bank', '09': 'statement', 10: 'budget report', 11: 'unusual report', 12: 'household wallet', 13: 'rent', 14: 'bank', 15: 'med', 16: 'health', 17: 'journal', 18: 'list', 19: 'list', 20: 'place note', 21: 'card', 22: 'price', 23: 'weather', 24: 'link', 25: 'draft', 26: 'poll', 27: 'fund', 28: 'web settings', 29: 'voice', 30: 'bot'}
const FOREIGN = 1500
/** Ý trong bộ 30.000 dòng cùng nghĩa với một việc của tính năng: dùng luôn làm câu dạy. */
const SHARED = {
    '01': {'remind.nag': 'NAG_ON', 'remind.done': 'NAG_DONE', 'remind.snooze': 'NAG_SNOOZE'}, '02': {'slot.query': 'SLOT_QUERY', 'slot.skip': 'SLOT_SKIP', 'slot.add': 'SLOT_ADD'}, '03': {'weather.rule': 'WEATHER_RULE_ADD'},
    '04': {'calendar.feed': 'CALENDAR_FEED_CREATE'}, '05': {'car.km': 'VEHICLE_ODOMETER', 'car.service': 'VEHICLE_SERVICE_LOG', 'car.query': 'VEHICLE_QUERY', 'car.inspect': 'VEHICLE_PLAN_SET'}, '06': {'focus.start': 'FOCUS_START', 'focus.report': 'FOCUS_REPORT'},
    '07': {'budget.set': 'BUDGET_SET', 'budget.query': 'BUDGET_QUERY', 'report.largest': 'REPORT_LARGEST', 'report.category': 'REPORT_CATEGORY'}, '08': {'bank.save': 'BANK_PROFILE_DRAFT', 'qr.create': 'QR_CREATE'}, '09': {'statement.start': 'STATEMENT_START'},
    10: {'budget.daily': 'BUDGET_DAILY'}, 11: {'report.compare': 'REPORT_COMPARE', 'report.category': 'REPORT_CATEGORY', 'report.largest': 'REPORT_LARGEST', 'unusual.query': 'UNUSUAL_QUERY'}, 12: {'household.query': 'HOUSEHOLD_REPORT', 'wallet.balance': 'WALLET_BALANCE'},
    13: {'rent.set': 'RENT_SET', 'rent.meter': 'RENT_READING', 'rent.split': 'RENT_SPLIT', 'rent.query': 'RENT_QUERY'}, 14: {'bank.pending': 'BANK_EVENT_PENDING'}, 15: {'med.taken': 'DOSE_TAKEN', 'med.skip': 'DOSE_SKIP', 'med.query': 'MEDICINE_QUERY'},
    16: {'health.weight': 'METRIC_ADD', 'health.bp': 'METRIC_ADD', 'health.water': 'METRIC_ADD', 'health.report': 'METRIC_REPORT'}, 17: {'journal.add': 'JOURNAL_ADD', 'journal.show': 'JOURNAL_SHOW'},
    18: {'list.add': 'SHOPPING_ADD', 'list.check': 'SHOPPING_CHECK', 'list.remove': 'SHOPPING_REMOVE', 'list.show': 'SHOPPING_LIST'}, 19: {'list.add': 'SHARED_ADD', 'list.check': 'SHARED_CHECK', 'list.show': 'SHARED_LIST'},
    20: {'place.add': 'PLACE_ADD', 'place.move': 'PLACE_MOVE', 'place.query': 'PLACE_QUERY'}, 21: {'card.add': 'CARD_ADD', 'card.review': 'REVIEW_START'}, 22: {'price.rate': 'PRICE_QUERY', 'price.gold': 'PRICE_QUERY'},
    23: {'weather.rain': 'WEATHER_QUERY', 'weather.rainalert': 'RAIN_ALERT_SET'}, 24: {'link.digest': 'LINK_DIGEST'}, 25: {'draft.new': 'DRAFT_NEW', 'draft.edit': 'DRAFT_SET'}, 26: {'poll.vote': 'POLL_VOTE', 'poll.close': 'POLL_CLOSE'},
    27: {'fund.paid': 'FUND_PAID', 'fund.query': 'FUND_QUERY'}, 28: {'web.install': 'APP_HELP'}, 29: {'voice.set': 'VOICE_SET'}
}
const SHARED_EACH = 150
const lastTurn = turns => turns.split(' >> ').at(-1).replace(/^\[[^\]]+\] /, '')
const lines = folder => fs.readdirSync(path.join(CORPUS, folder)).filter(f => f.endsWith('.psv')).sort().map(f => [f.slice(0, 2), fs.readFileSync(path.join(CORPUS, folder, f), 'utf8').split('\n').filter(l => l && l[0] !== '#').map(l => l.split('|'))])

/** mã tính năng → {dạy, đo, cất riêng}, mỗi dòng {label, text}. Phần cất riêng chỉ được dùng để in tổng điểm. */
export function featureRows() {
    const out = new Map(), general = phrases()
    for (const [id, rows] of lines('feature-phrases')) out.set(id, {learn: rows.filter(c => c[1] === 'dạy').map(c => ({label: labelOf(id, c[5].split(' ')[0]), text: lastTurn(c[4])})), measure: rows.filter(c => c[1] === 'đo').map(c => ({label: labelOf(id, c[5].split(' ')[0]), text: lastTurn(c[4]), style: c[2]}))})
    for (const [id, rows] of lines('features')) {
        const set = out.get(id), seen = new Set(), row = c => ({label: labelOf(id, c[6].split(' ')[0]), text: lastTurn(c[5])})
        set.sealed = rows.filter(c => c[3] === 'cất riêng').map(row)
        for (const c of rows) if (c[3] === 'mở') { const r = row(c); if (!seen.has(r.text)) { seen.add(r.text); set.learn.push(r) } }
        for (const [intent, label] of Object.entries(SHARED[id] ?? {})) set.learn.push(...shuffle(random(hash(`cùng nghĩa ${id} ${intent}`)), general.filter(r => r.label === intent)).slice(0, SHARED_EACH).map(r => ({label, text: r.text})))
        const same = SAME[id].split(' ')
        set.learn.push(...shuffle(random(hash('phản ví dụ ' + id)), general.filter(r => !same.includes(r.label.split('.')[0]))).slice(0, FOREIGN).map(r => ({label: OTHER, text: r.text})))
    }
    return out
}
