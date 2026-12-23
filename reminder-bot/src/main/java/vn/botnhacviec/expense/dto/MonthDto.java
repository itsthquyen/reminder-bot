package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;

public record MonthDto(String month,long income,long expense) {}
