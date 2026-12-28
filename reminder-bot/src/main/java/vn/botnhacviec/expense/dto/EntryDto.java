package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.dto.EntryPart;

import java.time.LocalDate;
import java.util.List;

public record EntryDto(long id, String label, long amount, LocalDate day, boolean income, Long tripId, String category, long revision,
                    Long refundOf, Long walletId, boolean linked, List<EntryPart> parts) {
    public String getSubcategory() {
        return income || !parts.isEmpty() ? "" : ExpenseCategory.classify(label,category).detail();
    }
}
