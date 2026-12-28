package vn.botnhacviec.medicine.utils;

import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.medicine.constants.MedicineMessages;
import vn.botnhacviec.medicine.domain.Medicine;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Lời văn về một loại thuốc. */
public final class MedicineView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private MedicineView() {
    }

    public static String name(Medicine m) {
        return m.getPerson() == null ? m.getName() : MedicineMessages.NAME_OF_PERSON.formatted(m.getName(), m.getPerson());
    }

    public static String number(BigDecimal n) {
        return n.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Nội dung của lịch nhắc đi kèm. */
    public static String reminder(Medicine m) {
        return MedicineMessages.REMINDER.formatted(name(m), number(m.getDose()), m.getUnit(), m.getNote() == null ? ""
                : MedicineMessages.REMINDER_NOTE.formatted(m.getNote()));
    }

    public static String times(List<LocalTime> times) {
        return times.stream().map(VnFormat::time).collect(Collectors.joining(", "));
    }

    public static String details(Medicine m, List<LocalTime> times, Optional<Integer> daysLeft) {
        var out = new StringBuilder(m.getEveryDays() > 1 ? MedicineMessages.LINE_TIMES_EVERY.formatted(times(times), m.getEveryDays())
                : MedicineMessages.LINE_TIMES.formatted(times(times)));
        out.append(MedicineMessages.LINE_DOSE.formatted(number(m.getDose()), m.getUnit()));
        if (m.getNote() != null) out.append(MedicineMessages.LINE_NOTE.formatted(m.getNote()));
        if (m.getStock() != null) out.append(MedicineMessages.LINE_STOCK.formatted(number(m.getStock()), m.getUnit()));
        daysLeft.ifPresent(d -> out.append(MedicineMessages.LINE_DAYS_LEFT.formatted(d)));
        if (m.getEndOn() != null) out.append(MedicineMessages.LINE_END.formatted(DAY.format(m.getEndOn())));
        if (m.isUntilEmpty()) out.append(MedicineMessages.LINE_UNTIL_EMPTY);
        return out.toString();
    }
}
