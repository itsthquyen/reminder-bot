package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EntryInputDto(String label, BigDecimal amount, LocalDate day, Boolean income, Long tripId, Long revision,Long walletId) {}
