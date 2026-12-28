package vn.botnhacviec.household.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.household.constants.HouseholdConstants;
import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.constants.HouseholdRole;
import vn.botnhacviec.household.domain.Household;
import vn.botnhacviec.household.domain.HouseholdEntry;
import vn.botnhacviec.household.domain.HouseholdInvite;
import vn.botnhacviec.household.domain.HouseholdMember;
import vn.botnhacviec.household.dto.HouseholdBook;
import vn.botnhacviec.household.repository.HouseholdEntryRepository;
import vn.botnhacviec.household.repository.HouseholdInviteRepository;
import vn.botnhacviec.household.repository.HouseholdMemberRepository;
import vn.botnhacviec.household.repository.HouseholdRepository;
import vn.botnhacviec.household.service.HouseholdService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class HouseholdServiceImpl implements HouseholdService {

    private static final String HASH = "SHA-256";

    private final HouseholdRepository households;
    private final HouseholdMemberRepository members;
    private final HouseholdInviteRepository invites;
    private final HouseholdEntryRepository entries;
    private final TimeProvider time;
    private final SecureRandom random = new SecureRandom();

    public HouseholdServiceImpl(HouseholdRepository households, HouseholdMemberRepository members, HouseholdInviteRepository invites,
            HouseholdEntryRepository entries, TimeProvider time) {
        this.households = households;
        this.members = members;
        this.invites = invites;
        this.entries = entries;
        this.time = time;
    }

    // ------------------------------------------------------------------ mở ví, có kiểm quyền

    @Override
    @Transactional(readOnly = true)
    public Optional<HouseholdBook> open(long userId, long householdId) {
        return members.findByHouseholdIdAndUserId(householdId, userId).map(this::book);
    }

    private HouseholdBook book(HouseholdMember me) {
        long id = me.getHouseholdId();
        return new HouseholdBook(households.findById(id).orElseThrow(), me, members.findByHouseholdIdOrderById(id), entries.findByHouseholdIdOrderById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HouseholdBook> current(long userId) {
        return members.findByUserIdOrderByUsedAtDescIdDesc(userId).stream().findFirst().map(this::book);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HouseholdBook> named(long userId, String name) {
        String wanted = ChatLanguage.fold(name);
        return members.findByUserIdOrderByUsedAtDescIdDesc(userId).stream().map(this::book)
                .filter(b -> ChatLanguage.fold(b.wallet().getName()).equals(wanted)).findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HouseholdBook> writesTo(long userId) {
        return members.findByUserIdOrderByUsedAtDescIdDesc(userId).stream().filter(HouseholdMember::isWritesDefault).findFirst().map(this::book);
    }

    /** Người đã bị cho ra khỏi ví giữa chừng thì cuốn sổ đang cầm hết giá trị. */
    private void require(HouseholdBook book) {
        if (members.findByHouseholdIdAndUserId(book.wallet().getId(), book.me().getUserId()).isEmpty()) throw new IllegalStateException("no longer a member");
    }

    // ------------------------------------------------------------------ tạo, mời, vào

    @Override
    public HouseholdBook create(long userId, String person, String name) {
        long now = time.now().toEpochMilli();
        var wallet = households.save(new Household(name.length() > HouseholdConstants.MAX_NAME
                ? name.substring(0, HouseholdConstants.MAX_NAME) : name, userId, now));
        return book(members.save(new HouseholdMember(wallet.getId(), userId, person, HouseholdRole.OWNER, now)));
    }

    private static String hash(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(HASH).digest(code.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public String invite(HouseholdBook book, HouseholdRole role) {
        require(book);
        String letters = HouseholdConstants.CODE_LETTERS;
        String code = random.ints(HouseholdConstants.CODE_LENGTH, 0, letters.length()).mapToObj(i -> String.valueOf(letters.charAt(i)))
                .collect(Collectors.joining());
        invites.save(new HouseholdInvite(book.wallet().getId(), hash(code), role, time.now().plus(HouseholdConstants.INVITE_FOR).getEpochSecond()));
        return code;
    }

    @Override
    public int revokeInvites(HouseholdBook book) {
        require(book);
        var open = invites.findByHouseholdIdAndClosedFalse(book.wallet().getId());
        open.forEach(i -> i.setClosed(true));
        invites.saveAll(open);
        return open.size();
    }

    @Override
    public Optional<HouseholdBook> join(long userId, String person, String code) {
        var invite = invites.findByCodeHashAndClosedFalse(hash(code)).filter(i -> i.getExpiresAt() > time.now().getEpochSecond());
        if (invite.isEmpty()) return Optional.empty();
        long id = invite.get().getHouseholdId();
        var already = open(userId, id);
        if (already.isPresent()) return already;
        if (members.findByHouseholdIdOrderById(id).size() >= HouseholdConstants.MAX_MEMBERS) return Optional.empty();
        invite.get().setClosed(true);
        invites.save(invite.get());
        return Optional.of(book(members.save(new HouseholdMember(id, userId, person, invite.get().getRole(), time.now().toEpochMilli()))));
    }

    // ------------------------------------------------------------------ ghi

    @Override
    public HouseholdEntry add(HouseholdBook book, HouseholdEntryKind kind, long amount, String label, String category, LocalDate day, String payer) {
        require(book);
        if (!book.writable()) throw new IllegalStateException("read only");
        changeMember(book, book.me(), m -> m.setUsedAt(time.now().toEpochMilli()));
        return entries.save(new HouseholdEntry(book.wallet().getId(), kind, amount, label, category, day, book.me().getUserId(), book.me()
                .getName(), payer == null ? book.me().getName() : payer));
    }

    private void requireEntry(HouseholdBook book, HouseholdEntry entry) {
        require(book);
        if (!entry.getHouseholdId().equals(book.wallet().getId())) throw new IllegalStateException("not in this wallet");
    }

    @Override
    public void changeEntry(HouseholdBook book, HouseholdEntry entry, Consumer<HouseholdEntry> change) {
        requireEntry(book, entry);
        change.accept(entry);
        entries.save(entry);
    }

    @Override
    public void deleteEntry(HouseholdBook book, HouseholdEntry entry) {
        requireEntry(book, entry);
        entries.delete(entry);
    }

    @Override
    public void change(HouseholdBook book, Consumer<Household> change) {
        require(book);
        change.accept(book.wallet());
        households.save(book.wallet());
    }

    @Override
    public void changeMember(HouseholdBook book, HouseholdMember member, Consumer<HouseholdMember> change) {
        require(book);
        change.accept(member);
        members.save(member);
    }

    @Override
    public void writeBy(long userId, HouseholdBook book) {
        var mine = members.findByUserIdOrderByUsedAtDescIdDesc(userId);
        mine.forEach(m -> m.setWritesDefault(book != null && m.getHouseholdId().equals(book.wallet().getId())));
        members.saveAll(mine);
    }

    // ------------------------------------------------------------------ rời, giao quyền, giải tán

    @Override
    public void remove(HouseholdBook book, HouseholdMember member) {
        require(book);
        members.delete(member);
        // Mã đang chờ có thể đã đưa cho người vừa rời
        invites.findByHouseholdIdAndClosedFalse(book.wallet().getId()).forEach(i -> i.setClosed(true));
    }

    @Override
    public void handOver(HouseholdBook book, HouseholdMember next) {
        change(book, w -> w.setOwnerId(next.getUserId()));
        changeMember(book, next, m -> m.setRole(HouseholdRole.OWNER));
        changeMember(book, book.me(), m -> m.setRole(HouseholdRole.MEMBER));
    }

    @Override
    public void disband(HouseholdBook book) {
        require(book);
        long id = book.wallet().getId();
        entries.deleteAll(entries.findByHouseholdIdOrderById(id));
        invites.deleteAll(invites.findByHouseholdIdAndClosedFalse(id));
        members.deleteAll(members.findByHouseholdIdOrderById(id));
        members.flush();
        households.delete(book.wallet());
    }

    @Override
    public List<HouseholdMember> others(HouseholdBook book) {
        return book.members().stream().filter(m -> !m.getUserId().equals(book.me().getUserId())).toList();
    }
}
