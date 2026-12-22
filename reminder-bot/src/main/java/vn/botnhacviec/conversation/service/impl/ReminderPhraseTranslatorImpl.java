package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ReminderPhraseTranslatorImpl implements ReminderPhraseTranslator {

    private static final Pattern SHIFT = Pattern.compile("^(?:(.*?) ?)??\\b(doi|lui|day|hoan|don|nhich|keo|tang)?(?: (?:no|cai do|lich do|gio))?(?: (?:lai|len|xuong|ra|them))*(?: (som|tre|muon))?(?: (?:lai|len|hon|them))* (nua|mot|\\d{1,3}) ?(tieng|gio|h|phut|p|ph)(?: (ruoi))?(?: nua| di)*$");
    private static final Pattern MOVE = Pattern.compile("^(?:(.*?) )??(doi|chuyen|lui|hoan|day|cho|sua|don)\\b(?: (?:lich|gio|lai))?(.*?) (sang|qua|thanh|toi|den|lai|ve|vao) (.+)$");
    private static final Pattern BEFORE = Pattern.compile("^(?:nho )?(?:nhac|bao)(?: (?:minh|toi|tui))? (?:truoc|som hon|som)(?: truoc)? (nua|mot|\\d{1,3}) ?(tieng|gio|phut|p|ngay)$");
    private static final Pattern RENAME = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: (?:lich|cai) (?:do|nay))? (?:thanh|sang|la) (.+)$");
    // ------------------------------------------------------------------ đặt lịch

    private static final Pattern WAKE = Pattern.compile("^(.*?)\\b(?:danh thuc|goi|keu)(?: (?:minh|toi|tui|t|em|anh))? (day)?\\b ?(.*)$");

    private final ReminderService reminders;
    private final TimeProvider time;
    private final ItemEditService edits;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ReminderDraftService plans;
    private final VietnameseTimeParser parser;
    private final ConversationMemoryService conversationMemoryService;

    public ReminderPhraseTranslatorImpl(
            ReminderService reminders,
            TimeProvider time,
            ItemEditService edits, ShownItemMemoryService shownItemMemoryService,
            ReminderDraftService plans,
            VietnameseTimeParser parser,
            ConversationMemoryService conversationMemoryService) {
        this.reminders = reminders;
        this.time = time;
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
        this.plans = plans;
        this.parser = parser;
        this.conversationMemoryService = conversationMemoryService;
    }

    private sealed interface Target {}

    private record Found(Reminder item) implements Target {}

    private record Ask(String text) implements Target {}

    /** Lịch mà người dùng đang nói tới, null nếu câu này không nói về lịch nào của họ. */
    private Target target(AppUser user, RecentItem recent, String part, boolean mentionsReminder) {
        var items = reminders.upcoming(user.getId());
        var ordinal = Pattern.compile("\\b(?:cai|so|lich|muc)(?: so| thu)? (dau tien|dau|cuoi|\\d{1,2}|nhat|hai|ba)\\b").matcher(part == null ? "" : part);
        if (ordinal.find() && !items.isEmpty()) {
            int i = switch (ordinal.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "cuoi" -> items.size(); default -> Integer.parseInt(ordinal.group(1)); };
            return i >= 1 && i <= items.size() ? new Found(items.get(i - 1)) : new Ask("Không có lịch số " + i + ". Xem lại bằng /list. Chưa đổi gì.");
        }
        String key = EverydayText.noun(part);
        if (!key.isEmpty()) {
            var hits = items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (hits.size() == 1) return new Found(hits.getFirst());
            if (hits.size() > 1) return new Ask("Có " + hits.size() + " lịch giống “" + key + "”:\n" + list(hits, user) + "\nBạn nói rõ thêm nhé, hoặc dùng số trong /list. Chưa đổi gì.");
            return null;
        }
        if (recent.reminder() != null && ("R".equals(recent.last()) || mentionsReminder)) {
            var hit = items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst();
            if (hit.isPresent()) return new Found(hit.get());
        }
        if (!mentionsReminder || items.isEmpty()) return null;
        return items.size() == 1 ? new Found(items.getFirst()) : new Ask("Bạn muốn đổi lịch nào?\n" + list(items, user) + "\nVí dụ “dời cái số 1 sang 9h”. Chưa đổi gì.");
    }

    private String list(List<Reminder> items, AppUser user) {
        var today = time.nowIn(user.zone()).toLocalDate();
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return String.join("\n", items.stream().limit(8).map(r -> (all.indexOf(r.getId()) + 1) + ". " + VnFormat.when(EverydayText.at(r, user), today) + " — " + r.getContent()).toList());
    }

    @Override
    public PhraseStep changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content) {
        var now = time.nowIn(user.zone());
        if (at != null && !at.isAfter(now)) return PhraseStep.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
        var updated = reminders.change(user, r.getId(), at, rule, setRule, before, content);
        if (updated.isEmpty()) return PhraseStep.say("Lịch này không còn chờ nhắc. Xem lại bằng /list.");
        var x = updated.get();
        shownItemMemoryService.reminder(account, x.getId());
        conversationMemoryService.touchedReminder(account, x.getId());
        return PhraseStep.say("✏️ Đã sửa lịch " + x.getContent() + "\n⏰ " + VnFormat.when(EverydayText.at(x, user), now.toLocalDate())
                + (x.recurrenceRule() == null ? "" : "\n🔁 Lặp lại " + x.recurrenceRule().describe())
                + (x.getRemindBeforeMinutes() == null ? "" : "\n🔔 Nhắc trước " + VnFormat.duration(x.getRemindBeforeMinutes()))
                + plans.conflict(user, EverydayText.at(x, user), x.getId()));
    }

    private static int minutes(String amount, String unit) {
        if (amount.startsWith("nua")) return unit != null && unit.startsWith("ngay") ? 720 : 30;
        int n = amount.equals("mot") ? 1 : Integer.parseInt(amount.replaceAll("\\D", ""));
        return unit.startsWith("p") ? n : unit.startsWith("ngay") ? n * 1440 : n * 60;
    }

    @Override
    public PhraseStep reminderEdits(UserContext ctx, long account, String s, String f, LocalDateTime now, boolean question) {
        if (question || f.matches(".*\\b(?:ban tin|tom tat|yen lang|ngan sach|han muc|vi|ghi chu)\\b.*|.*\\b(?:duoc khong|co nen|hay khong)$")) return null;
        AppUser user = ctx.user();
        var recent = conversationMemoryService.recent(account);
        boolean mentions = f.matches(".*\\b(?:lich|nhac|bao thuc|hen)\\b.*");
        if (recent.reminder() == null && !mentions && !f.matches(".*\\b(?:doi|chuyen|lui|hoan|day|huy|xoa)\\b.*")) return null;

        // Đổi nội dung
        var m = RENAME.matcher(f);
        if (m.matches() && "R".equals(recent.last()) && target(user, recent, "", true) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, null, s.substring(m.start(1)));
        // Nhắc trước
        m = BEFORE.matcher(f);
        if (m.matches() && target(user, recent, "", "R".equals(recent.last())) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, minutes(m.group(1), m.group(2)), null);
        // Lặp lại
        m = Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)? (?:hang|moi) (ngay|tuan|thang)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var at = EverydayText.at(hit.item(), user);
            var rule = switch (m.group(1)) {
                case "ngay" -> Recurrence.daily(at.toLocalTime());
                case "tuan" -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                default -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
            };
            return changed(user, account, hit.item(), at, rule, true, null, null);
        }
        m = Pattern.compile("^(?:chi nhac|nhac) (?:vao )?((?:tu )?(?:thu|t[2-7]|chu nhat|cn|ngay trong tuan|cac ngay).*?)(?: thoi)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse("nhắc " + s.substring(m.start(1), m.end(1)) + " hàng tuần", now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "lặp lại từ thứ 2 tới thứ 6"
        m = Pattern.compile("^(?:cho no |cho |lich do |cai do )?lap(?: lai)?(?: vao)? ((?:tu )?(?:thu|t[2-7]|chu nhat|cn|cac ngay|ngay thuong|ngay lam viec|cuoi tuan)\\b.*?)(?: (?:hang|moi) tuan)?$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse("nhắc " + s.substring(m.start(1), m.end(1)) + " hàng tuần", now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY && parsed.content().isBlank()) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "riêng thứ 6 thì 6 giờ": tách thứ đó ra giờ khác, các thứ còn lại giữ nguyên
        m = Pattern.compile("^(?:rieng|con|chi rieng) (?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))(?: (?:hang tuan|moi tuan))?(?: thi)?(?: (?:la|doi (?:thanh|sang|qua)|nhac|luc|vao))* (.+)$").matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()) {
            var rule = hit.item().recurrenceRule();
            var day = DayOfWeek.of(m.group(3) != null ? 7 : EverydayText.weekday(m.group(1) != null ? m.group(1) : m.group(2)));
            String when = TimeWords.normalize(s.substring(m.start(4)), now.toLocalDate());
            var parsed = parser.parse("nhắc " + when, now.toLocalDate().atStartOfDay());
            if (EverydayText.CLOCKISH.matcher(when).find() && parsed.ok() && parsed.recurrence() == null && parsed.content().isBlank()) {
                var clock = EverydayText.PERIODISH.matcher(when).find() ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), when, rule.time());
                return split(ctx, hit.item(), day, clock);
            }
        }
        // Bỏ một lần của lịch lặp
        if (f.matches("(?:mai|ngay mai|hom nay|bua nay|lan toi|lan nay)(?: thi)?(?: cho)? (?:nghi|khoi|bo qua|bo|khong can)(?: (?:nhac|mot|1|bua|buoi|hom|lan|di))*")
                && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()
                && (f.startsWith("lan ") || EverydayText.at(hit.item(), user).toLocalDate().equals(f.matches("(?:ngay )?mai\\b.*") ? now.toLocalDate().plusDays(1) : now.toLocalDate()))) {
            var next = hit.item().recurrenceRule().nextAfter(EverydayText.at(hit.item(), user));
            return changed(user, account, hit.item(), next, null, false, null, null);
        }
        // Dời cả nhóm
        if (f.matches(".*\\b(?:doi|chuyen|lui|hoan|huy|xoa)\\b.*\\b(?:ca hai|ca 2|tat ca|het|ca ba|toan bo)\\b.*") && (mentions || "R".equals(recent.last())) && !f.matches(".*\\b(?:khoan|chi|tieu|no)\\b.*"))
            return PhraseStep.say("Mình đổi từng lịch một để tránh nhầm. Bạn nói tên lịch, ví dụ “dời họp sang thứ 6”. Chưa đổi gì.");
        // Lùi, đẩy theo khoảng thời gian
        m = SHIFT.matcher(f);
        if (m.matches() && (m.group(2) != null || m.group(3) != null) && !f.matches(".*\\b(?:sang|qua|thanh|toi|truoc)\\b.*")
                && target(user, recent, m.group(1), mentions) instanceof Target found) {
            if (found instanceof Ask ask) return PhraseStep.say(ask.text());
            var item = ((Found) found).item();
            int delta = minutes(m.group(4), m.group(5)) + (m.group(6) != null ? 30 : 0);
            if ("som".equals(m.group(3))) delta = -delta;
            var at = EverydayText.at(item, user).plusMinutes(delta);
            return changed(user, account, item, at, item.isRecurring() ? item.recurrenceRule().changeTime(EverydayText.at(item, user).toLocalTime(), at.toLocalTime()) : null, item.isRecurring(), null, null);
        }
        // "à không phải mai mà là mốt"
        m = Pattern.compile("^(?:a |u |o )?khong phai (.+?) ma (?:la )?(.+)$").matcher(f);
        if (m.matches() && "R".equals(recent.last())) {
            var step = move(user, account, recent, "", s.substring(m.start(2)), now, true);
            if (step != null) return step;
        }
        m = MOVE.matcher(f);
        if (m.matches()) {
            String before = m.group(1) == null ? "" : m.group(1), middle = m.group(3) == null ? "" : m.group(3);
            // "sửa lại 8 rưỡi": từ nối chính là "lại"
            var step = move(user, account, recent, (before + " " + middle).strip(), s.substring(m.start(5)), now, mentions);
            if (step != null) return step;
        }
        if ("R".equals(recent.last()) && s.length() < 40 && time.now().getEpochSecond() - recent.at() <= 120) {
            var step = move(user, account, recent, "", s.replaceFirst(EverydayText.F + "^(?:à|ừ|thôi|nhầm|sửa lại|là)[, ]+", ""), now, true);
            if (step != null) return step;
        }
        // Vừa đặt lịch xong mà nhắn "hủy": hỏi lại đúng lịch đó
        if (f.matches("(?:thoi )?huy(?: di)?") && "R".equals(recent.last()) && time.now().getEpochSecond() - recent.at() <= 120) f = "huy lich nay";
        // Hủy
        if (f.matches("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)\\b.*") && !f.matches(".*\\b(?:khoan|chi|tieu|no|chuyen di|hoa don|nhac nho gi)\\b.*")) {
            String part = f.replaceFirst("^(?:thoi |a |u )?(?:huy|xoa|bo|dung|ngung|khoi|tat|dep|khong can|khoi can)(?: bo)? ?", "").replaceAll("\\b(?:nua|di|nhe)$", "");
            boolean bare = EverydayText.noun(part).isEmpty();
            boolean about = mentions || f.equals("huy lich nay");
            if (about || !bare || part.matches(".*\\bcai\\b.*") && "R".equals(recent.last())) {
                var found = target(user, recent, part, about);
                if (found instanceof Ask ask) return PhraseStep.say(ask.text());
                if (found instanceof Found hit) {
                    var prompt = edits.selectItem(user, account, true, hit.item().getId(), true);
                    return new PhraseStep(null, new OutgoingMessage("“" + hit.item().getContent() + "” lúc " + VnFormat.time(EverydayText.at(hit.item(), user).toLocalTime()) + ". " + prompt.text(), prompt.buttons()));
                }
            }
        }
        return null;
    }

    @Override
    public PhraseStep split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock) {
        var rule = item.recurrenceRule();
        String content = item.getContent();
        var split = reminders.splitDay(ctx, item.getId(), day, clock);
        if (split.isEmpty()) return PhraseStep.say("Lịch “" + content + "” không lặp vào " + Recurrence.dayName(day) + " cùng các thứ khác nên chưa đổi gì. Xem lại bằng /list.");
        if (split.get() instanceof ReminderService.CreateOutcome.LimitReached limit) return PhraseStep.say(limit.reason() + " Chưa đổi gì.");
        var rest = new TreeSet<>(rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : rule.days());
        rest.remove(day);
        return PhraseStep.say("✏️ Đã đổi riêng " + Recurrence.dayName(day) + " của “" + content + "” sang " + VnFormat.time(clock)
                + ".\nCác ngày " + String.join(", ", rest.stream().map(Recurrence::dayName).toList()) + " vẫn " + VnFormat.time(rule.time()) + ".");
    }

    /** Dời lịch theo cụm chỉ thời gian. Null nếu cụm đó không phải thời gian. */
    private PhraseStep move(AppUser user, long account, RecentItem recent, String part, String when, LocalDateTime now, boolean mentions) {
        String phrase = TimeWords.normalize(when.replaceAll(EverydayText.F + "[, ]*\\b(?:cùng giờ|cung gio|giờ cũ|như cũ)\\b", ""), now.toLocalDate()).strip();
        if (phrase.isEmpty() || phrase.matches(".*\\d ?(?:k|đ|tr|triệu|nghìn)\\b.*")) return null;
        boolean nextWeek = ChatLanguage.fold(phrase).matches("tuan (?:sau|toi)");
        boolean dated = EverydayText.DATEISH.matcher(phrase).find(), clock = EverydayText.CLOCKISH.matcher(phrase).find(), period = EverydayText.PERIODISH.matcher(phrase).find();
        if (!dated && !clock && !period) return null;
        var parsed = parser.parse("nhắc " + phrase, now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        var found = target(user, recent, part, mentions);
        if (found == null) return null;
        if (found instanceof Ask ask) return PhraseStep.say(ask.text());
        return moveTo(user, account, ((Found) found).item(), phrase, now);
    }

    @Override
    public PhraseStep moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now) {
        String phrase = words.replaceAll(EverydayText.F + "\\b(?:đầu|dau) (?:tuần|tuan) (?:sau|tới|toi)\\b", "thứ 2 tuần sau");
        if (phrase.equals(TextNormalizer.fold(phrase))) phrase = phrase.replaceAll("\\bthu (?=[2-7hbtns])", "thứ ").replaceAll("\\bchu nhat\\b", "chủ nhật").replaceAll("\\bngay\\b", "ngày").replaceAll("\\bhom\\b", "hôm").replaceAll("\\bgio\\b", "giờ")
                .replaceAll("\\bruoi\\b", "rưỡi").replaceAll("\\btuan\\b", "tuần").replaceAll("\\bcuoi\\b", "cuối").replaceAll("\\btoi\\b", "tối").replaceAll("\\bchieu\\b", "chiều").replaceAll("\\bsang\\b", "sáng").replaceAll("\\btrua\\b", "trưa").replaceAll("\\bthang\\b", "tháng");
        boolean nextWeek = ChatLanguage.fold(phrase).matches("tuan (?:sau|toi)");
        boolean dated = EverydayText.DATEISH.matcher(phrase).find(), clock = EverydayText.CLOCKISH.matcher(phrase).find() || phrase.matches(EverydayText.F + ".*\\d ?(?:gio|ruoi)\\b.*"), period = EverydayText.PERIODISH.matcher(phrase).find();
        var parsed = parser.parse("nhắc " + (nextWeek ? "ngày mai" : phrase), now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        if (!parsed.ok()) return PhraseStep.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
        var old = EverydayText.at(item, user);
        if (parsed.recurrence() != null) {
            var rule = parsed.timeDefaulted() ? parsed.recurrence().changeTime(parsed.eventAt().toLocalTime(), old.toLocalTime()) : parsed.recurrence();
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        LocalDate date = nextWeek ? old.toLocalDate().plusWeeks(1) : dated ? parsed.eventAt().toLocalDate() : old.toLocalDate();
        LocalTime clockTime = clock || period ? parsed.eventAt().toLocalTime() : old.toLocalTime();
        if (clock && !period) clockTime = EverydayText.near(clockTime, phrase, old.toLocalTime());
        if (item.isRecurring()) {
            if (dated) return PhraseStep.say("Đây là lịch lặp lại. Để đổi riêng một lần, nhắn “riêng mai 9h”. Để đổi cả chuỗi, chỉ gửi giờ mới. Chưa đổi gì.");
            var rule = item.recurrenceRule().changeTime(old.toLocalTime(), clockTime);
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        return changed(user, account, item, date.atTime(clockTime), null, false, null, null);
    }

    @Override
    public PhraseStep reminderCreation(String s, String f, String low, LocalDate today) {
        boolean timed = f.matches(".*(?:\\d|\\b(?:mai|mot|hom nay|toi nay|chieu nay|thu|chu nhat|gio|tieng|phut)\\b).*");
        if (!timed || f.matches(".*\\b(?:may gio|luc nao|khi nao|bao gio)\\b.*") || low.matches("(?U).*\\b(?:không|chưa|đừng|khỏi)\\b.*")) return null;
        String out = null;
        s = s.replaceFirst(EverydayText.F + "^(?:(?:xin vui lòng|vui lòng|làm ơn|hãy|xin) )+", "");
        f = ChatLanguage.fold(s);
        var m = Pattern.compile(EverydayText.F + "^(?:(?:mình|tôi) (?:cần|muốn) )?(?:cài đặt |đặt |cài |hẹn |tạo |để |bật )?(?:giúp |cho )?(?:mình |tôi )?(?:một |1 )?(?:cái )?báo thức(?: cho)?(?: mình| tôi)?(?: lúc| vào)? (.+)$").matcher(s);
        if (m.matches()) out = "nhắc tôi " + m.group(1) + (m.group(1).matches(EverydayText.F + ".*\\b(?:để|đi|làm)\\b.*") ? "" : " báo thức");
        m = Pattern.compile(EverydayText.F + "^(?:đặt |cài )?hẹn giờ (\\d{1,3}) ?(phút|p|tiếng|giờ)(.*)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + " " + m.group(2) + " nữa" + (m.group(3).isBlank() ? " hết giờ" : m.group(3));
        m = Pattern.compile(EverydayText.F + "^(?:đặt|tạo|thêm|lên)(?: giúp| cho| hộ)?(?: mình| tôi)?(?: một| cái| 1)? (?:lịch trình|lịch hẹn|cuộc hẹn|lịch)(?: mới)?(?: cho| vào| để| về)? (.+)$").matcher(s);
        if (out == null && m.matches() && !f.matches("^(?:dat|tao) lich \\d.*")) out = "nhắc tôi " + m.group(1);
        m = Pattern.compile(EverydayText.F + "^(?:đặt|tạo|thêm|lên lịch|lên)(?: cho mình| cho tôi| giúp mình)?(?: một| 1)? ((?:cuộc họp|cuộc gặp|buổi họp|buổi hẹn|cuộc gọi|sự kiện) .+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1);
        m = Pattern.compile(EverydayText.F + "^thêm (?:một )?(.+?) vào lịch(?: của (?:mình|tôi))?(?: (.+))?$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + (m.group(2) == null ? "" : " " + m.group(2));
        m = Pattern.compile(EverydayText.F + "^(?:mình|tôi) (?:cần|muốn|phải) (?:thức )?dậy (?:lúc |vào )?(.+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1) + " dậy";
        m = Pattern.compile(EverydayText.F + "^(?:đặt|tạo|thêm|cài)(?: cho mình| cho tôi| giúp mình)?(?: một| cái)? (?:lời )?(?:nhắc nhở|nhắc)(?: mới)?(?: cho| vào| rằng| để| về)? (.+)$").matcher(s);
        if (out == null && m.matches()) out = "nhắc tôi " + m.group(1).replaceFirst(EverydayText.F + "\\brằng (?:tôi|mình) (?:có )?", "");
        var wake = WAKE.matcher(f);
        if (out == null && !f.contains("nhac") && wake.matches() && low.matches("(?U).*\\b(?:đánh thức|gọi|kêu)\\b.*") && (wake.group(2) != null || low.contains("đánh thức")
                || low.matches("(?U).*\\b(?:gọi|kêu) (?:mình|tôi|tui|t|em|anh) .*"))) {
            String task = wake.group(3).isBlank() || wake.group(2) == null && low.contains("đánh thức") ? "dậy " : wake.group(2) == null ? "" : "dậy ";
            String lead = s.substring(0, wake.end(1)).strip();
            String rest = s.substring(wake.start(3)).strip();
            lead = lead.replaceFirst(EverydayText.F + "\\bnhớ$", "").replaceFirst(EverydayText.F + "^(?:tôi |mình )?(?:cần|muốn|nhờ|làm ơn)(?: bạn| bot)?$", "").strip();
            out = "nhắc tôi " + (lead + " " + (task.isBlank() ? rest : rest.matches(EverydayText.F + "^(?:lúc|vào|\\d|mai|sáng).*") ? rest + " dậy" : task + rest)).strip();
        }
        String check = out == null ? s : out;
        if (!ChatLanguage.fold(check).matches(".*\\b(?:nhac|dat lich|hen gio)\\b.*")) return null;
        var refusal = TimeWords.refusal(check, today);
        if (refusal.isPresent()) return PhraseStep.say(refusal.get());
        // "8h tối nay xem bóng đá nhắc trước 15 phút", "... nhắc mình nhé": lời nhắc nằm ở cuối câu
        if (out == null && f.matches("^(?!nhac|nho|dat|hen|bot).*\\bnhac(?: (?:minh|toi|tui))?(?: truoc \\d.*)?$")) out = "nhắc tôi "
                + s.replaceFirst(EverydayText.F + "[, ]*\\b(?:nhớ )?nhắc(?: mình| tôi| tui)?$", "").replaceFirst(EverydayText.F + "[, ]*\\bnhắc (?:mình |tôi )?(?=trước \\d)", " ");
        return out == null ? null : PhraseStep.as(out);
    }
}
