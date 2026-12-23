package vn.botnhacviec.sharedlist.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.sharedlist.domain.SharedItem;

import java.util.List;

public interface SharedItemRepository extends JpaRepository<SharedItem, Long> {

    List<SharedItem> findByListIdOrderById(Long listId);
}
