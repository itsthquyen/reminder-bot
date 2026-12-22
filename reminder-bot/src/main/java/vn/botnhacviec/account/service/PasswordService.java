package vn.botnhacviec.account.service;

import vn.botnhacviec.account.dto.CredentialsDto;

import java.security.*;
import java.util.*;

public interface PasswordService {


    String register(CredentialsDto c, String ip);

    String login(CredentialsDto c, String ip);

    String username(long uid);

    void configure(long uid, String session, CredentialsDto c);
}
