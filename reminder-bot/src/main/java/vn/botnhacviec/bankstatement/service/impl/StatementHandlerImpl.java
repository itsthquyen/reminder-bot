package vn.botnhacviec.bankstatement.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.bankstatement.constants.StatementCodes;
import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.constants.StatementMessages;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.bankstatement.constants.StatementWords;
import vn.botnhacviec.bankstatement.dto.ColumnLayout;
import vn.botnhacviec.bankstatement.dto.StatementTable;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.bankstatement.service.StatementReviewDialogue;
import vn.botnhacviec.bankstatement.utils.SpreadsheetReader;
import vn.botnhacviec.bankstatement.utils.StatementTableParser;
import vn.botnhacviec.bankstatement.utils.StatementView;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.transferqr.constants.Bank;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.bankstatement.constants.StatementPatterns.*;

/** Nhận tệp sao kê và các câu hỏi quanh nó. Phần duyệt từng dòng nằm ở StatementReviewDialogue. */
@Service
public class StatementHandlerImpl implements FeatureHandler {

    private static final byte[] OLD_OFFICE = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0};

    private final StatementImportService statements;
    private final StatementReviewDialogue review;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public StatementHandlerImpl(StatementImportService statements, StatementReviewDialogue review, FeatureContextService contexts, WhenReader when) {
        this.statements = statements;
        this.review = review;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.BANK_STATEMENT;
    }

    // ------------------------------------------------------------------ nhận tệp

    @Override
    public Optional<FeatureResult> receive(FeatureMessage message, String fileName, byte[] data) {
        boolean waiting = contexts.current(message.accountId()).filter(c -> c.kind() == kind()).isPresent()
                || START.matcher(message.folded()).matches() || message.folded().contains(StatementWords.SAO_KE);
        boolean spreadsheet = SPREADSHEET.matcher(fileName).matches();
        if (!spreadsheet) {
            if (!waiting) return Optional.empty();
            return Optional.of(FeatureResult.ask(OLD_SPREADSHEET.matcher(fileName).matches() ? StatementMessages.OLD_EXCEL
                    : PDF.matcher(fileName).matches() ? StatementMessages.NEED_EXCEL : StatementMessages.NOT_STATEMENT));
        }
        if (data.length > StatementConstants.MAX_BYTES) return Optional.of(FeatureResult.ask(StatementMessages.TOO_BIG));
        if (startsWith(data, OLD_OFFICE)) return Optional.of(FeatureResult.ask(StatementMessages.OLD_EXCEL));
        StatementTable table;
        try {
            table = StatementTableParser.parse(SpreadsheetReader.read(fileName, data), statements.layout(message.userId()).orElse(null));
        } catch (SpreadsheetReader.UnreadableException e) {
            return waiting ? Optional.of(FeatureResult.ask(StatementMessages.BROKEN)) : Optional.empty();
        }
        // Bảng tính khác gửi vào để cất thì trả lại cho phần lưu tài liệu
        if (!table.recognized()) return waiting ? Optional.of(unknownColumns(message, table)) : Optional.empty();
        if (table.lines().isEmpty()) return waiting ? Optional.of(FeatureResult.ask(StatementMessages.NO_ROWS)) : Optional.empty();
        return Optional.of(open(message, table, StatementImportServiceImpl.hash(data)));
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) if (i >= data.length || data[i] != prefix[i]) return false;
        return true;
    }

    private FeatureResult unknownColumns(FeatureMessage message, StatementTable table) {
        contexts.open(message.accountId(), kind(), StatementConstants.WAIT_FILE_STEP, "");
        return FeatureResult.ask(StatementMessages.NO_COLUMNS.formatted(table.titles().isEmpty() ? ""
                : StatementMessages.TITLES_SEEN.formatted(String.join(", ", table.titles()))));
    }

    private FeatureResult open(FeatureMessage message, StatementTable table, String hash) {
        var same = statements.sameFile(message.userId(), hash);
        if (same.isPresent()) {
            var statement = same.get();
            boolean waiting = statement.getCommittedAt() == null;
            contexts.open(message.accountId(), kind(), waiting ? StatementConstants.DRAFT_STEP : StatementConstants.DONE_STEP, "");
            return FeatureResult.of(StatementCodes.STATEMENT_DUPLICATE_FILE)
                    .say(waiting ? StatementMessages.FILE_WAITING.formatted(StatementView.preview(statement, statements.rows(statement)))
                    : StatementMessages.FILE_KNOWN.formatted(StatementView.day(
                            LocalDate.ofInstant(Instant.ofEpochSecond(statement.getCommittedAt()), message.context().user().zone()))));
        }
        var from = wantedFrom(message);
        var draft = statements.create(message.userId(), hash, table.lines());
        from.ifPresent(day -> statements.change(draft, r -> r.getDay().isBefore(day), r -> r.setState(StatementRowState.EXCLUDED)));
        contexts.open(message.accountId(), kind(), StatementConstants.DRAFT_STEP, "");
        return FeatureResult.of(StatementCodes.STATEMENT_PREVIEW).say(StatementView.preview(draft, statements.rows(draft)));
    }

    // ------------------------------------------------------------------ câu nói

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (WHAT.matcher(said).matches()) return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_HELP).say(StatementMessages.HELP));
        if (RESUME.matcher(said).matches()) return Optional.of(resume(message));
        if (!START.matcher(said).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), StatementConstants.WAIT_FILE_STEP, Bank.in(said).map(Bank::label).orElse(""));
        String bank = Bank.in(said).map(b -> StatementMessages.START_BANK.formatted(b.label())).orElse("");
        return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_START).say(StatementMessages.START.formatted(StatementConstants.MAX_ROWS, bank)));
    }

    private FeatureResult resume(FeatureMessage message) {
        var draft = statements.draft(message.userId());
        if (draft.isEmpty()) return FeatureResult.ask(StatementMessages.NO_DRAFT);
        contexts.open(message.accountId(), kind(), StatementConstants.DRAFT_STEP, "");
        return FeatureResult.of(StatementCodes.STATEMENT_PREVIEW).say(StatementView.preview(draft.get(), statements.rows(draft.get())));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return handle(message).or(() -> help(message, context)).or(() -> columns(message)).or(() -> review.answer(message, context))
                .or(() -> startDay(message, context));
    }

    /** Nói ngày bắt đầu trước khi gửi tệp thì nhớ lại, có tệp mới lọc. */
    private Optional<FeatureResult> startDay(FeatureMessage message, FeatureContext context) {
        Matcher from = FROM_DAY.matcher(message.folded());
        if (!context.at(StatementConstants.WAIT_FILE_STEP) || !from.matches()) return Optional.empty();
        return when.date(message.original(from, 1), message.now()).map(day -> {
            contexts.open(message.accountId(), kind(), StatementConstants.WAIT_FILE_STEP, bank(context) + StatementConstants.SEPARATOR + day);
            return FeatureResult.of(StatementCodes.STATEMENT_FILTER).with(ResultFields.FROM, day)
                    .say(StatementMessages.FROM_SAVED.formatted(StatementView.day(day)));
        });
    }

    private static String bank(FeatureContext context) {
        int at = context.value().indexOf(StatementConstants.SEPARATOR);
        return at < 0 ? context.value() : context.value().substring(0, at);
    }

    private Optional<LocalDate> wantedFrom(FeatureMessage message) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(StatementConstants.WAIT_FILE_STEP)
                && c.value().contains(StatementConstants.SEPARATOR))
                .map(c -> LocalDate.parse(c.value().substring(c.value().indexOf(StatementConstants.SEPARATOR) + 1)));
    }

    private Optional<FeatureResult> help(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        var help = FeatureResult.of(StatementCodes.STATEMENT_HELP);
        if (WHERE.matcher(said).matches()) {
            String bank = context.at(StatementConstants.WAIT_FILE_STEP) ? bank(context) : "";
            return Optional.of(help.with(ResultFields.TOPIC, "download").with(ResultFields.BANK, bank.isEmpty() ? null : bank)
                    .say(StatementMessages.HELP_DOWNLOAD.formatted(bank.isEmpty() ? StatementMessages.ANY_BANK : " " + bank)));
        }
        if (PASSWORD.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "password").say(StatementMessages.HELP_PASSWORD));
        if (PRIVACY.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "privacy").say(StatementMessages.HELP_PRIVACY));
        if (WHICH_COLUMN.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "columns").say(StatementMessages.HELP_COLUMNS));
        return ON_WEB.matcher(said).matches() ? Optional.of(help.with(ResultFields.TOPIC, "web").say(StatementMessages.HELP_WEB)) : Optional.empty();
    }

    /** “Cột ngày A, nội dung C, tiền ra D, tiền vào E”. */
    private Optional<FeatureResult> columns(FeatureMessage message) {
        Matcher m = COLUMNS.matcher(message.folded());
        if (!m.matches()) return Optional.empty();
        var old = statements.layout(message.userId()).orElse(new ColumnLayout(-1, -1, -1, -1, -1));
        var layout = new ColumnLayout(column(m.group(1), old.date()), column(m.group(2), old.content()), column(m.group(3), -1),
                column(m.group(4), -1), column(m.group(5), -1));
        if (!layout.usable()) return Optional.of(FeatureResult.ask(StatementMessages.NO_COLUMNS.formatted("")));
        statements.saveLayout(message.userId(), layout);
        return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_COLUMNS).say(StatementMessages.LAYOUT_SAVED));
    }

    private static int column(String letters, int otherwise) {
        return letters == null ? otherwise : SpreadsheetReader.columnOf(letters);
    }
}
