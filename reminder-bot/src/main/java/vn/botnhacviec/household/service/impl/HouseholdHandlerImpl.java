package vn.botnhacviec.household.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.household.constants.HouseholdCodes;
import vn.botnhacviec.household.constants.HouseholdConstants;
import vn.botnhacviec.household.constants.HouseholdMessages;
import vn.botnhacviec.household.dto.HouseholdBook;
import vn.botnhacviec.household.service.HouseholdMoneyDialogue;
import vn.botnhacviec.household.service.HouseholdPeopleDialogue;
import vn.botnhacviec.household.service.HouseholdService;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.household.constants.HouseholdPatterns.*;

/** “Tạo ví gia đình”, “chọn ví chung”, “quay lại ví riêng”. */
@Service
public class HouseholdHandlerImpl implements FeatureHandler {

    private final HouseholdService households;
    private final HouseholdMoneyDialogue moneyTalk;
    private final HouseholdPeopleDialogue peopleTalk;
    private final FeatureContextService contexts;

    public HouseholdHandlerImpl(HouseholdService households, HouseholdMoneyDialogue moneyTalk, HouseholdPeopleDialogue peopleTalk,
            FeatureContextService contexts) {
        this.households = households;
        this.moneyTalk = moneyTalk;
        this.peopleTalk = peopleTalk;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.HOUSEHOLD;
    }

    private void open(FeatureMessage message, HouseholdBook book) {
        contexts.open(message.accountId(), kind(), HouseholdConstants.IN_STEP, book.wallet().getId().toString());
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        var chosen = peopleTalk.join(message).or(() -> choose(message)).or(() -> mode(message));
        if (chosen.isPresent()) return chosen;
        // Nói rõ “ví chung” hoặc đã đặt ví chung làm mặc định thì ghi được cả khi đang nói chuyện khác
        boolean named = WALLET_TAIL.matcher(message.folded()).matches();
        var book = named ? households.current(message.userId()) : households.writesTo(message.userId());
        return book.flatMap(b -> moneyTalk.write(message, b, !named));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        long id = Long.parseLong(context.value().split(HouseholdConstants.SEPARATOR)[0]);
        // Bị cho ra khỏi ví giữa chừng thì ngữ cảnh cũ không còn mở được ví
        var known = households.open(message.userId(), id);
        if (known.isEmpty()) return Optional.empty();
        var book = known.get();
        return peopleTalk.join(message).or(() -> choose(message)).or(() -> mode(message))
                .or(() -> peopleTalk.answer(message, book, context)).or(() -> settings(message, book))
                .or(() -> moneyTalk.ask(message, book)).or(() -> moneyTalk.write(message, book, context.at(HouseholdConstants.IN_STEP)));
    }

    // ------------------------------------------------------------------ tạo, chọn ví

    private Optional<FeatureResult> choose(FeatureMessage message) {
        String said = message.folded();
        Matcher select = SELECT.matcher(said);
        if (select.matches()) return Optional.of(select(message, message.original(select, 1), HouseholdMessages.SELECTED));
        Matcher using = USING.matcher(said);
        if (using.matches()) return Optional.of(select(message, message.original(using, using.group(2) != null ? 2 : 4), HouseholdMessages.SELECTED));
        Matcher create = CREATE.matcher(said);
        if (create.matches()) return Optional.of(select(message, message.original(create, 1), HouseholdMessages.SELECTED));
        return CREATE_WITH.matcher(said).matches() ? Optional.of(select(message, HouseholdMessages.DEFAULT_NAME,
                HouseholdMessages.SELECTED)) : Optional.empty();
    }

    /** Có ví tên này thì mở, chưa có thì tạo. */
    private FeatureResult select(FeatureMessage message, String said, String text) {
        String name = said.toLowerCase(Locale.ROOT);
        var known = households.named(message.userId(), name);
        var book = known.orElseGet(() -> households.create(message.userId(), message.context().user().getDisplayName(), name));
        open(message, book);
        return FeatureResult.of(known.isPresent() ? HouseholdCodes.WALLET_SELECT : HouseholdCodes.HOUSEHOLD_CREATE)
                .with(ResultFields.WALLET, name).say(known.isPresent() ? text.formatted(name)
                : HouseholdMessages.CREATED.formatted(name, name));
    }

    private boolean justWrote(FeatureMessage message) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(HouseholdConstants.IN_STEP)
                && c.value().contains(HouseholdConstants.SEPARATOR)).isPresent();
    }

    /** Đang ghi vào ví nào. Người chưa có ví chung thì để phần ví cá nhân trả lời. */
    private Optional<FeatureResult> mode(FeatureMessage message) {
        String said = message.folded();
        boolean status = STATUS.matcher(said).matches();
        boolean back = BACK.matcher(said).matches() && !(MOVE_WORD.matcher(said).matches() && justWrote(message));
        Matcher standard = DEFAULT.matcher(said);
        if (!status && !back && !standard.matches()) return Optional.empty();
        var book = households.current(message.userId());
        if (book.isEmpty()) return standard.matches() ? Optional.of(FeatureResult.ask(HouseholdMessages.NOT_FOUND)) : Optional.empty();
        if (back) {
            households.writeBy(message.userId(), null);
            contexts.open(message.accountId(), kind(), HouseholdConstants.TALK_STEP, book.get().wallet().getId().toString());
            return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_SELECT).with(ResultFields.WALLET, "personal").say(HouseholdMessages.PERSONAL));
        }
        if (status) {
            var writing = contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(HouseholdConstants.IN_STEP))
                    .flatMap(c -> households.open(message.userId(), Long.parseLong(c.value().split(HouseholdConstants.SEPARATOR)[0])))
                    .or(() -> households.writesTo(message.userId()));
            return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_STATUS)
                    .say(writing.map(b -> HouseholdMessages.STATUS_SHARED.formatted(b.wallet().getName()))
                    .orElse(HouseholdMessages.STATUS_PERSONAL)));
        }
        var chosen = standard.group(1) == null ? book : households.named(message.userId(), message.original(standard, 1)).or(() -> book);
        households.writeBy(message.userId(), chosen.get());
        open(message, chosen.get());
        String name = chosen.get().wallet().getName();
        return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_DEFAULT).with(ResultFields.WALLET, name).say(HouseholdMessages.DEFAULT.formatted(name)));
    }

    private Optional<FeatureResult> settings(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        Matcher rename = RENAME.matcher(said);
        if (rename.matches() && book.owner()) {
            String name = message.original(rename, 1).toLowerCase(Locale.ROOT);
            households.change(book, w -> w.setName(name));
            return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_RENAME).with(ResultFields.NAME, name).say(HouseholdMessages.RENAMED.formatted(name)));
        }
        Matcher opening = OPENING.matcher(said);
        if (opening.matches() && book.owner()) {
            var amount = MoneyWordsReader.first(message.original(opening, 1));
            if (amount.isEmpty()) return Optional.empty();
            households.change(book, w -> w.setOpening(amount.getAsLong()));
            return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_SET).with(ResultFields.OPENING, amount.getAsLong())
                    .say(HouseholdMessages.OPENING.formatted(book.wallet().getName(), money(amount.getAsLong()))));
        }
        if (!CANCEL.matcher(said).matches() || !book.owner() || !book.entries().isEmpty() || book.members().size() > 1) return Optional.empty();
        households.disband(book);
        contexts.close(message.accountId());
        return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_CANCEL).say(HouseholdMessages.CANCELLED.formatted(book.wallet().getName())));
    }
}
