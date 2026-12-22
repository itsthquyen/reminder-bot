package vn.botnhacviec.shopping.dto;

import java.util.List;

/** Danh sách đi chợ. workspaceId khác null là danh sách chung của nhóm. */
public record ShoppingList(long id, long userId, Long workspaceId, String title, List<ShoppingItem> items) {

    public List<ShoppingItem> openItems() {
        return items.stream().filter(ShoppingItem::open).toList();
    }
}
