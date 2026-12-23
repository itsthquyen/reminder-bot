package vn.botnhacviec.medicine.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.medicine.service.MedicineService;

/** Dừng nhắc các loại thuốc đã hết đợt uống. */
@Component
public class MedicineJob implements FeatureJob {

    private final MedicineService medicines;

    public MedicineJob(MedicineService medicines) {
        this.medicines = medicines;
    }

    @Override
    public void runDue() {
        medicines.finishDue();
    }
}
