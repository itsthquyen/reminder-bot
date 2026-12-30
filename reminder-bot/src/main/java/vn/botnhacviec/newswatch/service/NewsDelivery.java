package vn.botnhacviec.newswatch.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;

import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

/** Gửi tin tới người đọc: báo ngay và bản gom. */
public interface NewsDelivery {

    /** Trả về số tin nhắn đã gửi. */
    int deliver();

    /** Tin báo ngay của một chuyện, kèm nút. lead là bài được chọn làm đại diện. */
    OutgoingMessage one(Story story, StoryArticle lead, ZoneId zone);

    /** Các tin 24 giờ qua của các chủ đề này, đáng chú ý trước. Rỗng khi chưa có tin nào. */
    Optional<OutgoingMessage> today(long userId, Set<NewsTopic> topics);

    /** Các tin tiếp theo mà người này chưa nhận trong 24 giờ qua. Rỗng khi đã hết. */
    Optional<OutgoingMessage> more(long userId, Set<NewsTopic> topics);
}
