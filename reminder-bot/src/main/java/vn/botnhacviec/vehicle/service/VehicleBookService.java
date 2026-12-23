package vn.botnhacviec.vehicle.service;

import vn.botnhacviec.vehicle.domain.ServiceLog;
import vn.botnhacviec.vehicle.domain.Vehicle;
import vn.botnhacviec.vehicle.domain.VehiclePlan;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Sổ xe: số km, lịch bảo dưỡng, giấy tờ. */
public interface VehicleBookService {

    List<Vehicle> all(long userId);

    Optional<Vehicle> find(long userId, long id);

    /** Xe có tên này, chưa có thì thêm. Rỗng khi sổ xe đã đầy. */
    Optional<Vehicle> open(long userId, String name);

    Vehicle change(Vehicle vehicle, Consumer<Vehicle> change);

    void remove(Vehicle vehicle);

    /** Ghi một lần bảo dưỡng và tính lại mốc lần sau. km null là không biết. */
    void done(Vehicle vehicle, String kind, LocalDate day, Integer km);

    Optional<VehiclePlan> plan(Vehicle vehicle, String kind);

    List<VehiclePlan> plans(Vehicle vehicle);

    VehiclePlan changePlan(Vehicle vehicle, String kind, boolean papers, Consumer<VehiclePlan> change);

    /** Sửa lần ghi gần nhất: chi phí, nơi làm, số km. */
    void changeLastLog(Vehicle vehicle, Consumer<ServiceLog> change);

    List<ServiceLog> logs(Vehicle vehicle);

    /** Nhắc việc sắp tới hạn và hỏi số km. Trả về số tin đã gửi. */
    int sendDue();
}
