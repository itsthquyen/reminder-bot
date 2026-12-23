package vn.botnhacviec.vehicle.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.vehicle.domain.ServiceLog;

import java.util.List;
import java.util.Optional;

public interface ServiceLogRepository extends JpaRepository<ServiceLog, Long> {

    List<ServiceLog> findByVehicleIdOrderByDoneOnDescIdDesc(Long vehicleId);

    Optional<ServiceLog> findFirstByVehicleIdOrderByIdDesc(Long vehicleId);
}
