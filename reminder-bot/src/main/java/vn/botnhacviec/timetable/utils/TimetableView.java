package vn.botnhacviec.timetable.utils;

import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.constants.TimetableMessages;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.ClassTime;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

/** Lời văn của thời khóa biểu. */
public final class TimetableView {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TimetableView() {
    }

    /** Gộp các buổi cùng môn, cùng giờ vào một dòng. */
    public static String lines(List<TimetableSlot> slots) {
        var groups = new LinkedHashMap<String, List<TimetableSlot>>();
        for (var s : slots) groups.computeIfAbsent(s.getTitle() + s.getStartTime() + s.getPlace(), k -> new java.util.ArrayList<>()).add(s);
        return groups.values().stream().map(g -> {
            var first = g.getFirst();
            String days = g.stream().map(s -> VnFormat.dayName(s.getDay())).collect(Collectors.joining(TimetableMessages.AND_NAMES));
            return TimetableMessages.LINE.formatted(first.getTitle(), days, VnFormat.time(first.getStartTime()), place(first.getPlace())
                    + (first.getNote() == null ? "" : TimetableMessages.NOTE.formatted(first.getNote())),
                    first.getUntilOn() == null ? every(first) : TimetableMessages.LINE_UNTIL.formatted(DAY.format(first.getUntilOn())) + every(first));
        }).collect(Collectors.joining());
    }

    private static String every(TimetableSlot slot) {
        return slot.getEveryWeeks() > 1 ? TimetableMessages.LINE_EVERY.formatted(slot.getEveryWeeks()) : "";
    }

    public static String place(String place) {
        return place == null || place.isBlank() ? "" : TimetableMessages.LINE_PLACE.formatted(place);
    }

    public static String times(List<ClassTime> classes) {
        return classes.stream().map(c -> TimetableMessages.LIST_SLOT.formatted(VnFormat.time(c.at()), c.title(), place(c.place())))
                .collect(Collectors.joining());
    }

    public static String reminder(ClassTime c) {
        return (c.kind() == SlotKind.SHIFT ? TimetableMessages.REMIND_SHIFT : TimetableMessages.REMIND)
                .formatted(c.title(), VnFormat.time(c.at()), place(c.place()));
    }
}
