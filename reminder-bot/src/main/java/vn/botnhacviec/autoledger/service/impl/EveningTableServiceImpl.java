package vn.botnhacviec.autoledger.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.autoledger.constants.AutoLedgerMessages;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.autoledger.repository.AutoEntryRepository;
import vn.botnhacviec.autoledger.repository.AutoLedgerSettingRepository;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.autoledger.service.EveningNote;
import vn.botnhacviec.autoledger.service.EveningTableService;
import vn.botnhacviec.autoledger.utils.EveningView;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class EveningTableServiceImpl implements EveningTableService {

    private static final Logger log = LoggerFactory.getLogger(EveningTableServiceImpl.class);

    private final AutoEntryRepository entries;
    private final AutoLedgerSettingRepository settings;
    private final AutoLedgerService ledger;
    private final List<EveningNote> notes;
    private final BudgetService budgets;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public EveningTableServiceImpl(AutoEntryRepository entries, AutoLedgerSettingRepository settings, AutoLedgerService ledger, List<EveningNote> notes,
            BudgetService budgets, UserNotificationService notifications, AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.entries = entries;
        this.settings = settings;
        this.ledger = ledger;
        this.notes = notes;
        this.budgets = budgets;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    public int sendDue() {
        var waiting = new TreeSet<>(entries.findUsersWithUntold());
        waiting.addAll(settings.findBankOn());
        int sent = 0;
        for (long userId : waiting) {
            var user = users.findById(userId);
            if (user.isEmpty()) continue;
            LocalDateTime now = time.nowIn(user.get().zone());
            if (now.toLocalTime().isBefore(AutoLedgerConstants.TABLE_AT)) continue;
            if (sent(userId, now.toLocalDate())) sent++;
        }
        return sent;
    }

    /** Một người bị lỗi thì vẫn gửi cho người khác. */
    private boolean sent(long userId, LocalDate today) {
        try {
            // Giành quyền trước khi gửi, để khởi động lại hay chạy hai tiến trình cũng không gửi hai lần
            var message = transactions.execute(tx -> settings.claimTable(userId, today) ? prepare(userId, today) : null);
            return message != null && notifications.send(userId, message, FeatureKind.AUTO_LEDGER, AutoLedgerConstants.TABLE_STEP, today.toString());
        } catch (RuntimeException e) {
            log.error("Không gửi được bảng buổi tối cho người dùng {}", userId, e);
            return false;
        }
    }

    /** Null khi hôm nay không có gì để nói. */
    private OutgoingMessage prepare(long userId, LocalDate today) {
        ledger.joinTyped(userId, today);
        entries.saveTold(userId, today);
        String moved = notes.stream().map(n -> n.take(userId)).flatMap(Optional::stream).collect(Collectors.joining());
        var rows = entries.findTold(userId, today);
        String extra = moved + warnings(userId, rows, today);
        if (rows.stream().anyMatch(r -> r.byBot())) return EveningView.table(rows, today, today, extra);
        return extra.isEmpty() ? null : OutgoingMessage.of(AutoLedgerMessages.NOTHING + extra);
    }

    /** Khoản tự ghi không có tin trả lời ngay, nên cảnh báo hạn mức nằm ở đây. Mỗi hạn mức một dòng. */
    private String warnings(long userId, List<AutoRow> rows, LocalDate today) {
        var lines = new LinkedHashSet<String>();
        rows.stream().filter(r -> r.byBot() && !r.income()).map(AutoRow::group).distinct()
                .forEach(group -> budgets.warning(userId, today, group, group).lines().filter(l -> !l.isBlank()).forEach(lines::add));
        return lines.isEmpty() ? "" : "\n\n" + String.join("\n", lines);
    }

    @Override
    public Optional<OutgoingMessage> of(long userId, LocalDate day, LocalDate today) {
        return Optional.of(entries.findTold(userId, day)).filter(rows -> rows.stream().anyMatch(r -> r.byBot()))
                .map(rows -> EveningView.table(rows, day, today, ""));
    }

    @Override
    public Optional<OutgoingMessage> latest(long userId, LocalDate today) {
        var fresh = entries.findUntold(userId);
        if (fresh.stream().anyMatch(r -> r.byBot())) return Optional.of(EveningView.table(fresh, today, today, ""));
        return entries.findLastTable(userId).flatMap(day -> of(userId, day, today));
    }
}
