package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

public record PersonalItemView(long id,String kind,String title,String detail,LocalDate due,Long parent,Long blockedBy,
                   String stage,int priority,long amount,Integer cycleDay,long revision,Long reminder,
                   long progress,int streak,int days,boolean logged,LocalDate created) {}
