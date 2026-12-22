package vn.botnhacviec.shopping.dto;

/** Một món trong danh sách. checkedBy khác null là đã mua. */
public record ShoppingItem(long id, long listId, String title, String quantity, String note, Long addedBy, Long assignedTo, Long checkedBy) {

    public boolean open() {
        return checkedBy == null;
    }
}
