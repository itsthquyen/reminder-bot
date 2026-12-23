package vn.botnhacviec.wallet.dto;

import org.springframework.web.bind.annotation.*;

import java.util.*;

public record WalletOverviewDto(List<WalletView> wallets,String transfers,String bills,boolean ai) {}
