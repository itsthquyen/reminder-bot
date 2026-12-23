package vn.botnhacviec.weatheralert.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.daily.service.ForecastService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.WhenReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;
import vn.botnhacviec.weatheralert.constants.WeatherAlertMessages;
import vn.botnhacviec.weatheralert.constants.WeatherKind;
import vn.botnhacviec.weatheralert.domain.WeatherRule;
import vn.botnhacviec.weatheralert.service.WeatherRuleService;
import vn.botnhacviec.weatheralert.utils.WeatherRuleView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.weatheralert.constants.WeatherAlertPatterns.*;

/** “Mai mưa thì nhắc mình mang áo mưa”, “ngày nào trên 37 độ thì nhắc uống nước”. */
@Service
public class WeatherRuleHandlerImpl implements FeatureHandler {

    private final WeatherRuleService rules;
    private final ForecastService forecasts;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public WeatherRuleHandlerImpl(WeatherRuleService rules, ForecastService forecasts, FeatureContextService contexts, WhenReader when) {
        this.rules = rules;
        this.forecasts = forecasts;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.WEATHER_RULE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (LIST.matcher(said).matches() && (said.contains("thoi tiet") || !rules.all(message.userId()).isEmpty())) return Optional.of(list(message));
        if (REMOVE_ALL.matcher(said).matches()) return Optional.of(removeAll(message));
        return declare(message);
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var talked = context.value().isEmpty() ? Optional.<WeatherRule>empty() : rules.find(message.userId(), Long.parseLong(context.value()));
        // “mưa to mới nhắc thôi” là chỉnh, đừng hiểu thành lời nhắc mới
        var adjusted = talked.flatMap(r -> condition(message, r));
        if (adjusted.isPresent()) return adjusted;
        var added = declare(message);
        if (added.isPresent()) return added;
        if (LIST.matcher(message.folded()).matches()) return Optional.of(list(message));
        if (REMOVE_ALL.matcher(message.folded()).matches()) return Optional.of(removeAll(message));
        if (talked.isEmpty()) return place(message);
        var r = talked.get();
        return also(message, r).or(() -> place(message)).or(() -> remove(message, r)).or(() -> action(message, r)).or(() -> schedule(message, r));
    }

    // ------------------------------------------------------------------ khai báo

    private Optional<FeatureResult> declare(FeatureMessage message) {
        String said = message.folded();
        Matcher rule = RULE.matcher(said);
        if (NOT_A_RULE.matcher(said).matches() || !rule.matches() || message.question()) return Optional.empty();
        String sky = rule.group(1);
        var kind = kindOf(sky);
        String action = message.original(rule, 3);
        Matcher degrees = ABOVE.matcher(sky);
        int threshold = kind == WeatherKind.HEAT || kind == WeatherKind.COLD ? degrees.matches() ? Integer.parseInt(degrees.group(1)) : kind.threshold() : kind.threshold();
        boolean seasonal = kind == WeatherKind.HEAT || kind == WeatherKind.COLD || kind == WeatherKind.WIND;
        LocalDate day = EVERY_DAY.matcher(sky).matches() || seasonal ? null : when.date(message.original(rule, 1), message.now()).orElse(null);
        String part = MORNING.matcher(sky).matches() ? WeatherAlertConstants.MORNING : AFTERNOON.matcher(sky).matches() ? WeatherAlertConstants.AFTERNOON : EVENING.matcher(sky).matches() ? WeatherAlertConstants.EVENING : null;
        if (day == null && part != null && sky.contains(" nay")) day = message.today();
        LocalTime at = rule.group(2) == null ? when.time(message.original(rule, 1), message.now()).orElse(null) : when.time(message.original(rule, 2), message.now()).orElse(null);
        if (at == null) at = usual(message, day, part);
        var added = rules.add(new WeatherRule(message.userId(), kind, threshold, action, day, part, at));
        if (added.isEmpty()) return Optional.of(FeatureResult.ask(WeatherAlertMessages.LIMIT.formatted(WeatherAlertConstants.MAX_RULES)));
        open(message, added.get());
        return Optional.of(result("WEATHER_RULE_ADD", added.get()).with("date", day)
                .say(WeatherAlertMessages.RULE_ADDED.formatted(WeatherRuleView.describe(added.get()), forecasts.placeOf(message.userId()).name())));
    }

    private static WeatherKind kindOf(String sky) {
        if (IS_DRY.matcher(sky).matches() && !IS_HOT.matcher(sky).matches()) return WeatherKind.DRY;
        if (IS_COLD.matcher(sky).matches()) return WeatherKind.COLD;
        if (IS_WINDY.matcher(sky).matches()) return WeatherKind.WIND;
        return IS_HOT.matcher(sky).matches() || sky.matches(".*\\d{2} do.*") ? WeatherKind.HEAT : WeatherKind.RAIN;
    }

    /** Giờ xem dự báo khi người dùng không nói. Hôm nay mà đã qua giờ đó thì xem ngay. */
    private static LocalTime usual(FeatureMessage message, LocalDate day, String part) {
        LocalTime at = WeatherAlertConstants.AFTERNOON.equals(part) ? WeatherAlertConstants.AFTERNOON_CHECK : WeatherAlertConstants.MORNING_CHECK;
        LocalTime now = message.now().toLocalTime().withSecond(0).withNano(0);
        return message.today().equals(day) && now.isAfter(at) ? now.plusMinutes(1) : at;
    }

    private void open(FeatureMessage message, WeatherRule rule) {
        contexts.open(message.accountId(), kind(), "", rule.getId().toString());
    }

    private static FeatureResult result(String action, WeatherRule rule) {
        return FeatureResult.of(action).with("item", items(rule.getAction()));
    }

    private static String items(String action) {
        var bring = BRING.matcher(ChatLanguage.fold(action));
        return bring.matches() ? action.substring(bring.start(1)) : action;
    }

    private FeatureResult set(FeatureMessage message, WeatherRule rule, Consumer<WeatherRule> change) {
        var changed = rules.change(rule, change);
        open(message, changed);
        return result("WEATHER_RULE_SET", changed).say(WeatherAlertMessages.RULE_CHANGED.formatted(WeatherRuleView.describe(changed)));
    }

    // ------------------------------------------------------------------ chỉnh điều kiện

    private Optional<FeatureResult> condition(FeatureMessage message, WeatherRule rule) {
        String said = message.folded();
        if (RAIN_ONLY.matcher(said).matches()) return Optional.of(set(message, rule, r -> { }).with("when", rule.getKind().code()));
        if (HEAVY_ONLY.matcher(said).matches()) return Optional.of(set(message, rule, r -> r.setThreshold(WeatherAlertConstants.HEAVY_RAIN_PERCENT)).with("when", "heavy_rain"));
        if (DAILY.matcher(said).matches()) return Optional.of(set(message, rule, r -> r.setOnDay(null)).with("when", rule.getKind().code()).with("repeat", "daily"));
        if (WEEKDAYS.matcher(said).matches()) return Optional.of(set(message, rule, r -> {
            r.setOnDay(null);
            r.setWeekdaysOnly(true);
        }).with("repeat", "weekdays"));
        if (TELL_ANYWAY.matcher(said).matches()) return Optional.of(set(message, rule, r -> r.setTellIfNot(true)).with("tell_when_dry", true));
        if (ELSE_NEXT.matcher(said).matches()) return Optional.of(set(message, rule, r -> r.setNextDayIfNot(true)).with("else", "next_day"));
        if (ELSE_SKIP.matcher(said).matches()) return Optional.of(set(message, rule, r -> r.setNextDayIfNot(false)).with("else", "skip"));
        Matcher chance = CHANCE.matcher(said);
        if (chance.matches()) return Optional.of(set(message, rule, r -> r.setThreshold(Math.clamp(Integer.parseInt(chance.group(1)), 1, 100))).with("percent", chance.group(1)));
        Matcher raise = RAISE.matcher(said);
        if (raise.matches()) return Optional.of(set(message, rule, r -> r.setThreshold(Integer.parseInt(raise.group(1)))).with(rule.getKind() == WeatherKind.COLD ? "below" : "above", raise.group(1)));
        return AIR.matcher(said).matches() ? Optional.of(FeatureResult.ask(WeatherAlertMessages.AIR)) : Optional.empty();
    }

    /** Thêm một điều kiện cho cùng việc: “dưới 15 độ cũng nhắc”, “ngày kia cũng vậy”. */
    private Optional<FeatureResult> also(FeatureMessage message, WeatherRule rule) {
        String said = message.folded();
        Matcher below = ALSO_BELOW.matcher(said);
        if (below.matches()) return add(message, rule.copy(WeatherKind.COLD, Integer.parseInt(below.group(1)), null)).map(r -> r.with("below", below.group(1)));
        Matcher above = ALSO_ABOVE.matcher(said);
        if (above.matches()) return add(message, rule.copy(WeatherKind.HEAT, Integer.parseInt(above.group(1)), null)).map(r -> r.with("above", above.group(1)));
        if (ALSO_WIND.matcher(said).matches()) return add(message, rule.copy(WeatherKind.WIND, WeatherKind.WIND.threshold(), rule.getOnDay())).map(r -> r.with("when", WeatherKind.WIND.code()));
        Matcher day = ALSO_DAY.matcher(said);
        var date = day.matches() ? when.date(message.original(day, 1), message.now()) : Optional.<LocalDate>empty();
        return date.flatMap(d -> add(message, rule.copy(rule.getKind(), rule.getThreshold(), d)).map(r -> r.with("when", rule.getKind().code()).with("date", d)));
    }

    private Optional<FeatureResult> add(FeatureMessage message, WeatherRule rule) {
        return rules.add(rule).map(saved -> {
            open(message, saved);
            return result("WEATHER_RULE_ADD", saved).say(WeatherAlertMessages.RULE_CHANGED.formatted(WeatherRuleView.describe(saved)));
        });
    }

    private Optional<FeatureResult> place(FeatureMessage message) {
        Matcher live = LIVE_IN.matcher(message.folded());
        if (!live.matches()) return Optional.empty();
        String name = message.original(live, 1);
        var found = forecasts.find(name);
        found.ifPresent(p -> forecasts.usePlace(message.userId(), p));
        return Optional.of(FeatureResult.of("WEATHER_PLACE_SET").with("place", name)
                .say(found.map(p -> WeatherAlertMessages.PLACE_SET.formatted(p.name())).orElse(WeatherAlertMessages.PLACE_UNKNOWN.formatted(name))));
    }

    // ------------------------------------------------------------------ chỉnh việc, giờ, ngày

    private Optional<FeatureResult> action(FeatureMessage message, WeatherRule rule) {
        String said = message.folded();
        Matcher more = ADD_ITEM.matcher(said);
        if (more.matches()) {
            String item = message.original(more, 1);
            return Optional.of(set(message, rule, r -> r.setAction(r.getAction() + ", " + item)).with("item", items(rule.getAction()).replace(", ", ",")));
        }
        Matcher other = CHANGE_ACTION.matcher(said);
        if (other.matches() && when.time(message.text(), message.now()).isEmpty()) return Optional.of(set(message, rule, r -> r.setAction(message.original(other, 1))));
        Matcher invite = INVITE.matcher(said);
        if (invite.matches()) return Optional.of(set(message, rule, r -> r.setNote(message.text())).with("note", message.original(invite, 1)));
        if (SAME_DAY_FORECAST.matcher(said).matches())
            return Optional.of(FeatureResult.of("WEATHER_QUERY").with("date", "same").run(WeatherAlertMessages.FORECAST_COMMAND.formatted(rule.getOnDay() == null ? "" : rule.getOnDay().format(java.time.format.DateTimeFormatter.ofPattern("d/M")))));
        if (!REMIND_ANYWAY.matcher(said).matches()) return Optional.empty();
        LocalDate day = rule.getOnDay() == null ? message.today().plusDays(1) : rule.getOnDay();
        rules.remove(rule);
        return Optional.of(FeatureResult.command(WeatherAlertMessages.REMIND_COMMAND.formatted(rule.getAction(), rule.getCheckAt(), day.format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy")))));
    }

    private Optional<FeatureResult> schedule(FeatureMessage message, WeatherRule rule) {
        String said = message.folded();
        if (FROM_EVENING.matcher(said).matches()) return Optional.of(set(message, rule, r -> {
            r.setEveningBefore(true);
            r.setCheckAt(WeatherAlertConstants.EVENING_CHECK);
        }).with("time", "evening_before"));
        Matcher until = UNTIL_MONTH.matcher(said);
        if (until.matches()) {
            int month = Integer.parseInt(until.group(1));
            if (month < 1 || month > 12) return Optional.empty();
            LocalDate last = YearMonth.of(message.today().getYear() + (month < message.today().getMonthValue() ? 1 : 0), month).atEndOfMonth();
            return Optional.of(set(message, rule, r -> r.setUntilOn(last)).with("until", last));
        }
        Matcher wrong = WRONG_DAY.matcher(said);
        if (wrong.matches()) return when.date(message.original(wrong, 1), message.now()).map(d -> set(message, rule, r -> r.setOnDay(d)).with("date", d));
        Matcher at = AT_TIME.matcher(said);
        if (!at.matches() || !WhenPatterns.CLOCK.matcher(at.group(1)).matches()) return Optional.empty();
        return when.time(message.original(at, 1), message.now()).map(t -> set(message, rule, r -> {
            r.setCheckAt(t);
            if (at.group(2) != null) r.setOnDay(null);
        }).with("time", t).with("repeat", at.group(2) == null ? null : "daily").with("when", rule.getKind().code()));
    }

    // ------------------------------------------------------------------ xem, bỏ

    private FeatureResult list(FeatureMessage message) {
        var all = rules.all(message.userId());
        if (!all.isEmpty()) open(message, all.getLast());
        return FeatureResult.of("WEATHER_RULE_LIST").say(all.isEmpty() ? WeatherAlertMessages.LIST_NONE
                : WeatherAlertMessages.LIST.formatted(all.stream().map(r -> WeatherAlertMessages.LIST_LINE.formatted(WeatherRuleView.describe(r))).collect(Collectors.joining())));
    }

    private Optional<FeatureResult> remove(FeatureMessage message, WeatherRule rule) {
        String said = message.folded();
        if (DROP.matcher(said).matches()) return Optional.of(removed(message, rule));
        Matcher kind = REMOVE_KIND.matcher(said);
        if (!kind.matches()) return Optional.empty();
        var wanted = switch (kind.group(1)) {
            case "nong" -> WeatherKind.HEAT;
            case "lanh", "ret" -> WeatherKind.COLD;
            case "gio" -> WeatherKind.WIND;
            case "nang" -> WeatherKind.DRY;
            default -> WeatherKind.RAIN;
        };
        var found = rules.all(message.userId()).stream().filter(r -> r.getKind() == wanted).toList();
        found.forEach(rules::remove);
        return Optional.of(FeatureResult.of("WEATHER_RULE_REMOVE").with("when", wanted.code())
                .say(found.isEmpty() ? WeatherAlertMessages.LIST_NONE : WeatherAlertMessages.REMOVED.formatted(WeatherAlertMessages.REMOVED_ONE.formatted(found.getLast().getAction(), WeatherRuleView.condition(found.getLast())))));
    }

    private FeatureResult removed(FeatureMessage message, WeatherRule rule) {
        rules.remove(rule);
        contexts.close(message.accountId());
        return FeatureResult.of("WEATHER_RULE_REMOVE").with("when", rule.getKind().code())
                .say(WeatherAlertMessages.REMOVED.formatted(WeatherAlertMessages.REMOVED_ONE.formatted(rule.getAction(), WeatherRuleView.condition(rule))));
    }

    private FeatureResult removeAll(FeatureMessage message) {
        rules.all(message.userId()).forEach(rules::remove);
        contexts.close(message.accountId());
        return FeatureResult.of("WEATHER_RULE_REMOVE").with("when", "all").say(WeatherAlertMessages.REMOVED.formatted(WeatherAlertMessages.REMOVED_ALL));
    }
}
