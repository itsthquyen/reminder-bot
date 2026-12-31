package vn.botnhacviec.usualentry.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.usualentry.constants.UsualEntryConstants;
import vn.botnhacviec.usualentry.constants.UsualEntryMessages;
import vn.botnhacviec.usualentry.dto.DayEntries;
import vn.botnhacviec.usualentry.dto.QuickEntry;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Danh sách khoản bấm để ghi. */
public final class UsualEntryView {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.USUAL_ENTRY.key() + ":";

    private UsualEntryView() {
    }

    /** Khoản quen còn lại của hôm nay; any là có khoản quen nào không. */
    public static OutgoingMessage usual(List<QuickEntry> left, boolean any) {
        String text = !left.isEmpty() ? UsualEntryMessages.LIST : any ? UsualEntryMessages.LIST_DONE : UsualEntryMessages.LIST_NONE;
        return new OutgoingMessage(text, rows(left, UsualEntryConstants.USUAL));
    }

    /** Khoản của một ngày trước. started là đang bấm dở, nên không kể lại từ đầu. */
    public static OutgoingMessage ofDay(DayEntries day, LocalDate today, boolean started) {
        boolean yesterday = day.day().equals(today.minusDays(1));
        String date = VnFormat.dayMonth(day.day());
        String name = yesterday ? UsualEntryMessages.YESTERDAY : UsualEntryMessages.ON_DAY.formatted(date);
        String lower = yesterday ? UsualEntryMessages.YESTERDAY_LOWER : UsualEntryMessages.ON_DAY_LOWER.formatted(date);
        if (day.count() == 0) return OutgoingMessage.of(UsualEntryMessages.OF_DAY_NONE.formatted(name));
        String missing = day.unspoken().isEmpty() ? ""
                : UsualEntryMessages.NOT_READABLE.formatted(day.unspoken().size(), String.join(", ", day.unspoken()));
        if (day.left().isEmpty()) return OutgoingMessage.of(day.unspoken().isEmpty() ? UsualEntryMessages.OF_DAY_DONE.formatted(lower) : missing.strip());
        String text = started ? UsualEntryMessages.OF_DAY_MORE.formatted(lower) : UsualEntryMessages.OF_DAY.formatted(name, day.count());
        return new OutgoingMessage(text + missing, rows(day.left(), UsualEntryConstants.OF_DAY.formatted(day.day())));
    }

    /** Chữ ngắn thì ba nút một hàng, dài hơn thì hai, để tên khoản không bị cắt trên điện thoại. */
    public static List<List<Button>> rows(List<QuickEntry> entries, String from) {
        int width = perRow(entries.stream().map(QuickEntry::text).toList());
        List<List<Button>> rows = new ArrayList<>();
        for (int at = 0; at < entries.size(); at += width)
            rows.add(entries.subList(at, Math.min(at + width, entries.size())).stream().map(e -> new Button(e.text(), BUTTON + from + e.id())).toList());
        return rows;
    }

    public static int perRow(List<String> texts) {
        return texts.stream().allMatch(t -> t.length() <= UsualEntryConstants.SHORT_TEXT) ? UsualEntryConstants.WIDE_ROW : UsualEntryConstants.NARROW_ROW;
    }
}
