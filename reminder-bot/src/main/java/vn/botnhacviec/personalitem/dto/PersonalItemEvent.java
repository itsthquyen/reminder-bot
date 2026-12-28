package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.language.utils.SpendingText.*;

public record PersonalItemEvent(long id,LocalDate day,String kind,long amount) {}
