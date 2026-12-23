package vn.botnhacviec.pomodoro.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.pomodoro.service.PomodoroService;

/** Báo hết giờ tập trung, hết giờ nghỉ. */
@Component
public class PomodoroJob implements FeatureJob {

    private final PomodoroService pomodoro;

    public PomodoroJob(PomodoroService pomodoro) {
        this.pomodoro = pomodoro;
    }

    @Override
    public void runDue() {
        pomodoro.sendDue();
    }
}
