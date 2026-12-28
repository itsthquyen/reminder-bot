package vn.botnhacviec.rent.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.rent.constants.RentCodes;
import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentMessages;
import vn.botnhacviec.rent.constants.RentWords;
import vn.botnhacviec.rent.domain.RentMonth;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.domain.RentShare;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;
import vn.botnhacviec.rent.service.RentBillDialogue;
import vn.botnhacviec.rent.service.RentService;
import vn.botnhacviec.rent.utils.RentTermReader;
import vn.botnhacviec.rent.utils.RentView;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.service.QrPresenter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.rent.constants.RentPatterns.*;

@Service
public class RentBillDialogueImpl implements RentBillDialogue {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final RentService rent;
    private final QrPresenter codes;

    public RentBillDialogueImpl(RentService rent, QrPresenter codes) {
        this.rent = rent;
        this.codes = codes;
    }

    private static LocalDate month(FeatureMessage message) {
        return message.today().withDayOfMonth(1);
    }

    @Override
    public String table(FeatureMessage message, RentRoom room) {
        return RentView.bill(room, rent.bill(room, month(message)), rent.parts(room, month(message)));
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, RentRoom room) {
        return total(message, room).or(() -> adjust(message, room)).or(() -> payments(message, room)).or(() -> question(message, room));
    }

    // ------------------------------------------------------------------ tính và chia

    private Optional<FeatureResult> total(FeatureMessage message, RentRoom room) {
        String said = message.folded();
        if (TOTAL.matcher(said).matches() || TOTAL_DIRECT.matcher(said)
                .matches()) return Optional.of(FeatureResult.of(RentCodes.RENT_CALCULATE).say(table(message, room)));
        if (SHARE.matcher(said).matches()) return Optional.of(FeatureResult.of(RentCodes.RENT_SHARE).say(RentMessages.SHARE.formatted(table(message, room))));
        if (SPLIT.matcher(said).matches() || SPLIT_DIRECT.matcher(said).matches())
            return Optional.of(FeatureResult.of(RentCodes.RENT_SPLIT).say(room.getPeopleCount() < 2 ? RentMessages.NEED_PEOPLE : table(message, room)));
        Matcher used = USED.matcher(said);
        if (!used.matches()) return Optional.empty();
        rent.changeMonth(room, month(message), m -> m.setElectricUsed(Integer.parseInt(used.group(1))));
        return Optional.of(FeatureResult.of(RentCodes.RENT_USAGE).with(ResultFields.KIND, "electric")
                .with(ResultFields.VALUE, used.group(1)).say(table(message, room)));
    }

    /** Có người chỉ ở nửa tháng, vào giữa tháng hoặc dùng riêng máy lạnh. */
    private Optional<FeatureResult> adjust(FeatureMessage message, RentRoom room) {
        Matcher half = HALF.matcher(message.folded());
        if (half.matches()) return Optional.of(share(message, room, message.original(half, half.group(1) != null ? 1 : 2),
                s -> s.setRatioPercent(RentConstants.HALF_RATIO)).with(ResultFields.RATIO, "half"));
        Matcher from = FROM_DAY.matcher(message.folded());
        if (from.matches()) return Optional.of(share(message, room, message.original(from, 1),
                s -> s.setFromDay(Math.clamp(Integer.parseInt(from.group(2)), 1, 31))).with(ResultFields.FROM, from.group(2)));
        Matcher extra = EXTRA.matcher(message.folded());
        if (!extra.matches()) return Optional.empty();
        long amount = RentTermReader.value(message.original(extra, 2));
        return Optional.of(share(message, room, message.original(extra, 1), s -> s.setExtra(amount)).with(ResultFields.EXTRA, amount));
    }

    private FeatureResult share(FeatureMessage message, RentRoom room, String name, Consumer<RentShare> change) {
        rent.changeShare(room, month(message), rent.person(room, name), change);
        return FeatureResult.of(RentCodes.RENT_SPLIT).with(ResultFields.PERSON, name).say(table(message, room));
    }

    // ------------------------------------------------------------------ ai đưa, ai nợ

    private Optional<FeatureResult> payments(FeatureMessage message, RentRoom room) {
        String said = message.folded();
        if (CREATE_DEBTS.matcher(said).matches()) return Optional.of(debts(message, room));
        Matcher qr = QR_FOR.matcher(said);
        if (qr.matches()) {
            String name = message.original(qr, 1);
            long amount = part(message, room, rent.person(room, name)).map(RentPart::amount).orElse(0L);
            return Optional.of(codes.show(message, QrRequest.of(amount, RentMessages.QR_NOTE.formatted(message.today().getMonthValue()))
                    .from(name, false), RentCodes.QR_CREATE));
        }
        if (LANDLORD_PAID.matcher(said).matches()) {
            rent.changeMonth(room, month(message), m -> m.setLandlordPaidOn(message.today()));
            String total = money(rent.bill(room, month(message)).total());
            return Optional.of(FeatureResult.of(RentCodes.RENT_PAID).with(ResultFields.PERSON, "landlord")
                    .say(RentMessages.LANDLORD_PAID.formatted(RentView.month(month(message)), total, total)));
        }
        if (UNPAID.matcher(said).matches()) return Optional.of(FeatureResult.of(RentCodes.RENT_QUERY).with(ResultFields.FIELD, "unpaid")
                .say(unpaid(message, room)));
        Matcher paid = PERSON_PAID.matcher(said);
        return paid.matches() ? paid(message, room, message.original(paid, 1), said) : Optional.empty();
    }

    private Optional<RentPart> part(FeatureMessage message, RentRoom room, RentPerson person) {
        return rent.parts(room, month(message)).stream().filter(p -> p.person() != null && p.person().getId().equals(person.getId())).findFirst();
    }

    private FeatureResult debts(FeatureMessage message, RentRoom room) {
        var result = FeatureResult.of(RentCodes.RENT_CREATE_DEBTS);
        if (rent.people(room).isEmpty()) return result.say(RentMessages.NEED_NAMES);
        var recorded = rent.recordDebts(room, month(message), message.today());
        String shown = RentView.month(month(message));
        if (recorded.isEmpty()) return result.say(RentMessages.DEBTS_DONE.formatted(shown));
        return result.say(RentMessages.DEBTS.formatted(shown, recorded.stream()
                .map(p -> RentMessages.SPLIT_LINE.formatted(p.name(), money(p.amount()), "")).collect(Collectors.joining())));
    }

    /** “Lan trả rồi” có thể là trả nợ, nên chữ “trả” chỉ tính khi Lan là người trong phòng. */
    private Optional<FeatureResult> paid(FeatureMessage message, RentRoom room, String name, String said) {
        boolean known = rent.people(room).stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
        boolean likelyName = name.split(" ").length <= 2 && Character.isUpperCase(name.charAt(0)) || name.split(" ").length == 1;
        if (!known && (!likelyName || said.contains(RentWords.SAU_TRA_) || SELF.matcher(name).matches())) return Optional.empty();
        var person = rent.person(room, name);
        long amount = part(message, room, person).map(RentPart::amount).orElse(0L);
        rent.paid(room, month(message), person, message.today());
        String waiting = waiting(message, room);
        return Optional.of(FeatureResult.of(RentCodes.RENT_PAID).with(ResultFields.PERSON, name)
                .say(RentMessages.PERSON_PAID.formatted(name, money(amount), RentView.month(month(message)), waiting.isEmpty()
                ? RentMessages.ALL_PAID : RentMessages.STILL.formatted(waiting))));
    }

    private String waiting(FeatureMessage message, RentRoom room) {
        return rent.parts(room, month(message)).stream().skip(1).filter(p -> !p.paid() && p.amount() > 0).map(RentPart::name).collect(Collectors.joining(", "));
    }

    private String unpaid(FeatureMessage message, RentRoom room) {
        String waiting = waiting(message, room);
        String month = RentView.month(month(message));
        if (room.getPeopleCount() < 2) return RentMessages.NEED_PEOPLE;
        return waiting.isEmpty() ? RentMessages.UNPAID_NONE.formatted(month) : RentMessages.UNPAID.formatted(month, waiting);
    }

    // ------------------------------------------------------------------ hỏi các tháng

    private Optional<FeatureResult> question(FeatureMessage message, RentRoom room) {
        String said = message.folded();
        LocalDate now = month(message);
        LocalDate before = now.minusMonths(1);
        var query = FeatureResult.of(RentCodes.RENT_QUERY);
        if (COMPARE.matcher(said).matches()) return Optional.of(FeatureResult.of(RentCodes.RENT_COMPARE).say(compare(room, now, before)));
        if (PREVIOUS_TOTAL.matcher(said).matches()) return Optional.of(query.with(ResultFields.MONTH, "previous")
                .say(known(room, before) ? RentView.bill(room, rent.bill(room, before), rent.parts(room, before))
                : RentMessages.NO_MONTH.formatted(RentView.month(before))));
        if (PREVIOUS_ELECTRIC.matcher(said).matches()) {
            Integer used = rent.bill(room, before).electricUsed();
            return Optional.of(query.with(ResultFields.FIELD, "electric").with(ResultFields.MONTH, "previous")
                    .say(used == null ? RentMessages.ELECTRIC_UNKNOWN.formatted(RentView.month(before))
                    : RentMessages.ELECTRIC_USED.formatted(RentView.month(before), used)));
        }
        if (DUE.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "due")
                .say(room.getDueDay() == null ? RentMessages.DUE_UNKNOWN
                : RentMessages.DUE_ON.formatted(DAY.format(RentServiceImpl.dueDate(room, message.today())), room.getRemindBefore())));
        if (PRICE.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "electric_price")
                .say(room.getElectricPrice() == null ? RentMessages.PRICE_UNKNOWN
                : RentMessages.PRICE.formatted(money(room.getElectricPrice()))));
        if (YEAR.matcher(said).matches()) return Optional.of(query.with(ResultFields.RANGE, "year").say(year(message, room)));
        return PHOTO.matcher(said).matches() ? Optional.of(FeatureResult.ask(RentMessages.PHOTO.formatted(reading(room, before),
                reading(room, now)))) : Optional.empty();
    }

    private boolean known(RentRoom room, LocalDate month) {
        return rent.months(room).stream().anyMatch(m -> m.getMonth().equals(month));
    }

    private String reading(RentRoom room, LocalDate month) {
        return rent.months(room).stream().filter(m -> m.getMonth().equals(month)).map(RentMonth::getElectricReading)
                .filter(Objects::nonNull).map(String::valueOf).findFirst().orElse(RentMessages.UNKNOWN_READING);
    }

    private String compare(RentRoom room, LocalDate now, LocalDate before) {
        RentBill bill = rent.bill(room, now);
        RentBill old = rent.bill(room, before);
        if (old.electricUsed() == null) return RentMessages.COMPARE_NONE.formatted(money(bill.total()), bill.missing());
        long change = bill.total() - old.total();
        String lines = IntStream.range(0, Math.min(bill.lines().size(), old.lines().size()))
                .filter(i -> bill.lines().get(i).amount() != old.lines().get(i).amount())
                .mapToObj(i -> RentMessages.COMPARE_LINE.formatted(bill.lines().get(i).label(), money(old.lines().get(i).amount()),
                        money(bill.lines().get(i).amount()))).collect(Collectors.joining());
        return RentMessages.COMPARE.formatted(money(bill.total()), change >= 0 ? RentMessages.MORE
                : RentMessages.LESS, money(Math.abs(change)), money(old.total()), lines);
    }

    /** Chỉ cộng những tháng có số điện hoặc đã đóng, không đoán các tháng trống. */
    private String year(FeatureMessage message, RentRoom room) {
        var counted = rent.months(room).stream().filter(m -> m.getMonth().getYear() == message.today().getYear())
                .filter(m -> m.getLandlordPaidOn() != null || rent.bill(room, m.getMonth()).electricUsed() != null).toList();
        return RentMessages.YEAR.formatted(money(counted.stream().mapToLong(m -> rent.bill(room, m.getMonth()).total()).sum()), counted.size());
    }
}
