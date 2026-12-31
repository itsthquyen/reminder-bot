package vn.botnhacviec.bankfeed.dto;

/**
 * Việc cài chuyển tin ngân hàng từ điện thoại đang tới đâu.
 *
 * @param available chủ bot có cho dùng đường này không
 * @param made      đã tạo địa chỉ nhận tin
 * @param lastAt    giây từ 1970 lúc nhận tin gần nhất, null là chưa nhận tin nào
 * @param unread    hôm nay có tin tới mà không đọc ra số tiền
 * @param auto      đang tự ghi, không hỏi từng khoản
 * @param now       giờ máy chủ, để trang web tính “mấy phút trước”
 */
public record PhoneSetup(boolean available, boolean made, Long lastAt, boolean unread, boolean auto, long now) {
}
