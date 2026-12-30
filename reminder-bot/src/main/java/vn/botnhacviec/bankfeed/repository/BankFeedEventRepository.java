package vn.botnhacviec.bankfeed.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;

import java.util.List;

public interface BankFeedEventRepository extends JpaRepository<BankFeedEvent, Long> {

    boolean existsByConnectionIdAndProviderEventId(Long connectionId, String providerEventId);

    List<BankFeedEvent> findByConnectionIdInOrderByIdDesc(List<Long> connectionIds);

    /** Các giao dịch vừa tới của những nơi nối này, mới nhất trước. */
    List<BankFeedEvent> findByConnectionIdInAndReceivedAtGreaterThanEqualOrderByIdDesc(List<Long> connectionIds, Long since);

    List<BankFeedEvent> findByConnectionIdInAndStateAndNotifiedFalse(List<Long> connectionIds, FeedEventState state);

    List<BankFeedEvent> findByStateAndNotifiedFalse(FeedEventState state);
}
