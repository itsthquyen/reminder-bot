package vn.botnhacviec.briefing.service;

/**
 * Gửi tóm tắt việc trong ngày vào giờ người dùng chọn (mặc định 07:00). Chạy mỗi phút.
 * Khi bật bản tin cá nhân, thay tóm tắt cũ bằng hai khung giờ sáng và tối.
 */
public interface BriefingService {

    int run();
}
