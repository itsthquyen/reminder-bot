package vn.botnhacviec.bankstatement.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.bankstatement.constants.StatementStatus;
import vn.botnhacviec.bankstatement.domain.StatementImport;
import vn.botnhacviec.bankstatement.domain.StatementLayout;
import vn.botnhacviec.bankstatement.domain.StatementRow;
import vn.botnhacviec.bankstatement.domain.StatementRule;
import vn.botnhacviec.bankstatement.dto.ColumnLayout;
import vn.botnhacviec.bankstatement.dto.CommitSummary;
import vn.botnhacviec.bankstatement.dto.StatementLine;
import vn.botnhacviec.bankstatement.repository.StatementImportRepository;
import vn.botnhacviec.bankstatement.repository.StatementLayoutRepository;
import vn.botnhacviec.bankstatement.repository.StatementRowRepository;
import vn.botnhacviec.bankstatement.repository.StatementRuleRepository;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.bankstatement.utils.MerchantReader;
import vn.botnhacviec.bankstatement.utils.StatementView;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Service
@Transactional
public class StatementImportServiceImpl implements StatementImportService {

    private static final String PAY = "PAY";
    private static final String HASH = "SHA-256";

    private final StatementImportRepository imports;
    private final StatementRowRepository rows;
    private final StatementRuleRepository rules;
    private final StatementLayoutRepository layouts;
    private final LedgerEntryRepository entries;
    private final DebtLedgerService debts;
    private final WalletService wallets;
    private final CryptoService crypto;
    private final TimeProvider time;

    public StatementImportServiceImpl(StatementImportRepository imports, StatementRowRepository rows, StatementRuleRepository rules,
            StatementLayoutRepository layouts,
                                      LedgerEntryRepository entries, DebtLedgerService debts, WalletService wallets, CryptoService crypto, TimeProvider time) {
        this.imports = imports;
        this.rows = rows;
        this.rules = rules;
        this.layouts = layouts;
        this.entries = entries;
        this.debts = debts;
        this.wallets = wallets;
        this.crypto = crypto;
        this.time = time;
    }

    public static String hash(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(HASH).digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ bản nháp

    @Override
    @Transactional(readOnly = true)
    public Optional<StatementImport> sameFile(long userId, String hash) {
        return imports.findByUserIdOrderByIdDesc(userId).stream()
                .filter(i -> i.getFileHash().equals(hash)
                && (i.getStatus() == StatementStatus.DRAFT || i.getStatus() == StatementStatus.COMMITTED)).findFirst();
    }

    @Override
    public StatementImport create(long userId, String hash, List<StatementLine> lines) {
        // Mỗi lúc chỉ duyệt một tệp
        draft(userId).ifPresent(this::cancel);
        var first = lines.stream().map(StatementLine::day).min(Comparator.naturalOrder()).orElseThrow();
        var last = lines.stream().map(StatementLine::day).max(Comparator.naturalOrder()).orElseThrow();
        var statement = imports.save(new StatementImport(userId, hash, first, last, time.now().getEpochSecond()));
        var known = rules.findByUserId(userId);
        var seen = new HashMap<String, Integer>();
        int no = 0;
        for (var line : lines) {
            String trace = String.join("|", Long.toString(userId), line.day().toString(), Long.toString(line.amount()),
                    Boolean.toString(line.outgoing()), ChatLanguage.fold(line.description()));
            // Hai giao dịch y hệt nhau trong một tệp vẫn là hai giao dịch
            int times = seen.merge(trace, 1, Integer::sum);
            var row = new StatementRow(statement.getId(), ++no, line.day(), line.amount(), line.outgoing(), line.description(),
                    MerchantReader.merchant(line.description()), hash((trace + "|" + times).getBytes(StandardCharsets.UTF_8)));
            row.setKind(MerchantReader.kind(line.description(), line.outgoing()));
            row.setCategory(category(row, known));
            if (row.getKind() == StatementRowKind.OWN_TRANSFER) row.setState(StatementRowState.EXCLUDED);
            else if (duplicate(userId, row)) row.setState(StatementRowState.DUPLICATE);
            rows.save(row);
        }
        return statement;
    }

    @Override
    @Transactional(readOnly = true)
    public String suggest(long userId, String description) {
        return suggest(description, rules.findByUserId(userId));
    }

    private static String category(StatementRow row, List<StatementRule> known) {
        return row.isOutgoing() ? suggest(row.getDescription(), known) : null;
    }

    private static String suggest(String description, List<StatementRule> known) {
        String text = ChatLanguage.fold(description);
        return known.stream().filter(r -> text.contains(ChatLanguage.fold(r.getMerchant()))).map(StatementRule::getCategory)
                .reduce((a, b) -> b).orElseGet(() -> MerchantReader.category(description));
    }

    private boolean duplicate(long userId, StatementRow row) {
        return rows.existsByFingerprintAndState(row.getFingerprint(), StatementRowState.DONE)
                || entries.similarExists(userId, row.getAmount(), !row.isOutgoing(), row.getDay()
                        .minusDays(StatementConstants.DUPLICATE_DAYS), row.getDay().plusDays(StatementConstants.DUPLICATE_DAYS));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StatementImport> draft(long userId) {
        return imports.findByUserIdOrderByIdDesc(userId).stream().filter(i -> i.getStatus() == StatementStatus.DRAFT).findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StatementImport> latest(long userId) {
        return imports.findByUserIdOrderByIdDesc(userId).stream().filter(i -> i.getStatus() == StatementStatus.COMMITTED).findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatementRow> rows(StatementImport statement) {
        return rows.findByImportIdOrderByRowNo(statement.getId());
    }

    @Override
    public int change(StatementImport statement, Predicate<StatementRow> which, Consumer<StatementRow> change) {
        var chosen = rows(statement).stream().filter(which).toList();
        chosen.forEach(change);
        rows.saveAll(chosen);
        return chosen.size();
    }

    @Override
    public int categorize(StatementImport statement, long userId, String merchant, String category) {
        String wanted = ChatLanguage.fold(merchant);
        int changed = change(statement, r -> r.isOutgoing() && ChatLanguage.fold(r.getDescription()).contains(wanted), r -> r.setCategory(category));
        entries.changeCategory(userId, rows(statement).stream()
                .filter(r -> r.getEntryId() != null && ChatLanguage.fold(r.getDescription()).contains(wanted)).map(StatementRow::getEntryId)
                .toList(), category);
        return changed;
    }

    @Override
    public void remember(long userId, String merchant, String category) {
        var known = rules.findByUserId(userId).stream().filter(r -> ChatLanguage.fold(r.getMerchant()).equals(ChatLanguage.fold(merchant))).findFirst();
        var rule = known.orElseGet(() -> new StatementRule(userId, merchant, category));
        rule.setCategory(category);
        rules.save(rule);
    }

    @Override
    public void cancel(StatementImport statement) {
        rows.deleteAll(rows(statement));
        statement.setStatus(StatementStatus.CANCELLED);
        imports.save(statement);
    }

    // ------------------------------------------------------------------ ghi vào sổ

    @Override
    public CommitSummary commit(long userId, StatementImport statement, boolean onlySure, LocalDate today) {
        var all = rows(statement);
        Long wallet = wallets.primary(userId);
        int written = 0;
        long spent = 0;
        long received = 0;
        var writtenRows = new ArrayList<StatementRow>();
        for (var row : all) {
            if (!row.ready() || onlySure && StatementView.unknown(row)) continue;
            if (row.getKind() == StatementRowKind.DEBT_PAYMENT) {
                if (payDebt(userId, row)) writtenRows.add(row);
                continue;
            }
            row.setEntryId(write(userId, row, all, wallet));
            writtenRows.add(row);
            written++;
            if (row.isOutgoing()) spent += row.getAmount();
            else if (row.getKind() == StatementRowKind.REFUND) spent -= row.getAmount();
            else received += row.getAmount();
        }
        writtenRows.forEach(r -> r.setState(StatementRowState.DONE));
        rows.saveAll(writtenRows);
        int waiting = onlySure ? (int) all.stream().filter(StatementView::unknown).count() : 0;
        if (waiting == 0) {
            statement.setStatus(StatementStatus.COMMITTED);
            statement.setCommittedAt(time.now().getEpochSecond());
            imports.save(statement);
        }
        return new CommitSummary(written, Math.max(0, spent), received, (int) all.stream()
                .filter(r -> r.getState() == StatementRowState.DUPLICATE || r.getState() == StatementRowState.EXCLUDED).count(), waiting);
    }

    private long write(long userId, StatementRow row, List<StatementRow> all, Long wallet) {
        if (row.getKind() == StatementRowKind.REFUND) {
            var bought = all.stream().filter(r -> r.isOutgoing() && r.getEntryId() != null && r.getAmount() >= row.getAmount()
                    && !r.getDay().isAfter(row.getDay()) && sameShop(r, row)).reduce((a, b) -> b);
            if (bought.isPresent()) return entries.insertRefund(userId, row.getDay(), row.getAmount(), bought.get().getEntryId());
        }
        String label = MerchantReader.category(row.getDescription()) != null ? row.getMerchant() : MerchantReader.withoutNumbers(row.getDescription());
        return entries.insert(userId, row.getDay(), row.getAmount(), crypto.encryptText(label.isBlank() ? row.getMerchant() : label),
                !row.isOutgoing(), row.getCategory(), wallet);
    }

    private static boolean sameShop(StatementRow bought, StatementRow refund) {
        return ChatLanguage.fold(refund.getDescription()).contains(ChatLanguage.fold(bought.getMerchant()));
    }

    /** Mình chuyển đi là trả nợ mình, người khác chuyển tới là họ trả mình. */
    private boolean payDebt(long userId, StatementRow row) {
        if (row.getPerson() == null) return false;
        var debt = debts.side(userId, !row.isOutgoing()).stream()
                .filter(d -> d.amount() > 0 && ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(row.getPerson()))).findFirst();
        debt.ifPresent(d -> debts.change(userId, d.id(), d.revision(), PAY, Math.min(d.amount(), row.getAmount()), row.getDay(), null));
        return debt.isPresent();
    }

    @Override
    public int undo(long userId, StatementImport statement) {
        var written = rows(statement).stream().filter(r -> r.getEntryId() != null).toList();
        int removed = entries.delete(userId, written.stream().map(StatementRow::getEntryId).filter(Objects::nonNull).toList());
        rows.deleteAll(rows(statement));
        statement.setStatus(StatementStatus.UNDONE);
        imports.save(statement);
        return removed;
    }

    // ------------------------------------------------------------------ cột tự chỉ

    @Override
    @Transactional(readOnly = true)
    public Optional<ColumnLayout> layout(long userId) {
        return layouts.findById(userId).map(l -> new ColumnLayout(l.getDateCol(), l.getContentCol(), orNone(l.getOutCol()),
                orNone(l.getInCol()), orNone(l.getAmountCol())));
    }

    private static int orNone(Integer column) {
        return column == null ? -1 : column;
    }

    @Override
    public void saveLayout(long userId, ColumnLayout layout) {
        var saved = layouts.findById(userId).orElseGet(() -> new StatementLayout(userId, layout.date(), layout.content()));
        saved.setDateCol(layout.date());
        saved.setContentCol(layout.content());
        saved.setOutCol(layout.out() < 0 ? null : layout.out());
        saved.setInCol(layout.in() < 0 ? null : layout.in());
        saved.setAmountCol(layout.amount() < 0 ? null : layout.amount());
        layouts.save(saved);
    }
}
