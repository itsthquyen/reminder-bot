package vn.botnhacviec.account.dto;

import java.security.*;
import java.util.*;

public record CredentialsDto(String username, String password, String currentPassword, String pin, Boolean remember) {
    public boolean trusted() { return Boolean.TRUE.equals(remember); }
    @Override public String toString() { return "CredentialsDto[redacted]"; }
}
