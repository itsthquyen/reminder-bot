package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.util.regex.Matcher;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class ReminderPhraseTranslatorImpl implements ReminderPhraseTranslator {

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
        var ordinal = ReminderPhraseTranslatorPatterns.CAI_SO_LICH_MUC.matcher(part == null ? "" : part);
        if (ordinal.find() && !items.isEmpty()) {
            int i = switch (ordinal.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU, ConversationWords.NHAT -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.CUOI -> items.size(); default -> Integer.parseInt(ordinal.group(1)); };
            return i >= 1 && i <= items.size() ? new Found(items.get(i - 1)) : new Ask(ReminderPhraseTranslatorMessages.KHONG_CO_LICH_SO_XEM.formatted(i));
        }
        String key = EverydayText.noun(part);
        if (!key.isEmpty()) {
            var hits = items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (hits.size() == 1) return new Found(hits.getFirst());
            if (hits.size() > 1) return new Ask(ReminderPhraseTranslatorMessages.CO_LICH_GIONG_BAN_NOI.formatted(hits.size(), key, list(hits, user)));
            return null;
        }
        if (recent.reminder() != null && (RecentKind.REMINDER.equals(recent.last()) || mentionsReminder)) {
            var hit = items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst();
            if (hit.isPresent()) return new Found(hit.get());
        }
        if (!mentionsReminder || items.isEmpty()) return null;
        return items.size() == 1 ? new Found(items.getFirst()) : new Ask(ReminderPhraseTranslatorMessages.BAN_MUON_DOI_LICH_NAO.formatted(list(items, user)));
    }

    private String list(List<Reminder> items, AppUser user) {
        var today = time.nowIn(user.zone()).toLocalDate();
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return String.join("\n", items.stream().limit(ConversationLimits.REMINDER_LINES).map(r -> (all.indexOf(r.getId()) + 1) + ". " + VnFormat.when(EverydayText.at(r, user), today) + " — " + r.getContent()).toList());
    }

    @Override
    public PhraseStep changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content) {
        var now = time.nowIn(user.zone());
        if (at != null && !at.isAfter(now)) return PhraseStep.say(ReminderPhraseTranslatorMessages.GIO_NAY_DA_QUA_ROI);
        var updated = reminders.change(user, r.getId(), at, rule, setRule, before, content);
        if (updated.isEmpty()) return PhraseStep.say(ReminderPhraseTranslatorMessages.LICH_NAY_KHONG_CON_CHO);
        var x = updated.get();
        shownItemMemoryService.reminder(account, x.getId());
        conversationMemoryService.touchedReminder(account, x.getId());
        return PhraseStep.say(ReminderPhraseTranslatorMessages.DA_SUA_LICH.formatted(x.getContent(), VnFormat.when(EverydayText.at(x, user), now.toLocalDate()), (x.recurrenceRule() == null ? "" : ReminderPhraseTranslatorMessages.LAP_LAI.formatted(x.recurrenceRule().describe())), (x.getRemindBeforeMinutes() == null ? "" : ReminderPhraseTranslatorMessages.NHAC_TRUOC.formatted(VnFormat.duration(x.getRemindBeforeMinutes()))), plans.conflict(user, EverydayText.at(x, user), x.getId())));
    }

    private static int minutes(String amount, String unit) {
        if (amount.startsWith(ConversationWords.NUA)) return unit != null && unit.startsWith(ConversationWords.NGAY) ? 720 : 30;
        int n = amount.equals(ConversationWords.MOT) ? 1 : Integer.parseInt(amount.replaceAll("\\D", ""));
        return unit.startsWith("p") ? n : unit.startsWith(ConversationWords.NGAY) ? n * TimeUnits.MINUTES_PER_DAY : n * TimeUnits.MINUTES_PER_HOUR;
    }

    @Override
    public PhraseStep reminderEdits(UserContext ctx, long account, String s, String f, LocalDateTime now, boolean question) {
        return Decision.firstOf(new EditPhrase(ctx, account, s, f, now, question), null,
                this::renameOrEarly, this::repeat, this::repeatRange, this::skipOnce, this::shift, this::moveRecent, this::cancel);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class EditPhrase {
        private final UserContext ctx;
        private final long account;
        private final String s;
        private String f;
        private final LocalDateTime now;
        private final boolean question;
        private AppUser user;
        private RecentItem recent;
        private boolean mentions;
        private Matcher m;

        private EditPhrase(UserContext ctx, long account, String s, String f, LocalDateTime now, boolean question) {
            this.ctx = ctx;
            this.account = account;
            this.s = s;
            this.f = f;
            this.now = now;
            this.question = question;
        }
    }

    /** Đổi nội dung, nhắc trước. */
    private Decision<PhraseStep> renameOrEarly(EditPhrase turn) {
        if (turn.question || ReminderPhraseTranslatorPatterns.BAN_TIN_TOM_TAT.matcher(turn.f).matches()) return Decision.of(null);
        turn.user = turn.ctx.user();
        turn.recent = conversationMemoryService.recent(turn.account);
        turn.mentions = ReminderPhraseTranslatorPatterns.LICH_NHAC_BAO_THUC.matcher(turn.f).matches();
        if (turn.recent.reminder() == null && !turn.mentions && !ReminderPhraseTranslatorPatterns.DOI_CHUYEN_LUI_HOAN.matcher(turn.f).matches()) return Decision.of(null);

        // Đổi nội dung
        turn.m = ReminderPhraseTranslatorPatterns.RENAME.matcher(turn.f);
        if (turn.m.matches() && RecentKind.REMINDER.equals(turn.recent.last()) && target(turn.user, turn.recent, "", true) instanceof Found hit)
            return Decision.of(changed(turn.user, turn.account, hit.item(), null, null, false, null, turn.s.substring(turn.m.start(1))));
        // Nhắc trước
        turn.m = ReminderPhraseTranslatorPatterns.BEFORE.matcher(turn.f);
        if (turn.m.matches() && target(turn.user, turn.recent, "", RecentKind.REMINDER.equals(turn.recent.last())) instanceof Found hit)
            return Decision.of(changed(turn.user, turn.account, hit.item(), null, null, false, minutes(turn.m.group(1), turn.m.group(2)), null));
        return Decision.next();
    }

    /** "cho nó lặp hằng tuần", "chỉ nhắc vào thứ 2, 4". */
    private Decision<PhraseStep> repeat(EditPhrase turn) {
        // Lặp lại
        turn.m = ReminderPhraseTranslatorPatterns.CHO_NO_LICH_DO.matcher(turn.f);
        if (turn.m.matches() && target(turn.user, turn.recent, "", true) instanceof Found hit) {
            var at = EverydayText.at(hit.item(), turn.user);
            var rule = switch (turn.m.group(1)) {
                case ConversationWords.NGAY -> Recurrence.daily(at.toLocalTime());
                case ConversationWords.TUAN -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                default -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
            };
            return Decision.of(changed(turn.user, turn.account, hit.item(), at, rule, true, null, null));
        }
        turn.m = ReminderPhraseTranslatorPatterns.CHI_NHAC_VAO_TU.matcher(turn.f);
        if (turn.m.matches() && target(turn.user, turn.recent, "", true) instanceof Found hit) {
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC_HANG_TUAN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1))), turn.now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), turn.user).toLocalTime());
                return Decision.of(changed(turn.user, turn.account, hit.item(), rule.nextAfter(turn.now), rule, true, null, null));
            }
        }
        return Decision.next();
    }

    /** "lặp lại từ thứ 2 tới thứ 6", "riêng thứ 6 thì 6 giờ". */
    private Decision<PhraseStep> repeatRange(EditPhrase turn) {
        // "lặp lại từ thứ 2 tới thứ 6"
        turn.m = ReminderPhraseTranslatorPatterns.CHO_NO_LICH_DO_2.matcher(turn.f);
        if (turn.m.matches() && target(turn.user, turn.recent, "", true) instanceof Found hit) {
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC_HANG_TUAN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1))), turn.now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY && parsed.content().isBlank()) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), turn.user).toLocalTime());
                return Decision.of(changed(turn.user, turn.account, hit.item(), rule.nextAfter(turn.now), rule, true, null, null));
            }
        }
        // "riêng thứ 6 thì 6 giờ": tách thứ đó ra giờ khác, các thứ còn lại giữ nguyên
        turn.m = ReminderPhraseTranslatorPatterns.RIENG_CON_CHI_THU.matcher(turn.f);
        if (turn.m.matches() && target(turn.user, turn.recent, "", true) instanceof Found hit && hit.item().isRecurring()) {
            var rule = hit.item().recurrenceRule();
            var day = DayOfWeek.of(turn.m.group(3) != null ? 7 : EverydayText.weekday(turn.m.group(1) != null ? turn.m.group(1) : turn.m.group(2)));
            String when = TimeWords.normalize(turn.s.substring(turn.m.start(4)), turn.now.toLocalDate());
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC.formatted(when), turn.now.toLocalDate().atStartOfDay());
            if (EverydayTextPatterns.CLOCKISH.matcher(when).find() && parsed.ok() && parsed.recurrence() == null && parsed.content().isBlank()) {
                var clock = EverydayTextPatterns.PERIODISH.matcher(when).find() ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), when, rule.time());
                return Decision.of(split(turn.ctx, hit.item(), day, clock));
            }
        }
        return Decision.next();
    }

    /** Bỏ một lần của lịch lặp, dời cả nhóm. */
    private Decision<PhraseStep> skipOnce(EditPhrase turn) {
        // Bỏ một lần của lịch lặp
        if (ReminderPhraseTranslatorPatterns.MAI_NGAY_HOM_NAY.matcher(turn.f).matches()
                && target(turn.user, turn.recent, "", true) instanceof Found hit && hit.item().isRecurring()
                && (turn.f.startsWith(ConversationWords.LAN_) || EverydayText.at(hit.item(), turn.user).toLocalDate().equals(ReminderPhraseTranslatorPatterns.NGAY_MAI.matcher(turn.f).matches() ? turn.now.toLocalDate().plusDays(1) : turn.now.toLocalDate()))) {
            var next = hit.item().recurrenceRule().nextAfter(EverydayText.at(hit.item(), turn.user));
            return Decision.of(changed(turn.user, turn.account, hit.item(), next, null, false, null, null));
        }
        // Dời cả nhóm
        if (ReminderPhraseTranslatorPatterns.DOI_CHUYEN_LUI_HOAN_2.matcher(turn.f).matches() && (turn.mentions || RecentKind.REMINDER.equals(turn.recent.last())) && !ReminderPhraseTranslatorPatterns.KHOAN_CHI_TIEU_NO.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(ReminderPhraseTranslatorMessages.MINH_DOI_TUNG_LICH_MOT));
        return Decision.next();
    }

    /** Lùi, đẩy theo khoảng thời gian. */
    private Decision<PhraseStep> shift(EditPhrase turn) {
        // Lùi, đẩy theo khoảng thời gian
        turn.m = ReminderPhraseTranslatorPatterns.SHIFT.matcher(turn.f);
        if (turn.m.matches() && (turn.m.group(2) != null || turn.m.group(3) != null) && !ReminderPhraseTranslatorPatterns.SANG_QUA_THANH_TOI.matcher(turn.f).matches()
                && target(turn.user, turn.recent, turn.m.group(1), turn.mentions) instanceof Target found) {
            if (found instanceof Ask ask) return Decision.of(PhraseStep.say(ask.text()));
            var item = ((Found) found).item();
            int delta = minutes(turn.m.group(4), turn.m.group(5)) + (turn.m.group(6) != null ? 30 : 0);
            if ("som".equals(turn.m.group(3))) delta = -delta;
            var at = EverydayText.at(item, turn.user).plusMinutes(delta);
            return Decision.of(changed(turn.user, turn.account, item, at, item.isRecurring() ? item.recurrenceRule().changeTime(EverydayText.at(item, turn.user).toLocalTime(), at.toLocalTime()) : null, item.isRecurring(), null, null));
        }
        return Decision.next();
    }

    /** Dời lịch vừa nói sang giờ, ngày khác. */
    private Decision<PhraseStep> moveRecent(EditPhrase turn) {
        // "à không phải mai mà là mốt"
        turn.m = ReminderPhraseTranslatorPatterns.KHONG_PHAI_MA_LA.matcher(turn.f);
        if (turn.m.matches() && RecentKind.REMINDER.equals(turn.recent.last())) {
            var step = move(turn.user, turn.account, turn.recent, "", turn.s.substring(turn.m.start(2)), turn.now, true);
            if (step != null) return Decision.of(step);
        }
        turn.m = ReminderPhraseTranslatorPatterns.MOVE.matcher(turn.f);
        if (turn.m.matches()) {
            String before = turn.m.group(1) == null ? "" : turn.m.group(1);
            String middle = turn.m.group(3) == null ? "" : turn.m.group(3);
            // "sửa lại 8 rưỡi": từ nối chính là "lại"
            var step = move(turn.user, turn.account, turn.recent, (before + " " + middle).strip(), turn.s.substring(turn.m.start(5)), turn.now, turn.mentions);
            if (step != null) return Decision.of(step);
        }
        if (RecentKind.REMINDER.equals(turn.recent.last()) && turn.s.length() < ConversationLimits.MAX_SHORT_REPLY && time.now().getEpochSecond() - turn.recent.at() <= ConversationLimits.UNDO_SECONDS) {
            var step = move(turn.user, turn.account, turn.recent, "", ReminderPhraseTranslatorPatterns.THOI_NHAM_SUA_LAI.matcher(turn.s).replaceFirst(""), turn.now, true);
            if (step != null) return Decision.of(step);
        }
        return Decision.next();
    }

    /** Hủy: hỏi lại đúng lịch đó. */
    private Decision<PhraseStep> cancel(EditPhrase turn) {
        // Vừa đặt lịch xong mà nhắn "hủy": hỏi lại đúng lịch đó
        if (ReminderPhraseTranslatorPatterns.THOI_HUY_DI.matcher(turn.f).matches() && RecentKind.REMINDER.equals(turn.recent.last()) && time.now().getEpochSecond() - turn.recent.at() <= ConversationLimits.UNDO_SECONDS) turn.f = "huy lich nay";
        // Hủy
        if (ReminderPhraseTranslatorPatterns.THOI_HUY_XOA_BO.matcher(turn.f).matches() && !ReminderPhraseTranslatorPatterns.KHOAN_CHI_TIEU_NO_2.matcher(turn.f).matches()) {
            String part = ReminderPhraseTranslatorPatterns.NUA_DI_NHE.matcher(ReminderPhraseTranslatorPatterns.THOI_HUY_XOA_BO_2.matcher(turn.f).replaceFirst("")).replaceAll("");
            boolean bare = EverydayText.noun(part).isEmpty();
            boolean about = turn.mentions || turn.f.equals(ConversationWords.HUY_LICH_NAY);
            if (about || !bare || ReminderPhraseTranslatorPatterns.CAI.matcher(part).matches() && RecentKind.REMINDER.equals(turn.recent.last())) {
                var found = target(turn.user, turn.recent, part, about);
                if (found instanceof Ask ask) return Decision.of(PhraseStep.say(ask.text()));
                if (found instanceof Found hit) {
                    var prompt = edits.selectItem(turn.user, turn.account, true, hit.item().getId(), true);
                    return Decision.of(new PhraseStep(null, new OutgoingMessage(ReminderPhraseTranslatorMessages.LUC.formatted(hit.item().getContent(), VnFormat.time(EverydayText.at(hit.item(), turn.user).toLocalTime()), prompt.text()), prompt.buttons())));
                }
            }
        }
        return Decision.of(null);
    }

    @Override
    public PhraseStep split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock) {
        var rule = item.recurrenceRule();
        String content = item.getContent();
        var split = reminders.splitDay(ctx, item.getId(), day, clock);
        if (split.isEmpty()) return PhraseStep.say(ReminderPhraseTranslatorMessages.LICH_KHONG_LAP_VAO_CUNG.formatted(content, Recurrence.dayName(day)));
        if (split.get() instanceof ReminderService.CreateOutcome.LimitReached limit) return PhraseStep.say(ReminderPhraseTranslatorMessages.CHUA_DOI_GI.formatted(limit.reason()));
        var rest = new TreeSet<>(rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : rule.days());
        rest.remove(day);
        return PhraseStep.say(ReminderPhraseTranslatorMessages.DA_DOI_RIENG_CUA_SANG.formatted(Recurrence.dayName(day), content, VnFormat.time(clock), String.join(", ", rest.stream().map(Recurrence::dayName).toList()), VnFormat.time(rule.time())));
    }

    /** Dời lịch theo cụm chỉ thời gian. Null nếu cụm đó không phải thời gian. */
    private PhraseStep move(AppUser user, long account, RecentItem recent, String part, String when, LocalDateTime now, boolean mentions) {
        String phrase = TimeWords.normalize(ReminderPhraseTranslatorPatterns.CUNG_GIO_CU_NHU.matcher(when).replaceAll(""), now.toLocalDate()).strip();
        if (phrase.isEmpty() || ReminderPhraseTranslatorPatterns.TR_TRIEU_NGHIN.matcher(phrase).matches()) return null;
        boolean nextWeek = ReminderPhraseTranslatorPatterns.TUAN_SAU_TOI.matcher(ChatLanguage.fold(phrase)).matches();
        boolean dated = EverydayTextPatterns.DATEISH.matcher(phrase).find(), clock = EverydayTextPatterns.CLOCKISH.matcher(phrase).find(), period = EverydayTextPatterns.PERIODISH.matcher(phrase).find();
        if (!dated && !clock && !period) return null;
        var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC.formatted(phrase), now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        var found = target(user, recent, part, mentions);
        if (found == null) return null;
        if (found instanceof Ask ask) return PhraseStep.say(ask.text());
        return moveTo(user, account, ((Found) found).item(), phrase, now);
    }

    @Override
    public PhraseStep moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now) {
        String phrase = ReminderPhraseTranslatorPatterns.DAU_TUAN_SAU_TOI.matcher(words).replaceAll(ReminderPhraseTranslatorMessages.THU_2_TUAN_SAU);
        if (phrase.equals(TextNormalizer.fold(phrase))) phrase = ReminderPhraseTranslatorPatterns.THANG.matcher(ReminderPhraseTranslatorPatterns.TRUA.matcher(ReminderPhraseTranslatorPatterns.SANG.matcher(ReminderPhraseTranslatorPatterns.CHIEU.matcher(ReminderPhraseTranslatorPatterns.TOI.matcher(ReminderPhraseTranslatorPatterns.CUOI.matcher(ReminderPhraseTranslatorPatterns.TUAN.matcher(ReminderPhraseTranslatorPatterns.RUOI.matcher(ReminderPhraseTranslatorPatterns.GIO.matcher(ReminderPhraseTranslatorPatterns.HOM.matcher(ReminderPhraseTranslatorPatterns.NGAY.matcher(ReminderPhraseTranslatorPatterns.CHU_NHAT.matcher(ReminderPhraseTranslatorPatterns.THU.matcher(phrase).replaceAll(ReminderPhraseTranslatorMessages.THU)).replaceAll(ReminderPhraseTranslatorMessages.CHU_NHAT)).replaceAll(ReminderPhraseTranslatorMessages.NGAY)).replaceAll(ReminderPhraseTranslatorMessages.HOM)).replaceAll(ReminderPhraseTranslatorMessages.GIO)).replaceAll(ReminderPhraseTranslatorMessages.RUOI)).replaceAll(ReminderPhraseTranslatorMessages.TUAN)).replaceAll(ReminderPhraseTranslatorMessages.CUOI)).replaceAll(ReminderPhraseTranslatorMessages.TOI)).replaceAll(ReminderPhraseTranslatorMessages.CHIEU)).replaceAll(ReminderPhraseTranslatorMessages.SANG)).replaceAll(ReminderPhraseTranslatorMessages.TRUA)).replaceAll(ReminderPhraseTranslatorMessages.THANG);
        boolean nextWeek = ReminderPhraseTranslatorPatterns.TUAN_SAU_TOI.matcher(ChatLanguage.fold(phrase)).matches();
        boolean dated = EverydayTextPatterns.DATEISH.matcher(phrase).find(), clock = EverydayTextPatterns.CLOCKISH.matcher(phrase).find() || ReminderPhraseTranslatorPatterns.GIO_RUOI.matcher(phrase).matches(), period = EverydayTextPatterns.PERIODISH.matcher(phrase).find();
        var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC.formatted((nextWeek ? ReminderPhraseTranslatorMessages.NGAY_MAI : phrase)), now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        if (!parsed.ok()) return PhraseStep.say(ReminderPhraseTranslatorMessages.GIO_NAY_DA_QUA_ROI);
        var old = EverydayText.at(item, user);
        if (parsed.recurrence() != null) {
            var rule = parsed.timeDefaulted() ? parsed.recurrence().changeTime(parsed.eventAt().toLocalTime(), old.toLocalTime()) : parsed.recurrence();
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        LocalDate date = nextWeek ? old.toLocalDate().plusWeeks(1) : dated ? parsed.eventAt().toLocalDate() : old.toLocalDate();
        LocalTime clockTime = clock || period ? parsed.eventAt().toLocalTime() : old.toLocalTime();
        if (clock && !period) clockTime = EverydayText.near(clockTime, phrase, old.toLocalTime());
        if (item.isRecurring()) {
            if (dated) return PhraseStep.say(ReminderPhraseTranslatorMessages.DAY_LA_LICH_LAP_LAI);
            var rule = item.recurrenceRule().changeTime(old.toLocalTime(), clockTime);
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        return changed(user, account, item, date.atTime(clockTime), null, false, null, null);
    }

    @Override
    public PhraseStep reminderCreation(String s, String f, String low, LocalDate today) {
        return Decision.firstOf(new NewReminderPhrase(s, f, low, today), null,
                this::hasTime, this::commonWays, this::wakeUp, this::finish);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class NewReminderPhrase {
        private String s;
        private String f;
        private final String low;
        private final LocalDate today;
        private String out;

        private NewReminderPhrase(String s, String f, String low, LocalDate today) {
            this.s = s;
            this.f = f;
            this.low = low;
            this.today = today;
        }
    }

    /** Câu có thời gian và không phải câu hỏi, câu phủ định. */
    private Decision<PhraseStep> hasTime(NewReminderPhrase turn) {
        boolean timed = ReminderPhraseTranslatorPatterns.MAI_MOT_HOM_NAY.matcher(turn.f).matches();
        if (!timed || ReminderPhraseTranslatorPatterns.MAY_GIO_LUC_NAO.matcher(turn.f).matches() || ReminderPhraseTranslatorPatterns.KHONG_CHUA_DUNG_KHOI.matcher(turn.low).matches()) return Decision.of(null);
        return Decision.next();
    }

    /** Các cách nhờ nhắc quen thuộc: "đặt báo thức", "cho mình cái hẹn", "thêm vào lịch". */
    private Decision<PhraseStep> commonWays(NewReminderPhrase turn) {
        turn.out = null;
        turn.s = ReminderPhraseTranslatorPatterns.XIN_VUI_LONG_LAM.matcher(turn.s).replaceFirst("");
        turn.f = ChatLanguage.fold(turn.s);
        var m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON.matcher(turn.s);
        if (m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1), (ReminderPhraseTranslatorPatterns.DE_DI_LAM.matcher(m.group(1)).matches() ? "" : ReminderPhraseTranslatorMessages.BAO_THUC));
        m = ReminderPhraseTranslatorPatterns.DAT_CAI_HEN_GIO.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_NUA.formatted(m.group(1), m.group(2), (m.group(3).isBlank() ? ReminderPhraseTranslatorMessages.HET_GIO : m.group(3)));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN.matcher(turn.s);
        if (turn.out == null && m.matches() && !ReminderPhraseTranslatorPatterns.DAT_TAO_LICH.matcher(turn.f).matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN_2.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.THEM_MOT_VAO_LICH.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1), (m.group(2) == null ? "" : " " + m.group(2)));
        m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON_2.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_DAY.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_CAI.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(ReminderPhraseTranslatorPatterns.RANG_TOI_MINH_CO.matcher(m.group(1)).replaceFirst(""));
        return Decision.next();
    }

    /** "6h sáng gọi mình dậy". */
    private Decision<PhraseStep> wakeUp(NewReminderPhrase turn) {
        var wake = ReminderPhraseTranslatorPatterns.WAKE.matcher(turn.f);
        if (turn.out == null && !turn.f.contains(ConversationWords.NHAC) && wake.matches() && ReminderPhraseTranslatorPatterns.DANH_THUC_GOI_KEU.matcher(turn.low).matches() && (wake.group(2) != null || turn.low.contains(ReminderPhraseTranslatorMessages.DANH_THUC)
                || ReminderPhraseTranslatorPatterns.GOI_KEU_MINH_TOI.matcher(turn.low).matches())) {
            String task = wake.group(3).isBlank() || wake.group(2) == null && turn.low.contains(ReminderPhraseTranslatorMessages.DANH_THUC) ? ReminderPhraseTranslatorMessages.DAY : wake.group(2) == null ? "" : ReminderPhraseTranslatorMessages.DAY;
            String lead = turn.s.substring(0, wake.end(1)).strip();
            String rest = turn.s.substring(wake.start(3)).strip();
            lead = ReminderPhraseTranslatorPatterns.TOI_MINH_CAN_MUON.matcher(ReminderPhraseTranslatorPatterns.NHO.matcher(lead).replaceFirst("")).replaceFirst("").strip();
            turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted((lead + " " + (task.isBlank() ? rest : ReminderPhraseTranslatorPatterns.LUC_VAO_MAI_SANG.matcher(rest).matches() ? ReminderPhraseTranslatorMessages.DAY_2.formatted(rest) : task + rest)).strip());
        }
        return Decision.next();
    }

    /** Câu cuối cùng gửi cho bộ đặt lịch. */
    private Decision<PhraseStep> finish(NewReminderPhrase turn) {
        String check = turn.out == null ? turn.s : turn.out;
        if (!ReminderPhraseTranslatorPatterns.NHAC_DAT_LICH_HEN.matcher(ChatLanguage.fold(check)).matches()) return Decision.of(null);
        var refusal = TimeWords.refusal(check, turn.today);
        if (refusal.isPresent()) return Decision.of(PhraseStep.say(refusal.get()));
        // "8h tối nay xem bóng đá nhắc trước 15 phút", "... nhắc mình nhé": lời nhắc nằm ở cuối câu
        if (turn.out == null && ReminderPhraseTranslatorPatterns.NHAC_NHO_DAT_HEN.matcher(turn.f).matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(ReminderPhraseTranslatorPatterns.NHAC_MINH_TOI_TRUOC.matcher(ReminderPhraseTranslatorPatterns.NHO_NHAC_MINH_TOI.matcher(turn.s).replaceFirst("")).replaceFirst(" "));
        return Decision.of(turn.out == null ? null : PhraseStep.as(turn.out));
    }
}
