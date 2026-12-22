package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BudgetInputDto(String category,LocalDate month,BigDecimal amount,Long expectedId) {}
