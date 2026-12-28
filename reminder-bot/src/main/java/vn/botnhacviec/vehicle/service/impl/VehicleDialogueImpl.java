package vn.botnhacviec.vehicle.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.vehicle.constants.VehicleCodes;
import vn.botnhacviec.vehicle.constants.VehicleConstants;
import vn.botnhacviec.vehicle.constants.VehicleMessages;
import vn.botnhacviec.vehicle.constants.VehicleWords;
import vn.botnhacviec.vehicle.domain.ServiceLog;
import vn.botnhacviec.vehicle.domain.Vehicle;
import vn.botnhacviec.vehicle.domain.VehiclePlan;
import vn.botnhacviec.vehicle.dto.VehicleTopic;
import vn.botnhacviec.vehicle.service.VehicleBookService;
import vn.botnhacviec.vehicle.service.VehicleDialogue;
import vn.botnhacviec.vehicle.utils.VehicleReader;
import vn.botnhacviec.vehicle.utils.VehicleView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.vehicle.constants.VehiclePatterns.*;

@Service
public class VehicleDialogueImpl implements VehicleDialogue {

    private final VehicleBookService vehicles;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public VehicleDialogueImpl(VehicleBookService vehicles, FeatureContextService contexts, WhenReader when) {
        this.vehicles = vehicles;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, VehicleTopic topic) {
        var first = fleetQuestion(message).or(() -> aboutVehicle(message)).or(() -> justDone(message));
        if (first.isPresent() || topic.vehicle() == null) return first;
        var v = topic.vehicle();
        String kind = topic.kind();
        return odometer(message, v, kind).or(() -> paper(message, v, kind)).or(() -> question(message, v, kind))
                .or(() -> cost(message, v, kind)).or(() -> plan(message, v, kind)).or(() -> other(message, v, kind));
    }

    private void open(FeatureMessage message, Vehicle vehicle, String kind) {
        contexts.open(message.accountId(), FeatureKind.VEHICLE, "", new VehicleTopic(vehicle, kind).encode());
    }

    private Optional<Vehicle> known(FeatureMessage message, String mention) {
        return ItemWords.find(vehicles.all(message.userId()), Vehicle::getName, mention);
    }

    // ------------------------------------------------------------------ số km

    private Optional<FeatureResult> odometer(FeatureMessage message, Vehicle v, String kind) {
        String said = message.folded();
        Matcher wrong = WRONG_KM.matcher(said);
        Matcher now = ODOMETER.matcher(said);
        if (wrong.matches() || now.matches() && MoneyWordsReader.only(message.text()).isEmpty() || now.matches() && ABOUT_NOW.matcher(said).matches()) {
            int km = VehicleReader.number(wrong.matches() ? wrong.group(1) : now.group(1));
            vehicles.change(v, x -> x.drive(km, message.today()));
            if (wrong.matches() && !kind.isEmpty() && VehicleReader.paper(kind).isEmpty()) {
                vehicles.changeLastLog(v, log -> log.setKm(km));
                vehicles.changePlan(v, kind, false, p -> p.setLastKm(km));
            }
            open(message, v, kind);
            return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_ODOMETER).with(ResultFields.KM, km)
                    .say(VehicleMessages.ODOMETER.formatted(VehicleView.capital(v.getName()), VehicleView.km(km))));
        }
        Matcher monthly = MONTHLY_KM.matcher(said);
        if (monthly.matches()) {
            int km = VehicleReader.number(monthly.group(1));
            vehicles.change(v, x -> x.setMonthlyKm(km));
            open(message, v, kind);
            return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_SET).with(ResultFields.MONTHLY_KM, km)
                    .say(VehicleMessages.MONTHLY.formatted(v.getName(), VehicleView.km(km))));
        }
        boolean on = ASK_MONTHLY.matcher(said).matches();
        if (!on && !DO_NOT_ASK.matcher(said).matches()) return Optional.empty();
        vehicles.change(v, x -> {
            x.setAskMonthly(on);
            x.setLastAskedOn(message.today());
        });
        open(message, v, kind);
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_SET).with(ResultFields.ASK_ODOMETER, on ? "monthly" : "off")
                .say(on ? VehicleMessages.ASK_MONTHLY_ON.formatted(v.getName()) : VehicleMessages.ASK_MONTHLY_OFF));
    }

    // ------------------------------------------------------------------ mốc nhắc

    private Optional<FeatureResult> plan(FeatureMessage message, Vehicle v, String kind) {
        if (kind.isEmpty() || VehicleReader.paper(kind).isPresent()) return Optional.empty();
        Matcher km = EVERY_KM.matcher(message.folded());
        if (km.matches()) {
            int every = VehicleReader.number(km.group(1));
            return Optional.of(planned(message, v, vehicles.changePlan(v, kind, false, p -> p.setEveryKm(every))).with(ResultFields.EVERY_KM, every));
        }
        Matcher months = EVERY_MONTHS.matcher(message.folded());
        if (!months.matches()) return Optional.empty();
        int every = Integer.parseInt(months.group(1));
        return Optional.of(planned(message, v, vehicles.changePlan(v, kind, false, p -> {
            p.setEveryMonths(every);
            if (p.getLastOn() == null) p.setLastOn(message.today());
        })).with(ResultFields.EVERY_MONTHS, every));
    }

    private FeatureResult planned(FeatureMessage message, Vehicle v, VehiclePlan plan) {
        open(message, v, plan.getKind());
        return FeatureResult.of(VehicleCodes.VEHICLE_PLAN_SET).with(ResultFields.KIND, plan.getKind())
                .say(VehicleMessages.PLAN_SET.formatted(VehicleView.capital(plan.getKind()), v.getName(), VehicleView.next(plan)));
    }

    // ------------------------------------------------------------------ giấy tờ

    private Optional<FeatureResult> paper(FeatureMessage message, Vehicle v, String kind) {
        String said = message.folded();
        Matcher other = OTHER_PAPER.matcher(said);
        var named = VehicleReader.paper(message.text());
        if (other.matches() && named.isPresent()) return when.date(other.group(2), message.now()).map(d -> due(message, v, named.get(), d));
        boolean aboutPaper = !kind.isEmpty() && VehicleReader.paper(kind).isPresent();
        Matcher done = FINISHED.matcher(said);
        if (done.matches() && (named.isPresent() || aboutPaper)) return Optional.of(keep(message, v, kind,
                FeatureResult.ask(VehicleMessages.ASK_RENEW.formatted(named.orElse(kind))).with(ResultFields.KIND, named.orElse(kind))));
        if (!aboutPaper) return Optional.empty();
        Matcher correct = CORRECT_DATE.matcher(said);
        var current = vehicles.plan(v, kind).map(VehiclePlan::getDueOn);
        if (correct.matches()) return when.date(correct.group(1), message.now())
                .map(d -> due(message, v, kind, current.filter(c -> d.isBefore(c.minusMonths(6))
                && correct.group(1).chars().filter(x -> x == '/').count() == 1).map(c -> d.withYear(c.getYear())).orElse(d)));
        Matcher renewed = RENEWED.matcher(said);
        if (renewed.matches()) {
            if (renewed.group(1) == null || current.isEmpty()) return Optional.of(keep(message, v, kind,
                    FeatureResult.ask(VehicleMessages.ASK_RENEW.formatted(kind))));
            int n = count(renewed.group(1));
            return Optional.of(due(message, v, kind, renewed.group(2).equals(VehicleWords.NAM) ? current.get().plusYears(n) : current.get().plusMonths(n)));
        }
        Matcher before = BEFORE.matcher(said);
        return before.matches() ? Optional.of(warnBefore(message, v, kind, before.group(1))) : Optional.empty();
    }

    private static int count(String said) {
        return switch (said) { case VehicleWords.MOT -> 1; case VehicleWords.HAI -> 2; case VehicleWords.BA -> 3; default -> Integer.parseInt(said); };
    }

    private FeatureResult due(FeatureMessage message, Vehicle v, String kind, LocalDate day) {
        var plan = vehicles.changePlan(v, kind, true, p -> {
            p.setDueOn(day);
            p.setWarnedFor(null);
        });
        return papered(message, v, plan).with(ResultFields.DUE, day);
    }

    private FeatureResult papered(FeatureMessage message, Vehicle v, VehiclePlan plan) {
        open(message, v, plan.getKind());
        return FeatureResult.of(VehicleCodes.VEHICLE_PLAN_SET).with(ResultFields.KIND, plan.getKind())
                .say(VehicleMessages.PAPER_SET.formatted(VehicleView.capital(plan.getKind()), v.getName(),
                        VehicleView.DAY.format(plan.getDueOn()), VehicleView.days(plan.warnDays())));
    }

    private FeatureResult warnBefore(FeatureMessage message, Vehicle v, String kind, String said) {
        var days = new ArrayList<String>();
        Matcher span = SPAN.matcher(said);
        while (span.find()) days.add(Integer.toString(count(span.group(1)) * switch (span.group(2)) { case VehicleWords.TUAN ->
                7; case VehicleWords.THANG -> VehicleConstants.DAYS_PER_MONTH; default -> 1; }));
        String value = String.join(",", days);
        return papered(message, v, vehicles.changePlan(v, kind, true, p -> p.setBeforeDays(value))).with(ResultFields.BEFORE_DAYS, value);
    }

    private FeatureResult keep(FeatureMessage message, Vehicle v, String kind, FeatureResult result) {
        open(message, v, kind);
        return result;
    }

    // ------------------------------------------------------------------ chi phí, ghi thêm

    private Optional<FeatureResult> cost(FeatureMessage message, Vehicle v, String kind) {
        var amount = MoneyWordsReader.first(message.text());
        if (amount.isEmpty()) return Optional.empty();
        String said = message.folded();
        var named = VehicleReader.paper(message.text()).or(() -> VehicleReader.service(message.text()));
        if (!COST.matcher(said).matches() && !(PAID_KIND.matcher(said).matches() && named.isPresent())) return Optional.empty();
        String label = named.orElse(kind.isEmpty() ? VehicleConstants.DEFAULT_NAME : kind);
        vehicles.changeLastLog(v, log -> log.setCost(amount.getAsLong()));
        return Optional.of(FeatureResult.command(VehicleMessages.EXPENSE_COMMAND.formatted(label, v.getName(), amount.getAsLong())));
    }

    private Optional<FeatureResult> other(FeatureMessage message, Vehicle v, String kind) {
        String said = message.folded();
        if (PHOTO.matcher(said).matches()) return Optional.of(keep(message, v, kind, FeatureResult.ask(VehicleMessages.SAVE_PHOTO)));
        Matcher at = DONE_AT.matcher(said);
        if (at.matches()) {
            vehicles.changeLastLog(v, log -> log.setNote(message.text()));
            return Optional.of(keep(message, v, kind, FeatureResult.of(VehicleCodes.VEHICLE_LOG_NOTE)
                    .with(ResultFields.NOTE, message.original(at, 1)).say(VehicleMessages.NOTE.formatted(message.text()))));
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ hỏi

    private Optional<FeatureResult> question(FeatureMessage message, Vehicle v, String kind) {
        String said = message.folded();
        if (SOON.matcher(said).matches()) return Optional.of(papersSoon(message).with(ResultFields.GROUP, "papers"));
        if (KM_LEFT.matcher(said).matches() && !kind.isEmpty() || EXPIRED.matcher(said).matches()
                && !kind.isEmpty()) return Optional.of(status(message, v, kind));
        Matcher again = WHEN_AGAIN.matcher(said);
        if (again.matches()) {
            var asked = VehicleReader.service(message.original(again, 1)).or(() -> VehicleReader.paper(message.original(again, 1)));
            if (asked.isPresent()) return Optional.of(status(message, v, asked.get()));
        }
        Matcher other = OTHER_KIND.matcher(said);
        if (!other.matches()) return Optional.empty();
        return VehicleReader.service(message.text()).or(() -> VehicleReader.paper(message.text())).map(k -> status(message, v, k));
    }

    private FeatureResult status(FeatureMessage message, Vehicle v, String kind) {
        open(message, v, kind);
        return FeatureResult.of(VehicleCodes.VEHICLE_QUERY).with(ResultFields.KIND, kind)
                .say(vehicles.plan(v, kind).map(p -> VehicleView.describe(v, p, message.today()))
                .orElse(VehicleMessages.QUERY_NONE.formatted(kind, v.getName(), kind, v.getName())));
    }

    private FeatureResult papersSoon(FeatureMessage message) {
        LocalDate until = message.today().plusDays(VehicleConstants.SOON_DAYS);
        String lines = vehicles.all(message.userId()).stream().flatMap(v -> vehicles.plans(v).stream().filter(p -> p.isPapers() && !p.getDueOn().isAfter(until))
                .map(p -> VehicleMessages.LINE.formatted(VehicleView.describe(v, p, message.today())))).collect(Collectors.joining());
        return FeatureResult.of(VehicleCodes.VEHICLE_QUERY).say(lines.isEmpty() ? VehicleMessages.PAPERS_NONE : VehicleMessages.PAPERS.formatted(lines));
    }

    /** Câu hỏi cho cả sổ xe. */
    private Optional<FeatureResult> fleetQuestion(FeatureMessage message) {
        String said = message.folded();
        Matcher due = WHICH_DUE.matcher(said);
        var kind = VehicleReader.service(message.text()).or(() -> VehicleReader.paper(message.text()));
        if (due.matches() && kind.isPresent()) {
            String lines = vehicles.all(message.userId()).stream()
                    .flatMap(v -> vehicles.plan(v, kind.get()).stream()
                    .map(p -> VehicleMessages.LINE.formatted(VehicleView.describe(v, p, message.today())))).collect(Collectors.joining());
            return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_QUERY).with(ResultFields.KIND, kind.get())
                    .say(lines.isEmpty() ? VehicleMessages.QUERY_NONE.formatted(kind.get(), VehicleConstants.DEFAULT_NAME, kind.get(),
                    VehicleConstants.DEFAULT_NAME) : lines.strip()));
        }
        Matcher cost = COST_QUERY.matcher(said);
        if (!cost.matches()) return Optional.empty();
        return known(message, message.original(cost, 1)).map(v -> {
            var paid = vehicles.logs(v).stream().map(ServiceLog::getCost).filter(Objects::nonNull).toList();
            open(message, v, "");
            return FeatureResult.of(VehicleCodes.VEHICLE_COST).with(ResultFields.VEHICLE, v.getName())
                    .say(paid.isEmpty() ? VehicleMessages.COST_NONE.formatted(v.getName())
                    : VehicleMessages.COST.formatted(VehicleView.capital(v.getName()), money(paid.stream().mapToLong(Long::longValue).sum()), paid.size()));
        });
    }

    /** Biển số, cho mượn, chọn xe khác. */
    private Optional<FeatureResult> aboutVehicle(FeatureMessage message) {
        String said = message.folded();
        Matcher plate = PLATE.matcher(said);
        if (plate.matches()) {
            var v = known(message, message.original(plate, 1));
            if (v.isPresent()) {
                String number = message.original(plate, 2);
                vehicles.change(v.get(), x -> x.setPlate(number));
                return Optional.of(keep(message, v.get(), "", FeatureResult.of(VehicleCodes.VEHICLE_SET)
                        .with(ResultFields.VEHICLE, v.get().getName()).with(ResultFields.PLATE, number)
                        .say(VehicleMessages.PLATE.formatted(v.get().getName(), number))));
            }
        }
        Matcher lent = LENT.matcher(said);
        if (lent.matches() && known(message, message.original(lent, 2))
                .isPresent()) return Optional.of(FeatureResult.ask(VehicleMessages.LENT.formatted(message.text())));
        if (OTHER_VEHICLE.matcher(said).matches()) {
            var all = vehicles.all(message.userId());
            if (all.size() > 1) return Optional.of(select(message, all.getFirst()).as(VehicleCodes.VEHICLE_QUERY));
        }
        Matcher chosen = SELECT.matcher(said);
        if (!chosen.matches() || VehicleReader.name(message.text()).isEmpty()) return Optional.empty();
        return vehicles.all(message.userId()).stream().filter(v -> ChatLanguage.fold(v.getName()).equals(chosen.group(1))).findFirst()
                .map(v -> select(message, v).with(ResultFields.VEHICLE, v.getName()));
    }

    private FeatureResult select(FeatureMessage message, Vehicle v) {
        open(message, v, "");
        String plans = vehicles.plans(v).stream().map(p -> VehicleMessages.LINE.formatted(VehicleView.describe(v, p, message.today())))
                .collect(Collectors.joining());
        return FeatureResult.of(VehicleCodes.VEHICLE_SELECT).say(VehicleMessages.SELECTED.formatted(v.getName()) + plans);
    }

    /** “mới thay nhớt xong”: nhiều xe thì hỏi xe nào. */
    private Optional<FeatureResult> justDone(FeatureMessage message) {
        var kind = VehicleReader.service(message.text());
        Matcher done = JUST_DONE.matcher(message.folded());
        if (kind.isEmpty() || !done.matches() || !done.group(1).equals(ChatLanguage.fold(kind.get()))) return Optional.empty();
        var all = vehicles.all(message.userId());
        if (all.size() != 1) {
            contexts.open(message.accountId(), FeatureKind.VEHICLE, VehicleConstants.ASK_VEHICLE_STEP, new VehicleTopic(null, kind.get()).encode());
            return Optional.of(FeatureResult.ask(VehicleMessages.WHICH.formatted(all.stream().map(Vehicle::getName).collect(Collectors.joining(", ")))));
        }
        vehicles.done(all.getFirst(), kind.get(), message.today(), null);
        open(message, all.getFirst(), kind.get());
        return Optional.of(FeatureResult.of(VehicleCodes.VEHICLE_SERVICE_LOG).with(ResultFields.VEHICLE, all.getFirst().getName())
                .with(ResultFields.KIND, kind.get())
                .say(VehicleMessages.LOGGED.formatted(kind.get(), all.getFirst().getName(), VehicleView.DAY.format(message.today()), "")));
    }
}
