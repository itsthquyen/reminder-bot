package vn.botnhacviec.rent.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.rent.domain.RentPerson;

import java.util.List;

public interface RentPersonRepository extends JpaRepository<RentPerson, Long> {

    List<RentPerson> findByRoomIdOrderById(Long roomId);
}
