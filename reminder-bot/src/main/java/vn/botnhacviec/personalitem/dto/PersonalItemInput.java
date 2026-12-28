package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

public record PersonalItemInput(String kind,String title,String detail,LocalDate due,Long parent,Long blockedBy,
                    Integer priority,Long amount,Integer cycleDay,Long revision) {}
