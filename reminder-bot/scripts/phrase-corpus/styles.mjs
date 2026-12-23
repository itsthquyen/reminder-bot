// Khoác kiểu nói lên câu gốc: rào đón, nhờ vả, kể dài, giọng vùng miền, viết tắt, trộn tiếng Anh, nói bằng giọng, đảo trật tự.
import {chance, pick, plain, swap, tableOf, tidy} from './text.mjs'

/** Số câu đơn của từng kiểu nói, dồn vào những kiểu bot đang yếu. */
export const STYLES = {
    'rào đón': 3600, 'nhờ gián tiếp': 3000, 'dài, kể chuyện': 3000, 'miền Nam': 2400, 'miền Trung': 2400,
    'chuẩn': 2000, 'trộn tiếng Anh': 2000, 'nói bằng giọng': 2000, 'viết tắt': 1800, 'đảo trật tự': 1800
}
export const FOLLOW_STYLES = {'chuẩn': 26, 'rào đón': 22, 'miền Nam': 15, 'miền Trung': 12, 'viết tắt': 13, 'nói bằng giọng': 12}
export const OUTSIDE_STYLES = {'chuẩn': 45, 'rào đón': 25, 'miền Nam': 8, 'viết tắt': 12, 'nói bằng giọng': 10}

const ROLES = {
    'rào đón': ['người mới dùng bot', 'mẹ có con nhỏ', 'bạn trẻ hay quên'], 'nhờ gián tiếp': ['nhân viên văn phòng', 'cô giáo', 'người lớn tuổi'],
    'dài, kể chuyện': ['mẹ có con nhỏ', 'chủ quán ăn', 'người lớn tuổi', 'công nhân ở trọ'], 'miền Nam': ['bà nội trợ miền Tây', 'tài xế Sài Gòn'],
    'miền Trung': ['bác tài xế Huế', 'cô bán hàng Quảng Trị'], 'chuẩn': ['nhân viên văn phòng', 'chủ quán ăn'], 'trộn tiếng Anh': ['lập trình viên', 'nhân viên công ty nước ngoài'],
    'nói bằng giọng': ['người đang lái xe', 'người lớn tuổi'], 'viết tắt': ['sinh viên', 'học sinh'], 'đảo trật tự': ['công nhân ở trọ', 'bạn trẻ hay quên']
}

/** Câu báo tin thuộc các ý này ghép được với "ghi giúp mình là …". */
const RECORDED = /^(?:expense\.(?:add|many)|income|debt\.(?!query)|household\.add|place\.(?:add|move)|health\.(?!report)|med\.add|slot\.add|car\.(?!query)|rent\.(?:set|meter)|gift|fund\.paid|list\.add|bank\.save)/
/** Không nhờ vả vòng vo được: chào, ừ, thôi, chê, bỏ phiếu. */
const NO_REQUEST = /^(?:bot\.(?:hello|yes|stop|wrong)|poll\.vote|bank\.alert|pick\.nth)/
const REPORTING = ['cho mình báo là ~', 'mình muốn báo là ~', 'cập nhật giúp mình là ~', 'bạn cập nhật hộ mình là ~ nhé', 'bạn ghi nhận giúp mình là ~ được không', 'nhờ bạn đánh dấu giúp là ~', 'báo để bạn biết là ~', 'phiền bạn cập nhật là ~', 'bạn sửa lại giúp mình là ~ nhé', 'mình nhờ bạn ghi nhận là ~']

const SOUTH_OPEN = ['ê', 'nè', 'bot ơi', 'trời ơi', 'ý là', 'sẵn', 'chèn ơi', 'mèn ơi', 'bồ ơi', 'nói nghe nè', 'ủa', 'hổm rày quên hoài', 'thiệt tình']
const CENTRAL_OPEN = ['ê', 'nì', 'bot ơi', 'chừ', 'bạn ơi', 'ôi chao', 'nói thiệt', 'chết cha', 'nghe tui nói nì', 'răng mà', 'hắn là', 'ui chao']
const SOUTH_SAID = ['nghen', 'nha', 'á', 'đó nghen', 'nè', 'rồi đó', 'nghe hông', 'nha bồ', 'đó', 'hen']
const CENTRAL_SAID = ['nghe', 'hí', 'đó nghe', 'rồi đó hí', 'nờ', 'đó hí', 'nghe bạn', 'rứa đó', 'nì']
const SAID = ['nhé', 'nha', 'đấy', 'đó', 'ạ', 'đấy nhé', 'đó nha', 'bot ơi', 'bạn nhé', 'nhớ nhé']
const RECORD_TAILS = ['ghi nhé', 'ghi giúp mình', 'lưu lại nhé', 'ghi vào giúp', 'nhớ ghi nha', 'ghi hộ cái']
const TEEN_OPEN = ['ê', 'b ơi', 'bot ơi', 'alo', 'ê bot', 'hey', 'uii', 'à']
const TEEN_CLOSE = ['nha', 'nhoa', 'nhé', 'ik', 'nka', 'hen', 'pls', 'hihi', 'kk', 'huhu', 'ạ', 'nhaaa', 'đi mà', ':))']
const TEEN_ASK = ['z', 'nhỉ', 'v', 'z b', 'hả', 'ta', 'ạ', 'hic', 'nhể', 'thế']
const ENGLISH_OPEN = ['hey bot', 'hi bot', 'ok', 'btw', 'so', 'hello', 'alright', 'oh']
const ENGLISH_CLOSE = ['please', 'pls', 'nhé', 'asap', 'thanks', 'nha', 'giúp mình, thanks', 'ngay nhé, tks', 'please nha']
const FILLERS = ['à', 'ờ', 'ừm', 'ờ thì', 'à mà', 'thì', 'kiểu', 'ừ', 'à ờ', 'để xem', 'ờ ờ', 'thì là', 'ấy', 'à thì']
const VOICE_OPEN = ['alo', 'bot ơi', 'à bot ơi', 'này bot', 'ờ', 'ừm', 'à ừm', 'nghe này', 'ê bot ơi', 'alo alo', 'này']
const MOVES = /\{(?:khi|ngay|ky|tuan|gio|lap)\d?\}/
const TOPIC = /\{(?:viec|tim|vat|mon1|nhom|nguoi|monhoc|thuoc|noi|dip|tenquy|mua)\}/
/** Bộ 30 tính năng đánh số chỗ trống ({viec1}) và có thêm vài loại riêng. */
const FEATURE_TOPIC = /\{(?:viec|ten|nguoi|mon|monhoc|do|dv|xe|giay|hoc|nhom|shop|bank|thuoc|tu|bo|vang|ngte|quy|nd|trang|may|cho|noi)\d?\d?\}/
const topicOf = core => core.group ? FEATURE_TOPIC : TOPIC
const LONG = 15
/** Đuôi câu chỉ hợp khi đang nhờ làm, không hợp với câu hỏi hay câu báo tin. */
const FOR_ORDERS = /nếu|được thì|cảm ơn|lẹ|nhanh|sớm|rảnh|gấp|chờ|bận|làm được|không thì|không là|để đó/u
/** Chữ đệm chỉ chen vào sau những từ này hoặc quanh chỗ trống, không cắt đôi một từ ghép. */
const PAUSE = /^(?:mình|tôi|là|thì|có|cho|này|đó|rồi|của|với|mà|còn|bạn|cái|vào|ở|từ|để|nữa|nay|hết|giúp)$|^\{\w+\},?$/u
const ECHO = /(?:vậy|thế|dậy|rứa|nhỉ|ta|hè|hỉ|nào|coi|đó|nữa)$/u

export class Wrapper {
    constructor(read) {
        const split = lines => ({'': lines.filter(l => !/^[!?=]/.test(l)), ...Object.fromEntries([...'!?='].map(t => [t, lines.filter(l => l[0] === t).map(l => l.slice(1))]))})
        this.openers = split(read('openers.txt'))
        this.tails = read('tails.txt')
        const columns = file => read(file).map(l => l.split('|')).reduce((all, row) => all.map((c, i) => [...c, row[i]]), [[], [], [], []])
        this.closers = columns('closers.txt')
        this.asking = columns('closers-ask.txt')
        this.frames = split(read('frames.txt'))
        this.tables = Object.fromEntries(['south', 'central', 'teen', 'english'].map(n => [n, tableOf(read(n + '.txt'))]))
        this.stories = new Map()
        let group
        for (const line of read('stories.txt')) if (line[0] === '@') this.stories.set(group = line.slice(1), []); else this.stories.get(group).push({type: line[0] === '+' ? '' : line[0], text: line.slice(1)})
    }

    role(style, core, rng) { return pick(rng, ROLES[style]) }

    /** Câu gốc này có dùng được cho kiểu nói kia không. */
    fits(style, core) {
        const {part, type} = core
        if (core.intent === 'none' || part === 'nối') return true
        switch (style) {
            case 'chuẩn': return part === 'chính'
            case 'rào đón': return part === 'chính' || part === 'vong'
            case 'nhờ gián tiếp': return !(core.group && type === '=') && part === 'chính' && type && !NO_REQUEST.test(core.intent)
            case 'dài, kể chuyện': return part === 'chính' && !/^(?:bot\.(?:hello|yes)|pick)/.test(core.intent) || part === 'dai'
            case 'đảo trật tự': return part === 'dao' || part === 'chính' && (MOVES.test(core.text) || topicOf(core).test(core.text))
            case 'nói bằng giọng': return part !== 'dao' && !/https?:|\{link\}|\{tiennh/.test(core.text)
            default: return part !== 'dai'
        }
    }

    wrap(style, core, rng) {
        const made = this[STYLE_METHOD[style]](core, rng)
        return made && tidy(made)
    }

    // ── chung ─────────────────────────────────────────────────────────────────────
    close(core, rng, column = 0) {
        if (core.type === '?') return pick(rng, this.asking[column])
        if (core.type === '!') return pick(rng, this.closers[column])
        if (core.type === '=') return pick(rng, column === 1 ? SOUTH_SAID : column === 2 ? CENTRAL_SAID : chance(rng, .4) && RECORDED.test(core.intent) ? RECORD_TAILS : SAID)
        return ''
    }
    open(core, rng) { return pick(rng, core.type && chance(rng, .4) ? this.openers[core.type] : this.openers['']) }
    /** "nhắc mình … giúp mình" nghe thừa: câu đã có chữ nhờ thì thôi. */
    end(text, closer) {
        if (!closer || /\?$/.test(text) || ECHO.test(text.trim()) && /^(?:vậy|thế|dậy|rứa|nhỉ|ta|hè|hỉ|nào|coi|cái|đó|z|v)(?!\p{L})/u.test(closer)) return text
        const asked = /(?:giúp|giùm|hộ|dùm|nhé|nha|nghen|với|đi|không|chưa|ạ|rồi)$/u.test(text.trim())
        return asked && /giúp|giùm|hộ|dùm|đi|với|nhé|nha/u.test(closer) ? text : `${text} ${closer}`
    }

    tail(core, rng) { return pick(rng, core.type === '!' ? this.tails : this.tails.filter(t => !FOR_ORDERS.test(t))) }

    // ── từng kiểu ─────────────────────────────────────────────────────────────────
    standard(core, rng) { return chance(rng, .55) ? core.text : this.end(core.text, this.close(core, rng)) }

    roundabout(core, rng) {
        const own = core.part === 'vong'
        let text = core.text
        if (own && chance(rng, .45)) return chance(rng, .5) ? text : `${text}, ${this.tail(core, rng)}`
        text = `${this.open(core, rng)} ${text}`
        if (chance(rng, .2)) text = `${pick(rng, ['à', 'ờ', 'ê', 'này', 'ừm'])}, ${text}`
        const end = rng()
        return end < .4 ? `${text}, ${this.tail(core, rng)}` : end < .7 ? this.end(text, this.close(core, rng)) : text
    }

    request(core, rng) {
        const reporting = core.type === '=' && !RECORDED.test(core.intent)
        const asked = /(?<!\p{L})(?:giúp|giùm|hộ|dùm|nhé|với|đi)(?!\p{L})/u.test(core.text), self = /(?<!\p{L})(?:mình|tôi)(?!\p{L})/u.test(core.text)
        const frames = (reporting ? REPORTING : this.frames[core.type]).filter(f => {
            if (core.type !== '!') return true
            if (asked && /giúp|hộ|với|cho mình/u.test(f)) return false
            return !(self && /^(?:mình|giờ mình|cho mình)|giúp mình|hộ mình/u.test(f))
        })
        const text = pick(rng, frames).replace('~', core.text.replace(/ (?:nhé|nha|đi)$/u, ''))
        return chance(rng, .25) ? `${pick(rng, ['bot ơi', 'bạn ơi', 'này bạn', 'ê bot', 'xin lỗi'])} ${text}` : text
    }

    long(core, rng) {
        if (core.part === 'dai') return chance(rng, .4) ? core.text : `${core.text}, ${this.tail(core, rng)}`
        const story = pick(rng, this.stories.get(core.group ?? groupOf(core.intent)).filter(s => !s.type || s.type === core.type || !core.type))
        const text = `${story.text}, ${chance(rng, .35) ? pick(rng, ['nên', 'giờ', 'thôi thì', 'tiện đây', 'à']) + ' ' : ''}${core.text}`
        const full = plain(text).split(' ').length < LONG || chance(rng, .4) ? `${text}, ${this.tail(core, rng)}` : this.end(text, this.close(core, rng))
        return plain(full).split(' ').length < LONG ? null : full
    }

    regional(core, rng, table, column, openers) {
        const step = swap(core.text, table, rng, .95)
        let text = step.text, changed = step.changed
        if (chance(rng, changed > 1 ? .35 : .7)) { text = `${pick(rng, openers)} ${text}`; changed++ }
        if (chance(rng, changed > 1 ? .5 : .9)) { const closed = this.end(text, this.close(core, rng, column)); if (closed !== text) changed++; text = closed }
        return changed < 2 ? null : text
    }
    south(core, rng) { return this.regional(core, rng, this.tables.south, 1, SOUTH_OPEN) }
    central(core, rng) { return this.regional(core, rng, this.tables.central, 2, CENTRAL_OPEN) }

    teen(core, rng) {
        const step = swap(core.text, this.tables.teen, rng, .85)
        let text = step.text, changed = step.changed
        if (chance(rng, .35)) { text = `${pick(rng, TEEN_OPEN)} ${text}`; changed++ }
        if (chance(rng, .5)) { text = `${text} ${pick(rng, core.type === '?' ? TEEN_ASK : TEEN_CLOSE)}`; changed++ }
        return changed < 2 ? null : chance(rng, .6) ? text.replace(/,/g, '') : text
    }

    english(core, rng) {
        const step = swap(core.text, this.tables.english, rng, .75, 3)
        if (!step.changed) return null
        let text = step.text
        if (chance(rng, .3)) text = `${pick(rng, ENGLISH_OPEN)} ${text}`
        if (core.type !== '?' && chance(rng, .4)) text = this.end(text, pick(rng, ENGLISH_CLOSE))
        return text
    }

    voice(core, rng) {
        const tokens = core.text.split(' ')
        const places = tokens.flatMap((t, i) => i + 1 < tokens.length && (PAUSE.test(t) || tokens[i + 1].startsWith('{')) ? [i + 1] : [])
        const at = places.length && chance(rng, .85) ? pick(rng, places) : 0
        if (chance(rng, .2) && at > 0 && !/[{},]/.test(tokens[at - 1])) tokens.splice(at, 0, tokens[at - 1])
        else tokens.splice(at, 0, pick(rng, FILLERS))
        let text = tokens.join(' ')
        if (chance(rng, .55)) text = `${pick(rng, VOICE_OPEN)} ${text}`
        if (chance(rng, .4)) text = this.end(text, this.close(core, rng))
        return text
    }

    turned(core, rng) {
        let text = core.text
        if (core.part !== 'dao') {
            const first = text.match(/^(\{(?:khi|ngay|ky|tuan|gio|lap)\d?\})(?: (?:thì|là|mà))?,? (.+)$/), last = text.match(/^(.+?)(?<! (?:sang|qua|thành|tới|đến|là|bằng|lại|lên|về|từ|của|hơn|sau|trước|nợ|khoản|với))(?: (?:lúc|vào|vào lúc))? (\{(?:khi|ngay|ky|tuan|gio|lap)\d?\})$/)
            const topic = text.match(topicOf(core))
            if (first) text = `${first[2]}${chance(rng, .5) ? ',' : ''} ${first[1]}`
            else if (last) text = `${last[2]}${chance(rng, .4) ? ',' : ''} ${last[1].replace(/ (?:lúc|vào|vào lúc)$/u, '')}`
            else if (topic && core.type !== '=' && !text.startsWith(topic[0])) text = `${pick(rng, ['cái', 'vụ', 'cái vụ', 'về', 'chuyện'])} ${topic[0]} ${pick(rng, ['ấy', 'đó', 'này', 'kia'])}, ${text.replace(topic[0], pick(rng, ['đó', 'cái đó']))}`
            else return null
        }
        if (chance(rng, .25)) text = `${pick(rng, ['à', 'này', 'bot ơi', 'ê', 'ờ'])} ${text}`
        return chance(rng, .5) ? this.end(text, this.close(core, rng)) : text
    }
}

const STYLE_METHOD = {
    'rào đón': 'roundabout', 'nhờ gián tiếp': 'request', 'dài, kể chuyện': 'long', 'miền Nam': 'south', 'miền Trung': 'central',
    'chuẩn': 'standard', 'trộn tiếng Anh': 'english', 'nói bằng giọng': 'voice', 'viết tắt': 'teen', 'đảo trật tự': 'turned'
}

const GROUPS = {remind: 'lich', agenda: 'lich', clock: 'lich', debt: 'no', wallet: 'vi', qr: 'vi', bank: 'vi', statement: 'vi', household: 'vi', note: 'ghichu', place: 'ghichu', list: 'cho', weather: 'troi', news: 'troi', price: 'troi', med: 'khoe', health: 'khoe', slot: 'hoc', focus: 'hoc', card: 'hoc', journal: 'hoc', car: 'xe', rent: 'tro', team: 'nhom', poll: 'nhom', fund: 'nhom', link: 'bot', draft: 'bot', calendar: 'bot', web: 'bot', voice: 'bot', briefing: 'bot', settings: 'bot', bot: 'bot', guide: 'bot', undo: 'bot', find: 'ghichu'}
export const groupOf = intent => GROUPS[intent.split('.')[0]] ?? 'tien'
