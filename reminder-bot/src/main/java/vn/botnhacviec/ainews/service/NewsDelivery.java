package vn.botnhacviec.ainews.service;

import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.channel.OutgoingMessage;

import java.time.ZoneId;

/** Gửi tin tới người đọc: báo ngay và bản gom. */
public interface NewsDelivery {

    /** Trả về số tin nhắn đã gửi. */
    int deliver();

    /** Tin báo ngay của một chuyện, kèm nút. */
    OutgoingMessage one(Story story, ZoneId zone);

    /** Các tin 24 giờ qua, đáng chú ý trước. Rỗng thì trả null. */
    String today();
}
