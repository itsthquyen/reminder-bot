package vn.botnhacviec.briefing.service;

import vn.botnhacviec.user.domain.AppUser;

/** Thời tiết, tin nóng chung, giá vàng, chứng khoán: ai bật tóm tắt sáng cũng có, kể cả hôm không có việc. */
public interface MorningInfoService {

    /** news là có kèm mục tin nóng chung không. Nguồn nào lỗi thì bỏ phần đó; rỗng khi không lấy được gì. */
    String text(AppUser user, boolean news);
}
