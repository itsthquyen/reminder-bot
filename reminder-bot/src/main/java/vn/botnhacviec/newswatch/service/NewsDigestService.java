package vn.botnhacviec.newswatch.service;

import vn.botnhacviec.briefing.service.MorningPart.Held;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Bản gom tin nóng: gửi theo giờ, đi chung với tin buổi sáng, và xem khi được hỏi. */
public interface NewsDigestService {

    enum Outcome { NOTHING, SENT, FAILED }

    /** Gửi bản gom tới lượt cho người này. mine là các chủ đề đang bật, recent là các chuyện 24 giờ qua. */
    Outcome send(AppUser user, List<Reader> mine, List<Story> recent, Instant now);

    /** Bản gom sáng để đi chung với tin buổi sáng, đã giữ chỗ. Rỗng khi không theo dõi tin, đã gửi rồi, hoặc chưa có tin. */
    Optional<Held> holdMorning(AppUser user, Instant now);

    /** Các tin 24 giờ qua của các chủ đề này, đáng chú ý trước. Rỗng khi chưa có tin nào. */
    Optional<OutgoingMessage> today(long userId, Set<NewsTopic> topics);

    /** Các tin tiếp theo mà người này chưa nhận trong 24 giờ qua. Rỗng khi đã hết. */
    Optional<OutgoingMessage> more(long userId, Set<NewsTopic> topics);
}
