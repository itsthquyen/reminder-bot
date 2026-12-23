package vn.botnhacviec.user.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.conversation.repository.ChatLessonRepository;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.note.repository.NoteRepository;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.user.constants.UserMessages;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.ChannelAccount;
import vn.botnhacviec.user.domain.LinkCode;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.dto.AccountsMerged;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.LinkCodeRepository;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;
import vn.botnhacviec.user.service.UserService;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    /** Giờ tóm tắt buổi sáng mặc định cho người dùng mới. */
    public static final LocalTime DEFAULT_DIGEST = LocalTime.of(7, 0);
    private static final Duration LINK_CODE_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppUserRepository users;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final ChannelAccountRepository accounts;
    private final LinkCodeRepository linkCodes;
    private final ReminderRepository reminders;
    private final TaskRepository tasks;
    private final NoteRepository notes;
    private final ChatLessonRepository lessons;
    private final AccountGuardService guard;
    private final ExpenseConversationService spending;
    private final ExpenseEntryService expenseEntryService;
    private final TimeProvider time;
    private final AppProperties props;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;

    public UserServiceImpl(AppUserRepository users, WorkspaceRepository workspaces, WorkspaceMemberRepository members,
                       ChannelAccountRepository accounts, LinkCodeRepository linkCodes, ReminderRepository reminders,
                       TaskRepository tasks, NoteRepository notes, TimeProvider time, AppProperties props,
                       TransactionTemplate tx, ChatLessonRepository lessons, ExpenseConversationService spending, ExpenseEntryService expenseEntryService,
                       AccountGuardService guard, ApplicationEventPublisher events) {
        this.events = events;
        this.guard = guard;
        this.spending = spending;
        this.expenseEntryService = expenseEntryService;
        this.lessons = lessons;
        this.notes = notes;
        this.users = users;
        this.workspaces = workspaces;
        this.members = members;
        this.accounts = accounts;
        this.linkCodes = linkCodes;
        this.reminders = reminders;
        this.tasks = tasks;
        this.time = time;
        this.props = props;
        this.tx = tx;
    }


    @Override
    public UserContext resolve(Channel channel, String externalUserId, String externalChatId, String displayName) {
        return resolve(IncomingMessage.text(channel, externalUserId, externalChatId, true, displayName, null));
    }

    @Override
    public UserContext resolve(IncomingMessage msg) {
        try {
            return tx.execute(s -> doResolve(msg));
        } catch (DataIntegrityViolationException e) {
            // Hai tin nhắn đầu tiên đến cùng lúc → bên kia đã tạo xong, đọc lại
            return tx.execute(s -> doResolve(msg));
        }
    }

    private UserContext doResolve(IncomingMessage msg) {
        Instant now = time.now();
        var existing = accounts.findByChannelAndExternalUserId(msg.channel(), msg.externalUserId());
        if (existing.isPresent()) {
            ChannelAccount acc = existing.get();
            if (msg.privateChat()) {
                acc.touchInbound(msg.externalChatId(), now);
            }
            if (msg.username() != null) {
                acc.setUsername(msg.username());
            }
            AppUser user = users.findById(acc.getUserId()).orElseThrow();
            String name = msg.displayName();
            if (name != null && !name.isBlank() && !name.equals(user.getDisplayName())) {
                user.setDisplayName(name);
            }
            return new UserContext(user, acc, personalWorkspace(user, now), false);
        }
        // Gặp lần đầu trong nhóm: chưa nhắn riêng được (Telegram: id chat riêng = id người dùng)
        String dmChat = msg.privateChat() ? msg.externalChatId() : msg.externalUserId();
        return create(msg.channel(), msg.externalUserId(), dmChat, msg.displayName(), msg.username(),
                msg.privateChat(), now);
    }

    @Override
    public UserContext resolveMentioned(Channel channel, String externalUserId, String displayName) {
        return tx.execute(s -> accounts.findByChannelAndExternalUserId(channel, externalUserId)
                .map(acc -> {
                    AppUser u = users.findById(acc.getUserId()).orElseThrow();
                    return new UserContext(u, acc, personalWorkspace(u, time.now()), false);
                })
                .orElseGet(() -> create(channel, externalUserId, externalUserId, displayName, null, false, time.now())));
    }

    @Override
    public Optional<ChannelAccount> findByUsername(Channel channel, String username) {
        return accounts.findFirstByChannelAndUsernameIgnoreCase(channel, username);
    }

    private UserContext create(Channel channel, String externalUserId, String chatId, String displayName,
                               String username, boolean dmOpen, Instant now) {
        AppUser user = users.save(new AppUser(displayName, props.defaultTimezone(), DEFAULT_DIGEST, now));
        Workspace ws = personalWorkspace(user, now);
        ChannelAccount acc = new ChannelAccount(user.getId(), channel, externalUserId, chatId, true, now);
        acc.setUsername(username);
        if (dmOpen) {
            acc.touchInbound(chatId, now);
        } else {
            acc.setDmOpen(false);
        }
        acc = accounts.saveAndFlush(acc);
        return new UserContext(user, acc, ws, true);
    }

    private Workspace personalWorkspace(AppUser user, Instant now) {
        return workspaces.findFirstByOwnerIdAndTypeOrderByIdAsc(user.getId(), Workspace.Type.PERSONAL)
                .orElseGet(() -> {
                    Workspace ws = workspaces.save(new Workspace(Workspace.Type.PERSONAL, UserMessages.CA_NHAN,
                            user.getId(), user.getTimezone(), now));
                    members.save(new WorkspaceMember(ws.getId(), user.getId(), WorkspaceMember.Role.OWNER, now));
                    return ws;
                });
    }

    @Override
    public UserContext contextOf(Long userId) {
        return tx.execute(s -> {
            AppUser u = users.findById(userId).orElseThrow();
            ChannelAccount acc = accounts.findByUserIdOrderByPrimaryDescIdAsc(userId).stream().findFirst().orElse(null);
            return new UserContext(u, acc, personalWorkspace(u, time.now()), false);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AppUser> find(Long userId) {
        return users.findById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelAccount> accountsOf(Long userId) {
        return accounts.findByUserIdOrderByPrimaryDescIdAsc(userId);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void updateBriefing(Long userId, LocalTime morning, LocalTime evening) {
        users.findLockedById(userId).orElseThrow().setBriefing(morning, evening);
    }

    @Override
    @Transactional
    public AppUser updateDigest(Long userId, LocalTime digest) {
        AppUser u = users.findById(userId).orElseThrow();
        u.setDigestTime(digest);
        return u;
    }

    @Override
    @Transactional
    public AppUser updateQuiet(Long userId, LocalTime from, LocalTime to) {
        AppUser u = users.findById(userId).orElseThrow();
        u.setQuiet(from, to);
        return u;
    }

    @Transactional
    public void markBlocked(Long accountId) {
        accounts.findById(accountId).ifPresent(a -> a.setBlocked(true));
    }

    @Override
    @Transactional
    public String createLinkCode(Long userId) {
        Instant now = time.now();
        linkCodes.deleteForUserOrExpired(userId, now);
        String code;
        do {
            code = String.format("%06d", RANDOM.nextInt(1_000_000));
        } while (linkCodes.existsById(code));
        linkCodes.save(new LinkCode(code, userId, now.plus(LINK_CODE_TTL)));
        return code;
    }


    @Override
    @Transactional
    public LinkOutcome redeemLinkCode(String code, UserContext current) {
        Instant now = time.now();
        Optional<LinkCode> lc = linkCodes.findById(code.strip()).filter(c -> c.getExpiresAt().isAfter(now));
        if (lc.isEmpty()) {
            return new LinkOutcome.Invalid();
        }
        Long targetId = lc.get().getUserId();
        Long fromId = current.user().getId();
        if (guard.admin(targetId) || guard.admin(fromId) || guard.suspended(targetId) || guard.suspended(fromId)
                || guard.protectedByPin(fromId) || guard.hasPassword(fromId) || guard.usage(fromId) + guard.usage(targetId) > guard.quota())
            return new LinkOutcome.Invalid();
        linkCodes.deleteById(lc.get().getCode());
        if (targetId.equals(fromId)) {
            return new LinkOutcome.AlreadyLinked();
        }
        AppUser target = users.findById(targetId).orElseThrow();
        Workspace targetPersonal = personalWorkspace(target, now);

        for (ChannelAccount a : accounts.findByUserIdOrderByPrimaryDescIdAsc(fromId)) {
            a.moveTo(targetId);
        }
        reminders.moveWorkspace(current.personal().getId(), targetPersonal.getId());
        reminders.moveUser(fromId, targetId);
        tasks.reassignAll(fromId, targetId);
        notes.moveUser(fromId, targetId);
        lessons.moveUser(fromId, targetId);
        expenseEntryService.moveUser(fromId, targetId);
        events.publishEvent(new AccountsMerged(fromId, targetId));
        for (WorkspaceMember m : members.findByUserId(fromId)) {
            if (m.getWorkspaceId().equals(current.personal().getId())) {
                continue;
            }
            if (members.findByWorkspaceIdAndUserId(m.getWorkspaceId(), targetId).isEmpty()) {
                members.save(new WorkspaceMember(m.getWorkspaceId(), targetId, m.getRole(), now));
            }
        }
        return new LinkOutcome.Linked(target);
    }
}
