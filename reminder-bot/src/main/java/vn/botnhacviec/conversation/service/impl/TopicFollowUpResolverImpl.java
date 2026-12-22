package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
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

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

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
        var m = Pattern.compile("^(?:a )?(?:(?:the con|vay con|con ca|con|the|vay|va|rieng|chi|tinh|trong do|gom ca) )?(.+?)(?: (?:thi sao|thi bao nhieu|thi|the nao|sao nhi|sao|nhieu|nhiu|bao nhieu|het may|het bao nhieu|nua|thoi|nhi|co gi khong|co gi|roi|tong bao nhieu))*$").matcher(g);
        if (!m.matches()) return null;
        String x = m.group(1).replaceFirst("^o ", "").strip(), spoken = s.substring(m.start(1), m.end(1)).strip();
        if (g.matches(".*\\b(?:thang|tuan|nam) (?:vua )?roi\\b.*")) return topic.kind().equals("Q") ? PhraseStep.NONE : null;
        boolean bare = g.equals(x);
        String when = switch (x) {
            case "ca tuan", "tuan", "ca tuan nay" -> "tuan nay";
            case "ca thang", "thang" -> "thang nay";
            case "nay", "hnay", "bua nay" -> "hom nay";
            case "hqua" -> "hom qua";
            default -> x;
        };
        boolean period = when.matches("hom (?:nay|qua|kia)|tuan (?:nay|truoc|sau|toi)|thang (?:nay|truoc|sau|\\d{1,2})|(?:ngay )?mai|mot|ngay (?:kia|mot)|cuoi tuan|(?:thu |t)(?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat|cn|(?:sang|trua|chieu|toi)(?: nay| mai)?|\\d{1,2}/\\d{1,2}|ngay \\d{1,2}");
        switch (topic.kind()) {
            case "Q" -> {
                if (period && when.matches("hom.*|tuan (?:nay|truoc)|thang (?:nay|truoc|\\d+)|\\d.*"))
                    return g.matches("(?:(?:con|the|vay) )?" + Pattern.quote(when) + "(?: thi sao| nua)?") ? PhraseStep.NONE : PhraseStep.as("còn " + accent(when));
                String asked = EverydayText.period(g, today);
                if (g.matches(".*\\b(?:lon nhat|ton nhat|to nhat|nhieu nhat|dat nhat|cao nhat)\\b.*") && !asked.isEmpty()) return expenseQuestionTranslator.biggest(user.getId(), account, asked, today);
                // Câu đã nêu cả nhóm lẫn kỳ thì bộ thu chi hiểu trọn vẹn
                if (x.matches(".*\\b(?:hom|tuan|thang|thg|t\\d{1,2}|ngay|bua|nam)\\b.*")) return PhraseStep.NONE;
                String kept = topic.detail() == null || topic.detail().isEmpty() ? "hôm nay" : topic.detail();
                if (g.matches(".*\\b(?:lon nhat|ton nhat|to nhat|nhieu nhat|dat nhat|cao nhat)\\b.*")) return expenseQuestionTranslator.biggest(user.getId(), account, kept, today);
                if (g.matches("(?:liet ke|ke|chi tiet|cu the|xem)(?: ra| tung khoan| chi tiet| cu the| xem| di| tung cai)*|(?:gom|co)(?: nhung)?(?: khoan)? (?:gi|nao)|tung khoan(?: di| xem)?")) return PhraseStep.as("chi tiết thu chi " + kept);
                String category = spending.categoryIn(x);
                if (category == null && g.matches("(?:rieng|chi) .+") && !period && x.split(" ").length <= 3 && !x.matches(".*\\b(?:hom|tuan|thang|ngay|bua|nam)\\b.*")) return PhraseStep.as("tổng chi " + spoken + " " + kept);
                if (category != null && !MoneyMention.has(g) && FollowUpText.left(x.replaceAll("\\b(?:do|xe)\\b", " "), FollowUpText.Words.of(FollowUpText.BASE), true).size() <= 3) return PhraseStep.as("tổng chi " + category + " " + kept);
            }
            case "A" -> {
                if (!period) return null;
                String part = when.replaceFirst("^(sang|trua|chieu|toi)(?: (?:nay|mai))?$", "$1");
                if (part.matches("sang|trua|chieu|toi")) {
                    var date = when.endsWith(" mai") ? today.plusDays(1) : when.endsWith(" nay") ? today : LocalDate.parse(topic.detail());
                    return agendaPhraseTranslator.showAgenda(user, account, date, date, part, today);
                }
                var range = range(when, today);
                return range == null ? null : agendaPhraseTranslator.showAgenda(user, account, range[0], range[1], "", today);
            }
            case "W" -> {
                String[] old = (topic.detail() + "|").split("\\|", -1);
                if (period) return PhraseStep.as("thời tiết " + (old[0].isEmpty() ? "" : "ở " + old[0] + " ") + accent(when));
                var there = Pattern.compile("^(.+?) (?:o do|o day|trong do|o day|do|day)$|^(?:do|day|trong do|o day) (.+)$").matcher(x);
                if (there.matches()) {
                    String time = there.group(1) != null ? there.group(1) : there.group(2);
                    if (range(time, today) != null) return PhraseStep.as("thời tiết " + (old[0].isEmpty() ? "" : "ở " + old[0] + " ") + accent(time));
                }
                if (!bare || Character.isUpperCase(spoken.charAt(0))) {
                    String place = spoken.replaceFirst(FollowUpText.F + "^(?:ở|trong|tại|ngoài) ", "").strip();
                    if (place.matches("(?U)\\p{Lu}[\\p{L} ]{1,30}")) return PhraseStep.as("thời tiết ở " + place + " " + (old[1].isEmpty() ? "hôm nay" : old[1]));
                }
            }
            case "X" -> {
                String value = EverydayText.amountOnly(s, FollowUpText.MONEY_FILL, "đúng");
                if (value != null) return PhraseStep.as("sửa khoản #" + topic.detail() + " " + value);
            }
            case "T" -> { if (x.matches("(?:tin )?(?:the thao|bong da|kinh te|kinh doanh|the gioi|phap luat|giai tri|cong nghe|suc khoe|giao duc|thoi su).*")) return PhraseStep.as("tin " + spoken.replaceFirst(FollowUpText.F + "^tin ", "").replaceFirst(FollowUpText.F + " có gì.*", "")); }
            case "B" -> {
                String value = EverydayText.amountOnly(s, FollowUpText.MONEY_FILL, "ít nhiều quá đặt ngân sách hạn mức");
                if (value != null) return PhraseStep.as("đặt ngân sách " + topic.detail() + " " + value);
                var other = Pattern.compile(EverydayText.AMT).matcher(ChatLanguage.fold(MoneyWords.expand(s)));
                String category = spending.categoryIn(g);
                if (category != null && g.matches(".*\\bcon\\b.*\\b(?:bao nhieu|nhieu|nhiu|bn)\\b.*")) return PhraseStep.as("ngân sách " + category + " còn bao nhiêu?");
                if (other.find() && category != null) return PhraseStep.as("đặt ngân sách " + category + " " + EverydayText.compact(other.group(1)));
                if (g.matches("(?:con|xai|tieu|da tieu|da xai|chi)?(?: lai| duoc tieu| duoc xai| duoc)?(?: het)? ?(?:bao nhieu|nhieu|nhiu|may|bn)(?: nua| roi)*")) return PhraseStep.as("ngân sách " + topic.detail() + " còn bao nhiêu?");
            }
            case "G" -> {
                if (g.matches("(?:thoi )?(?:tat|bo|huy|dung)(?: di| ban tin| no di)*")) return PhraseStep.as("/bantin tat");
                var old = LocalTime.parse(topic.detail());
                String n = TimeWords.normalize(s, today);
                var span = FollowUpText.span(n);
                if (span != null && FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, FollowUpText.plain(s)).isEmpty() && g.matches(".*\\b(?:som|tre|muon|lui)\\b.*")) return PhraseStep.as("/bantin " + old.plusMinutes(g.contains("som") ? -span.minutes() : span.minutes()) + " giu");
                var timed = FollowUpText.timed(n);
                if (timed != null && timed.clock() && FollowUpText.left(timed.rest(), FollowUpText.TIME_FILL, FollowUpText.plain(s)).isEmpty()) {
                    var parsed = parser.parse("nhắc " + timed.phrase(), today.atStartOfDay());
                    if (parsed.ok()) return PhraseStep.as("/bantin " + EverydayText.near(parsed.eventAt().toLocalTime(), timed.phrase(), old) + " giu");
                }
            }
            default -> { }
        }
        return null;
    }

    private static String accent(String when) {
        return when.replaceFirst("^hom nay$", "hôm nay").replaceFirst("^hom qua$", "hôm qua").replaceFirst("^hom kia$", "hôm kia").replaceFirst("^tuan nay$", "tuần này").replaceFirst("^tuan truoc$", "tuần trước")
                .replaceFirst("^tuan (?:sau|toi)$", "tuần tới").replaceFirst("^thang nay$", "tháng này").replaceFirst("^thang truoc$", "tháng trước").replaceFirst("^thang (\\d+)$", "tháng $1").replaceFirst("^(?:ngay )?mai$", "ngày mai")
                .replaceFirst("^(?:mot|ngay mot|ngay kia)$", "ngày kia").replaceFirst("^cuoi tuan$", "cuối tuần").replaceFirst("^(?:chu nhat|cn)$", "chủ nhật").replaceFirst("^(?:thu |t)(\\S+)$", "thứ $1")
                .replaceFirst("^ngay (\\d+)$", "ngày $1");
    }

    private static LocalDate[] range(String when, LocalDate today) {
        LocalDate a, b;
        if (when.matches("hom nay")) a = b = today;
        else if (when.matches("(?:ngay )?mai")) a = b = today.plusDays(1);
        else if (when.matches("mot|ngay (?:kia|mot)")) a = b = today.plusDays(2);
        else if (when.equals("tuan nay")) { a = today; b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (when.matches("tuan (?:sau|toi)")) { a = today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)); b = a.plusDays(6); }
        else if (when.equals("cuoi tuan")) { b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); a = b.minusDays(1).isBefore(today) ? today : b.minusDays(1); }
        else if (when.equals("thang nay")) { a = today; b = YearMonth.from(today).atEndOfMonth(); }
        else if (when.equals("thang sau")) { a = YearMonth.from(today).plusMonths(1).atDay(1); b = YearMonth.from(a).atEndOfMonth(); }
        else {
            var d = FollowUpText.days(when);
            if (d.size() == 1) a = b = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(d.iterator().next()));
            else { a = b = EverydayText.onDate(accent(when), today); if (a == null) return null; }
        }
        return new LocalDate[]{a, b};
    }
}
