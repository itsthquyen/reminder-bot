package vn.botnhacviec.healthmetric.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.healthmetric.constants.HealthCodes;
import vn.botnhacviec.healthmetric.constants.HealthMessages;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;
import vn.botnhacviec.healthmetric.domain.HealthMetric;
import vn.botnhacviec.healthmetric.service.HealthMetricService;
import vn.botnhacviec.healthmetric.service.HealthReportReader;
import vn.botnhacviec.healthmetric.utils.HealthView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.healthmetric.constants.HealthPatterns.*;

@Service
public class HealthReportReaderImpl implements HealthReportReader {

    private static final int RECENT = 10;

    private final HealthMetricService metrics;
    private final FeatureContextService contexts;

    public HealthReportReaderImpl(HealthMetricService metrics, FeatureContextService contexts) {
        this.metrics = metrics;
        this.contexts = contexts;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, HealthMetricKind kind, String person) {
        String said = message.folded();
        LocalDate today = message.today();
        LocalDate first = today.withDayOfMonth(1);
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        if (MONTH.matcher(said).matches()) return Optional.of(report(message, kind, person, first, today, HealthMessages.THIS_MONTH)
                .with(ResultFields.RANGE, "month"));
        if (PREVIOUS_MONTH.matcher(said).matches()) return Optional.of(report(message, kind, person, first.minusMonths(1),
                first.minusDays(1), HealthMessages.LAST_MONTH).with(ResultFields.RANGE, "last_month"));
        if (TREND.matcher(said).matches()) return Optional.of(report(message, kind, person, LocalDate.EPOCH, today, HealthMessages.ALL_TIME)
                .with(ResultFields.FIELD, "trend"));
        if (HIGHEST.matcher(said).matches()) return Optional.of(report(message, kind, person, LocalDate.EPOCH, today,
                HealthMessages.ALL_TIME).with(ResultFields.FIELD, "max"));
        if (WEEK_AVERAGE.matcher(said).matches()) return Optional.of(report(message, kind, person, monday, today, HealthMessages.THIS_WEEK)
                .with(ResultFields.FIELD, "average").with(ResultFields.RANGE, "week"));
        if (LAST_WEEK.matcher(said).matches()) return Optional.of(report(message, kind, person, monday.minusWeeks(1), monday.minusDays(1),
                HealthMessages.LAST_WEEK).as(HealthCodes.METRIC_QUERY).with(ResultFields.RANGE, "last_week"));
        if (LAST.matcher(said).matches()) return Optional.of(last(message, kind, person));
        if (CHART.matcher(said).matches()) return Optional.of(keep(message, kind, person, FeatureResult.of(HealthCodes.METRIC_CHART)
                .say(HealthMessages.CHART.formatted(lines(message, kind, person)))));
        if (EXPORT.matcher(said).matches()) return Optional.of(keep(message, kind, person, FeatureResult.of(HealthCodes.EXPORT)
                .with(ResultFields.KIND, "metric").say(HealthMessages.EXPORT.formatted(HealthMessages.ALL_TIME,
                lines(message, null, person)))));
        if (KG_LEFT.matcher(said).matches()) return Optional.of(keep(message, HealthMetricKind.WEIGHT, person,
                FeatureResult.of(HealthCodes.METRIC_REPORT).with(ResultFields.FIELD, "remaining").say(goal(message))));
        Matcher other = PERSON_REPORT.matcher(said);
        return other.matches() ? Optional.of(ofPerson(message, kind, message.original(other, 1))) : water(message);
    }

    private FeatureResult keep(FeatureMessage message, HealthMetricKind kind, String person, FeatureResult result) {
        contexts.open(message.accountId(), FeatureKind.HEALTH_METRIC, person == null ? "" : person, kind.name());
        return result;
    }

    private static long start(FeatureMessage message, LocalDate day) {
        return day.atStartOfDay(message.context().user().zone()).toEpochSecond();
    }

    private List<HealthMetric> between(FeatureMessage message, HealthMetricKind kind, String person, LocalDate from, LocalDate to) {
        return metrics.between(message.userId(), kind, person, start(message, from), start(message, to.plusDays(1)));
    }

    private FeatureResult report(FeatureMessage message, HealthMetricKind kind, String person, LocalDate from, LocalDate to, String range) {
        var result = keep(message, kind, person, FeatureResult.of(HealthCodes.METRIC_REPORT).with(ResultFields.KIND, kind.code()));
        var all = between(message, kind, person, from, to);
        String who = HealthView.person(person);
        if (all.isEmpty()) return result.say(HealthMessages.REPORT_NONE.formatted(kind.label(), who, range));
        BigDecimal average = all.stream().map(HealthMetric::number).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(all.size()), 1, RoundingMode.HALF_UP);
        var low = all.stream().min(Comparator.comparing(HealthMetric::number)).orElseThrow();
        var high = all.stream().max(Comparator.comparing(HealthMetric::number)).orElseThrow();
        return result.say(HealthMessages.REPORT.formatted(kind.label(), who, range, all.size(), HealthView.value(all.getLast()),
                HealthView.number(average) + " " + kind.unit(), HealthView.value(low), HealthView.value(high), trend(message, all)));
    }

    private static String trend(FeatureMessage message, List<HealthMetric> all) {
        if (all.size() < 2) return "";
        var a = all.getFirst();
        var b = all.getLast();
        var zone = message.context().user().zone();
        String from = HealthView.moment(a.getMeasuredAt(), zone);
        String to = HealthView.moment(b.getMeasuredAt(), zone);
        BigDecimal change = b.number().subtract(a.number());
        return change.signum() == 0 ? HealthMessages.TREND_SAME.formatted(from, to)
                : HealthMessages.TREND.formatted(from, to, change.signum() > 0 ? HealthMessages.UP
                        : HealthMessages.DOWN, HealthView.number(change.abs()) + " " + a.getKind().unit());
    }

    private FeatureResult last(FeatureMessage message, HealthMetricKind kind, String person) {
        var all = between(message, kind, person, LocalDate.EPOCH, message.today());
        String who = HealthView.person(person);
        return keep(message, kind, person, FeatureResult.of(HealthCodes.METRIC_QUERY).with(ResultFields.FIELD, "last")
                .say(all.isEmpty() ? HealthMessages.REPORT_NONE.formatted(kind.label(), who, HealthMessages.ALL_TIME)
                : HealthMessages.LAST.formatted(kind.label(), who, HealthView.value(all.getLast()),
                        HealthView.moment(all.getLast().getMeasuredAt(), message.context().user().zone()))));
    }

    /** kind null là mọi loại. */
    private String lines(FeatureMessage message, HealthMetricKind kind, String person) {
        var all = between(message, kind, person, LocalDate.EPOCH, message.today());
        return all.subList(Math.max(0, all.size() - RECENT), all.size()).stream()
                .map(m -> HealthMessages.EXPORT_LINE.formatted(HealthView.moment(m.getMeasuredAt(), message.context().user().zone()),
                m.getKind().label(),
                HealthView.person(m.getPerson()), HealthView.value(m))).collect(Collectors.joining());
    }

    private FeatureResult ofPerson(FeatureMessage message, HealthMetricKind kind, String person) {
        var all = between(message, null, person, LocalDate.EPOCH, message.today());
        if (all.isEmpty()) return keep(message, kind, null, FeatureResult.of(HealthCodes.METRIC_REPORT).with(ResultFields.PERSON, person)
                .say(HealthMessages.PERSON_NONE.formatted(person, person)));
        return report(message, all.getLast().getKind(), person, LocalDate.EPOCH, message.today(), HealthMessages.ALL_TIME).with(ResultFields.PERSON, person);
    }

    private String goal(FeatureMessage message) {
        String goal = metrics.setting(message.userId()).getWeightGoal();
        if (goal == null) return HealthMessages.WEIGHT_NO_GOAL;
        return HealthMessages.WEIGHT_GOAL.formatted(HealthView.value(HealthMetricKind.WEIGHT, goal), left(message, new BigDecimal(goal)));
    }

    /** Khoảng cách tới mục tiêu, tính từ lần cân mới nhất. */
    private String left(FeatureMessage message, BigDecimal goal) {
        var all = between(message, HealthMetricKind.WEIGHT, null, LocalDate.EPOCH, message.today());
        if (all.isEmpty()) return "";
        BigDecimal gap = all.getLast().number().subtract(goal).abs();
        return gap.signum() == 0 ? HealthMessages.WEIGHT_REACHED
                : HealthMessages.WEIGHT_LEFT.formatted(HealthView.value(HealthMetricKind.WEIGHT, gap.toPlainString()));
    }

    private Optional<FeatureResult> water(FeatureMessage message) {
        String said = message.folded();
        boolean left = WATER_LEFT.matcher(said).matches();
        if (!left && !WATER_TODAY.matcher(said).matches()) return Optional.empty();
        int drunk = between(message, HealthMetricKind.WATER, null, message.today(), message.today()).stream().mapToInt(m -> m.number().intValue()).sum();
        Integer goal = metrics.setting(message.userId()).getWaterGoalMl();
        var result = keep(message, HealthMetricKind.WATER, null, FeatureResult.of(HealthCodes.METRIC_REPORT)
                .with(ResultFields.KIND, HealthMetricKind.WATER.code()).with(ResultFields.FIELD, left ? "remaining" : null)
                .with(ResultFields.RANGE, left ? null : "today"));
        if (goal == null) return Optional.of(result.say(HealthMessages.WATER_NO_GOAL.formatted(HealthView.water(drunk))));
        if (left) return Optional.of(result.say(drunk >= goal ? HealthMessages.WATER_DONE.formatted(HealthView.water(goal))
                : HealthMessages.WATER_LEFT.formatted(HealthView.water(goal - drunk), HealthView.water(goal))));
        return Optional.of(result.say(HealthMessages.WATER_REPORT.formatted(HealthMessages.TODAY_START, HealthView.water(drunk),
                (drunk >= goal ? HealthMessages.WATER_REACHED : HealthMessages.WATER_GOAL).formatted(HealthView.water(goal)))));
    }
}
