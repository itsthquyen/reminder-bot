package vn.botnhacviec.medicine.service;

import vn.botnhacviec.medicine.constants.DoseStatus;
import vn.botnhacviec.medicine.domain.DoseLog;
import vn.botnhacviec.medicine.domain.Medicine;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Thuốc đang uống, số lượng còn và các liều đã nhắc. Không đưa ra lời khuyên y tế. */
public interface MedicineService {

    /** Rỗng khi đã quá số loại được theo dõi. */
    Optional<Medicine> add(UserContext context, String name, List<LocalTime> times);

    List<Medicine> active(long userId);

    Optional<Medicine> find(long userId, long id);

    /** Sửa thông tin rồi cập nhật nội dung lịch nhắc. */
    Medicine change(UserContext context, Medicine medicine, Consumer<Medicine> change);

    List<LocalTime> times(Medicine medicine);

    void setTimes(UserContext context, Medicine medicine, List<LocalTime> times);

    /** Cách mấy ngày uống một lần. Chỉ giữ giờ uống đầu tiên. */
    void setEveryDays(UserContext context, Medicine medicine, int days);

    void stop(UserContext context, Medicine medicine);

    // ---- liều uống

    /** Thuốc vừa được nhắc mà chưa trả lời. */
    Optional<Medicine> waiting(long userId);

    /** Ghi kết quả của liều vừa nhắc. false nếu liều gần nhất đã được ghi là uống rồi. */
    boolean record(UserContext context, Medicine medicine, DoseStatus status);

    boolean undoTaken(UserContext context, Medicine medicine);

    /** Báo quên một cữ trong ngày hôm nay. */
    void missed(UserContext context, Medicine medicine, LocalTime time);

    List<DoseLog> doses(UserContext context, LocalDate from, LocalDate until);

    void clearDoses(long userId);

    /** Số ngày còn đủ thuốc, rỗng nếu không biết còn bao nhiêu. */
    Optional<Integer> daysLeft(Medicine medicine);

    /** Dừng các loại đã hết đợt uống. Trả về số loại vừa dừng. */
    int finishDue();
}
