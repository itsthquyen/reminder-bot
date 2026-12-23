package vn.botnhacviec.vehicle.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.vehicle.domain.Vehicle;

import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByUserIdOrderById(Long userId);
}
