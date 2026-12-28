package vn.botnhacviec.teamfund.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teamfund.constants.FundCodes;
import vn.botnhacviec.teamfund.constants.FundConstants;
import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;
import vn.botnhacviec.teamfund.constants.FundMessages;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;
import vn.botnhacviec.teamfund.domain.TeamFundMember;
import vn.botnhacviec.teamfund.dto.FundBoard;
import vn.botnhacviec.teamfund.service.FundMoneyDialogue;
import vn.botnhacviec.teamfund.service.TeamFundService;
import vn.botnhacviec.teamfund.utils.FundNames;
import vn.botnhacviec.teamfund.utils.FundView;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.teamfund.constants.FundPatterns.*;

@Service
public class FundMoneyDialogueImpl implements FundMoneyDialogue {

    private final TeamFundService funds;
    private final GroupMemberService members;
    private final TeamService team;
    private final GroupContextService contexts;

    public FundMoneyDialogueImpl(TeamFundService funds, GroupMemberService members, TeamService team, GroupContextService contexts) {
        this.funds = funds;
        this.members = members;
        this.team = team;
        this.contexts = contexts;
    }

    private void open(GroupMessage message, String step, String value) {
        contexts.open(message.groupId(), FeatureKind.TEAM_FUND, step, value);
    }

    private boolean treasurer(GroupMessage message, FundBoard board) {
        return board.fund().getTreasurerId() == message.userId();
    }

    private FeatureResult onlyTreasurer(FundBoard board) {
        return FeatureResult.ask(FundMessages.TREASURER_ONLY.formatted(team.nameOf(board.fund().getTreasurerId())));
    }

    private FundBoard again(FundBoard board) {
        return funds.board(board.fund());
    }

    @Override
    public Optional<FeatureResult> answer(GroupMessage message, FundBoard board, FeatureContext talk) {
        if (talk.at(FundConstants.EXPENSE_DELETE_STEP)) {
            var answer = confirmDelete(message, board, talk);
            if (answer.isPresent()) return answer;
        }
        return claims(message, board).or(() -> payments(message, board, talk)).or(() -> expenses(message, board, talk)).or(() -> refunds(message, board));
    }

    // ------------------------------------------------------------------ người đóng tự báo

    private Optional<FeatureResult> claims(GroupMessage message, FundBoard board) {
        String said = message.folded();
        boolean named = NAMED_MINH.matcher(message.text()).matches();
        Matcher both = CLAIM_FOR.matcher(said);
        if (!named && both.matches() && FundNames.person(message.original(both, 1))) {
            String other = message.original(both, 1);
            claim(message, board, funds.member(board.fund(), message.userId(), message.name()));
            claim(message, board, funds.member(board.fund(), other));
            return Optional.of(claimed(message, board, message.name() + "," + other));
        }
        if (!named && CLAIM.matcher(said).matches()) {
            var me = funds.member(board.fund(), message.userId(), message.name());
            // Thủ quỹ tự nói đã đóng thì khỏi xác nhận
            if (treasurer(message, board)) return Optional.of(pay(message, board, List.of(me), OptionalLong.empty()));
            claim(message, board, me);
            return Optional.of(claimed(message, board, message.name()));
        }
        boolean received = RECEIVED.matcher(said).matches();
        if (!received && !NOT_RECEIVED.matcher(said).matches() || board.claims().isEmpty() || !treasurer(message, board)) return Optional.empty();
        return Optional.of(received ? accept(message, board) : reject(message, board));
    }

    private void claim(GroupMessage message, FundBoard board, TeamFundMember member) {
        boolean waiting = board.claims().stream().anyMatch(c -> member.getId().equals(c.getMemberId()));
        if (!waiting) funds.add(board.fund(), FundEntryKind.PAYMENT, FundEntryStatus.CLAIMED, member.getId(),
                Math.max(board.missing(member), board.due(member)), null, message.today(), message.userId());
    }

    private FeatureResult claimed(GroupMessage message, FundBoard board, String who) {
        long amount = again(board).claims().stream().mapToLong(TeamFundEntry::getAmount).sum();
        open(message, FundConstants.TALK_STEP, "");
        return FeatureResult.of(FundCodes.FUND_CLAIM).with(ResultFields.PERSON, who)
                .say(FundMessages.CLAIMED.formatted(who.replace(",", ", "), money(amount), team.nameOf(board.fund().getTreasurerId())));
    }

    private FeatureResult accept(GroupMessage message, FundBoard board) {
        var claims = board.claims();
        claims.forEach(c -> funds.changeEntry(c, e -> e.setStatus(FundEntryStatus.DONE)));
        var who = claims.stream().map(c -> board.member(c.getMemberId())).toList();
        long amount = claims.stream().mapToLong(TeamFundEntry::getAmount).sum();
        funds.log(board.fund(), FundMessages.LOG_PAID.formatted(message.name(), FundView.names(who), money(amount)));
        open(message, FundConstants.PAID_STEP, claims.getLast().getId().toString());
        return paid(board, FundView.names(who).replace(", ", ","), amount);
    }

    private FeatureResult reject(GroupMessage message, FundBoard board) {
        var claims = board.claims();
        claims.forEach(c -> funds.changeEntry(c, e -> e.setStatus(FundEntryStatus.VOID)));
        String who = FundView.names(claims.stream().map(c -> board.member(c.getMemberId())).toList());
        open(message, FundConstants.TALK_STEP, "");
        return FeatureResult.of(FundCodes.FUND_CLAIM_REJECT).with(ResultFields.PERSON, who.replace(", ", ","))
                .say(FundMessages.CLAIM_REJECTED.formatted(who, who));
    }

    // ------------------------------------------------------------------ thủ quỹ xác nhận

    private Optional<FeatureResult> payments(GroupMessage message, FundBoard board, FeatureContext talk) {
        String said = message.folded();
        if (ALL_PAID.matcher(said).matches()) return Optional.of(!treasurer(message, board) ? onlyTreasurer(board) : everyone(message, board));
        Matcher some = PAID_AMOUNT.matcher(said);
        if (some.matches() && FundNames.person(message.original(some, 1))) {
            if (!treasurer(message, board)) return Optional.of(onlyTreasurer(board));
            return Optional.of(pay(message, board, List.of(funds.member(board.fund(), message.original(some, 1))),
                    MoneyWordsReader.first(message.original(some, 2))));
        }
        Matcher paid = PAID.matcher(said);
        if (paid.matches()) {
            var names = FundNames.split(message.original(paid, 1));
            if (names.stream().allMatch(FundNames::person)) return Optional.of(!treasurer(message, board) ? onlyTreasurer(board)
                    : pay(message, board, names.stream().map(n -> funds.member(board.fund(), n)).toList(), OptionalLong.empty()));
        }
        Matcher wrong = NOT_THEM.matcher(said);
        if (wrong.matches() && talk.at(FundConstants.PAID_STEP) && FundNames.person(message.original(wrong, 1))
                && treasurer(message, board)) return Optional.of(move(message, board, Long.parseLong(talk.value()),
                message.original(wrong, 1)));
        Matcher left = LEFT_GROUP.matcher(said);
        if (!left.matches() || !FundNames.person(message.original(left, 1))) return Optional.empty();
        String name = message.original(left, 1);
        return Optional.of(FeatureResult.ask(FundMessages.ASK_LEFT.formatted(name, name, name)));
    }

    @Override
    public Optional<FeatureResult> paidLater(GroupMessage message, FundBoard board) {
        Matcher paid = PAID.matcher(message.folded());
        if (!paid.matches()) return Optional.empty();
        var names = FundNames.split(message.original(paid, 1));
        boolean known = names.stream().allMatch(n -> members.find(board.fund().getWorkspaceId(), n).isPresent());
        return known && treasurer(message, board) ? Optional.of(pay(message, board, names.stream().map(n -> funds.member(board.fund(), n))
                .toList(), OptionalLong.empty())) : Optional.empty();
    }

    /** Không nói số tiền thì tính phần còn thiếu của từng người. */
    private FeatureResult pay(GroupMessage message, FundBoard board, List<TeamFundMember> who, OptionalLong amount) {
        long total = 0;
        TeamFundEntry last = null;
        for (var member : who) {
            long value = amount.isPresent() ? amount.getAsLong() : board.missing(member) > 0 ? board.missing(member) : 0;
            board.claims().stream().filter(c -> member.getId().equals(c.getMemberId()))
                    .forEach(c -> funds.changeEntry(c, e -> e.setStatus(FundEntryStatus.VOID)));
            if (value == 0) continue;
            last = funds.add(board.fund(), FundEntryKind.PAYMENT, FundEntryStatus.DONE, member.getId(), value, null, message.today(), message.userId());
            total += value;
        }
        String names = FundView.names(who);
        if (total > 0) funds.log(board.fund(), FundMessages.LOG_PAID.formatted(message.name(), names, money(total)));
        open(message, last == null ? FundConstants.TALK_STEP : FundConstants.PAID_STEP, last == null ? "" : last.getId().toString());
        return paid(board, names.replace(", ", ","), who.size() == 1 || amount.isPresent() ? total : total / who.size())
                .with(ResultFields.AMOUNT, total == 0 ? null : who.isEmpty() ? null : amount.isPresent() ? amount.getAsLong()
                : total / who.size());
    }

    private FeatureResult paid(FundBoard board, String who, long amount) {
        var now = again(board);
        return FeatureResult.of(FundCodes.FUND_PAID).with(ResultFields.PERSON, who).with(ResultFields.AMOUNT, amount == 0 ? null : amount)
                .say(FundMessages.PAID.formatted(who.replace(",", ", "), money(amount), money(now.balance()), FundView.waiting(now)));
    }

    private FeatureResult everyone(GroupMessage message, FundBoard board) {
        long total = 0;
        for (var member : board.unpaid()) {
            funds.add(board.fund(), FundEntryKind.PAYMENT, FundEntryStatus.DONE, member.getId(), board.missing(member), null,
                    message.today(), message.userId());
            total += board.missing(member);
        }
        board.claims().forEach(c -> funds.changeEntry(c, e -> e.setStatus(FundEntryStatus.VOID)));
        funds.log(board.fund(), FundMessages.LOG_PAID.formatted(message.name(), FundView.names(board.unpaid()), money(total)));
        open(message, FundConstants.TALK_STEP, "");
        return FeatureResult.of(FundCodes.FUND_PAID).with(ResultFields.PERSON, "all")
                .say(FundMessages.PAID_ALL.formatted(money(total), money(again(board).balance()))
                + FundMessages.PAID_ALL_NOTE.formatted(board.members().size()));
    }

    /** “Nhầm, Nam”: khoản vừa ghi là của người khác. */
    private FeatureResult move(GroupMessage message, FundBoard board, long entryId, String name) {
        var entry = board.entries().stream().filter(e -> e.getId() == entryId).findFirst().orElseThrow();
        var right = funds.member(board.fund(), name);
        String wrong = board.member(entry.getMemberId()).getName();
        funds.changeEntry(entry, e -> e.setMemberId(right.getId()));
        funds.log(board.fund(), FundMessages.LOG_MOVED.formatted(message.name(), wrong, right.getName()));
        open(message, FundConstants.PAID_STEP, Long.toString(entryId));
        return FeatureResult.of(FundCodes.FUND_PAID).with(ResultFields.PERSON, right.getName()).with(ResultFields.AMOUNT, entry.getAmount())
                .say(FundMessages.MOVED.formatted(right.getName(), wrong, money(again(board).balance())));
    }

    // ------------------------------------------------------------------ chi

    private Optional<FeatureResult> expenses(GroupMessage message, FundBoard board, FeatureContext talk) {
        String said = message.folded();
        Matcher spend = EXPENSE.matcher(said);
        if (spend.matches()) return Optional.of(expense(message, board, MoneyWordsReader.first(message.original(spend, 1)), message.original(spend, 2)));
        Matcher labelFirst = EXPENSE_LABEL_FIRST.matcher(said);
        if (labelFirst.matches()) return Optional.of(expense(message, board, MoneyWordsReader.first(message.original(labelFirst, 2)),
                message.original(labelFirst, 1)));
        Matcher advance = ADVANCE.matcher(said);
        if (advance.matches() && FundNames.person(message.original(advance, 1))) return Optional.of(advance(message, board,
                message.original(advance, 1), MoneyWordsReader.first(message.original(advance, 2)), message.original(advance, 3)));
        if (!talk.at(FundConstants.EXPENSE_STEP)) return Optional.empty();
        var entry = board.entries().stream().filter(e -> Long.toString(e.getId()).equals(talk.value())).findFirst();
        if (entry.isEmpty()) return Optional.empty();
        if (DELETE_EXPENSE.matcher(said).matches()) {
            open(message, FundConstants.EXPENSE_DELETE_STEP, talk.value());
            return Optional.of(FeatureResult.ask(FundMessages.ASK_EXPENSE_DELETE.formatted(FundView.label(entry.get()), money(entry.get().getAmount()))));
        }
        Matcher amount = NEW_AMOUNT.matcher(said);
        var value = amount.matches() ? MoneyWordsReader.first(message.original(amount, 1)) : OptionalLong.empty();
        return value.isEmpty() ? Optional.empty() : Optional.of(!treasurer(message, board) ? onlyTreasurer(board)
                : edit(message, board, entry.get(), value.getAsLong()));
    }

    private FeatureResult expense(GroupMessage message, FundBoard board, OptionalLong amount, String label) {
        if (!treasurer(message, board)) return onlyTreasurer(board);
        if (amount.isEmpty()) return FeatureResult.ask(FundMessages.BALANCE.formatted(board.fund().getName(), money(board.balance())));
        Long limit=board.fund().getApprovalLimit();
        if(limit!=null && amount.getAsLong()>limit) return FeatureResult.ask(FundMessages.APPROVAL);
        String what = label == null || label.isBlank() ? null : label;
        var entry = funds.add(board.fund(), FundEntryKind.EXPENSE, FundEntryStatus.DONE, null, amount.getAsLong(), what, message.today(), message.userId());
        funds.log(board.fund(), FundMessages.LOG_EXPENSE.formatted(message.name(), money(entry.getAmount()), FundView.label(entry)));
        open(message, FundConstants.EXPENSE_STEP, entry.getId().toString());
        long left = again(board).balance();
        return FeatureResult.of(FundCodes.FUND_EXPENSE).with(ResultFields.LABEL, what).with(ResultFields.AMOUNT, entry.getAmount())
                .say(FundMessages.EXPENSE.formatted(money(entry.getAmount()), FundView.label(entry), money(left))
                + (left < 0 ? FundMessages.EXPENSE_NEGATIVE : ""));
    }

    private FeatureResult edit(GroupMessage message, FundBoard board, TeamFundEntry entry, long amount) {
        Long limit=board.fund().getApprovalLimit();
        if(limit!=null && (entry.getAmount()>limit || amount>limit)) return FeatureResult.ask(FundMessages.APPROVAL);
        funds.log(board.fund(), FundMessages.LOG_EXPENSE_EDIT.formatted(message.name(), FundView.label(entry), money(entry.getAmount()), money(amount)));
        funds.changeEntry(entry, e -> e.setAmount(amount));
        open(message, FundConstants.EXPENSE_STEP, entry.getId().toString());
        return FeatureResult.of(FundCodes.FUND_EXPENSE_EDIT).with(ResultFields.AMOUNT, amount)
                .say(FundMessages.EXPENSE_EDITED.formatted(FundView.label(entry), money(amount), money(again(board).balance())));
    }

    private Optional<FeatureResult> confirmDelete(GroupMessage message, FundBoard board, FeatureContext talk) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        if (!treasurer(message, board)) return Optional.of(onlyTreasurer(board));
        open(message, FundConstants.TALK_STEP, "");
        var entry = board.entries().stream().filter(e -> Long.toString(e.getId()).equals(talk.value())).findFirst();
        if (!yes || entry.isEmpty()) return Optional.of(FeatureResult.of(FundCodes.NONE).say(FundMessages.KEPT));
        funds.changeEntry(entry.get(), e -> e.setStatus(FundEntryStatus.VOID));
        funds.log(board.fund(), FundMessages.LOG_EXPENSE_DELETE.formatted(message.name(), FundView.label(entry.get()), money(entry.get().getAmount())));
        return Optional.of(FeatureResult.of(FundCodes.FUND_EXPENSE_DELETE)
                .say(FundMessages.EXPENSE_DELETED.formatted(FundView.label(entry.get()), money(again(board).balance()))));
    }

    // ------------------------------------------------------------------ ứng, trả lại

    private FeatureResult advance(GroupMessage message, FundBoard board, String name, OptionalLong amount, String label) {
        if (!treasurer(message, board)) return onlyTreasurer(board);
        if (amount.isEmpty()) return FeatureResult.ask(FundMessages.NOTHING_TO_REFUND.formatted(name, name));
        var member = funds.member(board.fund(), name);
        var entry = funds.add(board.fund(), FundEntryKind.ADVANCE, FundEntryStatus.DONE, member.getId(), amount.getAsLong(), label == null
                || label.isBlank() ? null : label, message.today(), message.userId());
        funds.log(board.fund(), FundMessages.LOG_ADVANCE.formatted(message.name(), member.getName(), money(entry.getAmount())));
        open(message, FundConstants.TALK_STEP, "");
        return FeatureResult.of(FundCodes.FUND_ADVANCE).with(ResultFields.PERSON, member.getName())
                .with(ResultFields.AMOUNT, entry.getAmount())
                .say(FundMessages.ADVANCED.formatted(member.getName(), money(entry.getAmount()), FundView.label(entry), member.getName()));
    }

    private Optional<FeatureResult> refunds(GroupMessage message, FundBoard board) {
        Matcher over = OVERPAID.matcher(message.folded());
        if (over.matches()) {
            int at = over.group(1) != null ? 1 : 3;
            var amount = MoneyWordsReader.first(message.original(over, at + 1));
            if (!FundNames.person(message.original(over, at)) || amount.isEmpty()) return Optional.empty();
            return Optional.of(!treasurer(message, board) ? onlyTreasurer(board)
                    : giveBack(message, board, funds.member(board.fund(), message.original(over, at)), amount.getAsLong(),
                    over.group(1) != null));
        }
        Matcher refund = REFUND.matcher(message.folded());
        if (!refund.matches() || !FundNames.person(message.original(refund, 1))) return Optional.empty();
        return Optional.of(!treasurer(message, board) ? onlyTreasurer(board) : settle(message, board, funds.member(board.fund(), message.original(refund, 1))));
    }

    /** “Đóng dư”: lúc trước chỉ ghi đúng mức nên phải ghi thêm phần dư đã nhận rồi mới trả lại. */
    private FeatureResult giveBack(GroupMessage message, FundBoard board, TeamFundMember member, long amount, boolean overpaid) {
        long extra = overpaid ? Math.max(0, board.due(member) + amount - board.paid(member)) : 0;
        if (extra > 0) funds.add(board.fund(), FundEntryKind.PAYMENT, FundEntryStatus.DONE, member.getId(), extra, null, message.today(), message.userId());
        long balance = again(board).balance();
        if (balance < amount) return FeatureResult.ask(FundMessages.NOT_ENOUGH.formatted(money(balance), money(amount)));
        funds.add(board.fund(), FundEntryKind.REFUND, FundEntryStatus.DONE, member.getId(), amount, null, message.today(), message.userId());
        return refunded(message, board, member, amount);
    }

    /** Trả tiền ứng: khoản ứng thành khoản chi thật của quỹ. */
    private FeatureResult settle(GroupMessage message, FundBoard board, TeamFundMember member) {
        var advances = board.entries().stream().filter(e -> e.getKind() == FundEntryKind.ADVANCE && e.getStatus() == FundEntryStatus.DONE
                && member.getId().equals(e.getMemberId())).toList();
        var result = FeatureResult.of(FundCodes.FUND_REFUND).with(ResultFields.PERSON, member.getName());
        if (advances.isEmpty()) return result.say(FundMessages.NOTHING_TO_REFUND.formatted(member.getName(), member.getName()));
        for (var advance : advances) {
            funds.changeEntry(advance, e -> e.setStatus(FundEntryStatus.VOID));
            funds.add(board.fund(), FundEntryKind.EXPENSE, FundEntryStatus.DONE, member.getId(), advance.getAmount(), advance.getLabel(),
                    message.today(), message.userId());
        }
        return refunded(message, board, member, advances.stream().mapToLong(TeamFundEntry::getAmount).sum());
    }

    private FeatureResult refunded(GroupMessage message, FundBoard board, TeamFundMember member, long amount) {
        funds.log(board.fund(), FundMessages.LOG_REFUND.formatted(message.name(), member.getName(), money(amount)));
        open(message, FundConstants.TALK_STEP, "");
        return FeatureResult.of(FundCodes.FUND_REFUND).with(ResultFields.PERSON, member.getName()).with(ResultFields.AMOUNT, amount)
                .say(FundMessages.REFUNDED.formatted(member.getName(), money(amount), money(again(board).balance())));
    }
}
