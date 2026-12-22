package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.constants.PlainTalkMessages;
import vn.botnhacviec.conversation.constants.PlainTalkPatterns;
import vn.botnhacviec.conversation.dto.ChoiceList;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.service.FollowUpService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.NotePhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.service.SettingPhraseTranslator;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.PlainTalkDetector;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.LunarCalendar;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class EverydayPhraseServiceImpl implements EverydayPhraseService {


    private final ConversationFocusService focus;
    private final ReminderService reminders;
    public final VietnameseTimeParser parser;
    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    public final PersonalItemConversationService organizer;
    public final ItemEditService edits;
    public final ShownItemMemoryService shownItemMemoryService;
    private final FollowUpService follow;
    public final ReminderDraftService plans;
    private final TimeProvider time;

    private final AgendaPhraseTranslator agendaPhraseTranslator;
    private final ConversationMemoryService conversationMemoryService;
    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ExpenseQuestionTranslator expenseQuestionTranslator;
    private final NotePhraseTranslator notePhraseTranslator;
    private final ReminderPhraseTranslator reminderPhraseTranslator;
    private final SettingPhraseTranslator settingPhraseTranslator;

    public EverydayPhraseServiceImpl(ConversationFocusService focus, ReminderService reminders, VietnameseTimeParser parser, ExpenseConversationService spending, FinanceFocusService financeFocusService,
             PersonalItemConversationService organizer, ItemEditService edits, ShownItemMemoryService shownItemMemoryService, ReminderDraftService plans, TimeProvider time, AgendaPhraseTranslator agendaPhraseTranslator, ConversationMemoryService conversationMemoryService, MoneyPhraseTranslator moneyPhraseTranslator, ExpenseQuestionTranslator expenseQuestionTranslator, NotePhraseTranslator notePhraseTranslator, ReminderPhraseTranslator reminderPhraseTranslator, SettingPhraseTranslator settingPhraseTranslator, FollowUpService follow) {
        this.agendaPhraseTranslator = agendaPhraseTranslator;
        this.conversationMemoryService = conversationMemoryService;
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.expenseQuestionTranslator = expenseQuestionTranslator;
        this.notePhraseTranslator = notePhraseTranslator;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
        this.settingPhraseTranslator = settingPhraseTranslator;
        this.focus = focus;
        this.reminders = reminders;
        this.parser = parser;
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.organizer = organizer;
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
        this.plans = plans;
        this.time = time;
        this.follow = follow;
    }

    private static final Pattern PICK = Pattern.compile("^(?:(?:chon|lay|lua chon|phuong an|so|muc|y|cau) )*(?:cai (?:so |thu )?)?(\\d{1,2}|mot|nhat|hai|ba|bon|tu|nam|dau tien|dau|giua|cuoi cung|cuoi)(?: di| nhe| nha| do)*$");

    private PhraseStep pick(UserContext ctx, long account, ChoiceList o, String raw) {
        String f = ChatLanguage.fold(raw).replaceFirst("[.!?]+$", "").strip();
        int n = o.items().size();
        var m = PICK.matcher(f);
        if (m.matches()) {
            int i = switch (m.group(1)) { case "mot", "nhat", "dau", "dau tien" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon", "tu" -> 4; case "nam" -> 5; case "giua" -> (n + 1) / 2; case "cuoi", "cuoi cung" -> n; default -> Integer.parseInt(m.group(1)); };
            if (i >= 1 && i <= n) return run(ctx, o.items().get(i - 1).text());
            focus.put(account, FocusSlot.CHOICES, o, time.now().getEpochSecond() + 600);
            return PhraseStep.say("Không có lựa chọn " + m.group(1) + ". Bạn chọn từ 1 đến " + n + " nhé, hoặc nhắn “thôi”.");
        }
        if (f.matches("(?:khong phai|khong|ko)(?: phai)?(?: cai)?(?: nao)?(?: ca| het)?|thoi(?: khoi)?|khoi|ke(?: di)?|bo qua|huy|khong can")) {
            spending.clear(account);
            return PhraseStep.say("Được, mình bỏ qua, chưa ghi hay đặt gì cả.");
        }
        int spend = -1, earn = -1;
        for (int i = 0; i < n; i++) if (o.items().get(i).label().startsWith("💸 Chi")) spend = i; else if (o.items().get(i).label().startsWith("💰 Thu")) earn = i;
        if (spend >= 0 && earn >= 0) {
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*")) return run(ctx, o.items().get(spend).text());
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*")) return run(ctx, o.items().get(earn).text());
        }
        var named = o.items().stream().filter(x -> f.length() >= 3 && ChatLanguage.fold(x.label()).replaceAll("[^a-z0-9/: ]", "").strip().concat(" ").startsWith(f + " ") && !f.matches("thu [2-7]")).toList();
        if (named.size() == 1) return run(ctx, named.getFirst().text());
        if (o.template() != null && f.matches("(?:ngay |hom )?(?:hom )?(?:qua|kia|nay|\\d{1,2}(?:/\\d{1,2})?|\\d{1,2}/\\d{1,2}/\\d{4})")) return run(ctx, o.template().replace("{}", raw.strip()));
        return null;
    }

    private PhraseStep run(UserContext ctx, String text) {
        var step = early(ctx, text);
        return step.equals(PhraseStep.NONE) ? PhraseStep.as(text) : step;
    }








    @Override
    public PhraseStep early(UserContext ctx, String raw) { return early(ctx, raw, false); }

    @Override
    public PhraseStep early(UserContext ctx, String raw, boolean quoted) {
        AppUser user = ctx.user();
        long account = ctx.account().getId();
        var options = focus.get(account, FocusSlot.CHOICES, ChoiceList.class);
        if (options != null) {
            focus.clear(account, FocusSlot.CHOICES);
            var step = raw.contains("\n") ? null : pick(ctx, account, options, raw);
            if (step != null) return step;
        }
        // Đồng ý xóa bằng câu có nói rõ là xóa. "ok", "ừ" trơn vẫn chưa đủ, vì xóa rồi không lấy lại được.
        if (shownItemMemoryService.confirming(account)) {
            String said = ChatLanguage.fold(raw).replaceFirst("[.!]+$", "").strip();
            if (said.matches("(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)?(?:xoa|huy|bo)(?: di| luon| luon di| no di| lich do| giup minh| het)+|(?:(?:u|uh|ok|oke|okie|vang|co|yes|dung roi|dong y|chac chan)[, ]+)(?:xoa|huy|bo)(?: di| luon| nhe| nha)*")) return PhraseStep.as("xác nhận xóa");
            if (said.matches("chac chan(?: roi| ma)?|dung roi|u|uh|vang")) return PhraseStep.as("ok");
            if (said.matches("(?:nham[, ]+)?(?:thoi|khong|khoan|dung)(?:[, ]+(?:xoa|huy|giu lai|giu nguyen|de do|de lai|di|da|nua))+|giu lai(?: di)?|de do(?: di)?|khoan")) return PhraseStep.as("hủy");
        }
        var notice = PlainTalkDetector.replyToPastedNotice(raw);
        if (notice.isPresent()) return PhraseStep.say(notice.get());
        // Đang chờ trả lời một bước sửa hoặc xóa: để nguyên cho bước đó.
        if (raw.startsWith("/") || raw.contains("\n") || raw.length() > 400 || shownItemMemoryService.waiting(account)) {
            focus.clear(account, FocusSlot.WAITING_FOR_TIME);
            focus.clear(account, FocusSlot.PROPOSED_REMINDER);
            return PhraseStep.NONE;
        }
        String text = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ");
        var sameDay = Pattern.compile(EverydayText.F + "\\b(?:hôm đó|ngày đó|hôm ấy|bữa đó|cùng ngày|cùng hôm|hom do|ngay do)\\b").matcher(text);
        if (!quoted && sameDay.find() && EverydayText.CLOCKISH.matcher(text).find() && conversationMemoryService.recent(account).reminder() != null) {
            var item = reminders.any(user.getId(), conversationMemoryService.recent(account).reminder());
            if (item.isPresent()) text = text.substring(0, sameDay.start()) + EverydayText.at(item.get(), user).format(DateTimeFormatter.ofPattern("d/M/yyyy")) + text.substring(sameDay.end());
        }
        String s = EverydayText.TAIL.matcher(EverydayText.HEAD.matcher(text.replaceFirst("[.!?]+$", "")).replaceFirst("")).replaceFirst("").strip();
        if (s.isEmpty()) return PhraseStep.NONE;
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        // Trả lời đúng một khoản cũ: bộ thu chi biết đó là khoản nào
        if (quoted && f.matches("(?:\\d+.* thoi|(?:sua |doi thanh |trong do |bao gom |con lai la ).*)")) return PhraseStep.NONE;
        boolean question = raw.strip().endsWith("?");
        if (!question && PlainTalkDetector.dependsOnWeather(s)) return PhraseStep.say(PlainTalkMessages.WEATHER_CONDITION);
        if (PlainTalkPatterns.ASK_ALLOWANCE_FOLDED.matcher(f).matches()) return PhraseStep.as("ngân sách tháng này");
        long uid = user.getId();
        var now = time.nowIn(user.zone());

        var waiting = focus.get(account, FocusSlot.WAITING_FOR_TIME, WaitingReminder.class);
        if (waiting != null) {
            focus.clear(account, FocusSlot.WAITING_FOR_TIME);
            var only = parser.parse(ChatLanguage.reminder("nhắc " + s), now);
            if (!question && only.ok() && only.content().isBlank()) return PhraseStep.as("nhắc tôi " + s + " " + waiting.content());
            String said = FollowUpServiceImpl.onlyTime(s, now.toLocalDate());
            if (!question && said != null) return PhraseStep.as("nhắc tôi " + said + " " + waiting.content());
        }
        var proposed = focus.get(account, FocusSlot.PROPOSED_REMINDER, ProposedReminder.class);
        if (proposed != null) {
            focus.clear(account, FocusSlot.PROPOSED_REMINDER);
            if (f.matches("(?:u|uh|ok|oke|okie|oki|vang|da|co|yes|duoc)(?: (?:ban|nhe|nha|dat|nhac|giup|minh|di|luon|cho|ho|voi))*|(?:nho ban|cho|nhac|dat)(?: (?:nhac|dat|giup|minh|di|luon|nhe|nha|voi|lich|dum))*|u|uh|um|ok|oke|okie|oki|co|dong y|duoc|dung|dung roi|dat di|nhac di|(?:u|uh|ok|co) (?:dat|nhac)(?: di)?|xac nhan")) return PhraseStep.as("nhắc tôi " + proposed.text());
            if (f.matches("khong|thoi|khoi|huy|khong can|thoi khoi|bo di|thoi bo di|khong dat")) return PhraseStep.say("Được, mình không đặt lịch này.");
            // Chỉ gửi giờ hoặc ngày khác: giữ phần còn lại của lịch vừa đề nghị
            String when = TimeWords.normalize(s.replaceFirst(EverydayText.F + "^(?:thôi )?(?:(?:đổi|sửa|dời|chuyển)(?: lại)? )?(?:thành |sang |qua |là )?", ""), now.toLocalDate());
            String said = FollowUpServiceImpl.onlyTime(s, now.toLocalDate());
            if (said != null) when = said;
            var only = parser.parse(ChatLanguage.reminder("nhắc " + when), now);
            if (!question && only.ok() && only.content().isBlank() && proposed.at() != null && only.recurrence() == null) {
                var old = LocalDateTime.parse(proposed.at());
                boolean dated = EverydayText.DATEISH.matcher(when).find(), timed = EverydayText.CLOCKISH.matcher(when).find() || EverydayText.PERIODISH.matcher(when).find();
                var clock = !timed ? old.toLocalTime() : EverydayText.PERIODISH.matcher(when).find() ? only.eventAt().toLocalTime() : EverydayText.near(only.eventAt().toLocalTime(), when, old.toLocalTime());
                var at = (dated ? only.eventAt().toLocalDate() : old.toLocalDate()).atTime(clock);
                if (!at.isAfter(now)) return PhraseStep.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đặt lịch.");
                return PhraseStep.as("nhắc tôi " + at.format(DateTimeFormatter.ofPattern("H'h'mm d/M/yyyy")) + " " + proposed.task());
            }
        }
        if (f.matches("^(?:hoc|day bot|day ban) ?:.*")) return PhraseStep.NONE;
        PhraseStep step = teaching(s, f);
        if (step == null && !quoted) step = follow.apply(ctx, account, s, f, now, question);
        if (step == null && ChatInputParser.notePrefix(text).isPresent()) return PhraseStep.NONE;
        if (step == null && spending.deletePending(account) && f.matches("dong y|ok|oke|okie|u|uh|xac nhan|dung roi|chot|xac nhan xoa"))
            step = PhraseStep.as("xác nhận xóa khoản");
        if (step == null && f.matches("dong y|ok|oke|okie|(?:u|uh) ?(?:luu di)?|xac nhan|luu|luu di|luu het|luu luon|chot|chot luon")) {
            var saved = spending.approveBatch(uid, account);
            if (saved.isPresent()) {
                conversationMemoryService.touchedBatch(uid, account, saved.get());
                return PhraseStep.say(saved.get());
            }
        }
        if (step == null) step = moneyPhraseTranslator.bought(account, s, f);
        if (step == null) step = settingPhraseTranslator.settings(f, low);
        if (step == null) step = reminderPhraseTranslator.reminderEdits(ctx, account, s, f, now, question);
        if (step == null) step = moneyPhraseTranslator.moneyEdits(user, account, s, f, now.toLocalDate(), question);
        if (step == null) step = reminderPhraseTranslator.reminderCreation(s, f, low, now.toLocalDate());
        // "hôm nay âm lịch ngày mấy" có chữ "hôm nay… lịch" nên phải trả lời trước phần xem lịch
        if (step == null && f.matches(".*\\bam\\b.*") && clockQuestion(f, now, user) != null) step = PhraseStep.say(clockQuestion(f, now, user));
        if (step == null) step = agendaPhraseTranslator.agenda(user, account, s, f, low, now);
        if (step == null) step = expenseQuestionTranslator.questions(user, account, s, f, low, now.toLocalDate());
        if (step == null) step = notePhraseTranslator.notebook(uid, s, f, low);
        if (step == null) step = moneyPhraseTranslator.money(uid, account, s, f, low, question, now.toLocalDate());
        if (step == null && !text.equals(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "))) return PhraseStep.as(text);
        return step == null ? PhraseStep.NONE : step;
    }

    private static PhraseStep teaching(String s, String f) {
        var m = Pattern.compile("^(?:tu gio|tu nay|khi)(?: ma)? (?:(?:toi|minh|t|tui) )?noi [\"“']?(.+?)[\"”']? (?:la hieu(?: la)?|nghia la|co nghia la|thi hieu(?: la)?|tuc la|la) (.+)$").matcher(f);
        if (!m.matches()) return null;
        return PhraseStep.say("Để dạy mình cách nói này, bạn gửi: “học: " + s.substring(m.start(1), m.end(1)).replaceAll("[\"“”']", "") + " = "
                + s.substring(m.start(2), m.end(2)) + "”. Mình sẽ cho xem trước rồi mới lưu. Chưa ghi gì.");
    }

















    // ------------------------------------------------------------------ ngày, giờ

    private static final Pattern VIETNAM = Pattern.compile("viet nam|vn|ha noi|sai gon|tp ?hcm|hcm|(?:thanh pho |tp )?ho chi minh|da nang|hue|hai phong|can tho|da lat|nha trang|vung tau|long an|quang ninh|ha long|phu quoc|day|do|minh|cho (?:minh|toi)|thanh pho(?: nay)?");
    private static final Map<String, String> ZONES = Map.ofEntries(Map.entry("nhat", "Asia/Tokyo"), Map.entry("nhat ban", "Asia/Tokyo"), Map.entry("tokyo", "Asia/Tokyo"),
            Map.entry("han quoc", "Asia/Seoul"), Map.entry("han", "Asia/Seoul"), Map.entry("seoul", "Asia/Seoul"), Map.entry("trung quoc", "Asia/Shanghai"), Map.entry("bac kinh", "Asia/Shanghai"),
            Map.entry("dai loan", "Asia/Taipei"), Map.entry("singapore", "Asia/Singapore"), Map.entry("thai lan", "Asia/Bangkok"), Map.entry("an do", "Asia/Kolkata"), Map.entry("dubai", "Asia/Dubai"),
            Map.entry("anh", "Europe/London"), Map.entry("london", "Europe/London"), Map.entry("luan don", "Europe/London"), Map.entry("phap", "Europe/Paris"), Map.entry("paris", "Europe/Paris"),
            Map.entry("duc", "Europe/Berlin"), Map.entry("berlin", "Europe/Berlin"), Map.entry("nga", "Europe/Moscow"), Map.entry("moscow", "Europe/Moscow"),
            Map.entry("new york", "America/New_York"), Map.entry("los angeles", "America/Los_Angeles"), Map.entry("california", "America/Los_Angeles"),
            Map.entry("sydney", "Australia/Sydney"), Map.entry("melbourne", "Australia/Melbourne"));

    /** Trả lời câu hỏi giờ, thứ, ngày dương, ngày âm. Null nếu câu không hỏi những thứ này. */
    private static String clockQuestion(String f, LocalDateTime now, AppUser user) {
        String q = f.replaceFirst("^(?:(?:nay|bot|ban oi|bot oi|cho (?:minh|toi)(?: biet| hoi)?|lam on|vui long|hay|ban co the|ban co biet|co biet|noi)[, ]+)+", "").replaceFirst("(?: (?:vay|the|nhi|roi|a|khong|dung khong))+$", "").strip();
        var time = Pattern.compile("^(?:(?:bay gio|gio|hien tai|thoi gian|hien gio|gio hien tai|thoi gian hien tai) )*(?:la |dang la )?may gio(?: (?:o|tai|ben) (.+?))?$|^(?:(?:bay gio|gio|hien tai|thoi gian(?: hien tai)?|hien gio) )*(?:o|tai|ben) (.+?) (?:(?:bay gio|dang|la|hien tai) )*may gio$|^(?:gio|thoi gian)(?: hien tai)?(?: (?:o|tai|ben) (.+?))?(?: (?:bay gio|la gi|la bao nhieu))*$").matcher(q);
        if (time.matches() && !q.equals("gio") && !q.equals("thoi gian")) {
            String place = time.group(1) != null ? time.group(1) : time.group(2) != null ? time.group(2) : time.group(3);
            if (place == null || VIETNAM.matcher(place).matches()) return "Bây giờ là " + VnFormat.time(now.toLocalTime()) + (place == null ? "." : " giờ Việt Nam.");
            String zone = ZONES.get(place);
            if (zone == null) return "Mình chưa biết giờ ở nơi này. Ở Việt Nam đang là " + VnFormat.time(now.toLocalTime()) + ".";
            var there = now.atZone(user.zone()).withZoneSameInstant(ZoneId.of(zone));
            return "Ở đó đang là " + VnFormat.time(there.toLocalTime()) + ", " + VnFormat.dayName(there.getDayOfWeek()) + " " + EverydayText.DAY.format(there) + ".";
        }
        LocalDate today = now.toLocalDate();
        if (q.matches("(?:(?:hom nay|nay|bua nay)(?: la)? )?(?:ngay |mung |bao nhieu |may )*am lich(?: hom nay)?(?: la)?(?: ngay)?(?: may| bao nhieu| nao)?|(?:hom nay|nay)(?: la)?(?: ngay| mung)? (?:may|bao nhieu) am(?: lich)?|(?:hom nay|nay) am(?: lich)?(?: la)? (?:ngay |mung )?(?:may|bao nhieu)")) {
            var moon = LunarCalendar.fromSolar(today);
            return "Hôm nay " + EverydayText.DAY.format(today) + " là " + (moon.day() <= 10 ? "mùng " : "ngày ") + moon.day() + " tháng " + (moon.month() == 1 ? "Giêng" : moon.month() == 12 ? "Chạp" : moon.month()) + (moon.leap() ? " nhuận" : "") + " âm lịch.";
        }
        if (q.matches("(?:hom nay|nay|bua nay)(?: la)?(?: ngay| thu| thang)+(?: may| bao nhieu| nao| gi)(?: thang may| thu may| roi)*|(?:hom nay )?ngay may thang may|(?:hom nay|nay)(?: la)? thu may ngay may|(?:hom nay |nay )?(?:thu may|ngay may|thang may)"))
            return "Hôm nay là " + VnFormat.dayName(now.getDayOfWeek()) + ", " + EverydayText.DAY.format(now) + ".";
        // "ngày 15/8 là thứ mấy", "còn bao nhiêu ngày nữa tới Tết"
        var which = Pattern.compile("^(.+?) (?:la |roi vao |vao )*(?:thu may|ngay nao(?: trong tuan)?|ngay thu may|ngay bao nhieu|ngay may)$").matcher(q);
        if (which.matches()) {
            LocalDate day = named(which.group(1), today);
            if (day != null) return VnFormat.dayName(day.getDayOfWeek()) + ", " + EverydayText.DAY.format(day) + ".";
        }
        var left = Pattern.compile("^(?:con )?(?:bao nhieu|may) (?:ngay|hom)(?: nua)?(?: la| thi)*(?: den| toi) (.+)$|^(?:con )?bao lau(?: nua)?(?: la| thi)*(?: den| toi) (.+)$").matcher(q);
        if (left.matches()) {
            LocalDate day = named(left.group(1) != null ? left.group(1) : left.group(2), today);
            if (day != null) return "Còn " + java.time.temporal.ChronoUnit.DAYS.between(today, day) + " ngày nữa, vào " + VnFormat.dayName(day.getDayOfWeek()) + " " + EverydayText.DAY.format(day) + ".";
        }
        return null;
    }

    private static LocalDate named(String phrase, LocalDate today) {
        if (phrase.matches("tet(?: am| nguyen dan| am lich)?|mung (?:1|mot) tet")) return LunarCalendar.onOrAfter(1, 1, today);
        if (phrase.matches("trung thu|tet trung thu")) return LunarCalendar.onOrAfter(15, 8, today);
        if (phrase.matches("ram(?: thang nay| nay| toi)?")) return LunarCalendar.onOrAfter(15, 0, today);
        String date = phrase.matches("noel|giang sinh") ? "25/12" : phrase.matches("tet (?:tay|duong|duong lich)") ? "1/1" : phrase.matches("quoc khanh") ? "2/9" : phrase;
        if (!date.matches("(?:ngay )?\\d{1,2}(?:(?:/| thang )\\d{1,2}(?:(?:/| nam )\\d{4})?)?(?: thang nay)?")) {
            var wd = Pattern.compile("(?:ngay )?(?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|(chu nhat))(?: (tuan (?:sau|toi)|tuan nay|toi|nay))?").matcher(phrase);
            if (!wd.matches()) return null;
            int d = wd.group(2) != null ? 7 : EverydayText.weekday(wd.group(1));
            return wd.group(3) != null && wd.group(3).matches("tuan (?:sau|toi)") ? today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                    : today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        }
        return EverydayText.onDate(date.matches("\\d{1,2}") ? "ngay " + date : date, today);
    }

    @Override
    public PhraseStep late(UserContext ctx, String raw) {
        AppUser user = ctx.user();
        long account = ctx.account().getId();
        String s = EverydayText.TAIL.matcher(EverydayText.HEAD.matcher(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "")).replaceFirst("")).replaceFirst("").strip();
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        var now = time.nowIn(user.zone());
        if (s.isEmpty()) return PhraseStep.NONE;
        // Tính nhanh, ngày giờ
        var math = Pattern.compile("^(\\d{1,9}(?:[.,]\\d+)?) ?(\\+|cong|-|tru|x|\\*|nhan|/|:|chia) ?(\\d{1,9}(?:[.,]\\d+)?)(?: (?:bang|la) (?:may|bao nhieu)| =)?$").matcher(f);
        if (math.matches()) {
            var a = new java.math.BigDecimal(math.group(1).replace(',', '.'));
            var b = new java.math.BigDecimal(math.group(3).replace(',', '.'));
            if (math.group(2).matches("/|:|chia") && b.signum() == 0) return PhraseStep.say("Không chia được cho 0.");
            var r = switch (math.group(2)) { case "+", "cong" -> a.add(b); case "-", "tru" -> a.subtract(b); case "/", ":", "chia" -> a.divide(b, 4, java.math.RoundingMode.HALF_UP); default -> a.multiply(b); };
            return PhraseStep.say("= " + r.stripTrailingZeros().toPlainString().replace('.', ','));
        }
        var clock = clockQuestion(f, now, user);
        if (clock != null) return PhraseStep.say(clock);
        if (f.matches("xong|xong roi|xong het roi|xong viec roi")) {
            var recent = conversationMemoryService.recent(account);
            var owed = financeFocusService.balances(user.getId());
            var item = "D".equals(recent.last()) && recent.reminder() != null ? reminders.upcoming(user.getId()).stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null) : null;
            if (item != null && !owed.isEmpty()) {
                var debt = financeFocusService.lastBalance(user.getId(), account).orElse(owed.getFirst());
                return PhraseStep.say("Bạn xong việc nào?\n• “" + item.getContent() + "” " + VnFormat.when(EverydayText.at(item, user), now.toLocalDate()) + ": nhắn “hủy lịch " + item.getContent().toLowerCase(Locale.ROOT)
                        + "” để khỏi nhắc nữa\n• " + (debt.receivable() ? debt.name() + " nợ bạn " + EverydayText.money(debt.amount()) + ": nhắn “" + debt.name() + " trả hết rồi”"
                        : "Bạn nợ " + debt.name() + " " + EverydayText.money(debt.amount()) + ": nhắn “đã trả hết nợ " + debt.name() + "”") + "\nChưa đổi gì.");
            }
        }
        if (f.matches("(?:ok|oke|okie|oki|u|uh|um|xong|xong roi|xong het roi|xong viec roi|duoc roi|da|vang|ro roi)")) return PhraseStep.say("👍");
        if (f.matches("(?:dong y|xac nhan|huy|huy di|thoi|thoi huy|khong|khong phai|bo qua|dung roi|dung)"))
            return PhraseStep.say("Hiện không có gì đang chờ bạn xác nhận hay hủy, mình chưa đổi gì. Muốn bỏ khoản vừa ghi, nhắn “xóa khoản vừa rồi”. Muốn bỏ một lịch, nhắn “hủy lịch” kèm tên.");
        // Trò chuyện
        if (f.matches("(?:ok |oke |da |vang )?(?:cam on|thanks?|thank you|tks|cam ta).*")) return PhraseStep.say("Không có gì đâu 😊 Cần nhắc việc hay ghi chi tiêu thì cứ nhắn mình.");
        if (f.matches("(?:xin )?chao(?: .*)?|hello.*|hi|alo|chuc (?:buoi sang|ngu ngon|ngay moi).*")) return PhraseStep.say("Chào bạn 👋 Hôm nay cần mình nhắc việc gì không?");
        if (f.matches("(?:tam biet|bye.*|hen gap lai.*|di ngu day.*|ngu ngon.*)")) return PhraseStep.say("Tạm biệt bạn nhé 👋");
        if (f.matches("(?:ban|bot|may) (?:la ai|ten gi|ten la gi|la gi)|ai tao ra ban.*")) return PhraseStep.say("Mình là bot nhắc việc và ghi chép cá nhân. Mình nhắc lịch, ghi thu chi, sổ nợ, ghi chú và gửi bản tin sáng. Nhắn /help để xem ví dụ.");
        if (f.matches("(?:ban|bot|may) (?:lam|giup) duoc (?:nhung )?gi.*|(?:ban|bot) co (?:nhung )?(?:tinh nang|chuc nang) gi.*|huong dan(?: su dung)?.*|dung (?:bot|ban) (?:the nao|sao).*"))
            return PhraseStep.say("Mình giúp được:\n• Nhắc việc: “nhắc mình mai 8h họp”\n• Thu chi: “ăn trưa 50k”, “tháng này tiêu bao nhiêu”\n• Nợ: “cho Nam mượn 300k”\n• Ghi chú: “lưu mã cửa 1234”\n• Thời tiết, tin tức: “mai có mưa không”\nNhắn /help để xem đầy đủ.");
        if (f.matches(".*\\b(?:lam sao|mang rang|man rang|cach|the nao|lam the nao)\\b.*\\b(?:luu|ghi)(?: lai)? ghi chu\\b.*|(?:lam sao|mang rang|man rang|cach) (?:de )?(?:ghi|luu)\\b.*"))
            return PhraseStep.say("Bạn nhắn “ghi: nội dung cần lưu” hoặc “lưu lại …”. Muốn tìm lại, cứ hỏi tự nhiên, ví dụ “xe mình để đâu?”.");
        if (f.matches("(?:ke|noi) (?:chuyen|cau) (?:cuoi|vui|hai)(?: di| nghe)*|(?:lam|chon) (?:minh|toi) cuoi.*"))
            return PhraseStep.say("Vì sao cuốn lịch hay lo lắng? Vì ngày của nó đã được đếm sẵn 😄");
        if (low.matches("(?U)(?:hôm nay |mình |tôi |tui |nay )*(?:buồn|chán|mệt|stress|áp lực|nản|cô đơn|khó chịu|đói|buồn ngủ)(?: (?:quá|ghê|thế|vl|lắm|rồi|muốn chết|thật).*)?|.*\\b(?:mệt|buồn|chán|đói) (?:ghê|quá|thế|vl|mỏi)$"))
            return PhraseStep.say("Nghe có vẻ hôm nay không dễ dàng. Bạn nghỉ một chút nhé. Nếu muốn, mình nhắc bạn giải lao, ví dụ “nhắc mình 15 phút nữa đi dạo”.");
        if (f.matches("(?:bat|tat|mo|dong|chinh|tang|giam) (?:den|dieu hoa|may lanh|tivi|quat|nhac|loa|cua|am luong|bai hat)(?: .*)?|(?!.*\\b(?:\\d{1,2}(?:h|g|:| gio)\\d{0,2}|mai|toi nay|chieu nay|sang nay|trua nay)\\b)(?:goi|nhan tin|gui mail|gui email|dat xe|dat do an) .*"))
            return PhraseStep.say("Việc này mình chưa làm được. Mình nhắc việc, ghi thu chi, sổ nợ, ghi chú, xem thời tiết và tin mới được. Nhắn /help để xem ví dụ.");
        // Điều vừa kể về mình hoặc người thân, không có từ "lưu"
        boolean asks = raw.strip().endsWith("?") || f.matches(".*\\b(?:gi|nao|dau|may|ai|bao nhieu|khong|chua|the nao)$|.*\\b(?:gi|nao|khi nao|o dau|bao nhieu)\\b.*");
        if (asks) {
            var m = Pattern.compile("^(.+?) (?:khong an duoc|kieng(?: an)?|di ung)(?: (?:cai )?gi| nhung gi)(?: ay)?$").matcher(f);
            if (m.matches()) return PhraseStep.as("/tim " + (m.group(1).matches("minh|toi|tui|em|t") ? "" : s.substring(0, m.end(1)) + " ") + "dị ứng");
            m = Pattern.compile("^(.+?) thich (?:an |uong |mau )?(?:gi|mau gi|nhung gi)(?: ay)?$").matcher(f);
            if (m.matches()) return PhraseStep.as("/tim " + s.substring(0, m.end(1)) + " thích");
            m = Pattern.compile("^(.+?) (hoc|lam|o) (?:o )?(lop|truong|cong ty|dau|phong)(?: nao| gi)?$").matcher(f);
            if (m.matches()) return PhraseStep.as("/tim " + s.substring(0, m.end(2)));
            return PhraseStep.NONE;
        }
        String subject = "(?:(?:vợ|chồng|con|con trai|con gái|mẹ|bố|ba|má|em|anh|chị|bé|ông|bà|người yêu|bạn trai|bạn gái)(?: (?:mình|tôi|tui|em|trai|gái))?(?: \\p{L}+)?|mình|tôi|tui|\\p{Lu}\\p{L}+)";
        var about = Pattern.compile("(?U)^" + subject + " (?:bị )?(?:dị ứng|(?:thích|ghét|sợ)(?!.*\\b(?:này|đó|nó|kia)\\b)|học (?:lớp|trường)|làm (?:ở|tại|việc)|đi giày|mặc size|cao|nặng|tên|sinh (?:ngày|năm)) .+");
        // "Con gái tên Bống": chữ đầu câu viết hoa vẫn là từ chỉ người thân
        if (about.matcher(s).matches() || about.matcher(s.substring(0, 1).toLowerCase(Locale.ROOT) + s.substring(1)).matches()
                || low.matches("(?U)^(?:.{2,30}) (?:gửi|để|cất|treo|đựng|cho mượn) (?:ở|tại|trong|dưới|trên|bên) .+") && !f.matches(".*\\b(?:mai|hom nay|nhac|\\d+h\\d*)\\b.*")
                || low.matches("(?U)^bé \\p{L}+ (?:cao|nặng) .+"))
            return PhraseStep.as("ghi: " + s);
        return PhraseStep.NONE;
    }
}
