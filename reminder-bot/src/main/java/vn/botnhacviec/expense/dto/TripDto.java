package vn.botnhacviec.expense.dto;

import org.springframework.web.bind.annotation.*;

public record TripDto(long id, String title, boolean active) {}
