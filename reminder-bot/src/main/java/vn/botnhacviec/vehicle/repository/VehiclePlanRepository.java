package vn.botnhacviec.vehicle.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.vehicle.domain.VehiclePlan;

import java.util.List;
import java.util.Optional;

public interface VehiclePlanRepository extends JpaRepository<VehiclePlan, Long> {

    List<VehiclePlan> findByVehicleIdOrderById(Long vehicleId);

    Optional<VehiclePlan> findFirstByVehicleIdAndKind(Long vehicleId, String kind);
}
