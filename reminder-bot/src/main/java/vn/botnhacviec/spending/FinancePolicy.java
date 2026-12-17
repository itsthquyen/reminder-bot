package vn.botnhacviec.spending;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.botnhacviec.web.ApiException;

import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
class FinancePolicy {
    static final String PAUSED="Sổ tài chính đang ở chế độ chỉ đọc. Chưa ghi thay đổi.";
    private final boolean readOnly;
    private final Set<Long> writers;
    private final MeterRegistry metrics;

    FinancePolicy(@Value("${APP_FINANCE_READ_ONLY:false}") boolean readOnly,
                  @Value("${APP_FINANCE_WRITERS:}") String allowed, MeterRegistry metrics) {
        this.readOnly=readOnly;
        writers=Stream.of(allowed.split(",")).map(String::strip).filter(s->!s.isBlank())
                .map(Long::valueOf).collect(Collectors.toUnmodifiableSet());
        this.metrics=metrics;
    }

    boolean writable(long uid) { return !readOnly && (writers.isEmpty() || writers.contains(uid)); }

    void check(long uid) {
        if(!writable(uid)) throw ApiException.forbidden(PAUSED);
    }

    void measure(String outcome,long started) {
        metrics.timer("bot.finance.decision","outcome",outcome).record(System.nanoTime()-started,TimeUnit.NANOSECONDS);
    }
}
