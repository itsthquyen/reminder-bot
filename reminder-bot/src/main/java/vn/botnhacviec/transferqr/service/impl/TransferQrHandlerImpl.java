package vn.botnhacviec.transferqr.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.transferqr.constants.Bank;
import vn.botnhacviec.transferqr.constants.TransferQrConstants;
import vn.botnhacviec.transferqr.constants.TransferQrMessages;
import vn.botnhacviec.transferqr.domain.BankProfile;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.service.BankProfileDialogue;
import vn.botnhacviec.transferqr.service.TransferQrService;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.expense.utils.SpendingText.money;
import static vn.botnhacviec.transferqr.constants.TransferQrPatterns.*;

/** Tạo mã QR để người khác chuyển tiền cho mình, và chỉnh mã vừa tạo. */
@Service
public class TransferQrHandlerImpl implements FeatureHandler {

    private final TransferQrService codes;
    private final BankProfileDialogue profiles;
    private final DebtLedgerService debts;
    private final FinanceFocusService finance;
    private final FeatureContextService contexts;

    public TransferQrHandlerImpl(TransferQrService codes, BankProfileDialogue profiles, DebtLedgerService debts, FinanceFocusService finance, FeatureContextService contexts) {
        this.codes = codes;
        this.profiles = profiles;
        this.debts = debts;
        this.finance = finance;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.TRANSFER_QR;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (NOT_A_CODE.matcher(message.folded()).matches()) return Optional.empty();
        return profiles.start(message).or(() -> claim(message)).or(() -> create(message));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (!context.at(TransferQrConstants.QR_STEP) && !context.at(TransferQrConstants.RECEIVED_STEP)) {
            var answer = profiles.answer(message, context);
            // Đang chờ tài khoản để ra mã thì có tài khoản xong là gửi mã luôn
            if (answer.isPresent() || context.value().isEmpty() || !context.at(TransferQrConstants.PROFILE_STEP)) return answer;
        }
        String saved = context.at(TransferQrConstants.PROFILE_STEP) ? "" : context.value();
        if (saved.isEmpty()) return Optional.empty();
        return edit(message, QrRequest.decode(saved), context.at(TransferQrConstants.RECEIVED_STEP));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        return debts.side(message.userId(), true).stream().filter(d -> data.equals(Long.toString(d.id())) && d.amount() > 0).findFirst().map(d -> show(message, owed(d), "QR_CREATE"));
    }

    // ------------------------------------------------------------------ tạo mã

    private Optional<FeatureResult> create(FeatureMessage message) {
        Matcher from = CREATE_FOR.matcher(message.folded());
        var amount = MoneyWordsReader.first(message.text());
        if (amount.isEmpty()) return Optional.empty();
        if (from.matches()) return Optional.of(show(message, QrRequest.of(amount.getAsLong(), message.original(from, 3)).from(message.original(from, 1), false), "QR_CREATE"));
        Matcher plain = CREATE.matcher(message.folded());
        return plain.matches() ? Optional.of(show(message, QrRequest.of(amount.getAsLong(), message.original(plain, 2)), "QR_CREATE")) : Optional.empty();
    }

    private Optional<FeatureResult> claim(FeatureMessage message) {
        String said = message.folded();
        if (FOR_ALL.matcher(said).matches()) return Optional.of(everyone(message));
        Matcher old = OLD_CODE.matcher(said);
        if (old.matches()) return Optional.of(forPerson(message, message.original(old, 1), false, "QR_SHOW"));
        Matcher half = HALF.matcher(said);
        if (half.matches()) return Optional.of(forPerson(message, message.original(half, 1), true, "QR_CREATE").with("part", "half"));
        Matcher claim = CLAIM.matcher(said);
        if (claim.matches()) return Optional.of(forPerson(message, message.original(claim, 1), false, "QR_CREATE"));
        Matcher payer = FOR_PAYER.matcher(said);
        return payer.matches() ? Optional.of(forPerson(message, message.original(payer, 1), false, "QR_CREATE")) : Optional.empty();
    }

    private FeatureResult forPerson(FeatureMessage message, String name, boolean half, String action) {
        var owing = debts.side(message.userId(), true).stream().filter(d -> d.amount() > 0).toList();
        String wanted = PRONOUN.matcher(ChatLanguage.fold(name)).matches() ? finance.lastBalance(message.userId(), message.accountId()).filter(DebtBalance::receivable).map(DebtBalance::name).orElse(null) : name;
        if (owing.isEmpty()) return FeatureResult.ask(wanted == null ? TransferQrMessages.NO_DEBT : TransferQrMessages.NO_DEBT_OF.formatted(wanted));
        var debt = wanted == null ? owing.stream().max(java.util.Comparator.comparingLong(DebtView::id)) : ItemWords.find(owing, DebtView::name, wanted);
        if (debt.isEmpty()) return FeatureResult.ask(TransferQrMessages.NO_DEBT_OF.formatted(wanted));
        var request = owed(debt.get());
        return show(message, half ? request.amount(request.amount() / 2) : request, action);
    }

    private static QrRequest owed(DebtView debt) {
        return QrRequest.of(debt.amount(), ChatLanguage.fold(debt.name()) + " " + TransferQrMessages.DEBT_NOTE).from(debt.name(), true);
    }

    private FeatureResult everyone(FeatureMessage message) {
        var owing = debts.side(message.userId(), true).stream().filter(d -> d.amount() > 0).toList();
        if (owing.isEmpty()) return FeatureResult.ask(TransferQrMessages.NO_DEBT);
        String lines = owing.stream().map(d -> TransferQrMessages.DEBT_LINE.formatted(d.name(), money(d.amount()))).collect(Collectors.joining());
        var buttons = owing.stream().map(d -> List.of(new Button(d.name(), "f:" + kind().key() + ":" + d.id()))).toList();
        return FeatureResult.of("QR_CREATE").with("person", "all").say(TransferQrMessages.ALL_DEBTS.formatted(lines), buttons);
    }

    /** Gửi mã; chưa có tài khoản nhận tiền thì hỏi, mã đang làm vẫn được nhớ. */
    private FeatureResult show(FeatureMessage message, QrRequest request, String action) {
        contexts.open(message.accountId(), kind(), TransferQrConstants.QR_STEP, request.encode());
        var result = FeatureResult.of(action).with("amount", request.amount() == 0 ? "none" : request.amount()).with("note", request.note().isEmpty() ? null : request.note())
                .with("person", request.person().isEmpty() ? null : request.person());
        var profile = codes.profile(message.userId()).filter(p -> request.bank() == null || p.getBankBin().equals(request.bank().bin()));
        if (profile.isEmpty()) return result.say(TransferQrMessages.DRAFT.formatted(amount(request), note(request)) + "\n"
                + (request.bank() == null ? TransferQrMessages.ASK_PROFILE : TransferQrMessages.ASK_ACCOUNT.formatted(request.bank().label())));
        return result.say(caption(profile.get(), request)).picture(codes.image(profile.get(), request));
    }

    private static String amount(QrRequest request) {
        return request.amount() == 0 ? "" : TransferQrMessages.CAPTION_AMOUNT.formatted(money(request.amount()));
    }

    private static String note(QrRequest request) {
        return request.note().isEmpty() ? "" : TransferQrMessages.CAPTION_NOTE.formatted(request.note());
    }

    private static String caption(BankProfile profile, QrRequest request) {
        String bank = Bank.ofBin(profile.getBankBin()).map(Bank::label).orElse(profile.getBankBin());
        String text = TransferQrMessages.CAPTION.formatted(amount(request) + (request.person().isEmpty() ? "" : TransferQrMessages.CAPTION_FROM.formatted(request.person())), note(request),
                bank, profile.getAccount(), profile.getHolder() == null ? "" : TransferQrMessages.NAME_PART.formatted(profile.getHolder())) + TransferQrMessages.CAPTION_CHECK;
        return !request.polite() ? text : text + TransferQrMessages.POLITE.formatted(request.person().isEmpty() ? TransferQrMessages.POLITE_YOU : request.person(), amount(request));
    }

    // ------------------------------------------------------------------ chỉnh mã vừa tạo

    private Optional<FeatureResult> edit(FeatureMessage message, QrRequest request, boolean received) {
        String said = message.folded();
        if (SHOW_AGAIN.matcher(said).matches()) return Optional.of(show(message, request, "QR_SHOW"));
        if (NO_AMOUNT.matcher(said).matches()) return Optional.of(show(message, request.amount(0), "QR_SET"));
        if (POLITE.matcher(said).matches()) return Optional.of(show(message, request.politely(), "QR_SET").with("tone", "polite"));
        Matcher name = ADD_NAME.matcher(said);
        if (name.matches()) return Optional.of(show(message, request.note((message.original(name, 1) + " " + request.note()).strip()), "QR_SET"));
        Matcher note = NOTE.matcher(said);
        if (note.matches()) return Optional.of(show(message, request.note(message.original(note, 1)), "QR_SET"));
        Matcher split = SPLIT.matcher(said);
        if (split.matches()) return split(message, request, split.group(1));
        if (FORGET.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of("NONE").say(TransferQrMessages.CHANGED_MIND));
        }
        return amounts(message, request, received).or(() -> help(message, request));
    }

    private Optional<FeatureResult> split(FeatureMessage message, QrRequest request, String said) {
        int people = switch (said) { case "hai" -> 2; case "ba" -> 3; case "bon" -> 4; case "nam" -> 5; default -> Integer.parseInt(said); };
        if (people < 2 || request.amount() == 0) return Optional.empty();
        long each = Math.ceilDiv(request.amount(), people);
        var shown = show(message, request.amount(each), "QR_SPLIT").with("people", people);
        var with = shown.say(shown.reply().text() + TransferQrMessages.SPLIT.formatted(people, money(each)));
        return Optional.of(with);
    }

    private Optional<FeatureResult> amounts(FeatureMessage message, QrRequest request, boolean received) {
        String said = message.folded();
        var amount = MoneyWordsReader.first(message.text());
        if (LESS.matcher(said).matches() && amount.isPresent() && amount.getAsLong() < request.amount())
            return Optional.of(show(message, request.amount(request.amount() - amount.getAsLong()), "QR_SET").with("amount", null).with("amount_minus", amount.getAsLong()));
        if (request.debt() && PAID_PART.matcher(said).matches() && amount.isPresent()) return Optional.of(paid(request, amount.getAsLong()));
        if (request.debt() && PAID.matcher(said).matches()) return Optional.of(paid(request, request.amount()));
        if (NEW_AMOUNT.matcher(said).matches() && amount.isPresent()) return Optional.of(show(message, request.amount(amount.getAsLong()), "QR_SET"));
        if (ARRIVED_QUESTION.matcher(said).matches()) return Optional.of(FeatureResult.ask(TransferQrMessages.CANNOT_SEE_BANK));
        if (RECORD.matcher(said).matches() && received || ARRIVED.matcher(said).matches() && request.debt()) return Optional.of(request.debt() ? paid(request, request.amount()) : income(request));
        if (!ARRIVED.matcher(said).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), TransferQrConstants.RECEIVED_STEP, request.encode());
        return Optional.of(FeatureResult.ask(request.amount() == 0 ? TransferQrMessages.ASK_RECORD_ANY : TransferQrMessages.ASK_RECORD.formatted(money(request.amount()))));
    }

    private static FeatureResult paid(QrRequest request, long amount) {
        return FeatureResult.command(TransferQrMessages.PAID_COMMAND.formatted(request.person(), amount));
    }

    private static FeatureResult income(QrRequest request) {
        if (request.amount() == 0) return FeatureResult.ask(TransferQrMessages.ASK_RECORD_ANY);
        return FeatureResult.command(TransferQrMessages.INCOME_COMMAND.formatted(request.amount(), request.note().isEmpty() ? TransferQrMessages.INCOME_DEFAULT : request.note()));
    }

    private Optional<FeatureResult> help(FeatureMessage message, QrRequest request) {
        String said = message.folded();
        if (HOW_TO_PRINT.matcher(said).matches()) return Optional.of(FeatureResult.of("QR_HELP").with("topic", "print").say(TransferQrMessages.HELP_PRINT));
        if (SCAN_ERROR.matcher(said).matches()) {
            String account = codes.profile(message.userId()).map(BankProfile::getAccount).orElse("");
            return Optional.of(FeatureResult.of("QR_HELP").with("topic", "scan_error").say(TransferQrMessages.HELP_SCAN.formatted(account)));
        }
        Matcher use = USE_BANK.matcher(said);
        if (use.matches() && Bank.in(use.group(1)).isPresent()) return Optional.of(show(message, request.bank(Bank.in(use.group(1)).get()), "QR_SET").with("bank", Bank.in(use.group(1)).get().label()));
        // Đang có mã chờ mà gửi tài khoản thì hiểu là tài khoản nhận tiền
        return profiles.answer(message, new FeatureContext(kind(), TransferQrConstants.PROFILE_STEP, ""));
    }
}
