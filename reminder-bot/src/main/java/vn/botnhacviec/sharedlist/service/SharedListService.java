package vn.botnhacviec.sharedlist.service;

import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.domain.SharedList;
import vn.botnhacviec.sharedlist.dto.SharedBoard;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Danh sách mua đồ của nhóm chat hoặc của ví chung. Người gọi phải kiểm người nói thuộc nhóm hay ví đó. */
public interface SharedListService {

    Optional<SharedBoard> ofGroup(long workspaceId);

    Optional<SharedBoard> ofHousehold(long householdId);

    SharedBoard createForGroup(long workspaceId, String name, List<String> items, String by);

    SharedBoard createForHousehold(long householdId, String name, List<String> items, String by);

    SharedBoard board(SharedList list);

    /** Rỗng nếu món đã có trong danh sách và chưa mua. */
    Optional<SharedItem> add(SharedBoard board, String title, String by);

    void change(SharedItem item, Consumer<SharedItem> change);

    void changeList(SharedList list, Consumer<SharedList> change);

    void watch(long householdId, long userId, boolean on);

    List<Long> watchers(long householdId);
}
