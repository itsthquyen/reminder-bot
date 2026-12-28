package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.service.WeekdayRuleResolver;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

@Service
public class WeekdayRuleResolverImpl implements WeekdayRuleResolver {

    private final VietnameseTimeParser parser;
    private final ReminderPhraseTranslator reminderPhraseTranslator;

    public WeekdayRuleResolverImpl(VietnameseTimeParser parser, ReminderPhraseTranslator reminderPhraseTranslator) {
        this.parser = parser;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
    }

    static final class PartTime {
        static boolean of(String phrase) { return ReminderFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI.matcher(phrase).find(); }
    }

    @Override
    public PhraseStep weekdays(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now) {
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
                && FollowUpText.left(turn.t, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                        ReminderFollowUpResolverMessages.MAI_NAY_HOM_BUA_NGAY), turn.plain).isEmpty()) {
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
            if (turn.days.size() != 1 || !turn.old.containsAll(turn.days)
                    || !FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE,
                    ReminderFollowUpResolverMessages.RIENG_CHI_NHAC_LUC_VAO), turn.plain).isEmpty()) return Decision.of(null);
            var parsed =
                    parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(
                            ReminderFollowUpResolverPatterns.THU_HAI_BA_TU.matcher(timed.phrase()).replaceAll(" ")), turn.now.toLocalDate()
                            .atStartOfDay());
            if (!parsed.ok()) return Decision.of(null);
            var clock = PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime()
                    : EverydayText.near(parsed.eventAt().toLocalTime(), FollowUpTextPatterns.CLOCK.matcher(timed.phrase()).results()
                    .findFirst().map(x -> timed.phrase().substring(x.start())).orElse(timed.phrase()), turn.rule.time());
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
                FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                        "nghi khoi tru bo nhac khong can ra them ca chi tu den toi ngay cac vao dung thoi va"), true)
                        .isEmpty()) return Decision.of(null);
        var changed = Recurrence.weekly(kept, turn.rule.time());
        return Decision.of(reminderPhraseTranslator.changed(turn.user, turn.account, turn.item, changed.nextAfter(turn.now), changed, true, null, null));
    }
}
