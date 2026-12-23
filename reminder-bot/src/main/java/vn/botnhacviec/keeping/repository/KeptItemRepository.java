package vn.botnhacviec.keeping.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.keeping.domain.KeptItem;

import java.util.List;

public interface KeptItemRepository extends JpaRepository<KeptItem, Long> {

    List<KeptItem> findByUserIdOrderByUpdatedAtDescIdDesc(Long userId);
}
