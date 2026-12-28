package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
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
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.TopicFollowUpResolver;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

@Service
public class TopicFollowUpResolverImpl implements TopicFollowUpResolver {

    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ExpenseQuestionTranslator expenseQuestionTranslator;
    private final ExpenseConversationService spending;
    private final AgendaPhraseTranslator agendaPhraseTranslator;
    private final VietnameseTimeParser parser;

    public TopicFollowUpResolverImpl(
            MoneyPhraseTranslator moneyPhraseTranslator, ExpenseQuestionTranslator expenseQuestionTranslator,
            ExpenseConversationService spending,
            AgendaPhraseTranslator agendaPhraseTranslator,
            VietnameseTimeParser parser) {
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.expenseQuestionTranslator = expenseQuestionTranslator;
        this.spending = spending;
        this.agendaPhraseTranslator = agendaPhraseTranslator;
        this.parser = parser;
    }

    @Override
    public PhraseStep topic(AppUser user, long account, TalkTopic topic, String s, String g, LocalDateTime now) {
        var today = now.toLocalDate();
        var m = TopicFollowUpResolverPatterns.THE_CON_VAY_CA.matcher(g);
        if (!m.matches()) return null;
        String x = m.group(1).replaceFirst("^o ", "").strip(), spoken = s.substring(m.start(1), m.end(1)).strip();
        if (TopicFollowUpResolverPatterns.THANG_TUAN_NAM_VUA.matcher(g).matches()) return topic.kind().equals(TopicKind.EXPENSE_REPORT) ? PhraseStep.NONE : null;
        boolean bare = g.equals(x);
        String when = switch (x) {
            case ConversationWords.CA_TUAN, ConversationWords.TUAN, ConversationWords.CA_TUAN_NAY -> "tuan nay";
            case ConversationWords.CA_THANG, ConversationWords.THANG -> "thang nay";
            case ConversationWords.NAY, ConversationWords.HNAY, ConversationWords.BUA_NAY -> "hom nay";
            case ConversationWords.HQUA -> "hom qua";
            default -> x;
        };
        boolean period = TopicFollowUpResolverPatterns.HOM_NAY_QUA_KIA.matcher(when).matches();
        switch (topic.kind()) {
            case TopicKind.EXPENSE_REPORT -> {
                if (period && TopicFollowUpResolverPatterns.HOM_TUAN_NAY_TRUOC.matcher(when).matches())
                    return TopicFollowUpResolverPatterns.sameTime(when).matcher(g).matches() ? PhraseStep.NONE : PhraseStep.as(TopicFollowUpResolverCommands.CON.formatted(accent(when)));
                String asked = EverydayText.period(g, today);
                if (TopicFollowUpResolverPatterns.LON_NHAT_TON_TO.matcher(g).matches() && !asked.isEmpty()) return expenseQuestionTranslator.biggest(user.getId(), account, asked, today);
                // Câu đã nêu cả nhóm lẫn kỳ thì bộ thu chi hiểu trọn vẹn
                if (TopicFollowUpResolverPatterns.HOM_TUAN_THANG_THG.matcher(x).matches()) return PhraseStep.NONE;
                String kept = topic.detail() == null || topic.detail().isEmpty() ? TopicFollowUpResolverMessages.HOM_NAY : topic.detail();
                if (TopicFollowUpResolverPatterns.LON_NHAT_TON_TO.matcher(g).matches()) return expenseQuestionTranslator.biggest(user.getId(), account, kept, today);
                if (TopicFollowUpResolverPatterns.LIET_KE_CHI_TIET.matcher(g).matches()) return PhraseStep.as(TopicFollowUpResolverCommands.CHI_TIET_THU.formatted(kept));
                String category = spending.categoryIn(x);
                if (category == null && TopicFollowUpResolverPatterns.RIENG_CHI.matcher(g).matches() && !period && x.split(" ").length <= ConversationLimits.MAX_CATEGORY_WORDS && !TopicFollowUpResolverPatterns.HOM_TUAN_THANG_NGAY.matcher(x).matches()) return PhraseStep.as(TopicFollowUpResolverCommands.TONG_CHI.formatted(spoken, kept));
                if (category != null && !MoneyMention.has(g) && FollowUpText.left(TopicFollowUpResolverPatterns.DO_XE.matcher(x).replaceAll(" "), FollowUpText.Words.of(FollowUpTextPatterns.BASE), true).size() <= 3) return PhraseStep.as(TopicFollowUpResolverCommands.TONG_CHI.formatted(category, kept));
            }
            case TopicKind.AGENDA -> {
                if (!period) return null;
                String part = TopicFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI.matcher(when).replaceFirst("$1");
                if (TopicFollowUpResolverPatterns.SANG_TRUA_CHIEU_TOI_2.matcher(part).matches()) {
                    var date = when.endsWith(ConversationWords.SAU_MAI) ? today.plusDays(1) : when.endsWith(ConversationWords.SAU_NAY) ? today : LocalDate.parse(topic.detail());
                    return agendaPhraseTranslator.showAgenda(user, account, date, date, part, today);
                }
                var range = range(when, today);
                return range == null ? null : agendaPhraseTranslator.showAgenda(user, account, range[0], range[1], "", today);
            }
            case TopicKind.WEATHER -> {
                String[] old = (topic.detail() + "|").split("\\|", -1);
                if (period) return PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET.formatted((old[0].isEmpty() ? "" : "ở " + old[0] + " "), accent(when)));
                var there = TopicFollowUpResolverPatterns.DO_DAY_TRONG.matcher(x);
                if (there.matches()) {
                    String time = there.group(1) != null ? there.group(1) : there.group(2);
                    if (range(time, today) != null) return PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET.formatted((old[0].isEmpty() ? "" : "ở " + old[0] + " "), accent(time)));
                }
                if (!bare || Character.isUpperCase(spoken.charAt(0))) {
                    String place = TopicFollowUpResolverPatterns.TRONG_TAI_NGOAI.matcher(spoken).replaceFirst("").strip();
                    if (TopicFollowUpResolverPatterns.TOPIC_PATTERN_1_30.matcher(place).matches()) return PhraseStep.as(TopicFollowUpResolverCommands.THOI_TIET_2.formatted(place, (old[1].isEmpty() ? TopicFollowUpResolverMessages.HOM_NAY : old[1])));
                }
            }
            case TopicKind.CORRECT_AMOUNT -> {
                String value = EverydayText.amountOnly(s, FollowUpText.MONEY_FILL, TopicFollowUpResolverMessages.DUNG);
                if (value != null) return PhraseStep.as(TopicFollowUpResolverCommands.SUA_KHOAN.formatted(topic.detail(), value));
            }
            case TopicKind.NEWS -> { if (TopicFollowUpResolverPatterns.TIN_THE_THAO_BONG.matcher(x).matches()) return PhraseStep.as("tin " + TopicFollowUpResolverPatterns.CO_GI.matcher(TopicFollowUpResolverPatterns.TIN.matcher(spoken).replaceFirst("")).replaceFirst("")); }
            case TopicKind.BUDGET -> {
                String value = EverydayText.amountOnly(s, FollowUpText.MONEY_FILL, TopicFollowUpResolverMessages.IT_NHIEU_QUA_DAT_NGAN);
                if (value != null) return PhraseStep.as(TopicFollowUpResolverCommands.DAT_NGAN_SACH.formatted(topic.detail(), value));
                var other = TopicFollowUpResolverPatterns.TOPIC_PATTERN.matcher(ChatLanguage.fold(MoneyWords.expand(s)));
                String category = spending.categoryIn(g);
                if (category != null && TopicFollowUpResolverPatterns.CON_BAO_NHIEU_NHIU.matcher(g).matches()) return PhraseStep.as(TopicFollowUpResolverCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(category));
                if (other.find() && category != null) return PhraseStep.as(TopicFollowUpResolverCommands.DAT_NGAN_SACH.formatted(category, EverydayText.compact(other.group(1))));
                if (TopicFollowUpResolverPatterns.CON_XAI_TIEU_DA.matcher(g).matches()) return PhraseStep.as(TopicFollowUpResolverCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(topic.detail()));
            }
            case TopicKind.BRIEFING -> {
                if (TopicFollowUpResolverPatterns.THOI_TAT_BO_HUY.matcher(g).matches()) return PhraseStep.as("/bantin tat");
                var old = LocalTime.parse(topic.detail());
                String n = TimeWords.normalize(s, today);
                var span = FollowUpText.span(n);
                if (span != null && FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, FollowUpText.plain(s)).isEmpty() && TopicFollowUpResolverPatterns.SOM_TRE_MUON_LUI.matcher(g).matches()) return PhraseStep.as("/bantin " + old.plusMinutes(g.contains(ConversationWords.SOM) ? -span.minutes() : span.minutes()) + " giu");
                var timed = FollowUpText.timed(n);
                if (timed != null && timed.clock() && FollowUpText.left(timed.rest(), FollowUpText.TIME_FILL, FollowUpText.plain(s)).isEmpty()) {
                    var parsed = parser.parse(TopicFollowUpResolverMessages.NHAC.formatted(timed.phrase()), today.atStartOfDay());
                    if (parsed.ok()) return PhraseStep.as("/bantin " + EverydayText.near(parsed.eventAt().toLocalTime(), timed.phrase(), old) + " giu");
                }
            }
            default -> { }
        }
        return null;
    }

    private static String accent(String when) {
        return TopicFollowUpResolverPatterns.NGAY.matcher(TopicFollowUpResolverPatterns.THU.matcher(TopicFollowUpResolverPatterns.CHU_NHAT_CN.matcher(TopicFollowUpResolverPatterns.CUOI_TUAN.matcher(TopicFollowUpResolverPatterns.MOT_NGAY_KIA.matcher(TopicFollowUpResolverPatterns.NGAY_MAI.matcher(TopicFollowUpResolverPatterns.THANG.matcher(TopicFollowUpResolverPatterns.THANG_TRUOC.matcher(TopicFollowUpResolverPatterns.THANG_NAY.matcher(TopicFollowUpResolverPatterns.TUAN_SAU_TOI.matcher(TopicFollowUpResolverPatterns.TUAN_TRUOC.matcher(TopicFollowUpResolverPatterns.TUAN_NAY.matcher(TopicFollowUpResolverPatterns.HOM_KIA.matcher(TopicFollowUpResolverPatterns.HOM_QUA.matcher(TopicFollowUpResolverPatterns.HOM_NAY.matcher(when).replaceFirst(TopicFollowUpResolverMessages.HOM_NAY)).replaceFirst(TopicFollowUpResolverMessages.HOM_QUA)).replaceFirst(TopicFollowUpResolverMessages.HOM_KIA)).replaceFirst(TopicFollowUpResolverMessages.TUAN_NAY)).replaceFirst(TopicFollowUpResolverMessages.TUAN_TRUOC)).replaceFirst(TopicFollowUpResolverMessages.TUAN_TOI)).replaceFirst(TopicFollowUpResolverMessages.THANG_NAY)).replaceFirst(TopicFollowUpResolverMessages.THANG_TRUOC)).replaceFirst(TopicFollowUpResolverMessages.THANG_1)).replaceFirst(TopicFollowUpResolverMessages.NGAY_MAI)).replaceFirst(TopicFollowUpResolverMessages.NGAY_KIA)).replaceFirst(TopicFollowUpResolverMessages.CUOI_TUAN)).replaceFirst(TopicFollowUpResolverMessages.CHU_NHAT)).replaceFirst(TopicFollowUpResolverMessages.THU_1)).replaceFirst(TopicFollowUpResolverMessages.NGAY_1);
    }

    private static LocalDate[] range(String when, LocalDate today) {
        LocalDate a, b;
        if (TopicFollowUpResolverPatterns.HOM_NAY_2.matcher(when).matches()) a = b = today;
        else if (TopicFollowUpResolverPatterns.NGAY_MAI_2.matcher(when).matches()) a = b = today.plusDays(1);
        else if (TopicFollowUpResolverPatterns.MOT_NGAY_KIA_2.matcher(when).matches()) a = b = today.plusDays(2);
        else if (when.equals(ConversationWords.TUAN_NAY)) { a = today; b = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (TopicFollowUpResolverPatterns.TUAN_SAU_TOI_2.matcher(when).matches()) { a = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)); b = a.plusDays(6); }
        else if (when.equals(ConversationWords.CUOI_TUAN)) { b = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); a = b.minusDays(1).isBefore(today) ? today : b.minusDays(1); }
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
