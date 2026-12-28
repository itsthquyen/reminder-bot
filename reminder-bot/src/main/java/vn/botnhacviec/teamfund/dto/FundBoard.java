package vn.botnhacviec.teamfund.dto;

import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;
import vn.botnhacviec.teamfund.domain.TeamFund;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;
import vn.botnhacviec.teamfund.domain.TeamFundMember;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Quỹ kèm người và các khoản. Số dư luôn cộng lại từ từng khoản, không lưu riêng nên không lệch được. */
public record FundBoard(TeamFund fund, List<TeamFundMember> members, List<TeamFundEntry> entries) {

    private long sum(Predicate<TeamFundEntry> which) {
        return entries.stream().filter(e -> e.getStatus() == FundEntryStatus.DONE).filter(which).mapToLong(TeamFundEntry::getAmount).sum();
    }

    public long balance() {
        return entries.stream().filter(e -> e.getStatus() == FundEntryStatus.DONE).mapToLong(e -> e.getKind().sign() * e.getAmount()).sum();
    }

    public long collected() {
        return sum(e -> e.getKind() == FundEntryKind.PAYMENT || e.getKind() == FundEntryKind.OPENING);
    }

    public long spent() {
        return sum(e -> e.getKind() == FundEntryKind.EXPENSE);
    }

    /** Đã đóng trong kỳ này, trừ phần được trả lại. */
    public long paid(TeamFundMember member) {
        Predicate<TeamFundEntry> mine = e -> Objects.equals(e.getMemberId(), member.getId()) && !e.getDay().isBefore(fund.getPeriodFrom());
        return sum(mine.and(e -> e.getKind() == FundEntryKind.PAYMENT)) - sum(mine.and(e -> e.getKind() == FundEntryKind.REFUND));
    }

    public long due(TeamFundMember member) {
        return member.isExempt() ? 0 : member.getOwnAmount() != null ? member.getOwnAmount() : fund.getAmount();
    }

    public long missing(TeamFundMember member) {
        return Math.max(0, due(member) - paid(member));
    }

    public List<TeamFundMember> unpaid() {
        return members.stream().filter(m -> missing(m) > 0).toList();
    }

    public List<TeamFundMember> payers() {
        return members.stream().filter(m -> paid(m) > 0).toList();
    }

    public TeamFundMember member(Long id) {
        return members.stream().filter(m -> m.getId().equals(id)).findFirst().orElse(null);
    }

    /** Khoản chi, kể cả khoản đang có người ứng. */
    public List<TeamFundEntry> expenses() {
        return entries.stream().filter(e -> e.getStatus() == FundEntryStatus.DONE
                && (e.getKind() == FundEntryKind.EXPENSE || e.getKind() == FundEntryKind.ADVANCE)).toList();
    }

    public List<TeamFundEntry> claims() {
        return entries.stream().filter(e -> e.getStatus() == FundEntryStatus.CLAIMED).toList();
    }
}
