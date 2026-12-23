package vn.botnhacviec.household.dto;

import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.constants.HouseholdRole;
import vn.botnhacviec.household.domain.Household;
import vn.botnhacviec.household.domain.HouseholdEntry;
import vn.botnhacviec.household.domain.HouseholdMember;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Một ví chung mở dưới tên một thành viên. Chỉ HouseholdService tạo được, sau khi đã kiểm quyền,
 * nên cầm được cuốn sổ này nghĩa là người đó đang ở trong ví.
 */
public record HouseholdBook(Household wallet, HouseholdMember me, List<HouseholdMember> members, List<HouseholdEntry> entries) {

    public boolean owner() {
        return me.getRole() == HouseholdRole.OWNER;
    }

    public boolean viewer() {
        return me.getRole() == HouseholdRole.VIEWER;
    }

    public boolean writable() {
        return !viewer() && (!wallet.isLocked() || owner());
    }

    public long sum(HouseholdEntryKind kind) {
        return entries.stream().filter(e -> e.getKind() == kind).mapToLong(HouseholdEntry::getAmount).sum();
    }

    public long balance() {
        return wallet.getOpening() + sum(HouseholdEntryKind.CONTRIBUTION) - sum(HouseholdEntryKind.EXPENSE);
    }

    /** Cộng theo người trả, ai chi nhiều đứng trước. */
    public Map<String, Long> byPayer(HouseholdEntryKind kind, Predicate<HouseholdEntry> when) {
        var totals = new LinkedHashMap<String, Long>();
        entries.stream().filter(e -> e.getKind() == kind && when.test(e)).forEach(e -> totals.merge(e.getPayer(), e.getAmount(), Long::sum));
        var sorted = new LinkedHashMap<String, Long>();
        totals.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }
}
