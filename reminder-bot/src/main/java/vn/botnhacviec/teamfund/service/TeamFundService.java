package vn.botnhacviec.teamfund.service;

import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;
import vn.botnhacviec.teamfund.domain.TeamFund;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;
import vn.botnhacviec.teamfund.domain.TeamFundLog;
import vn.botnhacviec.teamfund.domain.TeamFundMember;
import vn.botnhacviec.teamfund.dto.FundBoard;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Quỹ nhóm: người đóng, khoản chi, lịch sử sửa. */
public interface TeamFundService {

    FundBoard create(long groupId, long userId, String name, long amount, LocalDate due, LocalDate today);

    /** Quỹ đang mở, mới lập nhất. */
    Optional<FundBoard> open(long groupId);

    FundBoard board(TeamFund fund);

    void change(TeamFund fund, Consumer<TeamFund> change);

    /** Tìm người theo tên, chưa có thì thêm vào quỹ. */
    TeamFundMember member(TeamFund fund, String name);

    TeamFundMember member(TeamFund fund, long userId, String name);

    void changeMember(TeamFundMember member, Consumer<TeamFundMember> change);

    TeamFundEntry add(TeamFund fund, FundEntryKind kind, FundEntryStatus status, Long memberId, long amount, String label, LocalDate day, long by);

    void changeEntry(TeamFundEntry entry, Consumer<TeamFundEntry> change);

    void log(TeamFund fund, String text);

    List<TeamFundLog> history(TeamFund fund);

    /** Nhắc trước hạn, mở kỳ thu mới đầu tháng. */
    int runDue();
}
