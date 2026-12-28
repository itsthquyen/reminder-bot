package vn.botnhacviec.healthmetric.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.healthmetric.constants.HealthCodes;
import vn.botnhacviec.healthmetric.constants.HealthMessages;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;
import vn.botnhacviec.healthmetric.constants.HealthWords;
import vn.botnhacviec.healthmetric.domain.HealthMetric;
import vn.botnhacviec.healthmetric.service.HealthMetricService;
import vn.botnhacviec.healthmetric.service.HealthReportReader;
import vn.botnhacviec.healthmetric.utils.HealthView;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.healthmetric.constants.HealthPatterns.*;

/** “Cân nặng 65kg”, “huyết áp 120/80”, “uống 2 cốc nước”. */
@Service
public class HealthMetricHandlerImpl implements FeatureHandler {

    private final HealthMetricService metrics;
    private final HealthReportReader reports;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public HealthMetricHandlerImpl(HealthMetricService metrics, HealthReportReader reports, FeatureContextService contexts, WhenReader when) {
        this.metrics = metrics;
        this.reports = reports;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.HEALTH_METRIC;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        return add(message).or(() -> waterSetting(message)).or(() -> direct(message));
    }

    /** step giữ tên người, value giữ loại số đo và mã lần ghi gần nhất. */
    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.value().isEmpty()) return Optional.empty();
        String[] parts = context.value().split(":");
        var kind = HealthMetricKind.valueOf(parts[0]);
        var last = parts.length > 1 ? metrics.find(message.userId(), Long.parseLong(parts[1])) : Optional.<HealthMetric>empty();
        String person = context.step().isEmpty() ? null : context.step();
        return last.flatMap(m -> edit(message, m)).or(() -> handle(message)).or(() -> shorter(message, kind, person))
                .or(() -> reports.answer(message, kind, person)).or(() -> advice(message));
    }

    private Optional<FeatureResult> advice(FeatureMessage message) {
        return DOCTOR.matcher(message.folded()).matches() ? Optional.of(FeatureResult.ask(HealthMessages.ASK_DOCTOR)) : Optional.empty();
    }

    private void open(FeatureMessage message, HealthMetric m) {
        contexts.open(message.accountId(), kind(), m.getPerson() == null ? "" : m.getPerson(), m.getKind().name() + ":" + m.getId());
    }

    // ------------------------------------------------------------------ ghi

    private Optional<FeatureResult> add(FeatureMessage message) {
        String said = message.folded();
        Matcher two = TWO_WEIGHTS.matcher(said);
        if (two.matches()) {
            add(message, HealthMetricKind.WEIGHT, two.group(1), null, message.today().minusDays(1));
            return Optional.of(add(message, HealthMetricKind.WEIGHT, two.group(2), null, message.today()));
        }
        LocalDate day = YESTERDAY.matcher(said).matches() ? message.today().minusDays(1) : message.today();
        Matcher weight = WEIGHT.matcher(said);
        if (weight.matches()) return Optional.of(add(message, HealthMetricKind.WEIGHT, weight.group(2) != null ? weight.group(2)
                : weight.group(3), message.original(weight, 1), day));
        Matcher pressure = PRESSURE.matcher(said);
        if (pressure.matches()) return Optional.of(add(message, HealthMetricKind.BLOOD_PRESSURE, pressure.group(2) + "/"
                + pressure.group(3), message.original(pressure, 1), day));
        Matcher heart = HEART_RATE.matcher(said);
        if (heart.matches()) return Optional.of(add(message, HealthMetricKind.HEART_RATE, heart.group(2), message.original(heart, 1), day));
        Matcher water = WATER.matcher(said);
        return water.matches() ? Optional.of(drink(message, millilitres(message, water, 1), water.group(1) + " " + water.group(2))) : Optional.empty();
    }

    private FeatureResult add(FeatureMessage message, HealthMetricKind kind, String said, String person, LocalDate day) {
        String value = said.replace(',', '.');
        var number = new BigDecimal(value.split("/")[0]);
        if (!kind.plausible(number)) return FeatureResult.ask(HealthMessages.IMPLAUSIBLE.formatted(kind.label(), said));
        long now = message.now().atZone(message.context().user().zone()).toEpochSecond();
        long at = day.equals(message.today()) ? now : day.atTime(message.now().toLocalTime()).atZone(message.context().user().zone()).toEpochSecond();
        var before = metrics.between(message.userId(), kind, person, 0, at);
        var m = metrics.add(message.userId(), kind, value, person, at);
        open(message, m);
        String change = before.isEmpty() || before.getLast().number().compareTo(number) == 0 || kind != HealthMetricKind.WEIGHT ? ""
                : HealthMessages.CHANGE.formatted(number.compareTo(before.getLast().number()) > 0 ? HealthMessages.UP
                        : HealthMessages.DOWN, HealthView.value(kind, number.subtract(before.getLast().number()).abs().toPlainString()));
        return FeatureResult.of(HealthCodes.METRIC_ADD).with(ResultFields.KIND, kind.code()).with(ResultFields.VALUE, said)
                .with(ResultFields.PERSON, person).with(ResultFields.DATE, day.equals(message.today()) ? null : "yesterday")
                .say(HealthMessages.ADDED.formatted(kind.label().toLowerCase(Locale.ROOT), HealthView.person(person), HealthView.value(kind, value), change));
    }

    private int millilitres(FeatureMessage message, Matcher amount, int group) {
        BigDecimal n = switch (amount.group(group)) {
            case HealthWords.MOT -> BigDecimal.ONE;
            case HealthWords.HAI -> BigDecimal.TWO;
            case HealthWords.BA -> new BigDecimal(3);
            case HealthWords.NUA -> new BigDecimal("0.5");
            default -> new BigDecimal(amount.group(group).replace(',', '.'));
        };
        if (amount.group(group + 2) != null) n = n.add(new BigDecimal("0.5"));
        int each = switch (amount.group(group + 1)) {
            case HealthWords.ML -> 1;
            case "l", "lit" -> 1000;
            case HealthWords.CHAI -> 500;
            case HealthWords.BINH -> 1000;
            default -> metrics.setting(message.userId()).getCupMl();
        };
        return n.multiply(BigDecimal.valueOf(each)).intValue();
    }

    private FeatureResult drink(FeatureMessage message, int ml, String said) {
        if (!HealthMetricKind.WATER.plausible(BigDecimal.valueOf(ml)))
            return FeatureResult.ask(HealthMessages.IMPLAUSIBLE.formatted(HealthMetricKind.WATER.label(), ml + " ml"));
        var zone = message.context().user().zone();
        long now = message.now().atZone(zone).toEpochSecond();
        var m = metrics.add(message.userId(), HealthMetricKind.WATER, Integer.toString(ml), null, now);
        open(message, m);
        int total = metrics.between(message.userId(), HealthMetricKind.WATER, null, message.today().atStartOfDay(zone).toEpochSecond(), now
                + 1).stream().mapToInt(x -> x.number().intValue()).sum();
        Integer goal = metrics.setting(message.userId()).getWaterGoalMl();
        return FeatureResult.of(HealthCodes.METRIC_ADD).with(ResultFields.KIND, HealthMetricKind.WATER.code())
                .with(ResultFields.VALUE, said.replace(" lit", "l").replace(" ml", "ml"))
                .say(HealthMessages.WATER_ADDED.formatted(HealthView.water(ml), HealthView.water(total), goal == null ? ""
                        : (total >= goal ? HealthMessages.WATER_REACHED : HealthMessages.WATER_GOAL).formatted(HealthView.water(goal))));
    }

    /** Câu cụt khi đang nói về một loại số đo: “52,5kg”, “2 cốc”, “uống rồi”. */
    private Optional<FeatureResult> shorter(FeatureMessage message, HealthMetricKind kind, String person) {
        String said = message.folded();
        if (MONEY_OR_WEIGHT.matcher(said).matches()) return Optional.of(FeatureResult.ask(HealthMessages.ASK_MONEY.formatted(message.text(), message.text())));
        Matcher bare = BARE_WEIGHT.matcher(said);
        if (bare.matches()) return Optional.of(add(message, HealthMetricKind.WEIGHT, bare.group(1), person, YESTERDAY.matcher(said)
                .matches() ? message.today().minusDays(1) : message.today()));
        Matcher water = MORE_WATER.matcher(said);
        if (water.matches()) return Optional.of(drink(message, millilitres(message, water, 1), water.group(1) + " " + water.group(2)));
        if (kind == HealthMetricKind.WATER && DRANK.matcher(said)
                .matches()) return Optional.of(drink(message, metrics.setting(message.userId()).getCupMl(), ""));
        return Optional.empty();
    }

    // ------------------------------------------------------------------ sửa số vừa ghi

    private Optional<FeatureResult> edit(FeatureMessage message, HealthMetric m) {
        String said = message.folded();
        Matcher correct = CORRECT.matcher(said);
        if (correct.matches()) {
            String value = correct.group(1).replace(',', '.');
            if (!m.getKind()
                    .plausible(new BigDecimal(value.split("/")[0])))
                        return Optional.of(FeatureResult.ask(HealthMessages.IMPLAUSIBLE.formatted(m.getKind().label(), value)));
            boolean weighed = IN_KG.matcher(said).matches() && m.getKind() != HealthMetricKind.WEIGHT;
            if (weighed) return Optional.of(replace(message, m, value));
            metrics.change(m, x -> x.setValue(value));
            open(message, m);
            return Optional.of(FeatureResult.of(HealthCodes.METRIC_EDIT).with(ResultFields.KIND, m.getKind().code())
                    .with(ResultFields.VALUE, value).say(HealthMessages.EDITED.formatted(m.getKind().label().toLowerCase(Locale.ROOT),
                    HealthView.value(m))));
        }
        Matcher person = OF_PERSON.matcher(said);
        if (person.matches()) {
            String who = message.original(person, 1);
            metrics.change(m, x -> x.setPerson(who));
            open(message, m);
            return Optional.of(FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.PERSON, who).say(HealthMessages.PERSON_SET.formatted(who)));
        }
        if (DELETE.matcher(said).matches()) {
            metrics.remove(m);
            contexts.open(message.accountId(), kind(), "", m.getKind().name());
            return Optional.of(FeatureResult.of(HealthCodes.METRIC_DELETE)
                    .say(HealthMessages.DELETED.formatted(m.getKind().label().toLowerCase(Locale.ROOT), HealthView.value(m))));
        }
        Matcher at = MEASURED_AT.matcher(said);
        if (!at.matches()) return Optional.empty();
        return when.time(message.original(at, 1), message.now()).map(t -> {
            var zone = message.context().user().zone();
            metrics.change(m, x -> x.setMeasuredAt(LocalDate.ofInstant(Instant.ofEpochSecond(x.getMeasuredAt()), zone).atTime(t).atZone(zone).toEpochSecond()));
            open(message, m);
            return FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.TIME, t).say(HealthMessages.TIME_SET.formatted(VnFormat.time(t)));
        });
    }

    /** Vừa ghi huyết áp mà nói “nhầm, 65 kg”: số vừa ghi vốn là cân nặng. */
    private FeatureResult replace(FeatureMessage message, HealthMetric wrong, String value) {
        metrics.remove(wrong);
        var right = metrics.add(message.userId(), HealthMetricKind.WEIGHT, value, wrong.getPerson(), wrong.getMeasuredAt());
        open(message, right);
        return FeatureResult.of(HealthCodes.METRIC_EDIT).with(ResultFields.KIND, HealthMetricKind.WEIGHT.code()).with(ResultFields.VALUE, value)
                .say(HealthMessages.EDITED.formatted(HealthMetricKind.WEIGHT.label().toLowerCase(Locale.ROOT), HealthView.value(right)));
    }

    // ------------------------------------------------------------------ mục tiêu, nhắc uống nước

    private Optional<FeatureResult> waterSetting(FeatureMessage message) {
        String said = message.folded();
        Matcher remind = WATER_REMIND.matcher(said);
        if (remind.matches()) {
            int hours = switch (remind.group(1)) { case HealthWords.MOT -> 1; case HealthWords.HAI -> 2; case HealthWords.BA ->
                    3; default -> Math.max(1, Integer.parseInt(remind.group(1))); };
            if (!metrics.remindWater(message.context(), hours)) return Optional.empty();
            return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.REMIND, "on")
                    .say(HealthMessages.REMIND_ON.formatted(VnFormat.duration(hours * TimeUnits.MINUTES_PER_HOUR)))));
        }
        if (REMIND_OFF.matcher(said).matches()) {
            metrics.stopWaterReminder(message.context());
            return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.REMIND, "off").say(HealthMessages.REMIND_OFF)));
        }
        if (WATER_TRACK.matcher(said).matches()) return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_SET)
                .say(HealthMessages.WATER_TRACK.formatted(HealthView.water(metrics.setting(message.userId()).getCupMl())))));
        Matcher goal = WATER_GOAL.matcher(said);
        if (goal.matches() && (goal.group(1) != null || talkingWater(message))) {
            int ml = millilitres(message, goal, goal.group(1) != null ? 1 : 4);
            metrics.changeSetting(message.userId(), s -> s.setWaterGoalMl(ml));
            return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_GOAL)
                    .with(ResultFields.KIND, HealthMetricKind.WATER.code())
                    .with(ResultFields.VALUE, BigDecimal.valueOf(ml).movePointLeft(3).stripTrailingZeros().toPlainString() + "l")
                    .say(HealthMessages.WATER_GOAL_SET.formatted(HealthView.water(ml)))));
        }
        if (!talkingWater(message)) return Optional.empty();
        Matcher cup = CUP.matcher(said);
        if (cup.matches()) {
            metrics.changeSetting(message.userId(), s -> s.setCupMl(Integer.parseInt(cup.group(1))));
            return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.CUP, cup.group(1))
                    .say(HealthMessages.CUP.formatted(HealthView.water(Integer.parseInt(cup.group(1)))))));
        }
        if (!QUIET.matcher(said).matches()) return Optional.empty();
        metrics.changeSetting(message.userId(), s -> s.setQuietEvening(true));
        return Optional.of(water(message, FeatureResult.of(HealthCodes.METRIC_SET).with(ResultFields.QUIET, true).say(HealthMessages.QUIET)));
    }

    private boolean talkingWater(FeatureMessage message) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.value().startsWith(HealthMetricKind.WATER.name())).isPresent();
    }

    private FeatureResult water(FeatureMessage message, FeatureResult result) {
        contexts.open(message.accountId(), kind(), "", HealthMetricKind.WATER.name());
        return result;
    }

    /** Câu hỏi nói rõ loại số đo, hiểu được dù đang nói chuyện khác. */
    private Optional<FeatureResult> direct(FeatureMessage message) {
        String said = message.folded();
        Matcher goal = WEIGHT_GOAL.matcher(said);
        if (goal.matches()) {
            String value = goal.group(1).replace(',', '.');
            metrics.changeSetting(message.userId(), s -> s.setWeightGoal(value));
            contexts.open(message.accountId(), kind(), "", HealthMetricKind.WEIGHT.name());
            return Optional.of(FeatureResult.of(HealthCodes.METRIC_GOAL).with(ResultFields.KIND, HealthMetricKind.WEIGHT.code())
                    .with(ResultFields.VALUE, value).say(HealthMessages.WEIGHT_GOAL.formatted(HealthView.value(HealthMetricKind.WEIGHT,
                    value), "")));
        }
        if (said.startsWith(HealthWords.CAN_NANG)) return reports.answer(message, HealthMetricKind.WEIGHT, null);
        if (said.startsWith(HealthWords.HUYET_AP)) return reports.answer(message, HealthMetricKind.BLOOD_PRESSURE, null);
        if (said.startsWith(HealthWords.NHIP_TIM)) return reports.answer(message, HealthMetricKind.HEART_RATE, null);
        return WATER_TODAY.matcher(said).matches() && said.contains(HealthWords.UONG)
                ? reports.answer(message, HealthMetricKind.WATER, null) : Optional.empty();
    }
}
