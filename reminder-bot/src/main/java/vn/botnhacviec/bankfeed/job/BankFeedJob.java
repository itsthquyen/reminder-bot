package vn.botnhacviec.bankfeed.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.bankfeed.service.BankIntakeService;
import vn.botnhacviec.feature.service.FeatureJob;

/** Hỏi về các giao dịch đang chờ: sáng ra báo gộp của ban đêm, và tiền vào chưa rõ khi đang tự ghi. */
@Component
public class BankFeedJob implements FeatureJob {

    private final BankIntakeService intake;

    public BankFeedJob(BankIntakeService intake) {
        this.intake = intake;
    }

    @Override
    public void runDue() {
        intake.tellWaiting();
    }
}
