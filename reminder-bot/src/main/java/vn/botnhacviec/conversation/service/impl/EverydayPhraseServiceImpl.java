package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.conversation.service.PhraseTranslationService;
import vn.botnhacviec.conversation.dto.EarlySentence;
import vn.botnhacviec.conversation.service.SmallTalkService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayPhraseCommands;
import vn.botnhacviec.conversation.constants.EverydayPhraseMessages;
import vn.botnhacviec.conversation.constants.EverydayPhrasePatterns;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.dto.ChoiceList;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.ProposedReminder;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.FollowUpService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.constants.PlainTalkMessages;
import vn.botnhacviec.language.constants.PlainTalkPatterns;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EverydayPhraseServiceImpl implements EverydayPhraseService {

    private final ConversationFocusService focus;
    private final ReminderService reminders;
    public final VietnameseTimeParser parser;
    private final ExpenseConversationService spending;
    public final ShownItemMemoryService shownItemMemoryService;
    private final FollowUpService follow;
    private final TimeProvider time;

    private final ConversationMemoryService conversationMemoryService;
    private final SmallTalkService smallTalk;
    private final PhraseTranslationService translations;

    public EverydayPhraseServiceImpl(ConversationFocusService focus, ReminderService reminders, VietnameseTimeParser parser,
            ExpenseConversationService spending, ShownItemMemoryService shownItemMemoryService, TimeProvider time,
            ConversationMemoryService conversationMemoryService, FollowUpService follow, SmallTalkService smallTalk,
            PhraseTranslationService translations) {
        this.translations = translations;
        this.smallTalk = smallTalk;
        this.conversationMemoryService = conversationMemoryService;
        this.focus = focus;
        this.reminders = reminders;
        this.parser = parser;
        this.spending = spending;
        this.shownItemMemoryService = shownItemMemoryService;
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
        turn.f = EverydayPhrasePatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
        turn.n = turn.o.items().size();
        var m = EverydayPhrasePatterns.PICK.matcher(turn.f);
        if (m.matches()) {
            int i = switch (m.group(1)) { case ConversationWords.MOT, ConversationWords.NHAT, ConversationWords.DAU,
                    ConversationWords.DAU_TIEN -> 1;
                    case ConversationWords.HAI -> 2;
                    case ConversationWords.BA -> 3;
                    case ConversationWords.BON, ConversationWords.TU -> 4;
                    case ConversationWords.NAM -> 5;
                    case ConversationWords.GIUA -> (turn.n + 1) / 2;
                    case ConversationWords.CUOI, ConversationWords.CUOI_CUNG -> turn.n; default -> Integer.parseInt(m.group(1)); };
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
        for (int i = 0; i < turn.n; i++) if (turn.o.items().get(i).label().startsWith(EverydayPhraseMessages.CHI)) spend = i;
        else if (turn.o.items().get(i).label().startsWith(EverydayPhraseMessages.THU)) earn = i;
        if (spend >= 0 && earn >= 0) {
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN.matcher(turn.f).matches()) return Decision.of(run(turn.ctx, turn.o.items().get(spend).text()));
            if (EverydayPhrasePatterns.MINH_TOI_LA_KHOAN_2.matcher(turn.f).matches()) return Decision.of(run(turn.ctx, turn.o.items().get(earn).text()));
        }
        return Decision.next();
    }

    /** Chọn bằng tên của gợi ý. */
    private Decision<PhraseStep> byLabel(PickTurn turn) {
        var named = turn.o.items().stream().filter(x -> turn.f.length() >= 3
                && EverydayPhrasePatterns.NOT_DATE_CHARS.matcher(ChatLanguage.fold(x.label())).replaceAll("").strip().concat(" ")
                .startsWith(turn.f + " ") && !EverydayPhrasePatterns.THU.matcher(turn.f).matches()).toList();
        if (named.size() == 1) return Decision.of(run(turn.ctx, named.getFirst().text()));
        if (turn.o.template() != null && EverydayPhrasePatterns.NGAY_HOM_QUA_KIA.matcher(turn.f)
                .matches()) return Decision.of(run(turn.ctx, turn.o.template().replace("{}", turn.raw.strip())));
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
        return Decision.firstOf(new EarlySentence(ctx, raw, quoted), null,
                this::answerChoice, this::notOurs, this::readSentence, this::answerWaiting, this::followUp, translations::translate);
    }

    /** Đang chờ chọn một trong các gợi ý, hoặc chờ đồng ý xóa. */
    private Decision<PhraseStep> answerChoice(EarlySentence turn) {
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
            String said = EverydayPhrasePatterns.ENDING_STOPS.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
            if (EverydayPhrasePatterns.UH_OK_OKE_OKIE.matcher(said).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.XAC_NHAN_XOA));
            if (EverydayPhrasePatterns.CHAC_CHAN_ROI_MA.matcher(said).matches()) return Decision.of(PhraseStep.as("ok"));
            if (EverydayPhrasePatterns.NHAM_THOI_KHONG_KHOAN.matcher(said).matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.HUY));
        }
        return Decision.next();
    }

    /** Tin dán từ nơi khác, câu lệnh, câu đang trả lời bước sửa: để nguyên. */
    private Decision<PhraseStep> notOurs(EarlySentence turn) {
        var notice = PlainTalkDetector.replyToPastedNotice(turn.raw);
        if (notice.isPresent()) return Decision.of(PhraseStep.say(notice.get()));
        // Đang chờ trả lời một bước sửa hoặc xóa: để nguyên cho bước đó.
        if (turn.raw.startsWith("/") || turn.raw.contains("\n") || turn.raw.length() > ConversationLimits.MAX_PHRASE_TEXT
                || shownItemMemoryService.waiting(turn.account)) {
            focus.clear(turn.account, FocusSlot.WAITING_FOR_TIME);
            focus.clear(turn.account, FocusSlot.PROPOSED_REMINDER);
            return Decision.of(PhraseStep.NONE);
        }
        turn.text = TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " ");
        var sameDay = EverydayPhrasePatterns.HOM_DO_NGAY_AY.matcher(turn.text);
        if (!turn.quoted && sameDay.find() && EverydayTextPatterns.CLOCKISH.matcher(turn.text).find()
                && conversationMemoryService.recent(turn.account).reminder() != null) {
            var item = reminders.any(turn.user.getId(), conversationMemoryService.recent(turn.account).reminder());
            if (item.isPresent()) turn.text = turn.text.substring(0, sameDay.start()) + EverydayText.at(item.get(), turn.user)
                    .format(DateTimeFormatter.ofPattern("d/M/yyyy")) + turn.text.substring(sameDay.end());
        }
        return Decision.next();
    }

    /** Bỏ lời chào và tiếng đệm rồi xem có phải câu dành cho bộ khác không. */
    private Decision<PhraseStep> readSentence(EarlySentence turn) {
        turn.s = Rewrite.apply(turn.text,
                Rewrite.first(EverydayPhrasePatterns.ENDING_PUNCTUATION, ""),
                Rewrite.first(EverydayTextPatterns.HEAD, ""),
                Rewrite.first(EverydayTextPatterns.TAIL, "")).strip();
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
    private Decision<PhraseStep> answerWaiting(EarlySentence turn) {
        turn.uid = turn.user.getId();
        turn.now = time.nowIn(turn.user.zone());

        var waiting = focus.get(turn.account, FocusSlot.WAITING_FOR_TIME, WaitingReminder.class);
        if (waiting != null) {
            focus.clear(turn.account, FocusSlot.WAITING_FOR_TIME);
            var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(turn.s)), turn.now);
            if (!turn.question && only.ok() && only.content()
                    .isBlank()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(turn.s, waiting.content())));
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
    private Decision<PhraseStep> answerProposed(EarlySentence turn, ProposedReminder proposed) {
        focus.clear(turn.account, FocusSlot.PROPOSED_REMINDER);
        if (EverydayPhrasePatterns.UH_OK_OKE_OKIE_2.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI_2.formatted(proposed.text())));
        if (EverydayPhrasePatterns.KHONG_THOI_KHOI_HUY.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(EverydayPhraseMessages.DUOC_MINH_KHONG_DAT_LICH));
        // Chỉ gửi giờ hoặc ngày khác: giữ phần còn lại của lịch vừa đề nghị
        String when = TimeWords.normalize(EverydayPhrasePatterns.THOI_DOI_SUA_CHUYEN.matcher(turn.s).replaceFirst(""), turn.now.toLocalDate());
        String said = FollowUpServiceImpl.onlyTime(turn.s, turn.now.toLocalDate());
        if (said != null) when = said;
        var only = parser.parse(ChatLanguage.reminder(EverydayPhraseMessages.NHAC.formatted(when)), turn.now);
        if (!turn.question && only.ok() && only.content().isBlank() && proposed.at() != null && only.recurrence() == null) {
            var old = LocalDateTime.parse(proposed.at());
            boolean dated = EverydayTextPatterns.DATEISH.matcher(when).find();
            boolean timed = EverydayTextPatterns.CLOCKISH.matcher(when).find() || EverydayTextPatterns.PERIODISH.matcher(when).find();
            var clock = !timed ? old.toLocalTime() : EverydayTextPatterns.PERIODISH.matcher(when).find() ? only.eventAt().toLocalTime()
                    : EverydayText.near(only.eventAt().toLocalTime(), when, old.toLocalTime());
            var at = (dated ? only.eventAt().toLocalDate() : old.toLocalDate()).atTime(clock);
            if (!at.isAfter(turn.now)) return Decision.of(PhraseStep.say(EverydayPhraseMessages.GIO_NAY_DA_QUA_ROI));
            return Decision.of(PhraseStep.as(EverydayPhraseCommands.NHAC_TOI.formatted(
                    at.format(DateTimeFormatter.ofPattern("H'h'mm d/M/yyyy")), proposed.task())));
        }
        return Decision.next();
    }

    /** Dạy bot, nói tiếp chuyện vừa rồi, đồng ý một việc đang chờ. */
    private Decision<PhraseStep> followUp(EarlySentence turn) {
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

    private static PhraseStep teaching(String s, String f) {
        var m = EverydayPhrasePatterns.TU_GIO_NAY_KHI.matcher(f);
        if (!m.matches()) return null;
        return PhraseStep.say(EverydayPhraseMessages.DE_DAY_MINH_CACH_NOI.formatted(
                EverydayPhrasePatterns.QUOTE_MARKS.matcher(s.substring(m.start(1), m.end(1))).replaceAll(""),
                s.substring(m.start(2), m.end(2))));
    }

    @Override
    public PhraseStep late(UserContext ctx, String raw) {
        return smallTalk.late(ctx, raw);
    }

}
