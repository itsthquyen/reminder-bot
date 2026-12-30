package vn.botnhacviec.watch.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.watch.constants.WatchConstants;
import vn.botnhacviec.watch.service.SchedulerPulse;

import java.time.Instant;

@Service
public class SchedulerPulseImpl implements SchedulerPulse {

    private final TimeProvider time;
    private final boolean enabled;
    private volatile Instant last;

    public SchedulerPulseImpl(TimeProvider time, @Value("${app.scheduler.enabled:true}") boolean enabled) {
        this.time = time;
        this.enabled = enabled;
        this.last = time.now();
    }

    @Override
    public void beat() {
        last = time.now();
    }

    @Override
    public boolean alive() {
        return !enabled || last.isAfter(time.now().minus(WatchConstants.MAX_SILENCE));
    }
}
