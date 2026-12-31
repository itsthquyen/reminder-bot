package vn.botnhacviec.usualentry.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.messaging.service.PinnedMenuRows;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.usualentry.service.UsualEntryService;
import vn.botnhacviec.usualentry.utils.UsualEntryView;

import java.util.ArrayList;
import java.util.List;

/** Khoản quen trên bàn phím menu. Chat đang khóa vẫn dùng được /start và /help, nên lúc đó không để lộ khoản nào. */
@Service
public class UsualMenuRowsImpl implements PinnedMenuRows {

    private final UsualEntryService usual;
    private final ChannelAccountRepository accounts;
    private final AppUserRepository users;
    private final AccountGuardService guard;
    private final TimeProvider time;

    public UsualMenuRowsImpl(UsualEntryService usual, ChannelAccountRepository accounts, AppUserRepository users,
            AccountGuardService guard, TimeProvider time) {
        this.usual = usual;
        this.accounts = accounts;
        this.users = users;
        this.guard = guard;
        this.time = time;
    }

    @Override
    public List<List<String>> rows(long accountId) {
        if (guard.chatLocked(accountId)) return List.of();
        return accounts.findById(accountId).flatMap(account -> users.findById(account.getUserId())).map(this::rows).orElse(List.of());
    }

    private List<List<String>> rows(AppUser user) {
        var texts = usual.pinned(user.getId(), time.nowIn(user.zone()));
        int width = UsualEntryView.perRow(texts);
        List<List<String>> rows = new ArrayList<>();
        for (int at = 0; at < texts.size(); at += width) rows.add(texts.subList(at, Math.min(at + width, texts.size())));
        return rows;
    }
}
