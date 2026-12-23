package vn.botnhacviec.expense.service.impl;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.expense.constants.FinancePolicyConstants;
import vn.botnhacviec.expense.service.FinancePolicyService;

import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class FinancePolicyServiceImpl implements FinancePolicyService {
    private final boolean readOnly;
    private final Set<Long> writers;
    private final MeterRegistry metrics;

    public FinancePolicyServiceImpl(@Value("${APP_FINANCE_READ_ONLY:false}") boolean readOnly,
                  @Value("${APP_FINANCE_WRITERS:}") String allowed, MeterRegistry metrics) {
        this.readOnly=readOnly;
        writers=Stream.of(allowed.split(",")).map(String::strip).filter(s->!s.isBlank())
                .map(Long::valueOf).collect(Collectors.toUnmodifiableSet());
        this.metrics=metrics;
    }

    @Override
    public boolean writable(long uid) { return !readOnly && (writers.isEmpty() || writers.contains(uid)); }

    @Override
    public void check(long uid) {
        if(!writable(uid)) throw ApiException.forbidden(FinancePolicyConstants.PAUSED);
    }

    @Override
    public void measure(String outcome,long started) {
        metrics.timer("bot.finance.decision","outcome",outcome).record(System.nanoTime()-started,TimeUnit.NANOSECONDS);
    }
}
