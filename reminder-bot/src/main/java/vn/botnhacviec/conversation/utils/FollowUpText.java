package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.FollowUpTextMessages;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.StringJoiner;

public final class FollowUpText {

    // ------------------------------------------------------------------ từ đệm

    public record Words(Set<String> exact, Set<String> folded) {
        public static Words of(String... lists) {
            var a = new HashSet<String>();
            for (String l : lists) a.addAll(List.of(l.strip().split("\\s+")));
            var b = new HashSet<String>();
            a.forEach(w -> b.add(TextNormalizer.fold(w)));
            return new Words(Set.copyOf(a), Set.copyOf(b));
        }
        public boolean has(String word, boolean plain) { return exact.contains(word) || plain && folded.contains(word); }
    }

    public static final Words TIME_FILL = Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpTextMessages.VAO_LUC_GIO_LICH_CUNG);

    public static final Words SHIFT_FILL = Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpTextMessages.VAO_LICH_GIO_TRE_MUON);

    public static final Words MONEY_FILL = Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpTextMessages.KHOAN_TIEN_SO_HET_TONG);

    public static final Words DROP = Words.of(FollowUpTextPatterns.BASE, FollowUpTextMessages.HUY_XOA_BO_KHOI_DUNG);

    public static boolean plain(String s) {
        String low = TextNormalizer.lower(s);
        return low.equals(TextNormalizer.fold(low));
    }

    /** Các từ còn lại sau khi bỏ từ đệm, giữ nguyên thứ tự. */
    public static List<String> left(String text, Words fill, boolean plain) {
        var out = new ArrayList<String>();
        for (String w : FollowUpTextPatterns.NOT_CONTENT_CHARS.split(
                FollowUpTextPatterns.LUC_NAY_HOI.matcher(FollowUpTextPatterns.VUA_ROI.matcher(TextNormalizer.lower(text))
                .replaceAll(FollowUpTextMessages.VUA)).replaceAll(" "))) {
            if (w.isEmpty() || fill.has(w, plain)) continue;
            out.add(w);
        }
        return out;
    }

    public record Timed(String phrase, String rest) {
        public boolean clock() { return FollowUpTextPatterns.CLOCK.matcher(phrase).find(); }
        public boolean date() { return FollowUpTextPatterns.DATE.matcher(phrase).find(); }
    }

    public static Timed timed(String n) {
        var m = FollowUpTextPatterns.TIMEY.matcher(n);
        var phrase = new StringJoiner(" ");
        var rest = new StringBuilder();
        int end = 0;
        while (m.find()) {
            phrase.add(m.group());
            rest.append(n, end, m.start()).append(' ');
            end = m.end();
        }
        return end == 0 ? null : new Timed(phrase.toString(), rest.append(n.substring(end)).toString());
    }

    public record Span(long minutes, String rest, boolean hours) {}

    public static Span span(String n) {
        var m = FollowUpTextPatterns.DURATION.matcher(n);
        if (!m.find()) return null;
        String rest = n.substring(0, m.start()) + " " + n.substring(m.end());
        if (m.group(4) != null) return new Span(60, rest, false);
        String unit = TextNormalizer.fold(TextNormalizer.lower(m.group(2))), count = TextNormalizer.fold(TextNormalizer.lower(m.group(1)));
        double k = count.equals(ConversationWords.NUA) ? .5 : count.equals(ConversationWords.MOT) ? 1 : Integer.parseInt(count);
        if (m.group(3) != null) k += .5;
        return new Span(Math.round(k * (unit.startsWith("p") ? 1 : unit.startsWith(ConversationWords.NGAY) ? TimeUnits.MINUTES_PER_DAY
                : unit.startsWith(ConversationWords.TUAN) ? TimeUnits.MINUTES_PER_WEEK : 60)), rest, unit.equals(ConversationWords.GIO)
                && !count.equals(ConversationWords.NUA));
    }

    public static boolean marked(String raw) {
        return FollowUpTextPatterns.NHAM_MOI_DUNG_TRUNG.matcher(ChatLanguage.fold(raw)).matches();
    }

    public static Set<DayOfWeek> days(String f) {
        var out = EnumSet.noneOf(DayOfWeek.class);
        if (FollowUpTextPatterns.CUOI_TUAN.matcher(f).matches()) out.addAll(List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        if (FollowUpTextPatterns.NGAY_THUONG_LAM_VIEC.matcher(f).matches()) out.addAll(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        var range = FollowUpTextPatterns.THU_HAI_BA_TU.matcher(f);
        if (range.find()) {
            int a = EverydayText.weekday(range.group(1)), b = FollowUpTextPatterns.CHU_NHAT_CN.matcher(range.group(2)).matches() ? 7
                    : EverydayText.weekday(range.group(2));
            for (int i = a; i <= b; i++) out.add(DayOfWeek.of(i));
        }
        var one = FollowUpTextPatterns.THU_HAI_BA_TU_2.matcher(f);
        while (one.find()) out.add(DayOfWeek.of(one.group(2) != null ? 7 : EverydayText.weekday(one.group(1))));
        return out;
    }

    /** "năm triệu rưỡi" không kèm chữ nào về tiền vẫn là tiền khi đang nói về một khoản. */
    public static String spokenMoney(String s) {
        return FollowUpTextPatterns.CHI.matcher(MoneyWords.expand("chi " + s)).replaceFirst("");
    }

    private FollowUpText() {
    }
}
