package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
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
        if (question || ReminderPhraseTranslatorPatterns.BAN_TIN_TOM_TAT.matcher(f).matches()) return null;
        AppUser user = ctx.user();
        var recent = conversationMemoryService.recent(account);
        boolean mentions = ReminderPhraseTranslatorPatterns.LICH_NHAC_BAO_THUC.matcher(f).matches();
        if (recent.reminder() == null && !mentions && !ReminderPhraseTranslatorPatterns.DOI_CHUYEN_LUI_HOAN.matcher(f).matches()) return null;

        // Đổi nội dung
        var m = ReminderPhraseTranslatorPatterns.RENAME.matcher(f);
        if (m.matches() && RecentKind.REMINDER.equals(recent.last()) && target(user, recent, "", true) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, null, s.substring(m.start(1)));
        // Nhắc trước
        m = ReminderPhraseTranslatorPatterns.BEFORE.matcher(f);
        if (m.matches() && target(user, recent, "", RecentKind.REMINDER.equals(recent.last())) instanceof Found hit)
            return changed(user, account, hit.item(), null, null, false, minutes(m.group(1), m.group(2)), null);
        // Lặp lại
        m = ReminderPhraseTranslatorPatterns.CHO_NO_LICH_DO.matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var at = EverydayText.at(hit.item(), user);
            var rule = switch (m.group(1)) {
                case ConversationWords.NGAY -> Recurrence.daily(at.toLocalTime());
                case ConversationWords.TUAN -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                default -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
            };
            return changed(user, account, hit.item(), at, rule, true, null, null);
        }
        m = ReminderPhraseTranslatorPatterns.CHI_NHAC_VAO_TU.matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC_HANG_TUAN.formatted(s.substring(m.start(1), m.end(1))), now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "lặp lại từ thứ 2 tới thứ 6"
        m = ReminderPhraseTranslatorPatterns.CHO_NO_LICH_DO_2.matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit) {
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC_HANG_TUAN.formatted(s.substring(m.start(1), m.end(1))), now);
            if (parsed.ok() && parsed.recurrence() != null && parsed.recurrence().freq() == Recurrence.Freq.WEEKLY && parsed.content().isBlank()) {
                var rule = Recurrence.weekly(parsed.recurrence().days(), EverydayText.at(hit.item(), user).toLocalTime());
                return changed(user, account, hit.item(), rule.nextAfter(now), rule, true, null, null);
            }
        }
        // "riêng thứ 6 thì 6 giờ": tách thứ đó ra giờ khác, các thứ còn lại giữ nguyên
        m = ReminderPhraseTranslatorPatterns.RIENG_CON_CHI_THU.matcher(f);
        if (m.matches() && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()) {
            var rule = hit.item().recurrenceRule();
            var day = DayOfWeek.of(m.group(3) != null ? 7 : EverydayText.weekday(m.group(1) != null ? m.group(1) : m.group(2)));
            String when = TimeWords.normalize(s.substring(m.start(4)), now.toLocalDate());
            var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC.formatted(when), now.toLocalDate().atStartOfDay());
            if (EverydayTextPatterns.CLOCKISH.matcher(when).find() && parsed.ok() && parsed.recurrence() == null && parsed.content().isBlank()) {
                var clock = EverydayTextPatterns.PERIODISH.matcher(when).find() ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), when, rule.time());
                return split(ctx, hit.item(), day, clock);
            }
        }
        // Bỏ một lần của lịch lặp
        if (ReminderPhraseTranslatorPatterns.MAI_NGAY_HOM_NAY.matcher(f).matches()
                && target(user, recent, "", true) instanceof Found hit && hit.item().isRecurring()
                && (f.startsWith(ConversationWords.LAN_) || EverydayText.at(hit.item(), user).toLocalDate().equals(ReminderPhraseTranslatorPatterns.NGAY_MAI.matcher(f).matches() ? now.toLocalDate().plusDays(1) : now.toLocalDate()))) {
            var next = hit.item().recurrenceRule().nextAfter(EverydayText.at(hit.item(), user));
            return changed(user, account, hit.item(), next, null, false, null, null);
        }
        // Dời cả nhóm
        if (ReminderPhraseTranslatorPatterns.DOI_CHUYEN_LUI_HOAN_2.matcher(f).matches() && (mentions || RecentKind.REMINDER.equals(recent.last())) && !ReminderPhraseTranslatorPatterns.KHOAN_CHI_TIEU_NO.matcher(f).matches())
            return PhraseStep.say(ReminderPhraseTranslatorMessages.MINH_DOI_TUNG_LICH_MOT);
        // Lùi, đẩy theo khoảng thời gian
        m = ReminderPhraseTranslatorPatterns.SHIFT.matcher(f);
        if (m.matches() && (m.group(2) != null || m.group(3) != null) && !ReminderPhraseTranslatorPatterns.SANG_QUA_THANH_TOI.matcher(f).matches()
                && target(user, recent, m.group(1), mentions) instanceof Target found) {
            if (found instanceof Ask ask) return PhraseStep.say(ask.text());
            var item = ((Found) found).item();
            int delta = minutes(m.group(4), m.group(5)) + (m.group(6) != null ? 30 : 0);
            if ("som".equals(m.group(3))) delta = -delta;
            var at = EverydayText.at(item, user).plusMinutes(delta);
            return changed(user, account, item, at, item.isRecurring() ? item.recurrenceRule().changeTime(EverydayText.at(item, user).toLocalTime(), at.toLocalTime()) : null, item.isRecurring(), null, null);
        }
        // "à không phải mai mà là mốt"
        m = ReminderPhraseTranslatorPatterns.KHONG_PHAI_MA_LA.matcher(f);
        if (m.matches() && RecentKind.REMINDER.equals(recent.last())) {
            var step = move(user, account, recent, "", s.substring(m.start(2)), now, true);
            if (step != null) return step;
        }
        m = ReminderPhraseTranslatorPatterns.MOVE.matcher(f);
        if (m.matches()) {
            String before = m.group(1) == null ? "" : m.group(1), middle = m.group(3) == null ? "" : m.group(3);
            // "sửa lại 8 rưỡi": từ nối chính là "lại"
            var step = move(user, account, recent, (before + " " + middle).strip(), s.substring(m.start(5)), now, mentions);
            if (step != null) return step;
        }
        if (RecentKind.REMINDER.equals(recent.last()) && s.length() < ConversationLimits.MAX_SHORT_REPLY && time.now().getEpochSecond() - recent.at() <= ConversationLimits.UNDO_SECONDS) {
            var step = move(user, account, recent, "", ReminderPhraseTranslatorPatterns.THOI_NHAM_SUA_LAI.matcher(s).replaceFirst(""), now, true);
            if (step != null) return step;
        }
        // Vừa đặt lịch xong mà nhắn "hủy": hỏi lại đúng lịch đó
        if (ReminderPhraseTranslatorPatterns.THOI_HUY_DI.matcher(f).matches() && RecentKind.REMINDER.equals(recent.last()) && time.now().getEpochSecond() - recent.at() <= ConversationLimits.UNDO_SECONDS) f = "huy lich nay";
        // Hủy
        if (ReminderPhraseTranslatorPatterns.THOI_HUY_XOA_BO.matcher(f).matches() && !ReminderPhraseTranslatorPatterns.KHOAN_CHI_TIEU_NO_2.matcher(f).matches()) {
            String part = ReminderPhraseTranslatorPatterns.NUA_DI_NHE.matcher(ReminderPhraseTranslatorPatterns.THOI_HUY_XOA_BO_2.matcher(f).replaceFirst("")).replaceAll("");
            boolean bare = EverydayText.noun(part).isEmpty();
            boolean about = mentions || f.equals(ConversationWords.HUY_LICH_NAY);
            if (about || !bare || ReminderPhraseTranslatorPatterns.CAI.matcher(part).matches() && RecentKind.REMINDER.equals(recent.last())) {
                var found = target(user, recent, part, about);
                if (found instanceof Ask ask) return PhraseStep.say(ask.text());
                if (found instanceof Found hit) {
                    var prompt = edits.selectItem(user, account, true, hit.item().getId(), true);
                    return new PhraseStep(null, new OutgoingMessage(ReminderPhraseTranslatorMessages.LUC.formatted(hit.item().getContent(), VnFormat.time(EverydayText.at(hit.item(), user).toLocalTime()), prompt.text()), prompt.buttons()));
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
        boolean timed = ReminderPhraseTranslatorPatterns.MAI_MOT_HOM_NAY.matcher(f).matches();
        if (!timed || ReminderPhraseTranslatorPatterns.MAY_GIO_LUC_NAO.matcher(f).matches() || ReminderPhraseTranslatorPatterns.KHONG_CHUA_DUNG_KHOI.matcher(low).matches()) return null;
        String out = null;
        s = ReminderPhraseTranslatorPatterns.XIN_VUI_LONG_LAM.matcher(s).replaceFirst("");
        f = ChatLanguage.fold(s);
        var m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON.matcher(s);
        if (m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1), (ReminderPhraseTranslatorPatterns.DE_DI_LAM.matcher(m.group(1)).matches() ? "" : ReminderPhraseTranslatorMessages.BAO_THUC));
        m = ReminderPhraseTranslatorPatterns.DAT_CAI_HEN_GIO.matcher(s);
        if (out == null && m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_NUA.formatted(m.group(1), m.group(2), (m.group(3).isBlank() ? ReminderPhraseTranslatorMessages.HET_GIO : m.group(3)));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN.matcher(s);
        if (out == null && m.matches() && !ReminderPhraseTranslatorPatterns.DAT_TAO_LICH.matcher(f).matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN_2.matcher(s);
        if (out == null && m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.THEM_MOT_VAO_LICH.matcher(s);
        if (out == null && m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1), (m.group(2) == null ? "" : " " + m.group(2)));
        m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON_2.matcher(s);
        if (out == null && m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_DAY.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_CAI.matcher(s);
        if (out == null && m.matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(ReminderPhraseTranslatorPatterns.RANG_TOI_MINH_CO.matcher(m.group(1)).replaceFirst(""));
        var wake = ReminderPhraseTranslatorPatterns.WAKE.matcher(f);
        if (out == null && !f.contains(ConversationWords.NHAC) && wake.matches() && ReminderPhraseTranslatorPatterns.DANH_THUC_GOI_KEU.matcher(low).matches() && (wake.group(2) != null || low.contains(ReminderPhraseTranslatorMessages.DANH_THUC)
                || ReminderPhraseTranslatorPatterns.GOI_KEU_MINH_TOI.matcher(low).matches())) {
            String task = wake.group(3).isBlank() || wake.group(2) == null && low.contains(ReminderPhraseTranslatorMessages.DANH_THUC) ? ReminderPhraseTranslatorMessages.DAY : wake.group(2) == null ? "" : ReminderPhraseTranslatorMessages.DAY;
            String lead = s.substring(0, wake.end(1)).strip();
            String rest = s.substring(wake.start(3)).strip();
            lead = ReminderPhraseTranslatorPatterns.TOI_MINH_CAN_MUON.matcher(ReminderPhraseTranslatorPatterns.NHO.matcher(lead).replaceFirst("")).replaceFirst("").strip();
            out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted((lead + " " + (task.isBlank() ? rest : ReminderPhraseTranslatorPatterns.LUC_VAO_MAI_SANG.matcher(rest).matches() ? ReminderPhraseTranslatorMessages.DAY_2.formatted(rest) : task + rest)).strip());
        }
        String check = out == null ? s : out;
        if (!ReminderPhraseTranslatorPatterns.NHAC_DAT_LICH_HEN.matcher(ChatLanguage.fold(check)).matches()) return null;
        var refusal = TimeWords.refusal(check, today);
        if (refusal.isPresent()) return PhraseStep.say(refusal.get());
        // "8h tối nay xem bóng đá nhắc trước 15 phút", "... nhắc mình nhé": lời nhắc nằm ở cuối câu
        if (out == null && ReminderPhraseTranslatorPatterns.NHAC_NHO_DAT_HEN.matcher(f).matches()) out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(ReminderPhraseTranslatorPatterns.NHAC_MINH_TOI_TRUOC.matcher(ReminderPhraseTranslatorPatterns.NHO_NHAC_MINH_TOI.matcher(s).replaceFirst("")).replaceFirst(" "));
        return out == null ? null : PhraseStep.as(out);
    }
}
