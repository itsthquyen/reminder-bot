package vn.botnhacviec.bankfeed.dto;

/** Địa chỉ nhận tin và khóa ký, chỉ có đúng lúc vừa tạo. */
public record NewConnection(String url, String secret) {
}
