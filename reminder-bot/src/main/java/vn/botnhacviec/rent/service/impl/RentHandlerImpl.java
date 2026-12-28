package vn.botnhacviec.rent.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.rent.constants.RentCodes;
import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentField;
import vn.botnhacviec.rent.constants.RentMessages;
import vn.botnhacviec.rent.constants.RentWords;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.dto.RentTerm;
import vn.botnhacviec.rent.service.RentBillDialogue;
import vn.botnhacviec.rent.service.RentService;
import vn.botnhacviec.rent.utils.RentTermReader;
import vn.botnhacviec.rent.utils.RentView;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.rent.constants.RentPatterns.*;

/** “Phòng 3tr, điện 3.500 một số, nước 100k một người”, “số điện tháng này 1.250”, “chia tiền trọ”. */
@Service
public class RentHandlerImpl implements FeatureHandler {

    private static final String WHOLE_HOUSE = "tro";

    private final RentService rent;
    private final RentBillDialogue bills;
    private final FeatureContextService contexts;

    public RentHandlerImpl(RentService rent, RentBillDialogue bills, FeatureContextService contexts) {
        this.rent = rent;
        this.bills = bills;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.RENT;
    }

    private void open(FeatureMessage message, String step, String value) {
        contexts.open(message.accountId(), kind(), step, value);
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (message.question()) return direct(message);
        return declare(message).or(() -> direct(message));
    }

    /** Câu đủ nghĩa khi đã khai phòng từ trước. */
    private Optional<FeatureResult> direct(FeatureMessage message) {
        String said = message.folded();
        boolean about = TOTAL_DIRECT.matcher(said).matches() || SPLIT_DIRECT.matcher(said).matches() || LANDLORD_PAID.matcher(said).matches();
        boolean meter = said.startsWith(RentWords.SO_DIEN) || said.startsWith(RentWords.DIEN_THANG_NAY);
        if (!about && !meter) return Optional.empty();
        var room = rent.current(message.userId());
        if (room.isEmpty()) return Optional.empty();
        var answer = about ? bills.answer(message, room.get()) : terms(message, room.get());
        answer.ifPresent(a -> open(message, RentConstants.TALK_STEP, ""));
        return answer;
    }

    /** value nhớ điều khoản vừa khai, để “à 4 nghìn” sửa đúng chỗ. */
    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var known = rent.current(message.userId());
        if (known.isEmpty()) return Optional.empty();
        var room = known.get();
        if (context.at(RentConstants.REMOVE_STEP)) {
            var answer = confirmRemove(message, room);
            if (answer.isPresent()) return answer;
        }
        var answer = declare(message).or(() -> settings(message, room)).or(() -> terms(message, room))
                .or(() -> correct(message, room, context.value())).or(() -> bills.answer(message, room));
        // Còn nói về phòng này thì giữ ngữ cảnh
        if (answer.isPresent() && contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(RentConstants.TALK_STEP))
                .isPresent()) open(message, RentConstants.TALK_STEP, contexts.current(message.accountId()).map(FeatureContext::value)
                .orElse(""));
        return answer;
    }

    // ------------------------------------------------------------------ khai báo

    private static LocalDate month(FeatureMessage message) {
        return message.today().withDayOfMonth(1);
    }

    private Optional<FeatureResult> declare(FeatureMessage message) {
        Matcher m = ROOM.matcher(message.folded());
        if (!m.matches() || SPLIT_EXPENSE.matcher(m.group(5)).find()) return Optional.empty();
        long price = RentTermReader.value(message.original(m, 4));
        if (price < RentConstants.MIN_RENT || price > RentConstants.MAX_RENT) return Optional.empty();
        var terms = RentTermReader.read(m.group(5), false, null).all();
        // “Tiền phòng 3tr” trơn là một khoản chi, phải có thêm dấu hiệu đang khai phòng
        boolean declaring = m.group(3) != null || !terms.isEmpty() || A_MONTH.matcher(m.group(5)).matches()
                || m.group(1).startsWith(RentWords.TINH) || m.group(1).endsWith(RentWords.THUE_);
        if (!declaring) return Optional.empty();
        String name = m.group(2).equals(WHOLE_HOUSE) ? RentMessages.WHOLE_HOUSE_NAME : message.original(m, 2).toLowerCase(Locale.ROOT);
        var room = rent.save(message.userId(), name, price);
        terms.forEach(t -> rent.set(room, t, month(message)));
        open(message, RentConstants.TALK_STEP, terms.isEmpty() ? RentField.RENT.name() : terms.getLast().field().name());
        String extra = terms.stream().map(t -> RentView.term(t.field(), t.value())).collect(Collectors.joining());
        return Optional.of(FeatureResult.of(RentCodes.RENT_ADD).with(ResultFields.RENT, price)
                .say(RentMessages.ROOM.formatted(name, money(price), extra.isEmpty() ? RentMessages.ROOM_NEXT : extra)));
    }

    /** Câu chỉ gồm điều khoản hoặc số công tơ. */
    private Optional<FeatureResult> terms(FeatureMessage message, RentRoom room) {
        var read = RentTermReader.read(message.folded(), room.getElectricPrice() != null, rent.electricBefore(room, month(message)));
        if (read.all().isEmpty() || !read.complete()) return Optional.empty();
        boolean readings = read.all().stream().allMatch(t -> t.field().reading());
        if (readings) return Optional.of(readings(message, room, read.all()));
        read.all().forEach(t -> rent.set(room, t, month(message)));
        open(message, RentConstants.TALK_STEP, read.all().getLast().field().name());
        var result = FeatureResult.of(RentCodes.RENT_SET);
        for (var t : read.all()) result = result.with(t.field().code(), t.value());
        return Optional.of(result.say(RentMessages.SET.formatted(read.all().stream().map(t -> RentView.term(t.field(), t.value()))
                .collect(Collectors.joining()))));
    }

    private FeatureResult readings(FeatureMessage message, RentRoom room, List<RentTerm> terms) {
        var electric = terms.stream().filter(t -> t.field() == RentField.ELECTRIC).findFirst();
        Integer old = rent.electricBefore(room, month(message));
        if (electric.isPresent() && old != null && electric.get().value() < old) {
            open(message, RentConstants.LOWER_STEP, Long.toString(electric.get().value()));
            return FeatureResult.ask(RentMessages.LOWER.formatted(RentMessages.ELECTRICITY, electric.get().value(), old));
        }
        terms.forEach(t -> rent.set(room, t, month(message)));
        open(message, RentConstants.TALK_STEP, terms.getFirst().field().name());
        var result = FeatureResult.of(RentCodes.RENT_READING);
        if (terms.size() > 1) for (var t : terms) result = result.with(t.field().code(), t.value());
        else result = result.with(ResultFields.KIND, terms.getFirst().field().code().replace("old_", ""))
                .with(ResultFields.VALUE, terms.getFirst().value()).with(ResultFields.FIRST, terms.getFirst().first() ? true : null);
        boolean starting = terms.stream().allMatch(t -> t.field() == RentField.OLD_ELECTRIC || t.field() == RentField.OLD_WATER);
        return result.say(starting ? RentMessages.FIRST_READING.formatted(terms.stream().map(t -> t.field().label() + " " + t.value())
                .collect(Collectors.joining(", "))) : bills.table(message, room));
    }

    /** “À 4 nghìn”, “nhầm 1.310”: sửa điều khoản hoặc số vừa nhập. */
    private Optional<FeatureResult> correct(FeatureMessage message, RentRoom room, String last) {
        Matcher m = CORRECT.matcher(message.folded());
        if (!m.matches() || last.isEmpty()) return Optional.empty();
        var field = Stream.of(RentField.values()).filter(f -> f.name().equals(last)).findFirst();
        if (field.isEmpty() || !field.get().money() && !field.get().reading()) return Optional.empty();
        var term = new RentTerm(field.get(), RentTermReader.value(message.original(m, 1)), false);
        if (field.get().reading()) return Optional.of(readings(message, room, List.of(term)));
        rent.set(room, term, month(message));
        open(message, RentConstants.TALK_STEP, last);
        return Optional.of(FeatureResult.of(RentCodes.RENT_SET).with(term.field().code(), term.value())
                .say(RentMessages.SET.formatted(RentView.term(term.field(), term.value()))));
    }

    // ------------------------------------------------------------------ chỉnh phòng

    private Optional<FeatureResult> settings(FeatureMessage message, RentRoom room) {
        String said = message.folded();
        if (AGREED.matcher(said).matches()) return Optional.of(FeatureResult.of(RentCodes.RENT_SAVED)
                .say(RentMessages.SAVED.formatted(bills.table(message, room))));
        Matcher people = PEOPLE.matcher(said);
        if (people.matches()) return Optional.of(people(message, room, Integer.parseInt(people.group(1)), message.original(people, 2)));
        Matcher next = NEXT_RENT.matcher(said);
        if (next.matches()) {
            long price = RentTermReader.value(message.original(next, 1));
            LocalDate from = month(message).plusMonths(1);
            rent.change(room, r -> {
                r.setNextRent(price);
                r.setNextRentFrom(from);
            });
            return Optional.of(FeatureResult.of(RentCodes.RENT_SET).with(ResultFields.RENT, price).with(ResultFields.FROM, "next_month")
                    .say(RentMessages.NEXT_RENT.formatted(RentView.month(from), money(price))));
        }
        Matcher landlord = LANDLORD.matcher(said);
        if (landlord.matches()) {
            String name = message.original(landlord, 1);
            rent.change(room, r -> r.setLandlord(name));
            return Optional.of(FeatureResult.of(RentCodes.RENT_SET).with(ResultFields.LANDLORD, name).say(RentMessages.LANDLORD.formatted(name)));
        }
        Matcher before = REMIND_BEFORE.matcher(said);
        if (before.matches()) {
            int days = Integer.parseInt(before.group(1));
            rent.change(room, r -> r.setRemindBefore(days));
            return Optional.of(FeatureResult.of(RentCodes.RENT_SET).with(ResultFields.REMIND_BEFORE, days)
                    .say((room.getDueDay() == null ? RentMessages.REMIND_NO_DAY : RentMessages.REMIND_BEFORE).formatted(days)));
        }
        Matcher previous = EDIT_PREVIOUS.matcher(said);
        if (previous.matches()) {
            long value = RentTermReader.value(previous.group(1));
            rent.set(room, new RentTerm(RentField.OLD_ELECTRIC, value, false), month(message));
            return Optional.of(FeatureResult.of(RentCodes.RENT_READING).with(ResultFields.MONTH, "previous").with(ResultFields.VALUE, value)
                    .say(RentMessages.FIRST_READING.formatted(RentField.ELECTRIC.label() + " " + value)));
        }
        return meterReplaced(message, room).or(() -> askRemove(message, room));
    }

    /** Công tơ mới bắt đầu từ số nhỏ: lấy số đó làm mốc, tháng này dùng bao nhiêu thì người dùng nói. */
    private Optional<FeatureResult> meterReplaced(FeatureMessage message, RentRoom room) {
        var waiting = contexts.current(message.accountId()).filter(c -> c.at(RentConstants.LOWER_STEP));
        if (waiting.isEmpty() || !METER_REPLACED.matcher(message.folded()).matches()) return Optional.empty();
        rent.set(room, new RentTerm(RentField.ELECTRIC, Long.parseLong(waiting.get().value()), false), month(message));
        open(message, RentConstants.TALK_STEP, "");
        return Optional.of(FeatureResult.of(RentCodes.RENT_SET).say(RentMessages.METER_REPLACED.formatted(waiting.get().value())));
    }

    private FeatureResult people(FeatureMessage message, RentRoom room, int count, String names) {
        var others = ItemWords.split(names).stream().map(String::strip).filter(n -> !n.isEmpty() && !SELF.matcher(n).matches()).toList();
        others.forEach(n -> rent.person(room, n));
        rent.change(room, r -> r.setPeopleCount(Math.max(count, others.size() + 1)));
        String all = Stream.concat(Stream.of("me"), others.stream()).collect(Collectors.joining(","));
        String shown = Stream.concat(Stream.of(RentMessages.ME), rent.people(room).stream().map(RentPerson::getName)).collect(Collectors.joining(", "));
        return FeatureResult.of(RentCodes.RENT_SET).with(ResultFields.PEOPLE, all).say(RentMessages.PEOPLE.formatted(room.getPeopleCount(), shown));
    }

    private Optional<FeatureResult> askRemove(FeatureMessage message, RentRoom room) {
        if (!REMOVE.matcher(message.folded()).matches()) return Optional.empty();
        open(message, RentConstants.REMOVE_STEP, "");
        return Optional.of(FeatureResult.ask(RentMessages.ASK_REMOVE.formatted(room.getName())));
    }

    private Optional<FeatureResult> confirmRemove(FeatureMessage message, RentRoom room) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        if (!yes) {
            open(message, RentConstants.TALK_STEP, "");
            return Optional.of(FeatureResult.of(RentCodes.NONE).say(RentMessages.KEPT));
        }
        contexts.close(message.accountId());
        rent.remove(room);
        return Optional.of(FeatureResult.of(RentCodes.RENT_REMOVE).say(RentMessages.REMOVED.formatted(room.getName())));
    }
}
