package vn.botnhacviec.rent.utils;

import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentField;
import vn.botnhacviec.rent.constants.RentMessages;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

/** Viết tiền phòng ra chữ. */
public final class RentView {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    private RentView() {
    }

    public static String month(LocalDate month) {
        return MONTH.format(month);
    }

    public static String term(RentField field, long value) {
        String shown = switch (field) {
            case PEOPLE -> RentMessages.COUNT.formatted(value);
            case DUE_DAY -> RentMessages.DUE.formatted(value);
            default -> field.reading() ? Long.toString(value) : money(value);
        };
        return RentMessages.TERM.formatted(sentence(field.label()), shown);
    }

    public static String sentence(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static String bill(RentRoom room, RentBill bill, List<RentPart> parts) {
        String lines = bill.lines().stream().map(l -> RentMessages.BILL_LINE.formatted(l.label(), money(l.amount()))).collect(Collectors.joining());
        return RentMessages.BILL.formatted(sentence(room.getName()), month(bill.month()), money(bill.total()), lines, bill.missing()) + split(parts);
    }

    public static String split(List<RentPart> parts) {
        return parts.size() < 2 ? "" : RentMessages.SPLIT.formatted(parts.size(), parts.stream()
                .map(p -> RentMessages.SPLIT_LINE.formatted(p.name(), money(p.amount()), notes(p))).collect(Collectors.joining()));
    }

    private static String notes(RentPart part) {
        var share = part.share();
        if (share == null) return "";
        return (share.getRatioPercent() == RentConstants.FULL_RATIO ? "" : RentMessages.HALF_NOTE.formatted(share.getRatioPercent()))
                + (share.getFromDay() <= 1 ? "" : RentMessages.FROM_NOTE.formatted(share.getFromDay()))
                + (share.getExtra() == 0 ? "" : RentMessages.EXTRA_NOTE.formatted(money(share.getExtra()))) + (part.paid() ? RentMessages.PAID_NOTE : "");
    }
}
