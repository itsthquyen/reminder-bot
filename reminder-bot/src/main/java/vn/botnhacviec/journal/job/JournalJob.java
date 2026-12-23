package vn.botnhacviec.journal.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.journal.service.JournalService;

/** Hỏi nhật ký mỗi tối. */
@Component
public class JournalJob implements FeatureJob {

    private final JournalService journal;

    public JournalJob(JournalService journal) {
        this.journal = journal;
    }

    @Override
    public void runDue() {
        journal.askDue();
    }
}
