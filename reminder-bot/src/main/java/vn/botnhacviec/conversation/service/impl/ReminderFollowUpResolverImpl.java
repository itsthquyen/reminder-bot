package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderFollowUpResolver;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.util.regex.Matcher;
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
        return Decision.firstOf(new FiredTurn(user, account, recent, s, g, f, now, chosen), null,
                this::done, this::readLater, this::postpone);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class FiredTurn {
        private final AppUser user;
        private final long account;
        private final RecentItem recent;
        private final String s;
        private final String g;
        private final String f;
        private final LocalDateTime now;
        private final boolean chosen;
        private Reminder item;
        private boolean plain;
        private LocalDateTime at;

        private FiredTurn(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
            this.user = user;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.f = f;
            this.now = now;
            this.chosen = chosen;
        }
    }

    /** "xong rồi", "uống rồi" sau lời nhắc uống thuốc. */
    private Decision<PhraseStep> done(FiredTurn turn) {
        var found = reminders.any(turn.user.getId(), turn.recent.reminder());
        if (found.isEmpty()) return Decision.of(null);
        turn.item = found.get();
        turn.plain = FollowUpText.plain(turn.s);
        if (ReminderFollowUpResolverPatterns.UH_OK_OKE_BIET.matcher(turn.f).matches()) return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.FIRED_TEXT));
        // Đúng việc vừa nhắc thì hiểu là đã làm: "uống rồi" sau "uống thuốc"
        String first = ChatLanguage.fold(turn.item.getContent()).split(" ")[0];
        if (ReminderFollowUpResolverPatterns.XONG_ROI_DONE_HOAN.matcher(turn.f).matches() && !ReminderFollowUpResolverPatterns.CHUA_KHONG_NUA_LAI.matcher(turn.f).matches()
                && (FollowUpText.left(turn.f, DONE, true).isEmpty() || ReminderFollowUpResolverPatterns.didTask(first).matcher(turn.f).matches())) {
            var which = which(turn.user, turn.account, turn.item, turn.chosen, turn.f);
            if (which != null) return Decision.of(which);
            reminders.act(turn.user, turn.item.getId(), ReminderService.Action.DONE);
            conversationMemoryService.answered(turn.account, turn.item.getId());
            if (conversationMemoryService.fired(turn.account).isEmpty()) conversationMemoryService.touchedReminder(turn.account, turn.item.getId());
            return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.DA_DANH_DAU_XONG.formatted(turn.item.getContent(), (turn.item.isRecurring() ? ReminderFollowUpResolverMessages.LAN_TOI.formatted(VnFormat.when(EverydayText.at(turn.item, turn.user), turn.now.toLocalDate())) : ""))));
        }
        return Decision.next();
    }

    /** "15 phút nữa nhắc lại", "mai nhắc lại", "lát nữa". */
    private Decision<PhraseStep> readLater(FiredTurn turn) {
        String n = TimeWords.normalize(turn.s, turn.now.toLocalDate());
        var wait = FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.NHAC_TIEP_SAU_HOAN_DOI);
        var span = FollowUpText.span(n);
        turn.at = null;
        if (span != null && FollowUpText.left(span.rest(), wait, turn.plain).isEmpty()) turn.at = turn.now.plusMinutes(span.minutes());
        var timed = turn.at == null ? FollowUpText.timed(n) : null;
        if (timed != null && FollowUpText.left(timed.rest(), wait, turn.plain).isEmpty() && !ReminderFollowUpResolverPatterns.NGHI_KHOI_KHONG_CAN.matcher(turn.f).matches()) {
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(timed.phrase()), turn.now);
            if (parsed.ok() && parsed.recurrence() == null)
                turn.at = timed.clock() || !timed.date() ? parsed.eventAt() : parsed.eventAt().toLocalDate().atTime(PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.eventTime(turn.item, turn.user));
        }
        if (turn.at == null && ReminderFollowUpResolverPatterns.LAT_TI_CHUT_TEO.matcher(turn.f).matches() && ReminderFollowUpResolverPatterns.NUA_NHAC_SAU.matcher(turn.f).matches() && FollowUpText.left(turn.s, wait, turn.plain).isEmpty()) turn.at = turn.now.plusMinutes(10);
        return Decision.next();
    }

    /** Dời lời nhắc vừa báo, hoặc hỏi bao lâu nữa. */
    private Decision<PhraseStep> postpone(FiredTurn turn) {
        if (turn.at != null) {
            if (!turn.at.isAfter(turn.now)) return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.GIO_NAY_DA_QUA_ROI));
            var which = which(turn.user, turn.account, turn.item, turn.chosen, turn.f);
            if (which != null) return Decision.of(which);
            var moved = reminders.postpone(turn.user, turn.item.getId(), turn.at.withSecond(0).withNano(0));
            if (moved.isEmpty()) return Decision.of(null);
            conversationMemoryService.answered(turn.account, turn.item.getId());
            conversationMemoryService.touchedReminder(turn.account, moved.get().getId());
            return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.SE_NHAC_LAI.formatted(moved.get().getContent(), VnFormat.when(turn.at.withSecond(0).withNano(0), turn.now.toLocalDate()))));
        }
        if (ReminderFollowUpResolverPatterns.VAN_CHUA_XONG_LAM.matcher(turn.f).matches())
            return Decision.of(new PhraseStep(null, choicePromptService.ask(turn.account, ReminderFollowUpResolverMessages.CHUA_XONG_BAO_LAU_NUA.formatted(turn.item.getContent()), null,
                    new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA, ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA_NHAC_LAI), new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA, ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA_NHAC_LAI), new ChoiceOption(ReminderFollowUpResolverMessages.MAI_CUNG_GIO, ReminderFollowUpResolverMessages.MAI_NHAC_LAI))));
        return Decision.of(null);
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
        return Decision.firstOf(new PointingTurn(user, recent, items, s), null,
                this::byOrder, this::byOther, this::byPartOfDay);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PointingTurn {
        private final AppUser user;
        private final RecentItem recent;
        private final List<Reminder> items;
        private final String s;
        private String f;
        private Matcher m;

        private PointingTurn(AppUser user, RecentItem recent, List<Reminder> items, String s) {
            this.user = user;
            this.recent = recent;
            this.items = items;
            this.s = s;
        }
    }

    /** "cái đầu", "cái thứ hai", "cái cuối". */
    private Decision<Ref> byOrder(PointingTurn turn) {
        turn.f = ChatLanguage.fold(turn.s);
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_VIEC_MUC.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find() && !(ReminderFollowUpResolverPatterns.HAI_BA_SAU.matcher(turn.m.group()).matches() && !turn.m.group().contains(ConversationWords.THU) && !turn.m.group(1).equals(ConversationWords.SAU))) {
            int i = switch (turn.m.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU, ConversationWords.NHAT -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.BON -> 4; case ConversationWords.SAU, ConversationWords.CUOI, ConversationWords.SAU_CUNG, ConversationWords.CUOI_CUNG -> turn.items.size(); default -> Integer.parseInt(turn.m.group(1)); };
            if (i <= turn.items.size()) {
                // Đặt trước chưa chắc tới trước: “cái đầu” có thể là hai lịch khác nhau. Gọi bằng số thì theo danh sách đã xem
                var said = turn.items.stream().sorted(Comparator.comparing(Reminder::getId)).toList().get(i - 1);
                boolean unclear = !said.getId().equals(turn.items.get(i - 1).getId()) && !ReminderFollowUpResolverPatterns.BY_NUMBER.matcher(turn.m.group()).matches();
                return Decision.of(new Ref(turn.items.get(i - 1), cut(turn.s, turn.m.start(), turn.m.end()), unclear ? List.of(said, turn.items.get(i - 1)) : null));
            }
        }
        return Decision.next();
    }

    /** "cái kia" khi chỉ có hai lịch, "cái lúc 9h". */
    private Decision<Ref> byOther(PointingTurn turn) {
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_KIA_CON.matcher(turn.f);
        if (turn.m.find() && turn.items.size() == 2 && turn.recent.reminder() != null)
            return Decision.of(new Ref(turn.items.get(turn.items.get(0).getId().equals(turn.recent.reminder()) ? 1 : 0), cut(turn.s, turn.m.start(), turn.m.end()), null));
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_LUC_GIO.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find() && (turn.m.end() < turn.f.length() || ReminderFollowUpResolverPatterns.THOI_HUY_XOA_BO.matcher(turn.f).matches())) {
            var at = LocalTime.of(Math.min(23, Integer.parseInt(turn.m.group(1))), turn.m.group(2) == null ? 0 : Math.min(59, Integer.parseInt(turn.m.group(2))));
            var hits = turn.items.stream().filter(r -> EverydayText.eventTime(r, turn.user).equals(at) || EverydayText.eventTime(r, turn.user).equals(at.plusHours(12))).toList();
            if (hits.size() == 1) return Decision.of(new Ref(hits.getFirst(), cut(turn.s, turn.m.start(), turn.m.end()), null));
        }
        return Decision.next();
    }

    /** "cái buổi sáng". */
    private Decision<Ref> byPartOfDay(PointingTurn turn) {
        turn.m = ReminderFollowUpResolverPatterns.CAI_LICH_BUOI_SANG.matcher(turn.f);
        if (turn.items.size() > 1 && turn.m.find()) {
            String part = turn.m.group(1);
            var hits = turn.items.stream().filter(r -> { int h = EverydayText.eventTime(r, turn.user).getHour(); return switch (part) { case ConversationWords.SANG -> h < 11; case ConversationWords.TRUA -> h >= 11 && h < 14; case ConversationWords.CHIEU -> h >= 12 && h < 18; default -> h >= 18; }; }).toList();
            if (hits.size() == 1) return Decision.of(new Ref(hits.getFirst(), cut(turn.s, turn.m.start(), turn.m.end()), null));
        }
        return Decision.of(new Ref(null, turn.s, null));
    }

    private static String cut(String s, int a, int b) { return (s.substring(0, a) + " " + s.substring(b)).replaceAll("\\s+", " ").strip(); }

    /** Phần còn lại là tên của đúng một lịch: trả về lịch đó. Trống khi không khớp lịch nào. */
    private static List<Reminder> named(List<Reminder> items, List<String> words) {
        String key = TextNormalizer.fold(String.join(" ", words));
        return key.length() < 2 ? List.of() : items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
    }

    @Override
    public PhraseStep reminder(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking) {
        return Decision.firstOf(new ReminderTurn(ctx, account, recent, s, g, raw, now, talking), null,
                this::findFocus, this::cancel, this::changeRule, this::askBack, this::shiftBySpan, this::readNewTime, this::moveRecent,
                this::moveNamed);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class ReminderTurn {
        private final UserContext ctx;
        private final long account;
        private final RecentItem recent;
        private final String s;
        private final String g;
        private final String raw;
        private final LocalDateTime now;
        private final boolean talking;
        private AppUser user;
        private List<Reminder> items;
        private boolean live;
        private boolean plain;
        private Ref ref;
        private Reminder focus;
        private boolean pointed;
        private String t;
        private String tf;
        private String n;
        private FollowUpText.Timed timed;
        private List<String> words;
        private boolean also;

        private ReminderTurn(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking) {
            this.ctx = ctx;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.raw = raw;
            this.now = now;
            this.talking = talking;
        }
    }

    /** Câu này nói về lịch nào. */
    private Decision<PhraseStep> findFocus(ReminderTurn turn) {
        turn.user = turn.ctx.user();
        String low = TextNormalizer.lower(turn.s);
        if (ReminderFollowUpResolverPatterns.PAST.matcher(low).matches() || ReminderFollowUpResolverPatterns.NEU_GIA_SU_KHONG.matcher(turn.g).matches()
                || turn.g.contains(ConversationWords.GHI_CHU) && !ReminderFollowUpResolverPatterns.THEM_GHI_CHU.matcher(turn.g).matches()) return Decision.of(null);
        turn.items = reminders.upcoming(turn.user.getId());
        if (turn.items.isEmpty()) return Decision.of(null);
        turn.live = turn.recent.reminder() != null && (RecentKind.REMINDER.equals(turn.recent.last()) || RecentKind.FIRED_REMINDER.equals(turn.recent.last()));
        turn.plain = FollowUpText.plain(turn.s);
        turn.ref = refer(turn.user, turn.recent, turn.items, turn.s);
        turn.focus = turn.ref.item() != null ? turn.ref.item() : turn.recent.reminder() == null ? null : turn.items.stream().filter(r -> r.getId().equals(turn.recent.reminder())).findFirst().orElse(null);
        turn.pointed = turn.ref.item() != null;
        turn.t = turn.ref.rest();
        turn.tf = ChatLanguage.fold(turn.t);
        turn.n = TimeWords.normalize(turn.t, turn.now.toLocalDate());
        return Decision.next();
    }

    /** Hủy: "bỏ đi", "không cần nữa", "khỏi đá bóng nữa, xóa đi", "cái họp bỏ đi". */
    private Decision<PhraseStep> cancel(ReminderTurn turn) {
        if (turn.ref.several() != null && turn.live && !turn.talking) {
            var to = FollowUpText.timed(turn.n);
            if (to != null && FollowUpText.left(to.rest(), FollowUpText.TIME_FILL, turn.plain).size() <= ReminderFollowUpResolverMessages.FEW_WORDS)
                return Decision.of(several(turn.user, turn.account, turn.ref.several(), ReminderFollowUpResolverMessages.BAN_MUON_DOI_LICH_NAO.formatted(to.phrase()), i -> ReminderFollowUpResolverMessages.DOI_CAI_SO_SANG.formatted(i, to.phrase()), turn.now));
        }

        // Hủy: "bỏ đi", "không cần nữa", "khỏi đá bóng nữa, xóa đi", "cái họp bỏ đi"
        if (ReminderFollowUpResolverPatterns.HUY_XOA_BO_KHOI.matcher(turn.tf).matches() && !ReminderFollowUpResolverPatterns.THI.matcher(turn.tf).matches() && FollowUpText.timed(turn.n) == null) {
            var words = FollowUpText.left(turn.t, FollowUpText.DROP, turn.plain);
            if (words.isEmpty() && turn.focus != null && (turn.live && !turn.talking || turn.pointed)) return Decision.of(drop(turn.user, turn.account, turn.focus));
            if (!words.isEmpty() && words.size() <= ConversationLimits.MAX_REMINDER_WORDS) {
                var hits = named(turn.items, words);
                if (hits.size() == 1) return Decision.of(drop(turn.user, turn.account, hits.getFirst()));
                if (hits.size() > 1) return Decision.of(several(turn.user, turn.account, hits, ReminderFollowUpResolverMessages.BAN_MUON_HUY_LICH_NAO, i -> ReminderFollowUpResolverMessages.HUY_CAI_SO.formatted(i), turn.now));
            }
        }
        if (turn.raw.contains(",") && ReminderFollowUpResolverPatterns.HUY_XOA_BO.matcher(ChatLanguage.fold(turn.raw)).matches() && turn.live && turn.focus != null) {
            // "khỏi đá bóng nữa, xóa đi": tên lịch nằm ở vế trước
            var hits = named(turn.items, FollowUpText.left(turn.raw.substring(0, turn.raw.lastIndexOf(',')), FollowUpText.DROP, turn.plain));
            if (hits.size() == 1 && FollowUpText.left(turn.s, FollowUpText.DROP, turn.plain).isEmpty()) return Decision.of(drop(turn.user, turn.account, hits.getFirst()));
        }
        return Decision.next();
    }

    /** Đổi các thứ trong tuần, nhắc trước, lặp lại hoặc nội dung của lịch vừa đặt. */
    private Decision<PhraseStep> changeRule(ReminderTurn turn) {
        if (turn.focus != null && turn.focus.isRecurring() && (turn.live && !turn.talking || turn.pointed)) {
            var step = weekdays(turn.ctx, turn.account, turn.focus, turn.t, turn.tf, turn.n, turn.plain, turn.now);
            if (step != null) return Decision.of(step);
        }
        if (turn.live && !turn.talking && turn.focus != null) {
            var changeRecentDone = changeRecent(turn);
            if (changeRecentDone.decided()) return changeRecentDone;
        }
        return Decision.next();
    }

    /** Lịch vừa đặt: nhắc trước, lặp lại, đổi nội dung. */
    private Decision<PhraseStep> changeRecent(ReminderTurn turn) {
        // Nhắc trước
        var early = FollowUpText.span(turn.n);
        if (early != null && ReminderFollowUpResolverPatterns.NHAC_BAO.matcher(turn.tf).matches() && ReminderFollowUpResolverPatterns.TRUOC_SOM.matcher(turn.tf).matches()
                && FollowUpText.left(early.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.NHAC_BAO_TRUOC_SOM_GIO), turn.plain).isEmpty())
            return Decision.of(reminderPhraseTranslator.changed(turn.user, turn.account, turn.focus, null, null, false, (int) early.minutes(), null));
        // Lặp lại
        var every = ReminderFollowUpResolverPatterns.HANG_MOI_THEO_DINH.matcher(turn.tf);
        if (every.find() && FollowUpText.timed(turn.n) == null && FollowUpText.left(turn.t, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.NO_HANG_MOI_THEO_NGAY), turn.plain).isEmpty()) {
            var at = EverydayText.at(turn.focus, turn.user);
            String unit = every.group(1) != null ? every.group(1) : every.group(2) == null ? "ngay" : every.group(2);
            var rule = switch (unit) {
                case ConversationWords.TUAN -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                case ConversationWords.THANG -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
                default -> Recurrence.daily(at.toLocalTime());
            };
            return Decision.of(reminderPhraseTranslator.changed(turn.user, turn.account, turn.focus, at, rule, true, null, null));
        }
        var content = content(turn.user, turn.account, turn.focus, turn.s, turn.tf, turn.raw, turn.now);
        if (content != null) return Decision.of(content);
        return Decision.next();
    }

    /** Hỏi lại lịch vừa đặt: "mấy giờ thế". */
    private Decision<PhraseStep> askBack(ReminderTurn turn) {
        // Hỏi lại lịch vừa đặt
        if (turn.live && !turn.talking && turn.focus != null && !ReminderFollowUpResolverPatterns.BAY_GIO_LA_MAY.matcher(turn.g).matches() && ReminderFollowUpResolverPatterns.MAY_NAO_GI_CHUA.matcher(turn.g).matches() && FollowUpText.timed(turn.n) == null
                && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.AY_THE_MAY_GIO_HOM), turn.plain).isEmpty())
            return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.DA_DAT_ROI_TOI_GIO.formatted(turn.focus.getContent(), VnFormat.when(EverydayText.at(turn.focus, turn.user), turn.now.toLocalDate()), (turn.focus.isRecurring() ? ReminderFollowUpResolverMessages.REMINDER_TEXT.formatted(turn.focus.recurrenceRule().describe()) : ""))));

        if (ReminderFollowUpResolverPatterns.MAY_GIO_KHI_NAO.matcher(turn.g).matches() && FollowUpText.timed(turn.n) == null) {
            var hits = named(turn.items, FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.MAY_GIO_KHI_NAO_LUC), turn.plain));
            if (hits.size() == 1) return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.REMINDER_TEXT_2.formatted(hits.getFirst().getContent(), VnFormat.when(EverydayText.at(hits.getFirst(), turn.user), turn.now.toLocalDate()))));
        }
        return Decision.next();
    }

    /** Lùi hoặc sớm hơn: "lùi 1 tiếng", "sớm hơn 15 phút". */
    private Decision<PhraseStep> shiftBySpan(ReminderTurn turn) {
        // Lùi, sớm theo khoảng thời gian
        var span = FollowUpText.span(turn.n);
        boolean towards = ReminderFollowUpResolverPatterns.TOI_DEN_SANG_THANH.matcher(turn.tf).matches() && !ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM.matcher(turn.tf).matches();
        if (span != null && !towards && (!span.hours() || ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM_2.matcher(turn.tf).matches()) && ReminderFollowUpResolverPatterns.LUI_TRE_MUON_SOM_3.matcher(turn.tf).matches() && !ReminderFollowUpResolverPatterns.NHAC_BAO_2.matcher(turn.tf).matches()) {
            var words = FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, turn.plain);
            var hits = words.isEmpty() ? List.<Reminder>of() : named(turn.items, words);
            var item = words.isEmpty() ? turn.focus : hits.size() == 1 ? hits.getFirst() : null;
            if (item != null && (!words.isEmpty() || turn.pointed || turn.live && !turn.talking)) {
                boolean earlier = ReminderFollowUpResolverPatterns.SOM.matcher(turn.tf).matches() || ReminderFollowUpResolverPatterns.DAY_KEO_DOI_DUA.matcher(turn.tf).matches() && !ReminderFollowUpResolverPatterns.LUI_TRE_MUON.matcher(turn.tf).matches();
                return Decision.of(shift(turn.user, turn.account, item, earlier ? -span.minutes() : span.minutes()));
            }
        }
        return Decision.next();
    }

    /** Giờ hoặc ngày mới có trong câu không. */
    private Decision<PhraseStep> readNewTime(ReminderTurn turn) {
        // Giờ hoặc ngày mới
        turn.timed = FollowUpText.timed(turn.n);
        if (turn.timed == null || ReminderFollowUpResolverPatterns.CHUA_KHONG_DUOC.matcher(turn.g).matches() && !turn.raw.contains(ReminderFollowUpResolverMessages.DUOC_KHONG) && !turn.raw.contains(ReminderFollowUpResolverMessages.KHONG_PHAI) || ReminderFollowUpResolverPatterns.ROI_HA_SAO_DAY.matcher(turn.n).matches()) return Decision.of(null);
        turn.words = FollowUpText.left(turn.timed.rest(), FollowUpText.TIME_FILL, turn.plain);
        turn.also = ReminderFollowUpResolverPatterns.CUNG_VAY_THE_NHAC.matcher(turn.tf).matches();
        if (turn.also && turn.timed.date() && !turn.timed.clock() && turn.live && !turn.talking && turn.focus != null && !turn.focus.isRecurring()
                && FollowUpText.left(turn.timed.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.CUNG_VAY_THE_NHU_CA), turn.plain).isEmpty()) {
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(turn.timed.phrase()), turn.now);
            if (parsed.ok()) return Decision.of(PhraseStep.as(ReminderFollowUpResolverCommands.NHAC_TOI.formatted(VnFormat.time(EverydayText.eventTime(turn.focus, turn.user)).replace(':', 'h'), parsed.eventAt().format(DateTimeFormatter.ofPattern("d/M/yyyy")), turn.focus.getContent())));
        }
        return Decision.next();
    }

    /** Đặt thêm việc khác, hoặc dời đúng lịch đang nói. */
    private Decision<PhraseStep> moveRecent(ReminderTurn turn) {
        if (turn.live && !turn.talking && !turn.words.isEmpty() && turn.timed.clock() && (turn.also || ReminderFollowUpResolverPatterns.CON_VA_THEM_TIEN.matcher(ChatLanguage.fold(turn.raw)).matches()) && named(turn.items, turn.words).isEmpty()) {
            String task = ReminderFollowUpResolverPatterns.NUA_NHE_NHA.matcher(ReminderFollowUpResolverPatterns.CON_VA_CA_THEM.matcher(turn.timed.rest()).replaceFirst("")).replaceFirst("").replaceAll("\\s+", " ").strip();
            if (task.length() >= 2) return Decision.of(PhraseStep.as(ReminderFollowUpResolverCommands.NHAC_TOI_2.formatted(turn.timed.phrase(), task)));
        }
        if (turn.also && !turn.words.isEmpty()) return Decision.of(null);
        if (turn.words.isEmpty()) {
            if (turn.focus == null || !turn.pointed && (!turn.live || turn.talking) && !(turn.recent.at() > 0 && FollowUpText.marked(turn.raw))) return Decision.of(null);
            return Decision.of(reminderPhraseTranslator.moveTo(turn.user, turn.account, turn.focus, turn.timed.phrase(), turn.now));
        }
        return Decision.next();
    }

    /** "cái họp mai dời 9h": ngày đứng cạnh tên chỉ để gọi đúng lịch. */
    private Decision<PhraseStep> moveNamed(ReminderTurn turn) {
        // "cái họp mai dời 9h": ngày đứng cạnh tên chỉ để gọi đúng lịch
        var hits = named(turn.items, turn.words);
        if (hits.isEmpty()) return Decision.of(null);
        String when = turn.timed.phrase();
        if (turn.timed.clock() && turn.timed.date() && ReminderFollowUpResolverPatterns.MAI_HOM_NAY_THU.matcher(turn.n).find()) {
            var clock = ReminderFollowUpResolverPatterns.DOI_CHUYEN_SANG_QUA.matcher(turn.n);
            if (clock.find() && FollowUpText.timed(clock.group(1)) != null) when = FollowUpText.timed(clock.group(1)).phrase();
        }
        final String value = when;
        if (hits.size() == 1) return Decision.of(reminderPhraseTranslator.moveTo(turn.user, turn.account, hits.getFirst(), value, turn.now));
        return Decision.of(several(turn.user, turn.account, hits, ReminderFollowUpResolverMessages.BAN_MUON_DOI_LICH_NAO.formatted(value), i -> ReminderFollowUpResolverMessages.DOI_CAI_SO_SANG.formatted(i, value), turn.now));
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
        return Decision.firstOf(new WeekdayTurn(ctx, account, item, t, f, n, plain, now), null,
                this::skipOnce, this::splitDay, this::changeDays);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class WeekdayTurn {
        private final UserContext ctx;
        private final long account;
        private final Reminder item;
        private final String t;
        private final String f;
        private final String n;
        private final boolean plain;
        private final LocalDateTime now;
        private AppUser user;
        private Recurrence rule;
        private boolean off;
        private Set<DayOfWeek> days;
        private EnumSet<DayOfWeek> old;

        private WeekdayTurn(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now) {
            this.ctx = ctx;
            this.account = account;
            this.item = item;
            this.t = t;
            this.f = f;
            this.n = n;
            this.plain = plain;
            this.now = now;
        }
    }

    /** "mai nghỉ": bỏ đúng một lần. */
    private Decision<PhraseStep> skipOnce(WeekdayTurn turn) {
        turn.user = turn.ctx.user();
        turn.rule = turn.item.recurrenceRule();
        var next = EverydayText.at(turn.item, turn.user);
        turn.off = ReminderFollowUpResolverPatterns.NGHI_KHOI_TRU_BO.matcher(turn.f).matches();
        if (turn.off && ReminderFollowUpResolverPatterns.MAI_HOM_NAY_BUA.matcher(turn.f).matches() && !FollowUpTextPatterns.CLOCK.matcher(turn.n).find()
                && FollowUpText.left(turn.t, FollowUpText.Words.of(FollowUpTextPatterns.BASE, ReminderFollowUpResolverMessages.MAI_NAY_HOM_BUA_NGAY), turn.plain).isEmpty()) {
            var skipped = ReminderFollowUpResolverPatterns.MAI.matcher(turn.f).matches() ? turn.now.toLocalDate().plusDays(1) : turn.now.toLocalDate();
            if (!next.toLocalDate().equals(skipped)) return Decision.of(null);
            return Decision.of(reminderPhraseTranslator.changed(turn.user, turn.account, turn.item, turn.rule.nextAfter(next), null, false, null, null));
        }
        return Decision.next();
    }

    /** "riêng thứ 6 thì 6 giờ": tách thứ đó ra giờ khác. */
    private Decision<PhraseStep> splitDay(WeekdayTurn turn) {
        if (turn.rule.freq() != Recurrence.Freq.DAILY && turn.rule.freq() != Recurrence.Freq.WEEKLY) return Decision.of(null);
        turn.days = FollowUpText.days(turn.f);
        if (turn.days.isEmpty()) return Decision.of(null);
        turn.old = turn.rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(turn.rule.days());
        var timed = FollowUpText.timed(turn.n);
        if (timed != null && timed.clock()) {
            if (turn.days.size() != 1 || !turn.old.containsAll(turn.days) || !FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.RIENG_CHI_NHAC_LUC_VAO), turn.plain).isEmpty()) return Decision.of(null);
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(ReminderFollowUpResolverPatterns.THU_HAI_BA_TU.matcher(timed.phrase()).replaceAll(" ")), turn.now.toLocalDate().atStartOfDay());
            if (!parsed.ok()) return Decision.of(null);
            var clock = PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), FollowUpTextPatterns.CLOCK.matcher(timed.phrase()).results().findFirst().map(x -> timed.phrase().substring(x.start())).orElse(timed.phrase()), turn.rule.time());
            return Decision.of(reminderPhraseTranslator.split(turn.ctx, turn.item, turn.days.iterator().next(), clock));
        }
        return Decision.next();
    }

    /** "nghỉ thứ 7", "thêm chủ nhật", "chỉ thứ 2 thôi". */
    private Decision<PhraseStep> changeDays(WeekdayTurn turn) {
        var kept = EnumSet.copyOf(turn.old);
        turn.off = ReminderFollowUpResolverPatterns.NGHI_KHOI_TRU_BO_2.matcher(turn.f).matches();
        if (turn.off) kept.removeAll(turn.days);
        else if (ReminderFollowUpResolverPatterns.THEM_CA_NUA.matcher(turn.f).matches()) kept.addAll(turn.days);
        else if (ReminderFollowUpResolverPatterns.CHI_NHAC_THOI.matcher(turn.f).matches()) { kept.clear(); kept.addAll(turn.days); }
        else return Decision.of(null);
        if (kept.isEmpty() || kept.equals(turn.old) || !FollowUpText.left(ReminderFollowUpResolverPatterns.THU_HAI_BA_TU_2.matcher(turn.f).replaceAll(" "),
                FollowUpText.Words.of(FollowUpTextPatterns.BASE, "nghi khoi tru bo nhac khong can ra them ca chi tu den toi ngay cac vao dung thoi va"), true).isEmpty()) return Decision.of(null);
        var changed = Recurrence.weekly(kept, turn.rule.time());
        return Decision.of(reminderPhraseTranslator.changed(turn.user, turn.account, turn.item, changed.nextAfter(turn.now), changed, true, null, null));
    }
}
