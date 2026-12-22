package vn.botnhacviec.shopping.service;

import vn.botnhacviec.shopping.dto.ShoppingList;

import java.util.List;
import java.util.Optional;

/** Danh sách đi chợ riêng và danh sách chung của nhóm. workspaceId null là danh sách riêng. */
public interface ShoppingListService {

    Optional<ShoppingList> current(long userId, Long workspaceId);

    /** Thêm món vào danh sách đang dùng, tự lập danh sách nếu chưa có. Món đã có và chưa mua thì không thêm lần nữa. */
    ShoppingList add(long userId, Long workspaceId, List<String> titles);

    /** Lập danh sách mới, danh sách cũ được cất đi. */
    ShoppingList create(long userId, Long workspaceId, String title);

    ShoppingList check(ShoppingList list, List<Long> itemIds, Long checkedBy);

    ShoppingList assign(ShoppingList list, List<Long> itemIds, Long personId);

    ShoppingList remove(ShoppingList list, List<Long> itemIds);

    ShoppingList replace(ShoppingList list, long itemId, String title);

    ShoppingList setQuantity(ShoppingList list, long itemId, String quantity);

    ShoppingList setNote(ShoppingList list, long itemId, String note);

    void close(ShoppingList list);

    void saveTemplate(ShoppingList list);

    /** Dùng lại danh sách mẫu, hoặc danh sách gần nhất đã xong khi chưa lưu mẫu. */
    Optional<ShoppingList> reuse(long userId, Long workspaceId);

    /** Danh sách chứa món này, chỉ khi người dùng được quyền xem. */
    Optional<ShoppingList> owning(long userId, long itemId);
}
