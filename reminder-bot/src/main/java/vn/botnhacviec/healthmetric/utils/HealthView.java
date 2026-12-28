package vn.botnhacviec.healthmetric.utils;

import vn.botnhacviec.healthmetric.constants.HealthMessages;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;
import vn.botnhacviec.healthmetric.domain.HealthMetric;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class HealthView {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final BigDecimal LITRE = BigDecimal.valueOf(1000);

    private HealthView() {
    }

    public static String number(BigDecimal n) {
        return n.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** 65,5 kg · 120/80 mmHg · 1,5 lít. */
    public static String value(HealthMetricKind kind, String value) {
        if (kind == HealthMetricKind.WATER) return water(new BigDecimal(value).intValue());
        return (value.contains("/") ? value : number(new BigDecimal(value))) + " " + kind.unit();
    }

    public static String water(int ml) {
        return ml < 1000 ? HealthMessages.MILLILITRES.formatted(ml)
                : HealthMessages.LITRES.formatted(BigDecimal.valueOf(ml).divide(LITRE, 2, RoundingMode.HALF_UP).stripTrailingZeros()
                .toPlainString().replace('.', ','));
    }

    public static String value(HealthMetric m) {
        return value(m.getKind(), m.getValue());
    }

    public static String person(String person) {
        return person == null ? "" : HealthMessages.OF.formatted(person);
    }

    public static String moment(long seconds, ZoneId zone) {
        return MOMENT.format(LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), zone));
    }
}
