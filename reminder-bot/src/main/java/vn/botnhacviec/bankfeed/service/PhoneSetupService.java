package vn.botnhacviec.bankfeed.service;

import vn.botnhacviec.bankfeed.dto.PhoneSetup;

/** Cài một lần để điện thoại tự chuyển tin ngân hàng tới bot. Dùng chung cho khung chat và trang web. */
public interface PhoneSetupService {

    PhoneSetup status(long userId);

    /** Tạo địa chỉ riêng. Địa chỉ chỉ trả về một lần này, sau đó bot chỉ còn giữ mã băm. */
    String newAddress(long userId);

    /** Gửi tệp macro cho Android đã điền sẵn địa chỉ này vào khung chat. False khi địa chỉ không phải của người này, hoặc không gửi được tệp. */
    boolean sendMacro(long userId, String address);

    void turnAuto(long userId, boolean on);
}
