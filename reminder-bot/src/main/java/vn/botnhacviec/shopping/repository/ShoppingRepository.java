package vn.botnhacviec.shopping.repository;

import vn.botnhacviec.shopping.constants.ShoppingStatus;
import vn.botnhacviec.shopping.dto.ShoppingList;

import java.util.List;
import java.util.Optional;

/** Bảng shopping_list và shopping_item. Tên món được mã hóa khi lưu. */
public interface ShoppingRepository {

    /** Danh sách mới nhất ở trạng thái này. workspaceId null là danh sách riêng. */
    Optional<ShoppingList> findLatest(long userId, Long workspaceId, ShoppingStatus status);

    Optional<ShoppingList> findById(long listId);

    /** Món nằm trong danh sách nào, để kiểm quyền khi bấm nút. */
    Optional<ShoppingList> findByItem(long itemId);

    long insertList(long userId, Long workspaceId, String title, ShoppingStatus status);

    void insertItems(long listId, List<String> titles, long addedBy);

    void updateStatus(long listId, ShoppingStatus status);

    void updateChecked(List<Long> itemIds, Long checkedBy);

    void updateAssigned(List<Long> itemIds, Long userId);

    void updateTitle(long itemId, String title);

    void updateQuantity(long itemId, String quantity);

    void updateNote(long itemId, String note);

    void deleteItems(List<Long> itemIds);
}
