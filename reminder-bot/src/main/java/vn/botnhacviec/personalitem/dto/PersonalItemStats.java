package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

public record PersonalItemStats(long income,long expense,long previousExpense,long forecast,long fixed,long unpaid,long saved,long largest,
        String largestLabel) {}
