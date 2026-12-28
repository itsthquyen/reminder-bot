package vn.botnhacviec.transferqr.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.transferqr.constants.Bank;
import vn.botnhacviec.transferqr.constants.TransferQrCodes;
import vn.botnhacviec.transferqr.constants.TransferQrConstants;
import vn.botnhacviec.transferqr.constants.TransferQrMessages;
import vn.botnhacviec.transferqr.constants.TransferQrWords;
import vn.botnhacviec.transferqr.domain.BankProfile;
import vn.botnhacviec.transferqr.service.BankProfileDialogue;
import vn.botnhacviec.transferqr.service.TransferQrService;

import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.transferqr.constants.TransferQrPatterns.*;

@Service
public class BankProfileDialogueImpl implements BankProfileDialogue {

    /** Tài khoản đang hỏi dở, phần chưa biết để rỗng. */
    private record Draft(String bank, String account, String holder) {

        private static final String SEPARATOR = "\u001f";

        static Draft decode(String text) {
            var p = List.of((text + SEPARATOR + SEPARATOR).split(SEPARATOR, -1));
            return new Draft(p.get(0), p.get(1), p.get(2));
        }

        String encode() {
            return String.join(SEPARATOR, bank, account, holder);
        }

        String label() {
            return bank.isEmpty() ? "" : Bank.valueOf(bank).label();
        }
    }

    private final TransferQrService codes;
    private final FeatureContextService contexts;

    public BankProfileDialogueImpl(TransferQrService codes, FeatureContextService contexts) {
        this.codes = codes;
        this.contexts = contexts;
    }

    @Override
    public Optional<FeatureResult> start(FeatureMessage message) {
        String said = message.folded();
        if (SETUP.matcher(said).matches()) {
            open(message, TransferQrConstants.PROFILE_STEP, new Draft("", "", ""));
            return Optional.of(FeatureResult.of(TransferQrCodes.BANK_PROFILE_START).say(TransferQrMessages.ASK_PROFILE));
        }
        if (SHOW_PROFILE.matcher(said).matches()) return Optional.of(show(message));
        return REMOVE_PROFILE.matcher(said).matches() ? Optional.of(remove(message)) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        var draft = Draft.decode(context.value());
        if (SECRET.matcher(said).matches()) return Optional.of(FeatureResult.ask(TransferQrMessages.NO_SECRET));
        if (context.at(TransferQrConstants.REMOVE_STEP)
                || context.at(TransferQrConstants.REPLACE_STEP)) return confirm(message, draft,
                context.at(TransferQrConstants.REMOVE_STEP));
        var help = help(message, draft);
        if (help.isPresent()) return help;
        if (SWITCH.matcher(said).matches() && codes.profile(message.userId()).isPresent()) return replace(message);
        boolean complete = !draft.bank().isEmpty() && !draft.account().isEmpty();
        if (complete && ItemWordPatterns.YES.matcher(said).matches()) return Optional.of(save(message, draft));
        if (CANCEL_PROFILE.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(TransferQrCodes.BANK_PROFILE_CANCEL).say(TransferQrMessages.CANCELLED));
        }
        return fill(message, draft);
    }

    private Optional<FeatureResult> help(FeatureMessage message, Draft draft) {
        String said = message.folded();
        String topic = ASK_PRIVACY.matcher(said).matches() ? "privacy" : ASK_TRANSFER.matcher(said).matches() ? "no_transfer"
                : ASK_MULTIPLE.matcher(said).matches() ? "multiple" : null;
        if (topic == null) return Optional.empty();
        open(message, TransferQrConstants.PROFILE_STEP, draft);
        return Optional.of(FeatureResult.of(TransferQrCodes.BANK_HELP).with(ResultFields.TOPIC, topic)
                .say(topic.equals(TransferQrWords.PRIVACY) ? TransferQrMessages.HELP_PRIVACY
                : topic.equals(TransferQrWords.MULTIPLE) ? TransferQrMessages.HELP_MULTIPLE : TransferQrMessages.HELP_NO_TRANSFER));
    }

    /** Lấy ngân hàng, số tài khoản, tên có trong câu và hỏi phần còn thiếu. */
    private Optional<FeatureResult> fill(FeatureMessage message, Draft old) {
        if (PASTED_NOTICE.matcher(message.folded()).matches()) return Optional.empty();
        var bank = Bank.in(message.text()).map(Bank::name);
        var account = ACCOUNT.matcher(message.folded());
        boolean hasAccount = account.find();
        var holder = HOLDER.matcher(message.folded());
        boolean hasHolder = holder.find();
        if (bank.isEmpty() && !hasAccount && !hasHolder) return Optional.empty();
        // Chỉ nhắc tới ngân hàng trong một câu khác thì không phải trả lời
        if (!hasAccount && bank.isPresent() && !PROFILE_ONLY.matcher(message.folded()).matches()
                && !WRONG.matcher(message.folded()).matches()) return Optional.empty();
        var draft = new Draft(bank.orElse(old.bank()), hasAccount ? account.group(1) : old.account(), hasHolder ? message.original(holder, 1) : old.holder());
        open(message, TransferQrConstants.PROFILE_STEP, draft);
        if (draft.account().isEmpty()) return Optional.of(FeatureResult.ask(TransferQrMessages.ASK_ACCOUNT.formatted(draft.label())));
        if (draft.bank().isEmpty()) return Optional.of(FeatureResult.ask(TransferQrMessages.ASK_BANK.formatted(draft.account())));
        return Optional.of(FeatureResult.of(TransferQrCodes.BANK_PROFILE_DRAFT).with(ResultFields.BANK, draft.label())
                .with(ResultFields.ACCOUNT, draft.account())
                .say(TransferQrMessages.CONFIRM.formatted(draft.label(), draft.account(), name(draft.holder()))));
    }

    private static String name(String holder) {
        return holder == null || holder.isEmpty() ? "" : TransferQrMessages.NAME_PART.formatted(holder);
    }

    private FeatureResult save(FeatureMessage message, Draft draft) {
        codes.saveProfile(message.userId(), Bank.valueOf(draft.bank()), draft.account(), draft.holder().isEmpty() ? null : draft.holder());
        open(message, TransferQrConstants.PROFILE_STEP, new Draft("", "", ""));
        return FeatureResult.of(TransferQrCodes.BANK_PROFILE_SAVE).with(ResultFields.BANK, draft.label())
                .say(TransferQrMessages.SAVED.formatted(draft.label(), draft.account()));
    }

    private Optional<FeatureResult> replace(FeatureMessage message) {
        var bank = Bank.in(message.text());
        var account = ACCOUNT.matcher(message.folded());
        BankProfile now = codes.profile(message.userId()).orElseThrow();
        if (bank.isEmpty() || !account.find()) return Optional.empty();
        open(message, TransferQrConstants.REPLACE_STEP, new Draft(bank.get().name(), account.group(1), ""));
        return Optional.of(FeatureResult.ask(TransferQrMessages.ASK_REPLACE.formatted(label(now), now.getAccount(), bank.get().label(), account.group(1))));
    }

    private static String label(BankProfile profile) {
        return Bank.ofBin(profile.getBankBin()).map(Bank::label).orElse(profile.getBankBin());
    }

    private Optional<FeatureResult> confirm(FeatureMessage message, Draft draft, boolean removing) {
        if (ItemWordPatterns.NO.matcher(message.folded()).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(TransferQrCodes.NONE).say(TransferQrMessages.KEPT));
        }
        if (!ItemWordPatterns.YES.matcher(message.folded()).matches()) return Optional.empty();
        if (!removing) return Optional.of(save(message, draft));
        codes.removeProfile(message.userId());
        contexts.close(message.accountId());
        return Optional.of(FeatureResult.of(TransferQrCodes.BANK_PROFILE_REMOVE).say(TransferQrMessages.REMOVED));
    }

    private FeatureResult show(FeatureMessage message) {
        var profile = codes.profile(message.userId());
        open(message, TransferQrConstants.PROFILE_STEP, new Draft("", "", ""));
        return FeatureResult.of(TransferQrCodes.BANK_PROFILE_SHOW)
                .say(profile.map(p -> TransferQrMessages.SHOW.formatted(label(p), p.getAccount(), name(p.getHolder())))
                .orElse(TransferQrMessages.SHOW_NONE));
    }

    private FeatureResult remove(FeatureMessage message) {
        var profile = codes.profile(message.userId());
        if (profile.isEmpty()) return FeatureResult.ask(TransferQrMessages.SHOW_NONE);
        open(message, TransferQrConstants.REMOVE_STEP, new Draft("", "", ""));
        return FeatureResult.ask(TransferQrMessages.ASK_REMOVE.formatted(label(profile.get()), profile.get().getAccount()));
    }

    private void open(FeatureMessage message, String step, Draft draft) {
        contexts.open(message.accountId(), FeatureKind.TRANSFER_QR, step, draft.encode());
    }
}
