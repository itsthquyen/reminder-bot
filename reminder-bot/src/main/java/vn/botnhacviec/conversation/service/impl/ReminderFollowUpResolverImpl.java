package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderFollowUpResolver;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntFunction;

@Service
public class ReminderFollowUpResolverImpl implements ReminderFollowUpResolver {

    // ------------------------------------------------------------------ bot vừa nhắc xong

    private static final FollowUpText.Words DONE = FollowUpText.Words.of(ReminderFollowUpResolverMessages.OK_OKE_OKIE_UH_VANG);

    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;
    private final VietnameseTimeParser parser;
    private final ChoicePromptService choicePromptService;
    private final ReminderPhraseTranslator reminderPhraseTranslator;
    private final ItemEditService edits;

    public ReminderFollowUpResolverImpl(
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService,
            VietnameseTimeParser parser,
            ChoicePromptService choicePromptService,
            ReminderPhraseTranslator reminderPhraseTranslator,
            ItemEditService edits) {
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
        this.parser = parser;
        this.choicePromptService = choicePromptService;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
        this.edits = edits;
    }

    @Override
    public PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
        var found = reminders.any(user.getId(), recent.reminder());
        if (found.isEmpty()) return null;
        var item = found.get();
        boolean plain = FollowUpText.plain(s);
        if (ReminderFollowUpResolverPatterns.UH_OK_OKE_BIET.matcher(f).matches()) return PhraseStep.say(ReminderFollowUpResolverMessages.FIRED_TEXT);
        // Đúng việc vừa nhắc thì hiểu là đã làm: "uống rồi" sau "uống thuốc"
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (ReminderFollowUpResolverPatterns.XONG_ROI_DONE_HOAN.matcher(f).matches() && !ReminderFollowUpResolverPatterns.CHUA_KHONG_NUA_LAI.matcher(f).matches()
                && (FollowUpText.left(f, DONE, true).isEmpty() || ReminderFollowUpResolverPatterns.didTask(first).matcher(f).matches())) {
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            reminders.act(user, item.getId(), ReminderService.Action.DONE);
            conversationMemoryService.answered(account, item.getId());
            if (conversationMemoryService.fired(account).isEmpty()) conversationMemoryService.touchedReminder(account, item.getId());
            return PhraseStep.say(ReminderFollowUpResolverMessages.DA_DANH_DAU_XONG.formatted(item.getContent(), (item.isRecurring() ? ReminderFollowUpResolverMessages.LAN_TOI.formatted(VnFormat.when(EverydayText.at(item, user), now.toLocalDate())) : "")));
        }
        String n = TimeWords.normalize(s, now.toLocalDate());
        var wait = FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.NHAC_TIEP_SAU_HOAN_DOI);
        var span = FollowUpText.span(n);
        LocalDateTime at = null;
        if (span != null && FollowUpText.left(span.rest(), wait, plain).isEmpty()) at = now.plusMinutes(span.minutes());
        var timed = at == null ? FollowUpText.timed(n) : null;
        if (timed != null && FollowUpText.left(timed.rest(), wait, plain).isEmpty() && !ReminderFollowUpResolverPatterns.NGHI_KHOI_KHONG_CAN.matcher(f).matches()) {
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(timed.phrase()), now);
            if (parsed.ok() && parsed.recurrence() == null)
                at = timed.clock() || !timed.date() ? parsed.eventAt() : parsed.eventAt().toLocalDate().atTime(PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.eventTime(item, user));
        }
        if (at == null && ReminderFollowUpResolverPatterns.LAT_TI_CHUT_TEO.matcher(f).matches() && ReminderFollowUpResolverPatterns.NUA_NHAC_SAU.matcher(f).matches() && FollowUpText.left(s, wait, plain).isEmpty()) at = now.plusMinutes(10);
        if (at != null) {
            if (!at.isAfter(now)) return PhraseStep.say(ReminderFollowUpResolverMessages.GIO_NAY_DA_QUA_ROI);
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            var moved = reminders.postpone(user, item.getId(), at.withSecond(0).withNano(0));
            if (moved.isEmpty()) return null;
            conversationMemoryService.answered(account, item.getId());
            conversationMemoryService.touchedReminder(account, moved.get().getId());
            return PhraseStep.say(ReminderFollowUpResolverMessages.SE_NHAC_LAI.formatted(moved.get().getContent(), VnFormat.when(at.withSecond(0).withNano(0), now.toLocalDate())));
        }
        if (ReminderFollowUpResolverPatterns.VAN_CHUA_XONG_LAM.matcher(f).matches())
            return new PhraseStep(null, choicePromptService.ask(account, ReminderFollowUpResolverMessages.CHUA_XONG_BAO_LAU_NUA.formatted(item.getContent()), null,
                    new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA, ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA_NHAC_LAI), new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA, ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA_NHAC_LAI), new ChoiceOption(ReminderFollowUpResolverMessages.MAI_CUNG_GIO, ReminderFollowUpResolverMessages.MAI_NHAC_LAI)));
        return null;
    }

    /** Vừa nhắc nhiều việc cùng lúc mà câu trả lời không nói việc nào: hỏi lại thay vì đoán. */
    private PhraseStep which(AppUser user, long account, Reminder item, boolean chosen, String said) {
        if (chosen) return null;
        var several = conversationMemoryService.fired(account).stream().map(id -> reminders.any(user.getId(), id)).flatMap(Optional::stream).toList();
        if (several.size() < 2 || !several.stream().map(Reminder::getId).toList().contains(item.getId())) return null;
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (said.contains(first) && several.stream().filter(r -> ChatLanguage.fold(r.getContent()).startsWith(first)).count() == 1) return null;
        return new PhraseStep(null, choicePromptService.ask(account, ReminderFollowUpResolverMessages.MINH_VUA_NHAC_VIEC_BAN.formatted(several.size()), null,
                several.stream().limit(ConversationLimits.REMINDER_CHOICES).map(r -> new ChoiceOption(r.getContent(), ReminderFollowUpResolverMessages.LICH.formatted(r.getId(), said))).toArray(ChoiceOption[]::new)));
    }

    private static final class PartTime {
        static boolean of(String phrase) { return ReminderFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI.matcher(phrase).find(); }
    }

    // ------------------------------------------------------------------ lịch nhắc

    /** Lịch mà câu nói tới, cùng phần câu còn lại sau khi bỏ chỗ gọi tên lịch. */
    private record Ref(Reminder item, String rest, List<Reminder> several) {}

    private Ref refer(AppUser user, RecentItem recent, List<Reminder> items, String s) {
        String f = ChatLanguage.fold(s);
        var m = ReminderFollowUpResolverPatterns.CAI_LICH_VIEC_MUC.matcher(f);
        if (items.size() > 1 && m.find() && !(ReminderFollowUpResolverPatterns.HAI_BA_SAU.matcher(m.group()).matches() && !m.group().contains(ConversationWords.THU) && !m.group(1).equals(ConversationWords.SAU))) {
            int i = switch (m.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU, ConversationWords.NHAT -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.BON -> 4; case ConversationWords.SAU, ConversationWords.CUOI, ConversationWords.SAU_CUNG, ConversationWords.CUOI_CUNG -> items.size(); default -> Integer.parseInt(m.group(1)); };
            if (i <= items.size()) {
                // Đặt trước chưa chắc tới trước: “cái đầu” có thể là hai lịch khác nhau. Gọi bằng số thì theo danh sách đã xem
                var said = items.stream().sorted(Comparator.comparing(Reminder::getId)).toList().get(i - 1);
                boolean unclear = !said.getId().equals(items.get(i - 1).getId()) && !ReminderFollowUpResolverPatterns.BY_NUMBER.matcher(m.group()).matches();
                return new Ref(items.get(i - 1), cut(s, m.start(), m.end()), unclear ? List.of(said, items.get(i - 1)) : null);
            }
        }
        m = ReminderFollowUpResolverPatterns.CAI_LICH_KIA_CON.matcher(f);
        if (m.find() && items.size() == 2 && recent.reminder() != null)
            return new Ref(items.get(items.get(0).getId().equals(recent.reminder()) ? 1 : 0), cut(s, m.start(), m.end()), null);
        m = ReminderFollowUpResolverPatterns.CAI_LICH_LUC_GIO.matcher(f);
        if (items.size() > 1 && m.find() && (m.end() < f.length() || ReminderFollowUpResolverPatterns.THOI_HUY_XOA_BO.matcher(f).matches())) {
            var at = LocalTime.of(Math.min(23, Integer.parseInt(m.group(1))), m.group(2) == null ? 0 : Math.min(59, Integer.parseInt(m.group(2))));
            var hits = items.stream().filter(r -> EverydayText.eventTime(r, user).equals(at) || EverydayText.eventTime(r, user).equals(at.plusHours(12))).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        m = ReminderFollowUpResolverPatterns.CAI_LICH_BUOI_SANG.matcher(f);
        if (items.size() > 1 && m.find()) {
            String part = m.group(1);
            var hits = items.stream().filter(r -> { int h = EverydayText.eventTime(r, user).getHour(); return switch (part) { case ConversationWords.SANG -> h < 11; case ConversationWords.TRUA -> h >= 11 && h < 14; case ConversationWords.CHIEU -> h >= 12 && h < 18; default -> h >= 18; }; }).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        return new Ref(null, s, null);
    }

    private static String cut(String s, int a, int b) { return (s.substring(0, a) + " " + s.substring(b)).replaceAll("\\s+", " ").strip(); }

    /** Phần còn lại là tên của đúng một lịch: trả về lịch đó. Trống khi không khớp lịch nào. */
    private static List<Reminder> named(List<Reminder> items, List<String> words) {
        String key = TextNormalizer.fold(String.join(" ", words));
        return key.length() < 2 ? List.of() : items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
    }

    @Override
    public PhraseStep reminder(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking) {
        var user = ctx.user();
        String low = TextNormalizer.lower(s);
        if (ReminderFollowUpResolverPatterns.PAST.matcher(low).matches() || ReminderFollowUpResolverPatterns.NEU_GIA_SU_KHONG.matcher(g).matches()
                || g.contains(ConversationWords.GHI_CHU) && !ReminderFollowUpResolverPatterns.THEM_GHI_CHU.matcher(g).matches()) return null;
        var items = reminders.upcoming(user.getId());
        if (items.isEmpty()) return null;
        boolean live = recent.reminder() != null && (RecentKind.REMINDER.equals(recent.last()) || RecentKind.FIRED_REMINDER.equals(recent.last()));
        boolean plain = FollowUpText.plain(s);
        var ref = refer(user, recent, items, s);
        Reminder focus = ref.item() != null ? ref.item() : recent.reminder() == null ? null : items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null);
        boolean pointed = ref.item() != null;
        String t = ref.rest(), tf = ChatLanguage.fold(t), n = TimeWords.normalize(t, now.toLocalDate());

        if (ref.several() != null && live && !talking) {
            var to = FollowUpText.timed(n);
            if (to != null && FollowUpText.left(to.rest(), FollowUpText.TIME_FILL, plain).size() <= ReminderFollowUpResolverMessages.FEW_WORDS)
                return several(user, account, ref.several(), ReminderFollowUpResolverMessages.BAN_MUON_DOI_LICH_NAO.formatted(to.phrase()), i -> ReminderFollowUpResolverMessages.DOI_CAI_SO_SANG.formatted(i, to.phrase()), now);
        }

        // Hủy: "bỏ đi", "không cần nữa", "khỏi đá bóng nữa, xóa đi", "cái họp bỏ đi"
        if (ReminderFollowUpResolverPatterns.HUY_XOA_BO_KHOI.matcher(tf).matches() && !ReminderFollowUpResolverPatterns.THI.matcher(tf).matches() && FollowUpText.timed(n) == null) {
            var words = FollowUpText.left(t, FollowUpText.DROP, plain);
            if (words.isEmpty() && focus != null && (live && !talking || pointed)) return drop(user, account, focus);
            if (!words.isEmpty() && words.size() <= ConversationLimits.MAX_REMINDER_WORDS) {
                var hits = named(items, words);
                if (hits.size() == 1) return drop(user, account, hits.getFirst());
                if (hits.size() > 1) return several(user, account, hits, ReminderFollowUpResolverMessages.BAN_MUON_HUY_LICH_NAO, i -> ReminderFollowUpResolverMessages.HUY_CAI_SO.formatted(i), now);
            }
        }
        if (raw.contains(",") && ReminderFollowUpResolverPatterns.HUY_XOA_BO.matcher(ChatLanguage.fold(raw)).matches() && live && focus != null) {
            // "khỏi đá bóng nữa, xóa đi": tên lịch nằm ở vế trước
            var hits = named(items, FollowUpText.left(raw.substring(0, raw.lastIndexOf(',')), FollowUpText.DROP, plain));
            if (hits.size() == 1 && FollowUpText.left(s, FollowUpText.DROP, plain).isEmpty()) return drop(user, account, hits.getFirst());
        }
        if (focus != null && focus.isRecurring() && (live && !talking || pointed)) {
            var step = weekdays(ctx, account, focus, t, tf, n, plain, now);
            if (step != null) return step;
        }
        if (live && !talking && focus != null) {
            // Nhắc trước
            var early = FollowUpText.span(n);
            if (early != null && ReminderFollowUpResolverPatterns.NHAC_BAO.matcher(tf).matches() && ReminderFollowUpResolverPatterns.TRUOC_SOM.matcher(tf).matches()
                    && FollowUpText.left(early.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.NHAC_BAO_TRUOC_SOM_GIO), plain).isEmpty())
                return reminderPhraseTranslator.changed(user, account, focus, null, null, false, (int) early.minutes(), null);
            // Lặp lại
            var every = ReminderFollowUpResolverPatterns.HANG_MOI_THEO_DINH.matcher(tf);
            if (every.find() && FollowUpText.timed(n) == null && FollowUpText.left(t, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.NO_HANG_MOI_THEO_NGAY), plain).isEmpty()) {
                var at = EverydayText.at(focus, user);
                String unit = every.group(1) != null ? every.group(1) : every.group(2) == null ? "ngay" : every.group(2);
                var rule = switch (unit) {
                    case ConversationWords.TUAN -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                    case ConversationWords.THANG -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
                    default -> Recurrence.daily(at.toLocalTime());
                };
                return reminderPhraseTranslator.changed(user, account, focus, at, rule, true, null, null);
            }
            var content = content(user, account, focus, s, tf, raw, now);
            if (content != null) return content;
        }
        // Hỏi lại lịch vừa đặt
        if (live && !talking && focus != null && !ReminderFollowUpResolverPatterns.BAY_GIO_LA_MAY.matcher(g).matches() && ReminderFollowUpResolverPatterns.MAY_NAO_GI_CHUA.matcher(g).matches() && FollowUpText.timed(n) == null
                && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.AY_THE_MAY_GIO_HOM), plain).isEmpty())
            return PhraseStep.say(ReminderFollowUpResolverMessages.DA_DAT_ROI_TOI_GIO.formatted(focus.getContent(), VnFormat.when(EverydayText.at(focus, user), now.toLocalDate()), (focus.isRecurring() ? ReminderFollowUpResolverMessages.REMINDER_TEXT.formatted(focus.recurrenceRule().describe()) : "")));

        if (ReminderFollowUpResolverPatterns.MAY_GIO_KHI_NAO.matcher(g).matches() && FollowUpText.timed(n) == null) {
            var hits = named(items, FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.MAY_GIO_KHI_NAO_LUC), plain));
            if (hits.size() == 1) return PhraseStep.say(ReminderFollowUpResolverMessages.REMINDER_TEXT_2.formatted(hits.getFirst().getContent(), VnFormat.when(EverydayText.at(hits.getFirst(), user), now.toLocalDate())));
        }
        // Lùi, sớm theo khoảng thời gian
        var span = FollowUpText.span(n);
        boolean towards = ReminderFollowUpResolverPatterns.TOI_DEN_SANG_THANH.matcher(tf).matches() && !ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM.matcher(tf).matches();
        if (span != null && !towards && (!span.hours() || ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM_2.matcher(tf).matches()) && ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM_3.matcher(tf).matches() && !ReminderFollowUpResolverPatterns.NHAC_BAO_2.matcher(tf).matches()) {
            var words = FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, plain);
            var hits = words.isEmpty() ? List.<Reminder>of() : named(items, words);
            var item = words.isEmpty() ? focus : hits.size() == 1 ? hits.getFirst() : null;
            if (item != null && (!words.isEmpty() || pointed || live && !talking)) {
                boolean earlier = ReminderFollowUpResolverPatterns.SOM.matcher(tf).matches() || ReminderFollowUpResolverPatterns.DAY_KEO_DOI_DUA.matcher(tf).matches() && !ReminderFollowUpResolverPatterns.LUI_TRE_MUON.matcher(tf).matches();
                return shift(user, account, item, earlier ? -span.minutes() : span.minutes());
            }
        }
        // Giờ hoặc ngày mới
        var timed = FollowUpText.timed(n);
        if (timed == null || ReminderFollowUpResolverPatterns.CHUA_KHONG_DUOC.matcher(g).matches() && !raw.contains(ReminderFollowUpResolverMessages.DUOC_KHONG) && !raw.contains(ReminderFollowUpResolverMessages.KHONG_PHAI) || ReminderFollowUpResolverPatterns.ROI_HA_SAO_DAY.matcher(n).matches()) return null;
        var words = FollowUpText.left(timed.rest(), FollowUpText.TIME_FILL, plain);
        boolean also = ReminderFollowUpResolverPatterns.CUNG_VAY_THE_NHAC.matcher(tf).matches();
        if (also && timed.date() && !timed.clock() && live && !talking && focus != null && !focus.isRecurring()
                && FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.CUNG_VAY_THE_NHU_CA), plain).isEmpty()) {
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(timed.phrase()), now);
            if (parsed.ok()) return PhraseStep.as(ReminderFollowUpResolverCommands.NHAC_TOI.formatted(VnFormat.time(EverydayText.eventTime(focus, user)).replace(':', 'h'), parsed.eventAt().format(DateTimeFormatter.ofPattern("d/M/yyyy")), focus.getContent()));
        }
        if (live && !talking && !words.isEmpty() && timed.clock() && (also || ReminderFollowUpResolverPatterns.CON_VA_THEM_TIEN.matcher(ChatLanguage.fold(raw)).matches()) && named(items, words).isEmpty()) {
            String task = ReminderFollowUpResolverPatterns.NUA_NHE_NHA.matcher(ReminderFollowUpResolverPatterns.CON_VA_CA_THEM.matcher(timed.rest()).replaceFirst("")).replaceFirst("").replaceAll("\\s+", " ").strip();
            if (task.length() >= 2) return PhraseStep.as(ReminderFollowUpResolverCommands.NHAC_TOI_2.formatted(timed.phrase(), task));
        }
        if (also && !words.isEmpty()) return null;
        if (words.isEmpty()) {
            if (focus == null || !pointed && (!live || talking) && !(recent.at() > 0 && FollowUpText.marked(raw))) return null;
            return reminderPhraseTranslator.moveTo(user, account, focus, timed.phrase(), now);
        }
        // "cái họp mai dời 9h": ngày đứng cạnh tên chỉ để gọi đúng lịch
        var hits = named(items, words);
        if (hits.isEmpty()) return null;
        String when = timed.phrase();
        if (timed.clock() && timed.date() && ReminderFollowUpResolverPatterns.MAI_HOM_NAY_THU.matcher(n).find()) {
            var clock = ReminderFollowUpResolverPatterns.DOI_CHUYEN_SANG_QUA.matcher(n);
            if (clock.find() && FollowUpText.timed(clock.group(1)) != null) when = FollowUpText.timed(clock.group(1)).phrase();
        }
        final String value = when;
        if (hits.size() == 1) return reminderPhraseTranslator.moveTo(user, account, hits.getFirst(), value, now);
        return several(user, account, hits, ReminderFollowUpResolverMessages.BAN_MUON_DOI_LICH_NAO.formatted(value), i -> ReminderFollowUpResolverMessages.DOI_CAI_SO_SANG.formatted(i, value), now);
    }

    private PhraseStep drop(AppUser user, long account, Reminder item) {
        var prompt = edits.selectItem(user, account, true, item.getId(), true);
        return new PhraseStep(null, new OutgoingMessage(ReminderFollowUpResolverMessages.LUC.formatted(item.getContent(), VnFormat.time(EverydayText.eventTime(item, user)), prompt.text()), prompt.buttons()));
    }

    private PhraseStep several(AppUser user, long account, List<Reminder> hits, String question, IntFunction<String> text, LocalDateTime now) {
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return new PhraseStep(null, choicePromptService.ask(account, question, null, hits.stream().limit(ConversationLimits.REMINDER_CHOICES)
                .map(r -> new ChoiceOption(r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), now.toLocalDate()), text.apply(all.indexOf(r.getId()) + 1))).toArray(ChoiceOption[]::new)));
    }

    private PhraseStep shift(AppUser user, long account, Reminder item, long minutes) {
        var old = EverydayText.at(item, user);
        var at = old.plusMinutes(minutes);
        var rule = item.isRecurring() ? item.recurrenceRule().changeTime(old.toLocalTime(), at.toLocalTime()) : null;
        return reminderPhraseTranslator.changed(user, account, item, at, rule, item.isRecurring(), null, null);
    }

    /** Đổi việc cần nhắc hoặc ghi thêm vào việc đó. */
    private PhraseStep content(AppUser user, long account, Reminder item, String s, String f, String raw, LocalDateTime now) {
        if (FollowUpText.span(s) != null || FollowUpText.timed(TimeWords.normalize(s, now.toLocalDate())) != null || MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(s)))) return null;
        String whole = raw.strip(), wf = ChatLanguage.fold(whole);
        var add = ReminderFollowUpResolverPatterns.VA_THOI_NHO_MANG.matcher(wf);
        if (wf.startsWith(ConversationWords.VA_) && !add.matches()) add = ReminderFollowUpResolverPatterns.VA_MANG_CAM_DEM.matcher(wf);
        if (add.matches()) {
            String extra = whole.substring(add.start(1), add.end(1));
            return reminderPhraseTranslator.changed(user, account, item, null, null, false, null, item.getContent() + " (" + extra + ")");
        }
        var rename = ReminderFollowUpResolverPatterns.CHO_MINH_NHAM_THOI.matcher(wf);
        int at = -1, end = -1;
        if (rename.matches()) for (int i = 1; i <= 3 && at < 0; i++) if (rename.group(i) != null) { at = rename.start(i); end = rename.end(i); }
        var direct = ReminderFollowUpResolverPatterns.LA_NHAM_KHONG_PHAI.matcher(wf);
        if (at < 0 && direct.matches()) { at = direct.start(1); end = direct.end(1); }
        if (at < 0) return null;
        // Mẫu câu đọc trên chữ bỏ dấu nên “chuyển nhà” bị cắt mất “nhà” như thể là “nha”
        if (ReminderFollowUpResolverPatterns.HOUSE.matcher(whole.substring(end)).lookingAt()) end = whole.length();
        String title = whole.substring(at, end).strip();
        return title.length() < 2 || title.matches("\\d+") ? null : reminderPhraseTranslator.changed(user, account, item, null, null, false, null, title);
    }

    /** Lịch lặp: nghỉ một hôm, bớt thứ, thêm thứ, riêng một thứ giờ khác. */
    private PhraseStep weekdays(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now) {
        var user = ctx.user();
        var rule = item.recurrenceRule();
        var next = EverydayText.at(item, user);
        boolean off = ReminderFollowUpResolverPatterns.NGHI_KHOI_TRU_BO.matcher(f).matches();
        if (off && ReminderFollowUpResolverPatterns.MAI_HOM_NAY_BUA.matcher(f).matches() && !FollowUpTextPatterns.CLOCK.matcher(n).find()
                && FollowUpText.left(t, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.MAI_NAY_HOM_BUA_NGAY), plain).isEmpty()) {
            var skipped = ReminderFollowUpResolverPatterns.MAI.matcher(f).matches() ? now.toLocalDate().plusDays(1) : now.toLocalDate();
            if (!next.toLocalDate().equals(skipped)) return null;
            return reminderPhraseTranslator.changed(user, account, item, rule.nextAfter(next), null, false, null, null);
        }
        if (rule.freq() != Recurrence.Freq.DAILY && rule.freq() != Recurrence.Freq.WEEKLY) return null;
        var days = FollowUpText.days(f);
        if (days.isEmpty()) return null;
        var old = rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(rule.days());
        var timed = FollowUpText.timed(n);
        if (timed != null && timed.clock()) {
            if (days.size() != 1 || !old.containsAll(days) || !FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.RIENG_CHI_NHAC_LUC_VAO), plain).isEmpty()) return null;
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(ReminderFollowUpResolverPatterns.THU_HAI_BA_TU.matcher(timed.phrase()).replaceAll(" ")), now.toLocalDate().atStartOfDay());
            if (!parsed.ok()) return null;
            var clock = PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), FollowUpTextPatterns.CLOCK.matcher(timed.phrase()).results().findFirst().map(x -> timed.phrase().substring(x.start())).orElse(timed.phrase()), rule.time());
            return reminderPhraseTranslator.split(ctx, item, days.iterator().next(), clock);
        }
        var kept = EnumSet.copyOf(old);
        off = ReminderFollowUpResolverPatterns.NGHI_KHOI_TRU_BO_2.matcher(f).matches();
        if (off) kept.removeAll(days);
        else if (ReminderFollowUpResolverPatterns.THEM_CA_NUA.matcher(f).matches()) kept.addAll(days);
        else if (ReminderFollowUpResolverPatterns.CHI_NHAC_THOI.matcher(f).matches()) { kept.clear(); kept.addAll(days); }
        else return null;
        if (kept.isEmpty() || kept.equals(old) || !FollowUpText.left(ReminderFollowUpResolverPatterns.THU_HAI_BA_TU_2.matcher(f).replaceAll(" "),
                FollowUpText.Words.of(FollowUpTextPatterns.BASE, "nghi khoi tru bo nhac khong can ra them ca chi tu den toi ngay cac vao dung thoi va"), true).isEmpty()) return null;
        var changed = Recurrence.weekly(kept, rule.time());
        return reminderPhraseTranslator.changed(user, account, item, changed.nextAfter(now), changed, true, null, null);
    }
}
