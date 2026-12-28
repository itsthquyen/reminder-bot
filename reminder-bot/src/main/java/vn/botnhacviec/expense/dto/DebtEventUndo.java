package vn.botnhacviec.expense.dto;

import java.util.*;

public record DebtEventUndo(long event,long debt,long before,long after,long version,String name) {}
