package vn.botnhacviec.wallet.dto;

import org.springframework.web.bind.annotation.*;

import java.util.*;

public record WalletRequestDto(String text,Long walletId) {}
