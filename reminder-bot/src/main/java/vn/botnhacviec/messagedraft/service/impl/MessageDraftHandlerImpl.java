package vn.botnhacviec.messagedraft.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.messagedraft.constants.DraftCodes;
import vn.botnhacviec.messagedraft.constants.DraftConstants;
import vn.botnhacviec.messagedraft.constants.DraftKind;
import vn.botnhacviec.messagedraft.constants.DraftMessages;
import vn.botnhacviec.messagedraft.constants.DraftTone;
import vn.botnhacviec.messagedraft.constants.DraftWords;
import vn.botnhacviec.messagedraft.domain.MessageDraft;
import vn.botnhacviec.messagedraft.dto.Draft;
import vn.botnhacviec.messagedraft.repository.MessageDraftRepository;
import vn.botnhacviec.messagedraft.service.DraftEditor;
import vn.botnhacviec.messagedraft.service.DraftWriter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.messagedraft.constants.DraftPatterns.*;

/** “Viết tin xin sếp nghỉ mai vì ốm”. Bot chỉ soạn, người dùng tự gửi. */
@Service
public class MessageDraftHandlerImpl implements FeatureHandler {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d/M");

    private final DraftWriter writer;
    private final DraftEditor editor;
    private final MessageDraftRepository saved;
    private final FinanceFocusService finance;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public MessageDraftHandlerImpl(DraftWriter writer, DraftEditor editor, MessageDraftRepository saved, FinanceFocusService finance,
            FeatureContextService contexts, WhenReader when) {
        this.writer = writer;
        this.editor = editor;
        this.saved = saved;
        this.finance = finance;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.MESSAGE_DRAFT;
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return handle(message).or(() -> editor.edit(message, Draft.unpack(context.value())));
    }

    public static String day(LocalDate day) {
        return DraftMessages.DAY.formatted(DAY.format(day));
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (MINE.matcher(message.folded()).matches()) return Optional.of(mine(message));
        var draft = debt(message).or(() -> leave(message)).or(() -> words(message)).or(() -> note(message));
        if (draft.isEmpty() && LONG_WRITING.matcher(message.folded()).matches()) return Optional.of(FeatureResult.ask(DraftMessages.ONLY_SHORT));
        return draft.map(d -> {
            contexts.open(message.accountId(), kind(), DraftConstants.TALK_STEP, d.pack());
            return FeatureResult.of(DraftCodes.DRAFT_NEW).with(ResultFields.KIND, d.kind().code())
                    .with(ResultFields.RECIPIENT, d.get(Draft.TO))
                    .say(DraftMessages.DRAFT.formatted(writer.write(d)) + DraftMessages.CHANGE);
        });
    }

    private Optional<Draft> debt(FeatureMessage message) {
        String said = message.folded();
        Matcher debt = DEBT.matcher(said);
        if (debt.matches()) {
            var amount = MoneyWordsReader.first(message.original(debt, 2));
            return Optional.of(Draft.of(DraftKind.DEBT, DraftTone.POLITE).with(Draft.TO, message.original(debt, 1))
                    .with(Draft.AMOUNT, amount.isPresent() ? money(amount.getAsLong()) : ""));
        }
        Matcher refuse = REFUSE.matcher(said);
        if (refuse.matches()) {
            var amount = refuse.group(2) == null ? OptionalLong.empty() : MoneyWordsReader.first(message.original(refuse, 2));
            return Optional.of(Draft.of(DraftKind.REFUSE, DraftTone.POLITE).with(Draft.TO, message.original(refuse, 1))
                    .with(Draft.AMOUNT, amount.isPresent() ? money(amount.getAsLong()) : ""));
        }
        Matcher last = DEBT_LAST.matcher(said);
        if (!last.matches()) return Optional.empty();
        // Không nói tên thì đòi người vừa ghi nợ
        String name = last.group(1) != null ? message.original(last, 1) : message.original(last, 2);
        var owing = finance.lastBalance(message.userId(), message.accountId()).filter(DebtBalance::receivable);
        String person = name != null ? name : owing.map(DebtBalance::name).orElse(null);
        if (person == null) return Optional.empty();
        String amount = owing.filter(o -> o.name().equalsIgnoreCase(person)).map(o -> money(o.amount())).orElse("");
        return Optional.of(Draft.of(DraftKind.DEBT, DraftTone.GENTLE).with(Draft.TO, person).with(Draft.AMOUNT, amount));
    }

    private Optional<Draft> leave(FeatureMessage message) {
        Matcher leave = LEAVE.matcher(message.folded());
        if (leave.matches()) return Optional.of(Draft.of(DraftKind.LEAVE, DraftTone.POLITE)
                .with(Draft.TO, leave.group(1) == null ? DraftWords.BOSS : message.original(leave, 1))
                .with(Draft.WHEN, leave.group(2) == null ? "" : spoken(message, message.original(leave, 2)))
                        .with(Draft.REASON, leave.group(3) == null ? "" : message.original(leave, 3)));
        Matcher late = LATE.matcher(message.folded());
        return late.matches() ? Optional.of(Draft.of(DraftKind.LATE, DraftTone.POLITE).with(Draft.TO, message.original(late, 1))
                .with(Draft.REASON, late.group(2) == null ? "" : message.original(late, 2))) : Optional.empty();
    }

    /** “Mai” đổi thành ngày cụ thể, vì người nhận có thể đọc tin vào hôm khác. */
    private String spoken(FeatureMessage message, String said) {
        return when.date(said, message.now()).map(MessageDraftHandlerImpl::day).orElse(said);
    }

    private Optional<Draft> words(FeatureMessage message) {
        String said = message.folded();
        Matcher wish = WISH.matcher(said);
        if (wish.matches()) {
            int at = wish.group(1) != null ? 1 : 3;
            return Optional.of(Draft.of(DraftKind.WISH, DraftTone.POLITE).with(Draft.OCCASION, message.original(wish, at))
                    .with(Draft.TO, message.original(wish, at + 1)));
        }
        Matcher thanks = THANKS.matcher(said);
        if (thanks.matches()) return Optional.of(Draft.of(DraftKind.THANKS, DraftTone.POLITE).with(Draft.TO, message.original(thanks, 1)));
        Matcher favor = FAVOR.matcher(said);
        if (!favor.matches()) return Optional.empty();
        int at = favor.group(1) != null ? 1 : 3;
        String task = message.original(favor, at + 1);
        var day = when.date(task, message.now());
        String plain = HELP_TAIL.matcher(day.isPresent() ? when.withoutDate(task) : task).replaceAll("").strip();
        return Optional.of(Draft.of(DraftKind.FAVOR, DraftTone.GENTLE).with(Draft.TO, message.original(favor, at)).with(Draft.TASK, plain)
                .with(Draft.WHEN, day.map(MessageDraftHandlerImpl::day).orElse("")));
    }

    /** “Gửi email cho Huy rằng mình đồng ý”: bot soạn, người dùng vẫn tự gửi. */
    private Optional<Draft> note(FeatureMessage message) {
        Matcher note = NOTE.matcher(message.folded());
        if (!note.matches()) return Optional.empty();
        int at = note.group(3) != null ? 3 : 1;
        String to = note.group(at) == null ? "" : message.original(note, at);
        String task = note.group(at + 1) == null ? "" : message.original(note, at + 1);
        return Optional.of(Draft.of(DraftKind.NOTE, DraftTone.POLITE).with(Draft.TO, to)
                .with(Draft.TASK, task.isEmpty() ? "" : Character.toUpperCase(task.charAt(0)) + task.substring(1)));
    }

    private FeatureResult mine(FeatureMessage message) {
        var all = saved.findByUserIdOrderByIdDesc(message.userId());
        return FeatureResult.of(DraftCodes.DRAFT_LIST)
                .say(all.isEmpty() ? DraftMessages.LIST_NONE
                : DraftMessages.LIST.formatted(all.stream().limit(DraftConstants.MAX_LISTED).map(MessageDraft::getText)
                .map(DraftMessages.LIST_LINE::formatted).collect(Collectors.joining())));
    }
}
