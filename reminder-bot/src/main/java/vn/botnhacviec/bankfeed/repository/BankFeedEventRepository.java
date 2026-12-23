package vn.botnhacviec.bankfeed.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;

import java.util.List;

public interface BankFeedEventRepository extends JpaRepository<BankFeedEvent, Long> {

    boolean existsByConnectionIdAndProviderEventId(Long connectionId, String providerEventId);

    List<BankFeedEvent> findByConnectionIdInOrderByIdDesc(List<Long> connectionIds);

    List<BankFeedEvent> findByStateAndNotifiedFalse(FeedEventState state);
}
