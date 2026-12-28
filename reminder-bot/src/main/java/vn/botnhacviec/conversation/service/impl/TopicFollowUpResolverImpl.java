package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.TopicFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.TopicFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.TopicFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.service.TopicFollowUpResolver;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

@Service
public class TopicFollowUpResolverImpl implements TopicFollowUpResolver {

    private final ExpenseQuestionTranslator expenseQuestionTranslator;
    private final ExpenseConversationService spending;
    private final AgendaPhraseTranslator agendaPhraseTranslator;
    private final VietnameseTimeParser parser;

    public TopicFollowUpResolverImpl(ExpenseQuestionTranslator expenseQuestionTranslator,
            ExpenseConversationService spending,
            AgendaPhraseTranslator agendaPhraseTranslator,
            VietnameseTimeParser parser) {
        this.expenseQuestionTranslator = expenseQuestionTranslator;
        this.spending = spending;
        this.agendaPhraseTranslator = agendaPhraseTranslator;
        this.parser = parser;
    }

    @Override
    public PhraseStep topic(AppUser user, long account, TalkTopic topic, String s, String g, LocalDateTime now) {
        return Decision.firstOf(new TopicTurn(user, account, topic, s, g, now), null,
                this::readTopic, this::byKind);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class TopicTurn {
        private final AppUser user;
        private final long account;
        private final TalkTopic topic;
        private final String s;
        private final String g;
        private final LocalDateTime now;
        private LocalDate today;
        private String x;
        private String spoken;
        private boolean bare;
        private String when;
        private boolean period;
        private String kept;

        private TopicTurn(AppUser user, long account, TalkTopic topic, String s, String g, LocalDateTime now) {
            this.user = user;
            this.account = account;
            this.topic = topic;
            this.s = s;
            this.g = g;
            this.now = now;
        }
    }

    /** Câu nói tiếp kiểu "còn hôm qua thì sao" và kỳ được hỏi. */
    private Decision<PhraseStep> readTopic(TopicTurn turn) {
        turn.today = turn.now.toLocalDate();
        var m = TopicFollowUpResolverPatterns.THE_CON_VAY_CA.matcher(turn.g);
        if (!m.matches()) return Decision.of(null);
        turn.x = m.group(1).replaceFirst("^o ", "").strip();
        turn.spoken = turn.s.substring(m.start(1), m.end(1)).strip();
        if (TopicFollowUpResolverPatterns.THANG_TUAN_NAM_VUA.matcher(turn.g).matches()) return Decision.of(turn.topic.kind()
                .equals(TopicKind.EXPENSE_REPORT) ? PhraseStep.NONE : null);
        turn.bare = turn.g.equals(turn.x);
        turn.when = switch (turn.x) {
            case ConversationWords.CA_TUAN, ConversationWords.TUAN, ConversationWords.CA_TUAN_NAY -> "tuan nay";
            case ConversationWords.CA_THANG, ConversationWords.THANG -> "thang nay";
            case ConversationWords.NAY, ConversationWords.HNAY, ConversationWords.BUA_NAY -> "hom nay";
            case ConversationWords.HQUA -> "hom qua";
            default -> turn.x;
        };
        turn.period = TopicFollowUpResolverPatterns.HOM_NAY_QUA_KIA.matcher(turn.when).matches();
        return Decision.next();
    }

    /** Mỗi chuyện đang nói có cách hiểu riêng. */
    private Decision<PhraseStep> byKind(TopicTurn turn) {
        switch (turn.topic.kind()) {
            case TopicKind.EXPENSE_REPORT -> {
                var reportDone = report(turn);
                if (reportDone.decided()) return reportDone;
            }
            case TopicKind.AGENDA -> {
                return agendaTopic(turn);
            }
            case TopicKind.WEATHER -> {
                var weatherDone = weather(turn);
                if (weatherDone.decided()) return weatherDone;
            }
            case TopicKind.CORRECT_AMOUNT -> {
                String value = EverydayText.amountOnly(turn.s, FollowUpText.MONEY_FILL, TopicFollowUpResolverMessages.DUNG);
                if (value != null) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.SUA_KHOAN.formatted(turn.topic.detail(), value)));
            }
            case TopicKind.NEWS -> {
                if (TopicFollowUpResolverPatterns.TIN_THE_THAO_BONG.matcher(turn.x)
                        .matches()) return Decision.of(PhraseStep.as("tin "
                        + TopicFollowUpResolverPatterns.CO_GI.matcher(TopicFollowUpResolverPatterns.TIN.matcher(turn.spoken)
                        .replaceFirst("")).replaceFirst("")));
            }
            case TopicKind.BUDGET -> {
                var budgetTopicDone = budgetTopic(turn);
                if (budgetTopicDone.decided()) return budgetTopicDone;
            }
            case TopicKind.BRIEFING -> {
                var briefingDone = briefing(turn);
                if (briefingDone.decided()) return briefingDone;
            }
            default -> { }
        }
        return Decision.of(null);
    }

    /** Đang xem thu chi. */
    private Decision<PhraseStep> report(TopicTurn turn) {
        return Decision.tryEach(turn, this::reportPeriod, this::reportCategory);
    }

    /** Đang xem lịch. */
    private Decision<PhraseStep> agendaTopic(TopicTurn turn) {
        if (!turn.period) return Decision.of(null);
        String part = TopicFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI.matcher(turn.when).replaceFirst("$1");
        if (TopicFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI_2.matcher(part).matches()) {
            var date = turn.when.endsWith(ConversationWords.SAU_MAI) ? turn.today.plusDays(1)
                    : turn.when.endsWith(ConversationWords.SAU_NAY) ? turn.today : LocalDate.parse(turn.topic.detail());
            return Decision.of(agendaPhraseTranslator.showAgenda(turn.user, turn.account, date, date, part, turn.today));
        }
        var range = range(turn.when, turn.today);
        return Decision.of(range == null ? null : agendaPhraseTranslator.showAgenda(turn.user, turn.account, range[0], range[1], "", turn.today));
    }

    /** Đang xem thời tiết. */
    private Decision<PhraseStep> weather(TopicTurn turn) {
        String[] old = (turn.topic.detail() + "|").split("\\|", -1);
        if (turn.period) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET.formatted((old[0].isEmpty() ? ""
                : "ở " + old[0] + " "), accent(turn.when))));
        var there = TopicFollowUpResolverPatterns.DO_DAY_TRONG.matcher(turn.x);
        if (there.matches()) {
            String time = there.group(1) != null ? there.group(1) : there.group(2);
            if (range(time,
                    turn.today) != null)
                        return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET.formatted(
                                (old[0].isEmpty() ? "" : "ở " + old[0] + " "), accent(time))));
        }
        if (!turn.bare || Character.isUpperCase(turn.spoken.charAt(0))) {
            String place = TopicFollowUpResolverPatterns.TRONG_TAI_NGOAI.matcher(turn.spoken).replaceFirst("").strip();
            if (TopicFollowUpResolverPatterns.TOPIC_PATTERN_1_30.matcher(place)
                    .matches()) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET_2.formatted(place,
                    (old[1].isEmpty() ? TopicFollowUpResolverMessages.HOM_NAY : old[1]))));
        }
        return Decision.next();
    }

    /** Đang đặt hoặc xem ngân sách. */
    private Decision<PhraseStep> budgetTopic(TopicTurn turn) {
        String value = EverydayText.amountOnly(turn.s, FollowUpText.MONEY_FILL, TopicFollowUpResolverMessages.IT_NHIEU_QUA_DAT_NGAN);
        if (value != null) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.DAT_NGAN_SACH.formatted(turn.topic.detail(), value)));
        var other = TopicFollowUpResolverPatterns.TOPIC_PATTERN.matcher(ChatLanguage.fold(MoneyWords.expand(turn.s)));
        String category = spending.categoryIn(turn.g);
        if (category != null && TopicFollowUpResolverPatterns.CON_BAO_NHIEU_NHIU.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(category)));
        if (other.find()
                && category != null) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.DAT_NGAN_SACH.formatted(category,
                EverydayText.compact(other.group(1)))));
        if (TopicFollowUpResolverPatterns.CON_XAI_TIEU_DA.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(turn.topic.detail())));
        return Decision.next();
    }

    /** Đang chỉnh giờ bản tin. */
    private Decision<PhraseStep> briefing(TopicTurn turn) {
        if (TopicFollowUpResolverPatterns.THOI_TAT_BO_HUY.matcher(turn.g).matches()) return Decision.of(PhraseStep.as("/bantin tat"));
        var old = LocalTime.parse(turn.topic.detail());
        String n = TimeWords.normalize(turn.s, turn.today);
        var span = FollowUpText.span(n);
        if (span != null && FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, FollowUpText.plain(turn.s)).isEmpty()
                && TopicFollowUpResolverPatterns.SOM_TRE_MUON_LUI.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as("/bantin "
                + old.plusMinutes(turn.g.contains(ConversationWords.SOM) ? -span.minutes() : span.minutes()) + " giu"));
        var timed = FollowUpText.timed(n);
        if (timed != null && timed.clock() && FollowUpText.left(timed.rest(), FollowUpText.TIME_FILL, FollowUpText.plain(turn.s)).isEmpty()) {
            var parsed = parser.parse(TopicFollowUpResolverMessages.NHAC.formatted(timed.phrase()), turn.today.atStartOfDay());
            if (parsed.ok()) return Decision.of(PhraseStep.as("/bantin " + EverydayText.near(parsed.eventAt().toLocalTime(), timed.phrase(), old) + " giu"));
        }
        return Decision.next();
    }

    /** "còn hôm qua", "tháng trước khoản nào lớn nhất". */
    private Decision<PhraseStep> reportPeriod(TopicTurn turn) {
        if (turn.period && TopicFollowUpResolverPatterns.HOM_TUAN_NAY_TRUOC.matcher(turn.when).matches())
            return Decision.of(TopicFollowUpResolverPatterns.sameTime(turn.when).matcher(turn.g).matches() ? PhraseStep.NONE
                    : PhraseStep.as(TopicFollowUpResolverCommands.CON.formatted(accent(turn.when))));
        String asked = EverydayText.period(turn.g, turn.today);
        if (TopicFollowUpResolverPatterns.LON_NHAT_TON_TO.matcher(turn.g).matches()
                && !asked.isEmpty()) return Decision.of(expenseQuestionTranslator.biggest(turn.user.getId(), turn.account, asked,
                turn.today));
        // Câu đã nêu cả nhóm lẫn kỳ thì bộ thu chi hiểu trọn vẹn
        if (TopicFollowUpResolverPatterns.HOM_TUAN_THANG_THG.matcher(turn.x).matches()) return Decision.of(PhraseStep.NONE);
        turn.kept = turn.topic.detail() == null || turn.topic.detail().isEmpty() ? TopicFollowUpResolverMessages.HOM_NAY : turn.topic.detail();
        if (TopicFollowUpResolverPatterns.LON_NHAT_TON_TO.matcher(turn.g)
                .matches()) return Decision.of(expenseQuestionTranslator.biggest(turn.user.getId(), turn.account, turn.kept, turn.today));
        if (TopicFollowUpResolverPatterns.LIET_KE_CHI_TIET.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.CHI_TIET_THU.formatted(turn.kept)));
        return Decision.next();
    }

    /** "riêng ăn uống". */
    private Decision<PhraseStep> reportCategory(TopicTurn turn) {
        String category = spending.categoryIn(turn.x);
        if (category == null && TopicFollowUpResolverPatterns.RIENG_CHI.matcher(turn.g).matches() && !turn.period
                && turn.x.split(" ").length <= ConversationLimits.MAX_CATEGORY_WORDS
                && !TopicFollowUpResolverPatterns.HOM_TUAN_THANG_NGAY.matcher(turn.x)
                .matches()) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.TONG_CHI.formatted(turn.spoken, turn.kept)));
        if (category != null && !MoneyMention.has(turn.g)
                && FollowUpText.left(TopicFollowUpResolverPatterns.DO_XE.matcher(turn.x).replaceAll(" "),
                FollowUpText.Words.of(FollowUpTextPatterns.BASE), true)
                .size() <= 3) return Decision.of(PhraseStep.as(TopicFollowUpResolverCommands.TONG_CHI.formatted(category, turn.kept)));
        return Decision.next();
    }

    private static String accent(String when) {
        return Rewrite.apply(when,
                Rewrite.first(TopicFollowUpResolverPatterns.HOM_NAY, TopicFollowUpResolverMessages.HOM_NAY),
                Rewrite.first(TopicFollowUpResolverPatterns.HOM_QUA, TopicFollowUpResolverMessages.HOM_QUA),
                Rewrite.first(TopicFollowUpResolverPatterns.HOM_KIA, TopicFollowUpResolverMessages.HOM_KIA),
                Rewrite.first(TopicFollowUpResolverPatterns.TUAN_NAY, TopicFollowUpResolverMessages.TUAN_NAY),
                Rewrite.first(TopicFollowUpResolverPatterns.TUAN_TRUOC, TopicFollowUpResolverMessages.TUAN_TRUOC),
                Rewrite.first(TopicFollowUpResolverPatterns.TUAN_SAU_TOI, TopicFollowUpResolverMessages.TUAN_TOI),
                Rewrite.first(TopicFollowUpResolverPatterns.THANG_NAY, TopicFollowUpResolverMessages.THANG_NAY),
                Rewrite.first(TopicFollowUpResolverPatterns.THANG_TRUOC, TopicFollowUpResolverMessages.THANG_TRUOC),
                Rewrite.first(TopicFollowUpResolverPatterns.THANG, TopicFollowUpResolverMessages.THANG_1),
                Rewrite.first(TopicFollowUpResolverPatterns.NGAY_MAI, TopicFollowUpResolverMessages.NGAY_MAI),
                Rewrite.first(TopicFollowUpResolverPatterns.MOT_NGAY_KIA, TopicFollowUpResolverMessages.NGAY_KIA),
                Rewrite.first(TopicFollowUpResolverPatterns.CUOI_TUAN, TopicFollowUpResolverMessages.CUOI_TUAN),
                Rewrite.first(TopicFollowUpResolverPatterns.CHU_NHAT_CN, TopicFollowUpResolverMessages.CHU_NHAT),
                Rewrite.first(TopicFollowUpResolverPatterns.THU, TopicFollowUpResolverMessages.THU_1),
                Rewrite.first(TopicFollowUpResolverPatterns.NGAY, TopicFollowUpResolverMessages.NGAY_1));
    }

    private static LocalDate[] range(String when, LocalDate today) {
        LocalDate a, b;
        if (TopicFollowUpResolverPatterns.HOM_NAY_2.matcher(when).matches()) a = b = today;
        else if (TopicFollowUpResolverPatterns.NGAY_MAI_2.matcher(when).matches()) a = b = today.plusDays(1);
        else if (TopicFollowUpResolverPatterns.MOT_NGAY_KIA_2.matcher(when).matches()) a = b = today.plusDays(2);
        else if (when.equals(ConversationWords.TUAN_NAY)) { a = today; b = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (TopicFollowUpResolverPatterns.TUAN_SAU_TOI_2.matcher(when).matches()) {
            a = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
            b = a.plusDays(6);
        }
        else if (when.equals(ConversationWords.CUOI_TUAN)) {
            b = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            a = b.minusDays(1).isBefore(today) ? today : b.minusDays(1);
        }
        else if (when.equals(ConversationWords.THANG_NAY)) { a = today; b = YearMonth.from(today).atEndOfMonth(); }
        else if (when.equals(ConversationWords.THANG_SAU)) { a = YearMonth.from(today).plusMonths(1).atDay(1); b = YearMonth.from(a).atEndOfMonth(); }
        else {
            var d = FollowUpText.days(when);
            if (d.size() == 1) a = b = today.with(TemporalAdjusters.nextOrSame(d.iterator().next()));
            else { a = b = EverydayText.onDate(accent(when), today); if (a == null) return null; }
        }
        return new LocalDate[]{a, b};
    }
}
