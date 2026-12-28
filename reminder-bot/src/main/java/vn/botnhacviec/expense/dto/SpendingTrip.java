package vn.botnhacviec.expense.dto;

public record SpendingTrip(long id, String title, boolean active) {

    /** Tên kèm mã, để người dùng gọi đúng chuyến. */
    public String display() {
        return title + " (#" + id + ")";
    }
}
