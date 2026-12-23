package vn.botnhacviec.timetable.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.timetable.service.TimetableService;

/** Nhắc trước giờ học, giờ làm. */
@Component
public class TimetableJob implements FeatureJob {

    private final TimetableService timetable;

    public TimetableJob(TimetableService timetable) {
        this.timetable = timetable;
    }

    @Override
    public void runDue() {
        timetable.sendDue();
    }
}
