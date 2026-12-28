package vn.botnhacviec.teamfund.utils;

import vn.botnhacviec.teamfund.constants.FundConstants;
import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundMessages;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;
import vn.botnhacviec.teamfund.domain.TeamFundMember;
import vn.botnhacviec.teamfund.dto.FundBoard;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

public final class FundView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private FundView() {
    }

    public static String day(LocalDate day) {
        return DAY.format(day);
    }

    public static String due(FundBoard board) {
        return board.fund().getDueOn() == null ? "" : FundMessages.DUE.formatted(day(board.fund().getDueOn()));
    }

    public static String names(List<TeamFundMember> members) {
        return members.stream().map(TeamFundMember::getName).collect(Collectors.joining(", "));
    }

    public static String waiting(FundBoard board) {
        var unpaid = board.unpaid();
        return unpaid.isEmpty() ? FundMessages.EVERYONE : FundMessages.WAITING.formatted(names(unpaid));
    }

    public static String unpaid(FundBoard board) {
        var unpaid = board.unpaid();
        return unpaid.isEmpty() ? FundMessages.UNPAID_NONE : FundMessages.UNPAID.formatted(names(unpaid));
    }

    private static String line(FundBoard board, TeamFundEntry entry) {
        String who = entry.getKind() == FundEntryKind.ADVANCE && board.member(entry.getMemberId()) != null
                ? " (" + board.member(entry.getMemberId()).getName() + ")" : "";
        return FundMessages.LINE.formatted(day(entry.getDay()), label(entry) + who, money(entry.getAmount()));
    }

    public static String label(TeamFundEntry entry) {
        return entry.getLabel() == null ? FundMessages.NO_LABEL : entry.getLabel();
    }

    public static String expenses(FundBoard board) {
        var expenses = board.expenses();
        return expenses.isEmpty() ? FundMessages.EXPENSES_NONE : FundMessages.EXPENSES.formatted(money(board.spent()), lines(board));
    }

    private static String lines(FundBoard board) {
        return board.expenses().stream().limit(FundConstants.MAX_EXPENSES_SHOWN).map(e -> line(board, e)).collect(Collectors.joining());
    }

    public static String export(FundBoard board) {
        String payers = board.payers().stream().map(m -> FundMessages.PERSON_LINE.formatted(m.getName(), money(board.paid(m)))).collect(Collectors.joining());
        String rest = (board.expenses().isEmpty() ? "" : FundMessages.EXPORT_EXPENSES.formatted(lines(board)))
                + (board.unpaid().isEmpty() ? "" : FundMessages.EXPORT_WAITING.formatted(names(board.unpaid())));
        return FundMessages.EXPORT.formatted(board.fund().getName(), money(board.collected()), money(board.spent()), money(board.balance()), payers, rest);
    }
}
