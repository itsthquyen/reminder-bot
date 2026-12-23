package vn.botnhacviec.account.dto;

import org.springframework.web.bind.annotation.*;

import java.util.*;

public record PinDto(String pin, String next, String confirmation) {}
