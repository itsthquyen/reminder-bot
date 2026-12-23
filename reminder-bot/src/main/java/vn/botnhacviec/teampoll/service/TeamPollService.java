package vn.botnhacviec.teampoll.service;

import vn.botnhacviec.teampoll.domain.TeamPoll;
import vn.botnhacviec.teampoll.dto.PollBoard;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Bình chọn của nhóm. Mỗi nhóm chỉ mở một cuộc một lúc. */
public interface TeamPollService {

    PollBoard create(long groupId, long userId, String question, List<String> options);

    Optional<PollBoard> open(long groupId);

    /** Cuộc gần nhất, kể cả đã chốt. */
    Optional<PollBoard> latest(long groupId);

    /** Cuộc đã chốt gần nhất trước cuộc này. */
    Optional<PollBoard> before(long groupId, long pollId);

    PollBoard board(TeamPoll poll);

    void change(TeamPoll poll, Consumer<TeamPoll> change);

    void addOption(TeamPoll poll, String title);

    void removeOption(TeamPoll poll, long optionId);

    /** Chọn một mục. Chọn một thì phiếu cũ bị thay; chọn nhiều thì chọn lại là bỏ. */
    void vote(TeamPoll poll, long optionId, long userId);

    void abstain(TeamPoll poll, long userId);

    void clearVotes(TeamPoll poll);

    /** Đóng các cuộc tới giờ và báo kết quả vào nhóm. */
    int closeDue();
}
