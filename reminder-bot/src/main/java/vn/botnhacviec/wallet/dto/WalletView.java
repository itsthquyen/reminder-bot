package vn.botnhacviec.wallet.dto;

import java.util.*;

public record WalletView(long id,String name,long opening,long balance,boolean primary,boolean archived) {}
