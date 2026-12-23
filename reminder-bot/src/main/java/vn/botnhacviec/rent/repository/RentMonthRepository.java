package vn.botnhacviec.rent.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.rent.domain.RentMonth;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentMonthRepository extends JpaRepository<RentMonth, Long> {

    Optional<RentMonth> findByRoomIdAndMonth(Long roomId, LocalDate month);

    List<RentMonth> findByRoomIdOrderByMonth(Long roomId);
}
