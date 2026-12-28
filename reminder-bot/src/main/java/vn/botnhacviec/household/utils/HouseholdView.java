package vn.botnhacviec.household.utils;

import vn.botnhacviec.household.constants.HouseholdConstants;
import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.constants.HouseholdMessages;
import vn.botnhacviec.household.domain.HouseholdEntry;
import vn.botnhacviec.household.domain.HouseholdMember;
import vn.botnhacviec.household.dto.HouseholdBook;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

public final class HouseholdView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final long ROUND_TO = 1000;

    private HouseholdView() {
    }

    public static String label(HouseholdEntry entry) {
        return entry.getLabel() != null ? entry.getLabel() : entry.getKind() == HouseholdEntryKind.CONTRIBUTION
                ? HouseholdMessages.CONTRIBUTION_LABEL : HouseholdMessages.NO_LABEL;
    }

    public static String day(HouseholdEntry entry) {
        return DAY.format(entry.getDay());
    }

    public static String names(List<HouseholdMember> members) {
        return members.stream().map(HouseholdMember::getName).collect(Collectors.joining(", "));
    }

    public static String people(Map<String, Long> totals) {
        return totals.entrySet().stream().map(e -> HouseholdMessages.LINE.formatted(e.getKey(), money(e.getValue()))).collect(Collectors.joining());
    }

    /** Mới nhất trước. */
    public static String entries(List<HouseholdEntry> entries, boolean payer) {
        return entries.reversed().stream().limit(HouseholdConstants.SHOWN)
                .map(e -> HouseholdMessages.ENTRY_LINE.formatted(day(e), label(e) + (payer ? " (" + e.getPayer() + ")" : ""),
                (e.getKind() == HouseholdEntryKind.EXPENSE ? "−" : "+") + money(e.getAmount()))).collect(Collectors.joining());
    }

    /** Ai đưa ai bao nhiêu để mọi người chịu như nhau. Ví có tiền góp thì tính theo tiền góp, không thì theo tiền đã trả. */
    public static String settle(HouseholdBook book) {
        boolean given = book.sum(HouseholdEntryKind.CONTRIBUTION) > 0;
        var paid = new LinkedHashMap<String, Long>();
        book.members().forEach(m -> paid.put(m.getName(), 0L));
        book.byPayer(given ? HouseholdEntryKind.CONTRIBUTION : HouseholdEntryKind.EXPENSE, e -> true)
                .forEach((name, amount) -> paid.merge(name, amount, Long::sum));
        if (paid.size() < 2) return HouseholdMessages.SETTLE_ALONE;
        long each = paid.values().stream().mapToLong(Long::longValue).sum() / paid.size();
        var lines = transfers(paid, each);
        return lines.isEmpty() ? HouseholdMessages.SETTLE_EVEN
                : HouseholdMessages.SETTLE.formatted(given ? HouseholdMessages.SETTLE_BY_GIVEN
                : HouseholdMessages.SETTLE_BY_PAID, money(each), String.join("", lines));
    }

    private static List<String> transfers(Map<String, Long> paid, long each) {
        var owes = new ArrayList<>(paid.entrySet().stream().filter(e -> e.getValue() < each).map(e -> new long[]{0, each - e.getValue()}).toList());
        var debtors = paid.entrySet().stream().filter(e -> e.getValue() < each).map(Map.Entry::getKey).toList();
        var lines = new ArrayList<String>();
        int at = 0;
        for (var receiver : paid.entrySet()) {
            long due = receiver.getValue() - each;
            while (due >= ROUND_TO && at < owes.size()) {
                long amount = Math.min(due, owes.get(at)[1]);
                if (amount >= ROUND_TO) lines.add(HouseholdMessages.SETTLE_LINE.formatted(debtors.get(at), receiver.getKey(), money(amount)));
                due -= amount;
                owes.get(at)[1] -= amount;
                if (owes.get(at)[1] < ROUND_TO) at++;
                else if (amount == 0) break;
            }
        }
        return lines;
    }
}
