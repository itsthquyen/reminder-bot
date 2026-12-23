package vn.botnhacviec.teampoll.dto;

import vn.botnhacviec.teampoll.domain.TeamPoll;
import vn.botnhacviec.teampoll.domain.TeamPollOption;

import java.util.List;
import java.util.Map;

/**
 * Bình chọn kèm phiếu.
 *
 * @param voters   người đã chọn theo từng lựa chọn, xếp theo thứ tự chọn
 * @param voted    mã mọi người đã bỏ phiếu, tính cả phiếu trắng
 */
public record PollBoard(TeamPoll poll, List<TeamPollOption> options, Map<Long, List<String>> voters, List<Long> voted) {

    public int votes(TeamPollOption option) {
        return voters.getOrDefault(option.getId(), List.of()).size();
    }

    public int total() {
        return options.stream().mapToInt(this::votes).sum();
    }

    /** Những lựa chọn nhiều phiếu nhất; rỗng khi chưa ai chọn. */
    public List<TeamPollOption> leaders() {
        int best = options.stream().mapToInt(this::votes).max().orElse(0);
        return best == 0 ? List.of() : options.stream().filter(o -> votes(o) == best).toList();
    }
}
