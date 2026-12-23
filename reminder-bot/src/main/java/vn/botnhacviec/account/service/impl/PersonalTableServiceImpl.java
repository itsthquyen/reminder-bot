package vn.botnhacviec.account.service.impl;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.account.constants.PersonalDataPatterns;
import vn.botnhacviec.account.constants.PersonalTables;
import vn.botnhacviec.account.repository.PersonalTableRepository;
import vn.botnhacviec.account.service.PersonalTableService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.user.dto.AccountsMerged;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

@Service
@Transactional
public class PersonalTableServiceImpl implements PersonalTableService {

    /** Chạy sau các tính năng tự gộp nội dung của mình, ví dụ nhật ký. */
    private static final int LAST = 100;

    private final PersonalTableRepository tables;
    private final CryptoService crypto;

    public PersonalTableServiceImpl(PersonalTableRepository tables, CryptoService crypto) {
        this.tables = tables;
        this.crypto = crypto;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, List<Map<String, Object>>> export(long uid) {
        return tables.export(uid);
    }

    @EventListener
    @Order(LAST)
    public void merged(AccountsMerged accounts) {
        PersonalTables.OWNED.forEach(t -> tables.move(t, accounts.from(), accounts.to()));
        tables.moveShared(accounts.from(), accounts.to());
    }

    @Override
    public void erase(long uid, String name, String replacement) {
        forgetName(uid, name, replacement);
        for (long household : tables.householdsOwnedBy(uid)) {
            var next = tables.householdMembers(household).stream().filter(m -> m != uid).findFirst();
            if (next.isPresent()) tables.handOverHousehold(household, next.get());
            else tables.deleteHousehold(household);
        }
        tables.leaveHouseholds(uid);
        tables.handOverFunds(uid);
        tables.handOverShoppingLists(uid);
        tables.detachFundMember(uid);
        PersonalTables.OWNED.forEach(t -> tables.delete(t, uid));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean stillShared(long uid) {
        return tables.sharedReferences(uid) > 0;
    }

    /** Tên nằm trong ô đã mã hóa nên phải giải ra mới so được. */
    private void forgetName(long uid, String name, String replacement) {
        if (name == null || name.isBlank()) return;
        var word = PersonalDataPatterns.name(name);
        for (var cell : tables.nameCells(uid)) {
            String old = crypto.decryptText(cell.encrypted());
            String clean = word.matcher(old).replaceAll(Matcher.quoteReplacement(replacement));
            if (!clean.equals(old)) tables.rename(cell, crypto.encryptText(clean));
        }
    }
}
