package vn.botnhacviec.household.service;

import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.constants.HouseholdRole;
import vn.botnhacviec.household.domain.Household;
import vn.botnhacviec.household.domain.HouseholdEntry;
import vn.botnhacviec.household.domain.HouseholdMember;
import vn.botnhacviec.household.dto.HouseholdBook;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Ví dùng chung. Đây là cửa kiểm quyền duy nhất: muốn đọc hay ghi đều phải có HouseholdBook,
 * mà HouseholdBook chỉ mở được cho người đang ở trong ví.
 */
public interface HouseholdService {

    /** Rỗng nếu người này không ở trong ví. */
    Optional<HouseholdBook> open(long userId, long householdId);

    /** Ví chung dùng gần nhất. */
    Optional<HouseholdBook> current(long userId);

    Optional<HouseholdBook> named(long userId, String name);

    /** Ví đang được đặt làm nơi ghi mặc định. */
    Optional<HouseholdBook> writesTo(long userId);

    HouseholdBook create(long userId, String person, String name);

    /** Tạo mã mời dùng một lần. Mã chỉ trả về đúng lần này, trong dữ liệu chỉ còn dấu vết. */
    String invite(HouseholdBook book, HouseholdRole role);

    int revokeInvites(HouseholdBook book);

    /** Rỗng nếu mã sai, đã dùng, hết hạn hoặc ví đã đủ người. */
    Optional<HouseholdBook> join(long userId, String person, String code);

    HouseholdEntry add(HouseholdBook book, HouseholdEntryKind kind, long amount, String label, String category, LocalDate day, String payer);

    void changeEntry(HouseholdBook book, HouseholdEntry entry, Consumer<HouseholdEntry> change);

    void deleteEntry(HouseholdBook book, HouseholdEntry entry);

    void change(HouseholdBook book, Consumer<Household> change);

    void changeMember(HouseholdBook book, HouseholdMember member, Consumer<HouseholdMember> change);

    /** Ghi thẳng vào ví này, hoặc trở về ví riêng khi book là null. */
    void writeBy(long userId, HouseholdBook book);

    void remove(HouseholdBook book, HouseholdMember member);

    void handOver(HouseholdBook book, HouseholdMember next);

    void disband(HouseholdBook book);

    List<HouseholdMember> others(HouseholdBook book);
}
