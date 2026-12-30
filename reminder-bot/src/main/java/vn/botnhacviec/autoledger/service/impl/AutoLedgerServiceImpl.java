package vn.botnhacviec.autoledger.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.autoledger.constants.AutoSource;
import vn.botnhacviec.autoledger.dto.AutoDraft;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.autoledger.dto.LedgerMatch;
import vn.botnhacviec.autoledger.repository.AutoEntryRepository;
import vn.botnhacviec.autoledger.repository.AutoLedgerSettingRepository;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.autoledger.utils.SameEntry;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
@Transactional
public class AutoLedgerServiceImpl implements AutoLedgerService {

    private final AutoEntryRepository entries;
    private final AutoLedgerSettingRepository settings;
    private final LedgerEntryRepository ledger;
    private final WalletService wallets;
    private final CryptoService crypto;
    private final AccountGuardService guard;

    public AutoLedgerServiceImpl(AutoEntryRepository entries, AutoLedgerSettingRepository settings, LedgerEntryRepository ledger, WalletService wallets,
            CryptoService crypto, AccountGuardService guard) {
        this.entries = entries;
        this.settings = settings;
        this.ledger = ledger;
        this.wallets = wallets;
        this.crypto = crypto;
        this.guard = guard;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean bankOn(long userId) {
        return settings.bankOn(userId);
    }

    @Override
    public void turnBank(long userId, boolean on) {
        settings.saveBank(userId, on);
    }

    @Override
    public long write(long userId, AutoDraft draft) {
        guard.lockRow(userId);
        LocalDate day = draft.day();
        var typed = typedNear(userId, draft);
        var sameDay = sameDay(typed, draft);
        if (sameDay.isPresent()) {
            entries.insert(userId, sameDay.get().id(), AutoSource.BANK, draft.bank(), false, true, null, null);
            return sameDay.get().id();
        }
        var near = fixedNear(userId, draft);
        var fixed = fixed(near, draft);
        if (fixed.isPresent()) {
            entries.saveOnBank(fixed.get().id(), draft.bank());
            return fixed.get().id();
        }
        long entry = ledger.insert(userId, day, draft.amount(), crypto.encryptText(draft.label()), draft.income(), draft.category(), wallets.primary(userId));
        entries.insert(userId, entry, AutoSource.BANK, draft.bank(), true, true, closest(typed, near), null);
        return entry;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean knows(long userId, AutoDraft draft) {
        return sameDay(typedNear(userId, draft), draft).isPresent() || fixed(fixedNear(userId, draft), draft).isPresent();
    }

    private List<LedgerMatch> typedNear(long userId, AutoDraft draft) {
        return entries.findTyped(userId, draft.amount(), draft.income(), draft.day().minusDays(AutoLedgerConstants.NEAR_DAYS),
                draft.day().plusDays(AutoLedgerConstants.NEAR_DAYS));
    }

    private static Optional<LedgerMatch> sameDay(List<LedgerMatch> typed, AutoDraft draft) {
        return typed.stream().filter(t -> t.day().equals(draft.day()) && SameEntry.typed(t.label(), draft.label(), draft.category())).findFirst();
    }

    private List<LedgerMatch> fixedNear(long userId, AutoDraft draft) {
        return draft.income() ? List.of() : entries.findFixed(userId, draft.amount(), draft.day().minusDays(AutoLedgerConstants.FIXED_DAYS),
                draft.day().plusDays(AutoLedgerConstants.FIXED_DAYS));
    }

    private static Optional<LedgerMatch> fixed(List<LedgerMatch> near, AutoDraft draft) {
        return near.stream().filter(f -> SameEntry.fixed(f.label(), draft.label(), draft.amount())).findFirst();
    }

    /** Khoản bằng tiền gần đó mà không dám ghép, để hỏi trong bảng buổi tối. */
    private static Long closest(List<LedgerMatch> typed, List<LedgerMatch> fixed) {
        return Stream.concat(typed.stream(), fixed.stream()).map(LedgerMatch::id).findFirst().orElse(null);
    }

    @Override
    public List<AutoRow> joinTyped(long userId, LocalDate today) {
        guard.lockRow(userId);
        List<AutoRow> joined = new ArrayList<>();
        for (AutoRow auto : entries.findBankedSince(userId, today.minusDays(AutoLedgerConstants.LOOK_BACK_DAYS))) {
            if (auto.itemId() != null) continue;
            var typed = entries.findTyped(userId, auto.amount(), auto.income(), auto.day(), auto.day()).stream().findFirst();
            if (typed.isEmpty()) continue;
            if (!SameEntry.typed(typed.get().label(), auto.label(), auto.category())) {
                if (auto.toldOn() == null) entries.saveTwin(auto.entryId(), typed.get().id());
                continue;
            }
            replace(userId, auto, typed.get().id());
            joined.add(auto);
        }
        return joined;
    }

    @Override
    public void merge(long userId, AutoRow auto, long typedId) {
        guard.lockRow(userId);
        replace(userId, auto, typedId);
    }

    /** Khoản gõ tay thay cho khoản tự ghi, vì tên người dùng đặt dễ hiểu hơn nội dung ngân hàng ghi. */
    private void replace(long userId, AutoRow auto, long typedId) {
        ledger.deleteOne(userId, auto.entryId());
        entries.delete(userId, typedId);
        entries.insert(userId, typedId, AutoSource.BANK, auto.bank(), false, true, null, auto.toldOn());
    }

    @Override
    public void withdraw(long userId, long entryId) {
        guard.lockRow(userId);
        var row = entries.find(userId, entryId);
        if (row.isEmpty()) return;
        if (row.get().byBot() && row.get().itemId() == null) ledger.deleteOne(userId, entryId);
        else entries.delete(userId, entryId);
    }
}
