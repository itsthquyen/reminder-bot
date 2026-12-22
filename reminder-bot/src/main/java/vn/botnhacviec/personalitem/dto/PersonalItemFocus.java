package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;
import static vn.botnhacviec.personalitem.service.PersonalItemService.*;

public record PersonalItemFocus(long id,String step,long version,long expires) {}
