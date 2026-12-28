package vn.botnhacviec.expense.dto;

import java.util.*;

public record EditableEntry(long id,String label,long amount,long revision,boolean income,Long trip) {}
