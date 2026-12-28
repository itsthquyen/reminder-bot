package vn.botnhacviec.expense.dto;

import java.util.*;

public record InterpretedTransactions(List<InterpretedLine> lines,String source,String error) {}
