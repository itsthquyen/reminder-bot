package vn.botnhacviec.account.dto;

import org.springframework.web.bind.annotation.*;

import java.util.*;

public record AdminAccountDto(long id,String name,boolean suspended,String created,String last,long used) {}
