package vn.botnhacviec.rent.utils;

import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentMessages;
import vn.botnhacviec.rent.domain.RentMonth;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.domain.RentShare;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static vn.botnhacviec.language.utils.SpendingText.money;

/** Tính tiền phòng một tháng và chia cho từng người. */
public final class RentCalculator {

    private RentCalculator() {
    }

    /** months xếp cũ trước mới sau; tháng chưa có số thì chỉ tính các khoản cố định. */
    public static RentBill bill(RentRoom room, List<RentMonth> months, LocalDate month) {
        var lines = new ArrayList<RentBill.Line>();
        var missing = new StringBuilder();
        lines.add(new RentBill.Line(RentMessages.LINE_RENT, room.rentIn(month)));
        Integer electric = electricUsed(months, month);
        if (room.getElectricPrice() != null && electric != null) lines.add(new RentBill.Line(RentMessages.LINE_ELECTRIC.formatted(electric,
                money(room.getElectricPrice())), electric * room.getElectricPrice()));
        else if (room.getElectricPrice() == null) missing.append(electric == null ? "" : RentMessages.NEED_PRICE);
        else missing.append(reading(months, month, RentMonth::getElectricReading) == null ? RentMessages.NEED_READING : RentMessages.NEED_OLD);
        if (room.getWaterPrice() != null) {
            Integer water = used(months, month, RentMonth::getWaterReading);
            if (water == null) missing.append(RentMessages.NEED_WATER);
            else lines.add(new RentBill.Line(RentMessages.LINE_WATER.formatted(water, money(room.getWaterPrice())), water * room.getWaterPrice()));
        }
        int people = Math.max(1, room.getPeopleCount());
        if (room.getWaterPerPerson() != null) lines.add(new RentBill.Line(RentMessages.LINE_WATER_PEOPLE.formatted(people,
                money(room.getWaterPerPerson())), people * room.getWaterPerPerson()));
        fixed(lines, RentMessages.LINE_SERVICE, room.getServiceFee());
        fixed(lines, RentMessages.LINE_INTERNET, room.getInternetFee());
        fixed(lines, RentMessages.LINE_TRASH, room.getTrashFee());
        return new RentBill(month, lines, missing.toString(), electric);
    }

    private static void fixed(List<RentBill.Line> lines, String label, long amount) {
        if (amount > 0) lines.add(new RentBill.Line(label, amount));
    }

    private static Integer reading(List<RentMonth> months, LocalDate month, Function<RentMonth, Integer> meter) {
        return months.stream().filter(m -> m.getMonth().equals(month)).map(meter).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    /** Số công tơ gần nhất trước tháng này. */
    public static Integer before(List<RentMonth> months, LocalDate month, Function<RentMonth, Integer> meter) {
        return months.stream().filter(m -> m.getMonth().isBefore(month)).map(meter).filter(java.util.Objects::nonNull).reduce((a, b) -> b).orElse(null);
    }

    private static Integer used(List<RentMonth> months, LocalDate month, Function<RentMonth, Integer> meter) {
        Integer now = reading(months, month, meter);
        Integer old = before(months, month, meter);
        return now == null || old == null || now < old ? null : now - old;
    }

    private static Integer electricUsed(List<RentMonth> months, LocalDate month) {
        Integer said = reading(months, month, RentMonth::getElectricUsed);
        return said != null ? said : used(months, month, RentMonth::getElectricReading);
    }

    /**
     * Chia tiền theo phần và số ngày ở. Phần riêng của ai thì tách ra trước khi chia.
     * Tổng các phần luôn bằng đúng tiền phòng: phần lẻ dưới một nghìn dồn cho người đứng đầu.
     */
    public static List<RentPart> split(RentBill bill, int count, List<RentPerson> people, Map<Long, RentShare> shares) {
        int size = Math.max(count, people.size() + 1);
        int days = bill.month().lengthOfMonth();
        var weights = new long[size];
        var extras = new long[size];
        for (int i = 0; i < size; i++) {
            RentShare share = i == 0 || i > people.size() ? null : shares.get(people.get(i - 1).getId());
            weights[i] = share == null ? (long) RentConstants.FULL_RATIO * days : (long) share.getRatioPercent() * Math.max(0, days - share.getFromDay() + 1);
            extras[i] = share == null ? 0 : share.getExtra();
        }
        long extra = java.util.Arrays.stream(extras).sum();
        // Phần riêng nhiều hơn cả tiền phòng là số gõ nhầm, bỏ qua để không ra số âm
        if (extra > bill.total()) {
            extras = new long[size];
            extra = 0;
        }
        long shared = bill.total() - extra;
        long weight = Math.max(1, java.util.Arrays.stream(weights).sum());
        var amounts = new long[size];
        long left = shared;
        for (int i = 0; i < size; i++) {
            amounts[i] = shared * weights[i] / weight / RentConstants.ROUND_TO * RentConstants.ROUND_TO;
            left -= amounts[i];
        }
        for (int i = 0; left > 0; i = (i + 1) % size) {
            if (weights[i] == 0 && weight > 1) continue;
            long more = Math.min(RentConstants.ROUND_TO, left);
            amounts[i] += more;
            left -= more;
        }
        var parts = new ArrayList<RentPart>();
        for (int i = 0; i < size; i++) {
            RentPerson person = i == 0 || i > people.size() ? null : people.get(i - 1);
            String name = i == 0 ? RentMessages.ME : person == null ? RentMessages.PERSON_NO.formatted(i + 1) : person.getName();
            parts.add(new RentPart(person, name, person == null ? null : shares.get(person.getId()), amounts[i] + extras[i]));
        }
        return parts;
    }
}
