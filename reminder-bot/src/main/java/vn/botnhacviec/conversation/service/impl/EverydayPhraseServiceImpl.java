package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayPhraseCommands;
import vn.botnhacviec.conversation.constants.EverydayPhraseMessages;
import vn.botnhacviec.conversation.constants.EverydayPhrasePatterns;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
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
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.constants.PlainTalkMessages;
import vn.botnhacviec.language.constants.PlainTalkPatterns;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.LunarCalendar;
import vn.botnhacviec.language.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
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
        return Decision.firstOf(new PickTurn(ctx, account, o, raw), null,
                this::byNumber, this::bySpendOrEarn, this::byLabel);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PickTurn {
        private final UserContext ctx;
        private final long account;
        private final ChoiceList o;
        private final String raw;
        private String f;
        private int n;

        private PickTurn(UserContext ctx, long account, ChoiceList o, String raw) {
            this.ctx = ctx;
            this.account = account;
            this.o = o;
            this.raw = raw;
        }
    }

    /** Chọn bằng số: "1", "cái thứ hai". */
    private Decision<PhraseStep> byNumber(PickTurn turn) {
        turn.f = EverydayPhrasePatterns.PICK_PATTERN.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
        turn.n = turn.o.items().size();
        var m = EverydayPhrasePatterns.PICK.matcher(turn.f);
        if (m.matches()) {
            int i = switch (m.group(1)) { case ConversationWords.MOT, ConversationWords.NHAT, ConversationWords.DAU, ConversationWords.DAU_TIEN -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.BON, ConversationWords.TU -> 4; case ConversationWords.NAM -> 5; case ConversationWords.GIUA -> (turn.n + 1) / 2; case ConversationWords.CUOI, ConversationWords.CUOI_CUNG -> turn.n; default -> Integer.parseInt(m.group(1)); };
            if (i >= 1 && i <= turn.n) return Decision.of(run(turn.ctx, turn.o.items().get(i - 1).text()));
            focus.put(turn.account, FocusSlot.CHOICES, turn.o, time.now().getEpochSecond() + TalkTimeouts.CHOICE_SECONDS);
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.KHONG_CO_LUA_CHON_BAN.formatted(m.group(1), turn.n)));
        }
        if (EverydayPhrasePatterns.KHONG_PHAI_KO_CAI.matcher(turn.f).matches()) {
            spending.clear(turn.account);
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.DUOC_MINH_BO_QUA_CHUA));
        }
        return Decision.next();
    }

    /** Chọn bằng "chi" hoặc "thu". */
    private Decision<PhraseStep> bySpendOrEarn(PickTurn turn) {
        int spend = -1;
        int earn = -1;
        for (int i = 0; i < turn.n; i++) if (turn.o.items().get(i).label().startsWith(EverydayPhraseMessages.CHI)) spend = i; else if (turn.o.items().get(i).label().startsWith(EverydayPhraseMessages.THU)) earn = i;
        if (spend >= 0 && earn >= 0) {
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN.matcher(turn.f).matches()) return Decision.of(run(turn.ctx, turn.o.items().get(spend).text()));
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN_2.matcher(turn.f).matches()) return Decision.of(run(turn.ctx, turn.o.items().get(earn).text()));
        }
        return Decision.next();
    }

    /** Chọn bằng tên của gợi ý. */
    private Decision<PhraseStep> byLabel(PickTurn turn) {
        var named = turn.o.items().stream().filter(x -> turn.f.length() >= 3 && EverydayPhrasePatterns.PICK_PATTERN_2.matcher(ChatLanguage.fold(x.label())).replaceAll("").strip().concat(" ").startsWith(turn.f + " ") && !EverydayPhrasePatterns.THU.matcher(turn.f).matches()).toList();
        if (named.size() == 1) return Decision.of(run(turn.ctx, named.getFirst().text()));
        if (turn.o.template() != null && EverydayPhrasePatterns.NGAY_HOM_QUA_KIA.matcher(turn.f).matches()) return Decision.of(run(turn.ctx, turn.o.template().replace("{}", turn.raw.strip())));
        return Decision.of(null);
    }

    private PhraseStep run(UserContext ctx, String text) {
        var step = early(ctx, text);
        return step.equals(PhraseStep.NONE) ? PhraseStep.as(text) : step;
    }

    @Override
    public PhraseStep early(UserContext ctx, String raw) { return early(ctx, raw, false); }

    @Override
    public PhraseStep early(UserContext ctx, String raw, boolean quoted) {
        return Decision.firstOf(new EarlyTurn(ctx, raw, quoted), null,
                this::answerChoice, this::notOurs, this::readSentence, this::answerWaiting, this::followUp, this::translate);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class EarlyTurn {
        private final UserContext ctx;
        private final String raw;
        private final boolean quoted;
        private AppUser user;
        private long account;
        private String text;
        private String s;
        private String f;
        private String low;
        private boolean question;
        private long uid;
        private LocalDateTime now;
        private PhraseStep step;

        private EarlyTurn(UserContext ctx, String raw, boolean quoted) {
            this.ctx = ctx;
            this.raw = raw;
            this.quoted = quoted;
        }
    }

    /** Đang chờ chọn một trong các gợi ý, hoặc chờ đồng ý xóa. */
    private Decision<PhraseStep> answerChoice(EarlyTurn turn) {
        turn.user = turn.ctx.user();
        turn.account = turn.ctx.account().getId();
        var options = focus.get(turn.account, FocusSlot.CHOICES, ChoiceList.class);
        if (options != null) {
            focus.clear(turn.account, FocusSlot.CHOICES);
            var step = turn.raw.contains("\n") ? null : pick(turn.ctx, turn.account, options, turn.raw);
            if (step != null) return Decision.of(step);
        }
        // Đồng ý xóa bằng câu có nói rõ là xóa. "ok", "ừ" trơn vẫn chưa đủ, vì xóa rồi không lấy lại được.
        if (shownItemMemoryService.confirming(turn.account)) {
            String said = EverydayPhrasePatterns.EARLY_PATTERN.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
            if (EverydayPhrasePatterns.UH_OK_OKE_OKIE.matcher(said).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.XAC_NHAN_XOA));
            if (EverydayPhrasePatterns.CHAC_CHAN_ROI_MA.matcher(said).matches()) return Decision.of(PhraseStep.as("ok"));
            if (EverydayPhrasePatterns.NHAM_THOI_KHONG_KHOAN.matcher(said).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.HUY));
        }
        return Decision.next();
    }

    /** Tin dán từ nơi khác, câu lệnh, câu đang trả lời bước sửa: để nguyên. */
    private Decision<PhraseStep> notOurs(EarlyTurn turn) {
        var notice = PlainTalkDetector.replyToPastedNotice(turn.raw);
        if (notice.isPresent()) return Decision.of(PhraseStep.say(notice.get()));
        // Đang chờ trả lời một bước sửa hoặc xóa: để nguyên cho bước đó.
        if (turn.raw.startsWith("/") || turn.raw.contains("\n") || turn.raw.length() > ConversationLimits.MAX_PHRASE_TEXT || shownItemMemoryService.waiting(turn.account)) {
            focus.clear(turn.account, FocusSlot.WAITING_FOR_TIME);
            focus.clear(turn.account, FocusSlot.PROPOSED_REMINDER);
            return Decision.of(PhraseStep.NONE);
        }
        turn.text = TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " ");
        var sameDay = EverydayPhrasePatterns.HOM_DO_NGAY_AY.matcher(turn.text);
        if (!turn.quoted && sameDay.find() && EverydayTextPatterns.CLOCKISH.matcher(turn.text).find() && conversationMemoryService.recent(turn.account).reminder() != null) {
            var item = reminders.any(turn.user.getId(), conversationMemoryService.recent(turn.account).reminder());
            if (item.isPresent()) turn.text = turn.text.substring(0, sameDay.start()) + EverydayText.at(item.get(), turn.user).format(DateTimeFormatter.ofPattern("d/M/yyyy")) + turn.text.substring(sameDay.end());
        }
        return Decision.next();
    }

    /** Bỏ lời chào và tiếng đệm rồi xem có phải câu dành cho bộ khác không. */
    private Decision<PhraseStep> readSentence(EarlyTurn turn) {
        turn.s = EverydayTextPatterns.TAIL.matcher(EverydayTextPatterns.HEAD.matcher(EverydayPhrasePatterns.PICK_PATTERN.matcher(turn.text).replaceFirst("")).replaceFirst("")).replaceFirst("").strip();
        if (turn.s.isEmpty()) return Decision.of(PhraseStep.NONE);
        turn.f = ChatLanguage.fold(turn.s);
        turn.low = TextNormalizer.lower(turn.s);
        // Trả lời đúng một khoản cũ: bộ thu chi biết đó là khoản nào
        if (turn.quoted && EverydayPhrasePatterns.THOI_SUA_DOI_THANH.matcher(turn.f).matches()) return Decision.of(PhraseStep.NONE);
        turn.question = turn.raw.strip().endsWith("?");
        if (!turn.question && PlainTalkDetector.dependsOnWeather(turn.s)) return Decision.of(PhraseStep.say(PlainTalkMessages.WEATHER_CONDITION));
        if (PlainTalkPatterns.ASK_ALLOWANCE_FOLDED.matcher(turn.f).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NGAN_SACH_THANG_NAY));
        return Decision.next();
    }

    /** Bot đang chờ giờ, hoặc vừa đề nghị một lịch. */
    private Decision<PhraseStep> answerWaiting(EarlyTurn turn) {
        turn.uid = turn.user.getId();
        turn.now = time.nowIn(turn.user.zone());

        var waiting = focus.get(turn.account, FocusSlot.WAITING_FOR_TIME, WaitingReminder.class);
        if (waiting != null) {
            focus.clear(turn.account, FocusSlot.WAITING_FOR_TIME);
            var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(turn.s)), turn.now);
            if (!turn.question && only.ok() && only.content().isBlank()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(turn.s, waiting.content())));
            String said = FollowUpServiceImpl.onlyTime(turn.s, turn.now.toLocalDate());
            if (!turn.question && said != null) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(said, waiting.content())));
        }
        var proposed = focus.get(turn.account, FocusSlot.PROPOSED_REMINDER, ProposedReminder.class);
        if (proposed != null) {
            var answerProposedDone = answerProposed(turn, proposed);
            if (answerProposedDone.decided()) return answerProposedDone;
        }
        return Decision.next();
    }

    /** Trả lời lịch bot vừa đề nghị: đồng ý, từ chối, hoặc đổi giờ. */
    private Decision<PhraseStep> answerProposed(EarlyTurn turn, ProposedReminder proposed) {
        focus.clear(turn.account, FocusSlot.PROPOSED_REMINDER);
        if (EverydayPhrasePatterns.UH_OK_OKE_OKIE_2.matcher(turn.f).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI_2.formatted(proposed.text())));
        if (EverydayPhrasePatterns.KHONG_THOI_KHOI_HUY.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.DUOC_MINH_KHONG_DAT_LICH));
        // Chỉ gửi giờ hoặc ngày khác: giữ phần còn lại của lịch vừa đề nghị
        String when = TimeWords.normalize(EverydayPhrasePatterns.THOI_DOI_SUA_CHUYEN.matcher(turn.s).replaceFirst(""), turn.now.toLocalDate());
        String said = FollowUpServiceImpl.onlyTime(turn.s, turn.now.toLocalDate());
        if (said != null) when = said;
        var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(when)), turn.now);
        if (!turn.question && only.ok() && only.content().isBlank() && proposed.at() != null && only.recurrence() == null) {
            var old = LocalDateTime.parse(proposed.at());
            boolean dated = EverydayTextPatterns.DATEISH.matcher(when).find();
            boolean timed = EverydayTextPatterns.CLOCKISH.matcher(when).find() || EverydayTextPatterns.PERIODISH.matcher(when).find();
            var clock = !timed ? old.toLocalTime() : EverydayTextPatterns.PERIODISH.matcher(when).find() ? only.eventAt().toLocalTime() : EverydayText.near(only.eventAt().toLocalTime(), when, old.toLocalTime());
            var at = (dated ? only.eventAt().toLocalDate() : old.toLocalDate()).atTime(clock);
            if (!at.isAfter(turn.now)) return Decision.of(PhraseStep.say(EverydayPhraseMessages.GIO_NAY_DA_QUA_ROI));
            return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(at.format(DateTimeFormatter.ofPattern("H'h'mm d/M/yyyy")), proposed.task())));
        }
        return Decision.next();
    }

    /** Dạy bot, nói tiếp chuyện vừa rồi, đồng ý một việc đang chờ. */
    private Decision<PhraseStep> followUp(EarlyTurn turn) {
        if (EverydayPhrasePatterns.HOC_DAY_BOT_BAN.matcher(turn.f).matches()) return Decision.of(PhraseStep.NONE);
        turn.step = teaching(turn.s, turn.f);
        if (turn.step == null && !turn.quoted) turn.step = follow.apply(turn.ctx, turn.account, turn.s, turn.f, turn.now, turn.question);
        if (turn.step == null && ChatInputParser.notePrefix(turn.text).isPresent()) return Decision.of(PhraseStep.NONE);
        if (turn.step == null && spending.deletePending(turn.account) && EverydayPhrasePatterns.DONG_OK_OKE_OKIE.matcher(turn.f).matches())
            turn.step = PhraseStep.as(EverydayPhraseCommands.XAC_NHAN_XOA_KHOAN);
        if (turn.step == null && EverydayPhrasePatterns.DONG_OK_OKE_OKIE_2.matcher(turn.f).matches()) {
            var saved = spending.approveBatch(turn.uid, turn.account);
            if (saved.isPresent()) {
                conversationMemoryService.touchedBatch(turn.uid, turn.account, saved.get());
                return Decision.of(PhraseStep.say(saved.get()));
            }
        }
        return Decision.next();
    }

    /** Hỏi lần lượt từng bộ hiểu câu, bộ nào nhận thì dừng. */
    private Decision<PhraseStep> translate(EarlyTurn turn) {
        if (turn.step == null) turn.step = moneyPhraseTranslator.bought(turn.account, turn.s, turn.f);
        if (turn.step == null) turn.step = settingPhraseTranslator.settings(turn.f, turn.low);
        if (turn.step == null) turn.step = reminderPhraseTranslator.reminderEdits(turn.ctx, turn.account, turn.s, turn.f, turn.now, turn.question);
        if (turn.step == null) turn.step = moneyPhraseTranslator.moneyEdits(turn.user, turn.account, turn.s, turn.f, turn.now.toLocalDate(), turn.question);
        if (turn.step == null) turn.step = reminderPhraseTranslator.reminderCreation(turn.s, turn.f, turn.low, turn.now.toLocalDate());
        // "hôm nay âm lịch ngày mấy" có chữ "hôm nay… lịch" nên phải trả lời trước phần xem lịch
        if (turn.step == null && EverydayPhrasePatterns.AM.matcher(turn.f).matches() && clockQuestion(turn.f, turn.now, turn.user) != null) turn.step = PhraseStep.say(clockQuestion(turn.f, turn.now, turn.user));
        if (turn.step == null) turn.step = agendaPhraseTranslator.agenda(turn.user, turn.account, turn.s, turn.f, turn.low, turn.now);
        if (turn.step == null) turn.step = expenseQuestionTranslator.questions(turn.user, turn.account, turn.s, turn.f, turn.low, turn.now.toLocalDate());
        if (turn.step == null) turn.step = notePhraseTranslator.notebook(turn.uid, turn.s, turn.f, turn.low);
        if (turn.step == null) turn.step = moneyPhraseTranslator.money(turn.uid, turn.account, turn.s, turn.f, turn.low, turn.question, turn.now.toLocalDate());
        if (turn.step == null && !turn.text.equals(TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " "))) return Decision.of(PhraseStep.as(turn.text));
        return Decision.of(turn.step == null ? PhraseStep.NONE : turn.step);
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
        return Decision.firstOf(new LateTurn(ctx, raw), null,
                this::calculate, this::finished, this::smallTalk, this::rememberFact);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class LateTurn {
        private final UserContext ctx;
        private final String raw;
        private AppUser user;
        private long account;
        private String s;
        private String f;
        private String low;
        private LocalDateTime now;

        private LateTurn(UserContext ctx, String raw) {
            this.ctx = ctx;
            this.raw = raw;
        }
    }

    /** Tính nhanh, hỏi ngày giờ. */
    private Decision<PhraseStep> calculate(LateTurn turn) {
        turn.user = turn.ctx.user();
        turn.account = turn.ctx.account().getId();
        turn.s = EverydayTextPatterns.TAIL.matcher(EverydayTextPatterns.HEAD.matcher(EverydayPhrasePatterns.PICK_PATTERN.matcher(TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " ")).replaceFirst("")).replaceFirst("")).replaceFirst("").strip();
        turn.f = ChatLanguage.fold(turn.s);
        turn.low = TextNormalizer.lower(turn.s);
        turn.now = time.nowIn(turn.user.zone());
        if (turn.s.isEmpty()) return Decision.of(PhraseStep.NONE);
        // Tính nhanh, ngày giờ
        var math = EverydayPhrasePatterns.CONG_TRU_NHAN_CHIA.matcher(turn.f);
        if (math.matches()) {
            var a = new BigDecimal(math.group(1).replace(',', '.'));
            var b = new BigDecimal(math.group(3).replace(',', '.'));
            if (EverydayPhrasePatterns.CHIA.matcher(math.group(2)).matches() && b.signum() == 0) return Decision.of(PhraseStep.say(EverydayPhraseMessages.KHONG_CHIA_DUOC_CHO_0));
            var r = switch (math.group(2)) { case "+", "cong" -> a.add(b); case "-", "tru" -> a.subtract(b); case "/", ":", "chia" -> a.divide(b, 4, RoundingMode.HALF_UP); default -> a.multiply(b); };
            return Decision.of(PhraseStep.say("= " + r.stripTrailingZeros().toPlainString().replace('.', ',')));
        }
        var clock = clockQuestion(turn.f, turn.now, turn.user);
        if (clock != null) return Decision.of(PhraseStep.say(clock));
        return Decision.next();
    }

    /** "xong rồi", "ok" khi không có việc nào đang chờ. */
    private Decision<PhraseStep> finished(LateTurn turn) {
        if (EverydayPhrasePatterns.XONG_ROI_HET_VIEC.matcher(turn.f).matches()) {
            var recent = conversationMemoryService.recent(turn.account);
            var owed = financeFocusService.balances(turn.user.getId());
            var item = RecentKind.DEBT.equals(recent.last()) && recent.reminder() != null ? reminders.upcoming(turn.user.getId()).stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null) : null;
            if (item != null && !owed.isEmpty()) {
                var debt = financeFocusService.lastBalance(turn.user.getId(), turn.account).orElse(owed.getFirst());
                return Decision.of(PhraseStep.say(EverydayPhraseMessages.BAN_XONG_VIEC_NAO_NHAN.formatted(item.getContent(), VnFormat.when(EverydayText.at(item, turn.user), turn.now.toLocalDate()), item.getContent().toLowerCase(Locale.ROOT), (debt.receivable() ? EverydayPhraseMessages.NO_BAN_NHAN_TRA_HET.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name())
                        : EverydayPhraseMessages.BAN_NO_NHAN_DA_TRA.formatted(debt.name(), EverydayText.money(debt.amount()), debt.name())))));
            }
        }
        if (EverydayPhrasePatterns.OK_OKE_OKIE_OKI.matcher(turn.f).matches() || turn.f.contains(" ") && EverydayPhrasePatterns.SMALL_TALK.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.LATE_TEXT));
        if (EverydayPhrasePatterns.DONG_XAC_NHAN_HUY.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.HIEN_KHONG_CO_GI_DANG));
        return Decision.next();
    }

    /** Chào hỏi, cảm ơn, hỏi bot là ai. */
    private Decision<PhraseStep> smallTalk(LateTurn turn) {
        // Trò chuyện
        if (EverydayPhrasePatterns.OK_OKE_DA_VANG.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.KHONG_CO_GI_DAU_CAN));
        if (EverydayPhrasePatterns.XIN_CHAO_HELLO_HI.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.CHAO_BAN_HOM_NAY_CAN));
        if (EverydayPhrasePatterns.TAM_BIET_BYE_HEN.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.TAM_BIET_BAN_NHE));
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LA.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.MINH_LA_BOT_NHAC_VIEC));
        if (EverydayPhrasePatterns.BAN_BOT_MAY_LAM.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.MINH_GIUP_DUOC_NHAC_VIEC));
        if (EverydayPhrasePatterns.LAM_SAO_MANG_RANG.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.BAN_NHAN_GHI_NOI_DUNG));
        if (EverydayPhrasePatterns.KE_NOI_CHUYEN_CAU.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.VI_SAO_CUON_LICH_HAY));
        if (EverydayPhrasePatterns.HOM_NAY_MINH_TOI.matcher(turn.low).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.NGHE_CO_VE_HOM_NAY));
        if (EverydayPhrasePatterns.BAT_TAT_MO_DONG.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(EverydayPhraseMessages.VIEC_NAY_MINH_CHUA_LAM));
        return Decision.next();
    }

    /** Điều vừa kể về mình hoặc người thân, không có từ "lưu". */
    private Decision<PhraseStep> rememberFact(LateTurn turn) {
        // Điều vừa kể về mình hoặc người thân, không có từ "lưu"
        boolean asks = turn.raw.strip().endsWith("?") || EverydayPhrasePatterns.GI_NAO_DAU_MAY.matcher(turn.f).matches();
        if (asks) {
            var m = EverydayPhrasePatterns.KHONG_AN_DUOC_KIENG.matcher(turn.f);
            if (m.matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.TIM_DI_UNG.formatted((EverydayPhrasePatterns.MINH_TOI_TUI_EM.matcher(m.group(1)).matches() ? "" : turn.s.substring(0, m.end(1)) + " "))));
            m = EverydayPhrasePatterns.THICH_AN_UONG_MAU.matcher(turn.f);
            if (m.matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.TIM_THICH.formatted(turn.s.substring(0, m.end(1)))));
            m = EverydayPhrasePatterns.HOC_LAM_LOP_TRUONG.matcher(turn.f);
            if (m.matches()) return Decision.of(PhraseStep.as("/tim " + turn.s.substring(0, m.end(2))));
            return Decision.of(PhraseStep.NONE);
        }
        String subject = EverydayPhraseMessages.VO_CHONG_CON_TRAI_GAI;
        var about = EverydayPhrasePatterns.factAbout(subject);
        // "Con gái tên Bống": chữ đầu câu viết hoa vẫn là từ chỉ người thân
        if (about.matcher(turn.s).matches() || about.matcher(turn.s.substring(0, 1).toLowerCase(Locale.ROOT) + turn.s.substring(1)).matches()
                || EverydayPhrasePatterns.LATE_PATTERN_2_30_GUI_DE.matcher(turn.low).matches() && !EverydayPhrasePatterns.MAI_HOM_NAY_NHAC.matcher(turn.f).matches()
                || EverydayPhrasePatterns.BE_CAO_NANG.matcher(turn.low).matches())
            return Decision.of(PhraseStep.as("ghi: " + turn.s));
        return Decision.of(PhraseStep.NONE);
    }
}
