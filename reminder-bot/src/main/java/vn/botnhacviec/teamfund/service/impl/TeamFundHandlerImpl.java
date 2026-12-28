package vn.botnhacviec.teamfund.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.service.GroupFeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teamfund.constants.FundCodes;
import vn.botnhacviec.teamfund.constants.FundConstants;
import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;
import vn.botnhacviec.teamfund.constants.FundMessages;
import vn.botnhacviec.teamfund.constants.FundStatus;
import vn.botnhacviec.teamfund.domain.TeamFund;
import vn.botnhacviec.teamfund.dto.FundBoard;
import vn.botnhacviec.teamfund.service.FundMoneyDialogue;
import vn.botnhacviec.teamfund.service.TeamFundService;
import vn.botnhacviec.teamfund.utils.FundNames;
import vn.botnhacviec.teamfund.utils.FundView;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.service.TransferQrService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.teamfund.constants.FundPatterns.*;

/** “Quỹ đá bóng mỗi người 100k hạn 30/12”, “ai chưa đóng”, “đóng quỹ”. */
@Service
public class TeamFundHandlerImpl implements GroupFeatureHandler {

    private final TeamFundService funds;
    private final FundMoneyDialogue moneyTalk;
    private final GroupMemberService members;
    private final TeamService team;
    private final TransferQrService codes;
    private final GroupContextService contexts;
    private final WhenReader when;

    public TeamFundHandlerImpl(TeamFundService funds, FundMoneyDialogue moneyTalk, GroupMemberService members, TeamService team,
            TransferQrService codes, GroupContextService contexts, WhenReader when) {
        this.funds = funds;
        this.moneyTalk = moneyTalk;
        this.members = members;
        this.team = team;
        this.codes = codes;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.TEAM_FUND;
    }

    private void open(GroupMessage message, String step) {
        contexts.open(message.groupId(), kind(), step, "");
    }

    private Optional<FundBoard> current(GroupMessage message) {
        return members.group(message.source().channel(), message.source().externalChatId()).flatMap(funds::open);
    }

    @Override
    public Optional<FeatureResult> handle(GroupMessage message) {
        if (message.said().question()) return Optional.empty();
        var created = create(message);
        if (created.isPresent()) return created;
        boolean about = ABOUT_FUND.matcher(message.folded()).matches();
        if (!about && !PAID.matcher(message.folded()).matches()) return Optional.empty();
        var board = current(message);
        if (board.isEmpty()) return Optional.empty();
        return about ? talk(message, board.get(), new FeatureContext(kind(), FundConstants.TALK_STEP, "")) : moneyTalk.paidLater(message, board.get());
    }

    @Override
    public Optional<FeatureResult> followUp(GroupMessage message, FeatureContext talk) {
        var created = create(message);
        return created.isPresent() ? created : current(message).flatMap(b -> talk(message, b, talk));
    }

    private Optional<FeatureResult> talk(GroupMessage message, FundBoard board, FeatureContext talk) {
        if (talk.at(FundConstants.CANCEL_STEP)) {
            var answer = confirmCancel(message, board);
            if (answer.isPresent()) return answer;
        }
        return questions(message, board).or(() -> moneyTalk.answer(message, board, talk)).or(() -> settings(message, board)).or(() -> finish(message, board));
    }

    // ------------------------------------------------------------------ lập quỹ

    private Optional<FeatureResult> create(GroupMessage message) {
        Matcher opening = CREATE_OPENING.matcher(message.folded());
        if (opening.matches()) {
            var has = MoneyWordsReader.first(message.original(opening, 2));
            return has.isEmpty() ? Optional.empty() : Optional.of(created(message, message.original(opening, 1), 0, null, has.getAsLong()));
        }
        Matcher create = CREATE.matcher(message.folded());
        if (!create.matches()) return Optional.empty();
        var amount = MoneyWordsReader.first(message.original(create, 2));
        if (amount.isEmpty()) return Optional.empty();
        LocalDate due = create.group(3) == null ? null : when.date(message.original(create, 3), message.now()).orElse(null);
        return Optional.of(created(message, message.original(create, 1), amount.getAsLong(), due, 0));
    }

    private FeatureResult created(GroupMessage message, String name, long amount, LocalDate due, long opening) {
        String title = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        var board = funds.create(message.groupId(), message.userId(), title.length() > FundConstants.MAX_NAME
                ? title.substring(0, FundConstants.MAX_NAME) : title, amount, due, message.today());
        funds.log(board.fund(), FundMessages.LOG_CREATED.formatted(message.name(), money(amount)));
        open(message, FundConstants.TALK_STEP);
        var result = FeatureResult.of(FundCodes.FUND_CREATE).with(ResultFields.NAME, title).with(ResultFields.AMOUNT, amount);
        if (opening == 0) return result.say(FundMessages.CREATED.formatted(title, money(amount), FundView.due(board), message.name()));
        funds.add(board.fund(), FundEntryKind.OPENING, FundEntryStatus.DONE, null, opening, null, message.today(), message.userId());
        return result.say(FundMessages.CREATED_OPENING.formatted(title, money(opening), message.name()));
    }

    // ------------------------------------------------------------------ hỏi

    private Optional<FeatureResult> questions(GroupMessage message, FundBoard board) {
        String said = message.folded();
        var query = FeatureResult.of(FundCodes.FUND_QUERY);
        if (UNPAID.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "unpaid").say(FundView.unpaid(board)));
        if (COLLECTED.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "collected")
                .say(FundMessages.COLLECTED.formatted(money(board.collected()), board.payers().size(), FundView.waiting(board))));
        if (BALANCE.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "balance")
                .say(FundMessages.BALANCE.formatted(board.fund().getName(), money(board.balance()))));
        if (EXPENSES.matcher(said).matches()) return Optional.of(query.with(ResultFields.FIELD, "expenses").say(FundView.expenses(board)));
        if (REMIND.matcher(said).matches()) return Optional.of(remind(message, board));
        if (EXPORT.matcher(said).matches()) return Optional.of(FeatureResult.of(FundCodes.EXPORT).with(ResultFields.KIND, "fund").say(FundView.export(board)));
        if (!HISTORY.matcher(said).matches()) return Optional.empty();
        var zone = message.group().get().zone();
        String lines = funds.history(board.fund()).stream().limit(FundConstants.MAX_LOG_SHOWN)
                .map(l -> FundMessages.HISTORY_LINE.formatted(FundView.day(LocalDate.ofInstant(Instant.ofEpochSecond(l.getAt()), zone)),
                l.getText())).collect(Collectors.joining());
        return Optional.of(FeatureResult.of(FundCodes.FUND_HISTORY).say(FundMessages.HISTORY.formatted(board.fund().getName(), lines)));
    }

    /** Mỗi ngày chỉ nhắc một lần để không làm phiền. */
    private FeatureResult remind(GroupMessage message, FundBoard board) {
        var result = FeatureResult.of(FundCodes.FUND_REMIND);
        if (board.unpaid().isEmpty()) return result.say(FundMessages.UNPAID_NONE);
        if (message.today().equals(board.fund().getRemindedOn())) return result.say(FundMessages.REMINDED_TODAY);
        funds.change(board.fund(), f -> f.setRemindedOn(message.today()));
        return result.say(FundMessages.REMIND.formatted(board.fund().getName(), FundView.names(board.unpaid()),
                money(board.fund().getAmount()), FundView.due(board)));
    }

    // ------------------------------------------------------------------ chỉnh quỹ

    private Optional<FeatureResult> settings(GroupMessage message, FundBoard board) {
        String said = message.folded();
        var set = FeatureResult.of(FundCodes.FUND_SET);
        Matcher due = DUE.matcher(said);
        if (due.matches()) return when.date(message.original(due, 1), message.now())
                .map(d -> allowed(message, board, f -> f.setDueOn(d), set.with(ResultFields.DUE, d)
                .say(FundMessages.DUE_SET.formatted(FundView.day(d), board.fund().getRemindBefore()))));
        Matcher treasurer = TREASURER.matcher(said);
        if (treasurer.matches() && FundNames.person(message.original(treasurer, 1))) return Optional.of(treasurer(message, board,
                message.original(treasurer, 1)));
        Matcher exempt = EXEMPT.matcher(said);
        if (exempt.matches()) return Optional.of(exempt(message, board, message.original(exempt, 1)));
        Matcher half = HALF.matcher(said);
        if (half.matches() && FundNames.person(message.original(half, 1))) return Optional.of(half(message, board, message.original(half, 1)));
        if (MONTHLY.matcher(said).matches()) return Optional.of(allowed(message, board, f -> f.setMonthly(true),
                set.with(ResultFields.REPEAT, "monthly").say(FundMessages.MONTHLY)));
        Matcher before = REMIND_BEFORE.matcher(said);
        if (before.matches()) return Optional.of(allowed(message, board, f -> f.setRemindBefore(Integer.parseInt(before.group(1))),
                set.with(ResultFields.REMIND_BEFORE, before.group(1))
                .say(FundMessages.REMIND_BEFORE.formatted(Integer.parseInt(before.group(1))))));
        Matcher rename = RENAME.matcher(said);
        if (rename.matches()) {
            String name = message.original(rename, 1);
            return Optional.of(allowed(message, board, f -> f.setName(name), set.with(ResultFields.NAME, name).say(FundMessages.RENAMED.formatted(name))));
        }
        return amounts(message, board);
    }

    private Optional<FeatureResult> amounts(GroupMessage message, FundBoard board) {
        Matcher extra = EXTRA.matcher(message.folded());
        Matcher amount = NEW_AMOUNT.matcher(message.folded());
        boolean more = extra.matches();
        if (!more && !amount.matches()) return Optional.empty();
        OptionalLong value = MoneyWordsReader.first(message.original(more ? extra : amount, 1));
        if (value.isEmpty()) return Optional.empty();
        long old = board.fund().getAmount();
        long now = more ? old + value.getAsLong() : value.getAsLong();
        var result = FeatureResult.of(FundCodes.FUND_SET).with(more ? "extra" : "amount", value.getAsLong())
                .say(more ? FundMessages.EXTRA.formatted(money(value.getAsLong()), money(now)) : FundMessages.AMOUNT.formatted(money(now)));
        if (treasurer(message, board.fund())) funds.log(board.fund(), FundMessages.LOG_AMOUNT.formatted(message.name(), money(old), money(now)));
        return Optional.of(allowed(message, board, f -> f.setAmount(now), result));
    }

    private static boolean treasurer(GroupMessage message, TeamFund fund) {
        return fund.getTreasurerId() == message.userId();
    }

    private FeatureResult onlyTreasurer(FundBoard board) {
        return FeatureResult.ask(FundMessages.TREASURER_ONLY.formatted(team.nameOf(board.fund().getTreasurerId())));
    }

    private FeatureResult allowed(GroupMessage message, FundBoard board, Consumer<TeamFund> change, FeatureResult done) {
        if (!treasurer(message, board.fund())) return onlyTreasurer(board);
        funds.change(board.fund(), change);
        open(message, FundConstants.TALK_STEP);
        return done;
    }

    private FeatureResult treasurer(GroupMessage message, FundBoard board, String name) {
        var known = members.find(message.groupId(), name);
        if (known.isEmpty()) return FeatureResult.ask(FundMessages.TREASURER_UNKNOWN.formatted(name, name));
        if (treasurer(message, board.fund())) funds.log(board.fund(), FundMessages.LOG_TREASURER.formatted(message.name(), known.get().name()));
        return allowed(message, board, f -> f.setTreasurerId(known.get().userId()), FeatureResult.of(FundCodes.FUND_SET)
                .with(ResultFields.TREASURER, known.get().name())
                .say(FundMessages.TREASURER.formatted(known.get().name(), known.get().name())));
    }

    private FeatureResult exempt(GroupMessage message, FundBoard board, String said) {
        var names = FundNames.split(said);
        if (!treasurer(message, board.fund())) return onlyTreasurer(board);
        names.forEach(n -> funds.changeMember(funds.member(board.fund(), n), m -> m.setExempt(true)));
        String all = String.join(", ", names);
        funds.log(board.fund(), FundMessages.LOG_EXEMPT.formatted(message.name(), all));
        return FeatureResult.of(FundCodes.FUND_EXEMPT).with(ResultFields.PERSON, String.join(",", names)).say(FundMessages.EXEMPT.formatted(all));
    }

    private FeatureResult half(GroupMessage message, FundBoard board, String name) {
        if (!treasurer(message, board.fund())) return onlyTreasurer(board);
        long amount = board.fund().getAmount() / 2;
        funds.changeMember(funds.member(board.fund(), name), m -> m.setOwnAmount(amount));
        return FeatureResult.of(FundCodes.FUND_SET).with(ResultFields.PERSON, name).with(ResultFields.RATIO, "half")
                .say(FundMessages.HALF.formatted(name, money(amount)));
    }

    // ------------------------------------------------------------------ mã QR, chia dư, đóng quỹ

    private Optional<FeatureResult> finish(GroupMessage message, FundBoard board) {
        String said = message.folded();
        if (QR.matcher(said).matches()) return Optional.of(code(message, board));
        if (SPLIT_REST.matcher(said).matches()) return Optional.of(FeatureResult.of(FundCodes.FUND_SPLIT_REST).say(rest(board)));
        if (CLOSE.matcher(said).matches()) {
            if (treasurer(message, board.fund())) funds.log(board.fund(), FundMessages.LOG_CLOSED.formatted(message.name()));
            return Optional.of(allowed(message, board, f -> f.setStatus(FundStatus.CLOSED), FeatureResult.of(FundCodes.FUND_CLOSE)
                    .say(FundMessages.CLOSED.formatted(board.fund().getName(), money(board.collected()), money(board.spent()),
                    money(board.balance())))));
        }
        if (!CANCEL.matcher(said).matches()) return Optional.empty();
        if (!treasurer(message, board.fund())) return Optional.of(onlyTreasurer(board));
        open(message, FundConstants.CANCEL_STEP);
        return Optional.of(FeatureResult.ask(FundMessages.ASK_CANCEL.formatted(board.fund().getName(), money(board.collected()))));
    }

    /** Mã nhận tiền là của thủ quỹ nên chỉ chính họ được đưa số tài khoản ra nhóm. */
    private FeatureResult code(GroupMessage message, FundBoard board) {
        if (!treasurer(message, board.fund())) return onlyTreasurer(board);
        var result = FeatureResult.of(FundCodes.QR_CREATE).with(ResultFields.TARGET, "fund");
        var profile = codes.profile(message.userId());
        if (profile.isEmpty()) return result.say(FundMessages.QR_NEED_ACCOUNT);
        long amount = board.fund().getAmount();
        return result.say(FundMessages.QR_CAPTION.formatted(board.fund().getName(), money(amount)))
                .picture(codes.image(profile.get(), QrRequest.of(amount, ChatLanguage.fold(board.fund().getName()))));
    }

    private static String rest(FundBoard board) {
        int people = board.payers().size();
        long balance = board.balance();
        if (balance <= 0 || people == 0) return FundMessages.SPLIT_NONE;
        long each = balance / people / 1000 * 1000;
        long left = balance - each * people;
        return FundMessages.SPLIT_REST.formatted(money(balance), people, money(each), left == 0 ? ""
                : FundMessages.SPLIT_LEFT.formatted(money(left)), money(each));
    }

    private Optional<FeatureResult> confirmCancel(GroupMessage message, FundBoard board) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        if (!treasurer(message, board.fund())) return Optional.of(onlyTreasurer(board));
        if (!yes) {
            open(message, FundConstants.TALK_STEP);
            return Optional.of(FeatureResult.of(FundCodes.NONE).say(FundMessages.KEPT));
        }
        funds.change(board.fund(), f -> f.setStatus(FundStatus.CANCELLED));
        funds.log(board.fund(), FundMessages.LOG_CANCELLED.formatted(message.name()));
        contexts.close(message.groupId());
        return Optional.of(FeatureResult.of(FundCodes.FUND_CANCEL).say(FundMessages.CANCELLED.formatted(board.fund().getName())));
    }
}
