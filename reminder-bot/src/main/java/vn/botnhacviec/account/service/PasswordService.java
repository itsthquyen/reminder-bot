package vn.botnhacviec.account.service;

import java.security.*;
import java.util.*;

public interface PasswordService {

    record Credentials(String username, String password, String currentPassword, String pin, Boolean remember) {
        public boolean trusted() { return Boolean.TRUE.equals(remember); }
        @Override public String toString() { return "Credentials[redacted]"; }
    }

    String register(Credentials c, String ip);

    String login(Credentials c, String ip);

    String username(long uid);

    void configure(long uid, String session, Credentials c);
}
