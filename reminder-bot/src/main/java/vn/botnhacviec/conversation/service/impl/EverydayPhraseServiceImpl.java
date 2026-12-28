package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayPhraseCommands;
import vn.botnhacviec.conversation.constants.EverydayPhraseMessages;
import vn.botnhacviec.conversation.constants.EverydayPhrasePatterns;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.PlainTalkMessages;
import vn.botnhacviec.conversation.constants.PlainTalkPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceList;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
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
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.LunarCalendar;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Map;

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

    private PhraseStep pick(UserContext ctx, long account, ChoiceList o, String raw) {
        String f = EverydayPhrasePatterns.PICK_PATTERN.matcher(ChatLanguage.fold(raw)).replaceFirst("").strip();
        int n = o.items().size();
        var m = EverydayPhrasePatterns.PICK.matcher(f);
        if (m.matches()) {
            int i = switch (m.group(1)) { case ConversationWords.MOT, ConversationWords.NHAT, ConversationWords.DAU, ConversationWords.DAU_TIEN -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.BON, ConversationWords.TU -> 4; case ConversationWords.NAM -> 5; case ConversationWords.GIUA -> (n + 1) / 2; case ConversationWords.CUOI, ConversationWords.CUOI_CUNG -> n; default -> Integer.parseInt(m.group(1)); };
            if (i >= 1 && i <= n) return run(ctx, o.items().get(i - 1).text());
            focus.put(account, FocusSlot.CHOICES, o, time.now().getEpochSecond() + TalkTimeouts.CHOICE_SECONDS);
            return PhraseStep.say(EverydayPhraseMessages.KHONG_CO_LUA_CHON_BAN.formatted(m.group(1), n));
        }
        if (EverydayPhrasePatterns.KHONG_PHAI_KO_CAI.matcher(f).matches()) {
            spending.clear(account);
            return PhraseStep.say(EverydayPhraseMessages.DUOC_MINH_BO_QUA_CHUA);
        }
        int spend = -1, earn = -1;
        for (int i = 0; i < n; i++) if (o.items().get(i).label().startsWith(EverydayPhraseMessages.CHI)) spend = i; else if (o.items().get(i).label().startsWith(EverydayPhraseMessages.THU)) earn = i;
        if (spend >= 0 && earn >= 0) {
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN.matcher(f).matches()) return run(ctx, o.items().get(spend).text());
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN_2.matcher(f).matches()) return run(ctx, o.items().get(earn).text());
        }
        var named = o.items().stream().filter(x -> f.length() >= 3 && EverydayPhrasePatterns.PICK_PATTERN_2.matcher(ChatLanguage.fold(x.label())).replaceAll("").strip().concat(" ").startsWith(f + " ") && !EverydayPhrasePatterns.THU.matcher(f).matches()).toList();
        if (named.size() == 1) return run(ctx, named.getFirst().text());
        if (o.template() != null && EverydayPhrasePatterns.NGAY_HOM_QUA_KIA.matcher(f).matches()) return run(ctx, o.template().replace("{}", raw.strip()));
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
            String said = EverydayPhrasePatterns.EARLY_PATTERN.matcher(ChatLanguage.fold(raw)).replaceFirst("").strip();
            if (EverydayPhrasePatterns.UH_OK_OKE_OKIE.matcher(said).matches()) return PhraseStep.as(EverydayPhraseCommands.XAC_NHAN_XOA);
            if (EverydayPhrasePatterns.CHAC_CHAN_ROI_MA.matcher(said).matches()) return PhraseStep.as("ok");
            if (EverydayPhrasePatterns.NHAM_THOI_KHONG_KHOAN.matcher(said).matches()) return PhraseStep.as(EverydayPhraseCommands.HUY);
        }
        var notice = PlainTalkDetector.replyToPastedNotice(raw);
        if (notice.isPresent()) return PhraseStep.say(notice.get());
        // Đang chờ trả lời một bước sửa hoặc xóa: để nguyên cho bước đó.
        if (raw.startsWith("/") || raw.contains("\n") || raw.length() > ConversationLimits.MAX_PHRASE_TEXT || shownItemMemoryService.waiting(account)) {
            focus.clear(account, FocusSlot.WAITING_FOR_TIME);
            focus.clear(account, FocusSlot.PROPOSED_REMINDER);
            return PhraseStep.NONE;
        }
        String text = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ");
        var sameDay = EverydayPhrasePatterns.HOM_DO_NGAY_AY.matcher(text);
        if (!quoted && sameDay.find() && EverydayTextPatterns.CLOCKISH.matcher(text).find() && conversationMemoryService.recent(account).reminder() != null) {
            var item = reminders.any(user.getId(), conversationMemoryService.recent(account).reminder());
            if (item.isPresent()) text = text.substring(0, sameDay.start()) + EverydayText.at(item.get(), user).format(DateTimeFormatter.ofPattern("d/M/yyyy")) + text.substring(sameDay.end());
        }
        String s = EverydayTextPatterns.TAIL.matcher(EverydayTextPatterns.HEAD.matcher(EverydayPhrasePatterns.PICK_PATTERN.matcher(text).replaceFirst("")).replaceFirst("")).replaceFirst("").strip();
        if (s.isEmpty()) return PhraseStep.NONE;
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        // Trả lời đúng một khoản cũ: bộ thu chi biết đó là khoản nào
        if (quoted && EverydayPhrasePatterns.THOI_SUA_DOI_THANH.matcher(f).matches()) return PhraseStep.NONE;
        boolean question = raw.strip().endsWith("?");
        if (!question && PlainTalkDetector.dependsOnWeather(s)) return PhraseStep.say(PlainTalkMessages.WEATHER_CONDITION);
        if (PlainTalkPatterns.ASK_ALLOWANCE_FOLDED.matcher(f).matches()) return PhraseStep.as(EverydayPhraseCommands.NGAN_SACH_THANG_NAY);
        long uid = user.getId();
        var now = time.nowIn(user.zone());

        var waiting = focus.get(account, FocusSlot.WAITING_FOR_TIME, WaitingReminder.class);
        if (waiting != null) {
            focus.clear(account, FocusSlot.WAITING_FOR_TIME);
            var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(s)), now);
            if (!question && only.ok() && only.content().isBlank()) return PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(s, waiting.content()));
            String said = FollowUpServiceImpl.onlyTime(s, now.toLocalDate());
            if (!question && said != null) return PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(said, waiting.content()));
        }
        var proposed = focus.get(account, FocusSlot.PROPOSED_REMINDER, ProposedReminder.class);
        if (proposed != null) {
            focus.clear(account, FocusSlot.PROPOSED_REMINDER);
            if (EverydayPhrasePatterns.UH_OK_OKE_OKIE_2.matcher(f).matches()) return PhraseStep.as(EverydayPhraseCommands.NHAC_TOI_2.formatted(proposed.text()));
            if (EverydayPhrasePatterns.KHONG_THOI_KHOI_HUY.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.DUOC_MINH_KHONG_DAT_LICH);
            // Chỉ gửi giờ hoặc ngày khác: giữ phần còn lại của lịch vừa đề nghị
            String when = TimeWords.normalize(EverydayPhrasePatterns.THOI_DOI_SUA_CHUYEN.matcher(s).replaceFirst(""), now.toLocalDate());
            String said = FollowUpServiceImpl.onlyTime(s, now.toLocalDate());
            if (said != null) when = said;
            var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(when)), now);
            if (!question && only.ok() && only.content().isBlank() && proposed.at() != null && only.recurrence() == null) {
                var old = LocalDateTime.parse(proposed.at());
                boolean dated = EverydayTextPatterns.DATEISH.matcher(when).find(), timed = EverydayTextPatterns.CLOCKISH.matcher(when).find() || EverydayTextPatterns.PERIODISH.matcher(when).find();
                var clock = !timed ? old.toLocalTime() : EverydayTextPatterns.PERIODISH.matcher(when).find() ? only.eventAt().toLocalTime() : EverydayText.near(only.eventAt().toLocalTime(), when, old.toLocalTime());
                var at = (dated ? only.eventAt().toLocalDate() : old.toLocalDate()).atTime(clock);
                if (!at.isAfter(now)) return PhraseStep.say(EverydayPhraseMessages.GIO_NAY_DA_QUA_ROI);
                return PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(at.format(DateTimeFormatter.ofPattern("H'h'mm d/M/yyyy")), proposed.task()));
            }
        }
        if (EverydayPhrasePatterns.HOC_DAY_BOT_BAN.matcher(f).matches()) return PhraseStep.NONE;
        PhraseStep step = teaching(s, f);
        if (step == null && !quoted) step = follow.apply(ctx, account, s, f, now, question);
        if (step == null && ChatInputParser.notePrefix(text).isPresent()) return PhraseStep.NONE;
        if (step == null && spending.deletePending(account) && EverydayPhrasePatterns.DONG_OK_OKE_OKIE.matcher(f).matches())
            step = PhraseStep.as(EverydayPhraseCommands.XAC_NHAN_XOA_KHOAN);
        if (step == null && EverydayPhrasePatterns.DONG_OK_OKE_OKIE_2.matcher(f).matches()) {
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
        if (step == null && EverydayPhrasePatterns.AM.matcher(f).matches() && clockQuestion(f, now, user) != null) step = PhraseStep.say(clockQuestion(f, now, user));
        if (step == null) step = agendaPhraseTranslator.agenda(user, account, s, f, low, now);
        if (step == null) step = expenseQuestionTranslator.questions(user, account, s, f, low, now.toLocalDate());
        if (step == null) step = notePhraseTranslator.notebook(uid, s, f, low);
        if (step == null) step = moneyPhraseTranslator.money(uid, account, s, f, low, question, now.toLocalDate());
        if (step == null && !text.equals(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "))) return PhraseStep.as(text);
        return step == null ? PhraseStep.NONE : step;
    }

    private static PhraseStep teaching(String s, String f) {
        var m = EverydayPhrasePatterns.TU_GIO_NAY_KHI.matcher(f);
        if (!m.matches()) return null;
        return PhraseStep.say(EverydayPhraseMessages.DE_DAY_MINH_CACH_NOI.formatted(EverydayPhrasePatterns.TEACHING_PATTERN.matcher(s.substring(m.start(1), m.end(1))).replaceAll(""), s.substring(m.start(2), m.end(2))));
    }

    private static final Map<String, String> ZONES = Map.ofEntries(Map.entry("nhat", "Asia/Tokyo"), Map.entry("nhat ban", "Asia/Tokyo"), Map.entry("tokyo", "Asia/Tokyo"),
            Map.entry("han quoc", "Asia/Seoul"), Map.entry("han", "Asia/Seoul"), Map.entry("seoul", "Asia/Seoul"), Map.entry("trung quoc", "Asia/Shanghai"), Map.entry("bac kinh", "Asia/Shanghai"),
            Map.entry("dai loan", "Asia/Taipei"), Map.entry("singapore", "Asia/Singapore"), Map.entry("thai lan", "Asia/Bangkok"), Map.entry("an do", "Asia/Kolkata"), Map.entry("dubai", "Asia/Dubai"),
            Map.entry("anh", "Europe/London"), Map.entry("london", "Europe/London"), Map.entry("luan don", "Europe/London"), Map.entry("phap", "Europe/Paris"), Map.entry("paris", "Europe/Paris"),
            Map.entry("duc", "Europe/Berlin"), Map.entry("berlin", "Europe/Berlin"), Map.entry("nga", "Europe/Moscow"), Map.entry("moscow", "Europe/Moscow"),
            Map.entry("new york", "America/New_York"), Map.entry("los angeles", "America/Los_Angeles"), Map.entry("california", "America/Los_Angeles"),
            Map.entry("sydney", "Australia/Sydney"), Map.entry("melbourne", "Australia/Melbourne"));

    /** Trả lời câu hỏi giờ, thứ, ngày dương, ngày âm. Null nếu câu không hỏi những thứ này. */
    private static String clockQuestion(String f, LocalDateTime now, AppUser user) {
        String q = EverydayPhrasePatterns.VAY_THE_NHI_ROI.matcher(EverydayPhrasePatterns.NAY_BOT_BAN_OI.matcher(f).replaceFirst("")).replaceFirst("").strip();
        var time = EverydayPhrasePatterns.BAY_GIO_HIEN_TAI.matcher(q);
        if (time.matches() && !q.equals(ConversationWords.GIO) && !q.equals(ConversationWords.THOI_GIAN)) {
            String place = time.group(1) != null ? time.group(1) : time.group(2) != null ? time.group(2) : time.group(3);
            if (place == null || EverydayPhrasePatterns.VIETNAM.matcher(place).matches()) return EverydayPhraseMessages.BAY_GIO_LA.formatted(VnFormat.time(now.toLocalTime()), (place == null ? "." : EverydayPhraseMessages.GIO_VIET_NAM));
            String zone = ZONES.get(place);
            if (zone == null) return EverydayPhraseMessages.MINH_CHUA_BIET_GIO_NOI.formatted(VnFormat.time(now.toLocalTime()));
            var there = now.atZone(user.zone()).withZoneSameInstant(ZoneId.of(zone));
            return EverydayPhraseMessages.DO_DANG_LA.formatted(VnFormat.time(there.toLocalTime()), VnFormat.dayName(there.getDayOfWeek()), EverydayText.DAY.format(there));
        }
        LocalDate today = now.toLocalDate();
        if (EverydayPhrasePatterns.HOM_NAY_BUA_LA.matcher(q).matches()) {
            var moon = LunarCalendar.fromSolar(today);
            return EverydayPhraseMessages.HOM_NAY_LA_THANG_AM.formatted(EverydayText.DAY.format(today), (moon.day() <= 10 ? EverydayPhraseMessages.MUNG : EverydayPhraseMessages.NGAY), moon.day(), (moon.month() == 1 ? EverydayPhraseMessages.GIENG : moon.month() == 12 ? EverydayPhraseMessages.CHAP : moon.month()), (moon.leap() ? EverydayPhraseMessages.NHUAN : ""));
        }
        if (EverydayPhrasePatterns.HOM_NAY_BUA_LA_2.matcher(q).matches())
            return EverydayPhraseMessages.HOM_NAY_LA.formatted(VnFormat.dayName(now.getDayOfWeek()), EverydayText.DAY.format(now));
        // "ngày 15/8 là thứ mấy", "còn bao nhiêu ngày nữa tới Tết"
        var which = EverydayPhrasePatterns.LA_ROI_VAO_THU.matcher(q);
        if (which.matches()) {
            LocalDate day = named(which.group(1), today);
            if (day != null) return VnFormat.dayName(day.getDayOfWeek()) + ", " + EverydayText.DAY.format(day) + ".";
        }
        var left = EverydayPhrasePatterns.CON_BAO_NHIEU_MAY.matcher(q);
        if (left.matches()) {
            LocalDate day = named(left.group(1) != null ? left.group(1) : left.group(2), today);
            if (day != null) return EverydayPhraseMessages.CON_NGAY_NUA_VAO.formatted(ChronoUnit.DAYS.between(today, day), VnFormat.dayName(day.getDayOfWeek()), EverydayText.DAY.format(day));
        }
        return null;
    }

    private static LocalDate named(String phrase, LocalDate today) {
        if (EverydayPhrasePatterns.TET_AM_NGUYEN_DAN.matcher(phrase).matches()) return LunarCalendar.onOrAfter(1, 1, today);
        if (EverydayPhrasePatterns.TRUNG_THU_TET.matcher(phrase).matches()) return LunarCalendar.onOrAfter(15, 8, today);
        if (EverydayPhrasePatterns.RAM_THANG_NAY_TOI.matcher(phrase).matches()) return LunarCalendar.onOrAfter(15, 0, today);
        String date = EverydayPhrasePatterns.NOEL_GIANG_SINH.matcher(phrase).matches() ? "25/12" : EverydayPhrasePatterns.TET_TAY_DUONG_LICH.matcher(phrase).matches() ? "1/1" : EverydayPhrasePatterns.QUOC_KHANH.matcher(phrase).matches() ? "2/9" : phrase;
        if (!EverydayPhrasePatterns.NGAY_THANG_NAM_NAY.matcher(date).matches()) {
            var wd = EverydayPhrasePatterns.NGAY_THU_HAI_BA.matcher(phrase);
            if (!wd.matches()) return null;
            int d = wd.group(2) != null ? 7 : EverydayText.weekday(wd.group(1));
            return wd.group(3) != null && EverydayPhrasePatterns.TUAN_SAU_TOI.matcher(wd.group(3)).matches() ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                    : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        }
        return EverydayText.onDate(EverydayPhrasePatterns.NAMED_PATTERN.matcher(date).matches() ? "ngay " + date : date, today);
    }

    @Override
    public PhraseStep late(UserContext ctx, String raw) {
        AppUser user = ctx.user();
        long account = ctx.account().getId();
        String s = EverydayTextPatterns.TAIL.matcher(EverydayTextPatterns.HEAD.matcher(EverydayPhrasePatterns.PICK_PATTERN.matcher(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ")).replaceFirst("")).replaceFirst("")).replaceFirst("").strip();
        String f = ChatLanguage.fold(s), low = TextNormalizer.lower(s);
        var now = time.nowIn(user.zone());
        if (s.isEmpty()) return PhraseStep.NONE;
        // Tính nhanh, ngày giờ
        var math = EverydayPhrasePatterns.CONG_TRU_NHAN_CHIA.matcher(f);
        if (math.matches()) {
            var a = new BigDecimal(math.group(1).replace(',', '.'));
            var b = new BigDecimal(math.group(3).replace(',', '.'));
            if (EverydayPhrasePatterns.CHIA.matcher(math.group(2)).matches() && b.signum() == 0) return PhraseStep.say(EverydayPhraseMessages.KHONG_CHIA_DUOC_CHO_0);
            var r = switch (math.group(2)) { case "+", "cong" -> a.add(b); case "-", "tru" -> a.subtract(b); case "/", ":", "chia" -> a.divide(b, 4, RoundingMode.HALF_UP); default -> a.multiply(b); };
            return PhraseStep.say("= " + r.stripTrailingZeros().toPlainString().replace('.', ','));
        }
        var clock = clockQuestion(f, now, user);
        if (clock != null) return PhraseStep.say(clock);
        if (EverydayPhrasePatterns.XONG_ROI_HET_VIEC.matcher(f).matches()) {
            var recent = conversationMemoryService.recent(account);
            var owed = financeFocusService.balances(user.getId());
            var item = RecentKind.DEBT.equals(recent.last()) && recent.reminder() != null ? reminders.upcoming(user.getId()).stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null) : null;
            if (item != null && !owed.isEmpty()) {
                var debt = financeFocusService.lastBalance(user.getId(), account).orElse(owed.getFirst());
                return PhraseStep.say(EverydayPhraseMessages.BAN_XONG_VIEC_NAO_NHAN.formatted(item.getContent(), VnFormat.when(EverydayText.at(item, user), now.toLocalDate()), item.getContent().toLowerCase(Locale.ROOT), (debt.receivable() ? EverydayPhraseMessages.NO_BAN_NHAN_TRA_HET.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name())
                        : EverydayPhraseMessages.BAN_NO_NHAN_DA_TRA.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name()))));
            }
        }
        if (EverydayPhrasePatterns.OK_OKE_OKIE_OKI.matcher(f).matches() || f.contains(" ") && EverydayPhrasePatterns.SMALL_TALK.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.LATE_TEXT);
        if (EverydayPhrasePatterns.DONG_XAC_NHAN_HUY.matcher(f).matches())
            return PhraseStep.say(EverydayPhraseMessages.HIEN_KHONG_CO_GI_DANG);
        // Trò chuyện
        if (EverydayPhrasePatterns.OK_OKE_DA_VANG.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.KHONG_CO_GI_DAU_CAN);
        if (EverydayPhrasePatterns.XIN_CHAO_HELLO_HI.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.CHAO_BAN_HOM_NAY_CAN);
        if (EverydayPhrasePatterns.TAM_BIET_BYE_HEN.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.TAM_BIET_BAN_NHE);
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LA.matcher(f).matches()) return PhraseStep.say(EverydayPhraseMessages.MINH_LA_BOT_NHAC_VIEC);
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LAM.matcher(f).matches())
            return PhraseStep.say(EverydayPhraseMessages.MINH_GIUP_DUOC_NHAC_VIEC);
        if (EverydayPhrasePatterns.LAM_SAO_MANG_RANG.matcher(f).matches())
            return PhraseStep.say(EverydayPhraseMessages.BAN_NHAN_GHI_NOI_DUNG);
        if (EverydayPhrasePatterns.KE_NOI_CHUYEN_CAU.matcher(f).matches())
            return PhraseStep.say(EverydayPhraseMessages.VI_SAO_CUON_LICH_HAY);
        if (EverydayPhrasePatterns.HOM_NAY_MINH_TOI.matcher(low).matches())
            return PhraseStep.say(EverydayPhraseMessages.NGHE_CO_VE_HOM_NAY);
        if (EverydayPhrasePatterns.BAT_TAT_MO_DONG.matcher(f).matches())
            return PhraseStep.say(EverydayPhraseMessages.VIEC_NAY_MINH_CHUA_LAM);
        // Điều vừa kể về mình hoặc người thân, không có từ "lưu"
        boolean asks = raw.strip().endsWith("?") || EverydayPhrasePatterns.GI_NAO_DAU_MAY.matcher(f).matches();
        if (asks) {
            var m = EverydayPhrasePatterns.KHONG_AN_DUOC_KIENG.matcher(f);
            if (m.matches()) return PhraseStep.as(EverydayPhraseCommands.TIM_DI_UNG.formatted((EverydayPhrasePatterns.MINH_TOI_TUI_EM.matcher(m.group(1)).matches() ? "" : s.substring(0, m.end(1)) + " ")));
            m = EverydayPhrasePatterns.THICH_AN_UONG_MAU.matcher(f);
            if (m.matches()) return PhraseStep.as(EverydayPhraseCommands.TIM_THICH.formatted(s.substring(0, m.end(1))));
            m = EverydayPhrasePatterns.HOC_LAM_LOP_TRUONG.matcher(f);
            if (m.matches()) return PhraseStep.as("/tim " + s.substring(0, m.end(2)));
            return PhraseStep.NONE;
        }
        String subject = EverydayPhraseMessages.VO_CHONG_CON_TRAI_GAI;
        var about = EverydayPhrasePatterns.factAbout(subject);
        // "Con gái tên Bống": chữ đầu câu viết hoa vẫn là từ chỉ người thân
        if (about.matcher(s).matches() || about.matcher(s.substring(0, 1).toLowerCase(Locale.ROOT) + s.substring(1)).matches()
                || EverydayPhrasePatterns.LATE_PATTERN_2_30_GUI_DE.matcher(low).matches() && !EverydayPhrasePatterns.MAI_HOM_NAY_NHAC.matcher(f).matches()
                || EverydayPhrasePatterns.BE_CAO_NANG.matcher(low).matches())
            return PhraseStep.as("ghi: " + s);
        return PhraseStep.NONE;
    }
}
