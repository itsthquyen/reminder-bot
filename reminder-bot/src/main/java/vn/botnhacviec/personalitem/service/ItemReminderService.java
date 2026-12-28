package vn.botnhacviec.personalitem.service;

import java.time.LocalDate;

/** Lời nhắc đi kèm hóa đơn, thói quen, việc và sinh nhật. */
public interface ItemReminderService {

    /** Đặt lời nhắc cho mục, null nếu mục không cần nhắc. */
    Long schedule(long uid,String kind,String title,LocalDate due,Integer cycle);

    /** Bỏ lời nhắc cũ của mục. */
    void cancel(long uid,Long id);
}
