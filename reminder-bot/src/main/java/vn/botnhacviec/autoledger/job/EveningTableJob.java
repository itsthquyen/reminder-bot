package vn.botnhacviec.autoledger.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.autoledger.service.EveningTableService;
import vn.botnhacviec.feature.service.FeatureJob;

/** 21:00 gửi bảng các khoản đã tự ghi trong ngày. */
@Component
public class EveningTableJob implements FeatureJob {

    private final EveningTableService tables;

    public EveningTableJob(EveningTableService tables) {
        this.tables = tables;
    }

    @Override
    public void runDue() {
        tables.sendDue();
    }
}
