package vn.botnhacviec.rent.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.rent.domain.RentRoom;

import java.util.List;

public interface RentRoomRepository extends JpaRepository<RentRoom, Long> {

    List<RentRoom> findByUserIdOrderByUsedAtDescIdDesc(Long userId);

    List<RentRoom> findByDueDayIsNotNull();
}
