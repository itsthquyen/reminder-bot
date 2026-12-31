package vn.botnhacviec.newswatch.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;

import java.time.ZoneId;

/** Gửi tin tới người đọc: báo ngay từng tin lớn, và gọi phần bản gom khi tới giờ. */
public interface NewsDelivery {

    /** Trả về số tin nhắn đã gửi. */
    int deliver();

    /** Tin báo ngay của một chuyện, kèm nút. lead là bài được chọn làm đại diện. */
    OutgoingMessage one(Story story, StoryArticle lead, ZoneId zone);
}
