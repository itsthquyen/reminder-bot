package vn.botnhacviec.vehicle.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.vehicle.constants.VehicleCodes;
import vn.botnhacviec.vehicle.constants.VehicleConstants;
import vn.botnhacviec.vehicle.constants.VehicleMessages;
import vn.botnhacviec.vehicle.domain.Vehicle;
import vn.botnhacviec.vehicle.dto.VehicleTopic;
import vn.botnhacviec.vehicle.service.VehicleBookService;
import vn.botnhacviec.vehicle.service.VehicleDialogue;
import vn.botnhacviec.vehicle.utils.VehicleReader;
import vn.botnhacviec.vehicle.utils.VehicleView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.vehicle.constants.VehiclePatterns.*;

/** “Thay nhớt xe máy ở 12.000 km”, “đăng kiểm ô tô hết hạn 20/3/2027”. */
@Service
public class VehicleHandlerImpl implements FeatureHandler {

    private final VehicleBookService vehicles;
    private final VehicleDialogue dialogue;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public VehicleHandlerImpl(VehicleBookService vehicles, VehicleDialogue dialogue, FeatureContextService contexts, WhenReader when) {
        this.vehicles = vehicles;
        this.dialogue = dialogue;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.VEHICLE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        // Có chữ “nhắc” là xin một lời nhắc bình thường, phần lịch làm tốt hơn
        if (NOT_MINE.matcher(said).matches() || ASKS_REMINDER.matcher(said).matches() || message.question()) return Optional.empty();
        return fleet(message).or(() -> service(message)).or(() -> paper(message)).or(() -> aboutKnown(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (NOT_MINE.matcher(message.folded()).matches()) return Optional.empty();
        Long id = VehicleTopic.vehicleId(context.value());
        var vehicle = id == null ? null : vehicles.find(message.userId(), id).orElse(null);
        var topic = new VehicleTopic(vehicle, VehicleTopic.kind(context.value()));
        if (context.at(VehicleConstants.REMOVE_STEP) && vehicle != null) {
            var answer = confirmRemove(message, vehicle);
            if (answer.isPresent()) return answer;
        }
        if (context.at(VehicleConstants.ASK_VEHICLE_STEP)) {
            var chosen = known(message, message.folded());
            if (chosen.isPresent() && !topic.kind().isEmpty()) return Optional.of(log(message, chosen.get(), topic.kind(), null));
        }
        return several(message).or(() -> fleet(message)).or(() -> service(message)).or(() -> paper(message)).or(() -> removal(message))
                .or(() -> dialogue.answer(message, topic));
    }

    private void open(FeatureMessage message, Vehicle vehicle, String kind, String step) {
        contexts.open(message.accountId(), kind(), step, new VehicleTopic(vehicle, kind).encode());
    }

    private Optional<Vehicle> known(FeatureMessage message, String mention) {
        return ItemWords.find(vehicles.all(message.userId()), Vehicle::getName, mention);
    }

    // ------------------------------------------------------------------ khai báo

    private Optional<FeatureResult> fleet(FeatureMessage message) {
        Matcher fleet = FLEET.matcher(message.folded());
        if (!fleet.matches()) return Optional.empty();
        var names = List.of(FLEET_SEPARATOR.split(message.original(fleet, 1))).stream().map(VehicleReader::name).toList();
        if (names.isEmpty() || names.stream().anyMatch(Optional::isEmpty)) return Optional.empty();
        Vehicle last = null;
        for (var name : names) {
            var added = vehicles.open(message.userId(), name.get());
            if (added.isEmpty()) return Optional.of(FeatureResult.ask(VehicleMessages.LIMIT.formatted(VehicleConstants.MAX_VEHICLES)));
            last = added.get();
        }
        open(message, last, "", "");
        String lines = vehicles.all(message.userId()).stream().map(v -> VehicleMessages.LINE.formatted(VehicleView.capital(v.getName())))
                .collect(Collectors.joining());
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_ADD)
                .with(ResultFields.VEHICLE, names.stream().map(Optional::get).collect(Collectors.joining(",")))
                .say(VehicleMessages.VEHICLES.formatted(lines)));
    }

    /** Lần bảo dưỡng kèm số km. */
    private Optional<FeatureResult> service(FeatureMessage message) {
        var kind = VehicleReader.service(message.text());
        var km = VehicleReader.km(message.text());
        if (kind.isEmpty() || km.isEmpty() || !WITH_UNIT.matcher(message.folded()).matches()
                || EVERY_KM.matcher(message.folded()).matches()) return Optional.empty();
        var vehicle = named(message);
        if (vehicle.isEmpty()) return Optional.of(which(message, kind.get()));
        var logged = log(message, vehicle.get(), kind.get(), km.get());
        // “thay nhớt 120k ở 12.000 km”: ghi cả lần thay lẫn khoản chi
        var cost = MoneyWordsReader.first(KM_EXACT.matcher(message.lower()).replaceAll(" "));
        if (cost.isEmpty()) return Optional.of(logged);
        vehicles.changeLastLog(vehicle.get(), l -> l.setCost(cost.getAsLong()));
        return Optional.of(logged.run(VehicleMessages.EXPENSE_COMMAND.formatted(kind.get(), vehicle.get().getName(), cost.getAsLong())));
    }

    /** Xe được gọi tên, hoặc xe duy nhất trong sổ. Rỗng khi có nhiều xe mà không nói xe nào. */
    private Optional<Vehicle> named(FeatureMessage message) {
        var name = VehicleReader.name(message.text());
        if (name.isPresent()) return known(message, name.get()).or(() -> vehicles.open(message.userId(), name.get()));
        var all = vehicles.all(message.userId());
        return all.size() > 1 ? Optional.empty() : all.isEmpty() ? vehicles.open(message.userId(), VehicleConstants.DEFAULT_NAME) : Optional.of(all.getFirst());
    }

    private FeatureResult which(FeatureMessage message, String kind) {
        open(message, null, kind, VehicleConstants.ASK_VEHICLE_STEP);
        return FeatureResult.ask(VehicleMessages.WHICH.formatted(vehicles.all(message.userId()).stream().map(Vehicle::getName)
                .collect(Collectors.joining(", "))));
    }

    private FeatureResult log(FeatureMessage message, Vehicle vehicle, String kind, Integer km) {
        vehicles.done(vehicle, kind, message.today(), km);
        open(message, vehicle, kind, "");
        String next = vehicles.plan(vehicle, kind).map(VehicleView::next).orElse("");
        String at = km == null ? "" : VehicleMessages.AT_KM.formatted(VehicleView.km(km));
        String day = VehicleView.DAY.format(message.today());
        return FeatureResult.of(VehicleCodes.VEHICLE_SERVICE_LOG).with(ResultFields.VEHICLE, vehicle.getName())
                .with(ResultFields.KIND, kind).with(ResultFields.KM, km)
                .say(next.isEmpty() ? VehicleMessages.LOGGED.formatted(kind, vehicle.getName(), day, at)
                        : VehicleMessages.LOGGED_AGAIN.formatted(kind, vehicle.getName(), day, at, next));
    }

    private Optional<FeatureResult> paper(FeatureMessage message) {
        var kind = VehicleReader.paper(message.text());
        var due = when.date(message.text(), message.now());
        if (kind.isEmpty() || due.isEmpty() || MoneyWordsReader.first(message.text()).isPresent()
                || OTHER_PAPER.matcher(message.folded()).matches() && VehicleReader.name(message.text()).isEmpty()) return Optional.empty();
        var name = VehicleReader.name(message.text());
        var vehicle = name.isPresent() ? named(message)
                : vehicles.all(message.userId()).stream().findFirst()
                .or(() -> vehicles.open(message.userId(), VehicleConstants.DEFAULT_NAME));
        if (vehicle.isEmpty()) return Optional.of(which(message, kind.get()));
        LocalDate day = NEXT_YEAR.matcher(message.folded()).matches() && due.get().getYear() == message.today().getYear() ? due.get().plusYears(1) : due.get();
        var plan = vehicles.changePlan(vehicle.get(), kind.get(), true, p -> {
            p.setDueOn(day);
            p.setWarnedFor(null);
        });
        open(message, vehicle.get(), kind.get(), "");
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_PLAN_SET).with(ResultFields.KIND, kind.get()).with(ResultFields.DUE, day)
                .say(VehicleMessages.PAPER_SET.formatted(VehicleView.capital(kind.get()), vehicle.get().getName(),
                        VehicleView.DAY.format(day), VehicleView.days(plan.warnDays()))));
    }

    /** Hỏi hoặc nói về xe đã có trong sổ dù trước đó đang nói chuyện khác. */
    private Optional<FeatureResult> aboutKnown(FeatureMessage message) {
        var all = vehicles.all(message.userId());
        if (all.isEmpty()) return Optional.empty();
        boolean about = WHICH_DUE.matcher(message.folded()).matches() || SOON.matcher(message.folded()).matches()
                || COST_QUERY.matcher(message.folded()).matches()
                || WHEN_AGAIN.matcher(message.folded()).matches() && VehicleReader.service(message.text()).isPresent();
        return about ? dialogue.answer(message, new VehicleTopic(all.getFirst(), "")) : Optional.empty();
    }

    /** “xe máy 12.000 km, ô tô 45.300 km”. */
    private Optional<FeatureResult> several(FeatureMessage message) {
        var parts = FLEET_SEPARATOR.split(message.text());
        if (parts.length < 2) return Optional.empty();
        record Reading(Vehicle vehicle, int km) { }
        var readings = new ArrayList<Reading>();
        for (String part : parts) {
            var vehicle = VehicleReader.name(part).flatMap(n -> known(message, n));
            var km = VehicleReader.km(part);
            if (vehicle.isEmpty() || km.isEmpty()) return Optional.empty();
            readings.add(new Reading(vehicle.get(), km.get()));
        }
        readings.forEach(r -> vehicles.change(r.vehicle(), v -> v.drive(r.km(), message.today())));
        open(message, readings.getLast().vehicle(), "", "");
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_ODOMETER)
                .with(ResultFields.KM, readings.stream().map(r -> Integer.toString(r.km())).collect(Collectors.joining(",")))
                .say(readings.stream().map(r -> VehicleMessages.ODOMETER.formatted(VehicleView.capital(r.vehicle().getName()),
                        VehicleView.km(r.km()))).collect(Collectors.joining("\n"))));
    }

    // ------------------------------------------------------------------ bỏ xe

    private Optional<FeatureResult> removal(FeatureMessage message) {
        Matcher sold = SOLD.matcher(message.folded());
        if (!sold.matches()) return Optional.empty();
        return known(message, message.original(sold, sold.group(1) != null ? 1 : 2)).map(v -> {
            open(message, v, "", VehicleConstants.REMOVE_STEP);
            return FeatureResult.ask(VehicleMessages.ASK_REMOVE.formatted(v.getName()));
        });
    }

    private Optional<FeatureResult> confirmRemove(FeatureMessage message, Vehicle vehicle) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.close(message.accountId());
        if (!yes) return Optional.of(FeatureResult.of(VehicleCodes.NONE).say(VehicleMessages.KEPT));
        vehicles.remove(vehicle);
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_REMOVE).with(ResultFields.VEHICLE, vehicle.getName())
                .say(VehicleMessages.REMOVED.formatted(vehicle.getName())));
    }
}
