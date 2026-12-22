package vn.botnhacviec.personalitem.service;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface PersonalItemService {

    record Input(String kind,String title,String detail,LocalDate due,Long parent,Long blockedBy,
                        Integer priority,Long amount,Integer cycleDay,Long revision) {}

    record Item(long id,String kind,String title,String detail,LocalDate due,Long parent,Long blockedBy,
                       String stage,int priority,long amount,Integer cycleDay,long revision,Long reminder,
                       long progress,int streak,int days,boolean logged,LocalDate created) {}

    record Stats(long income,long expense,long previousExpense,long forecast,long fixed,long unpaid,long saved,long largest,String largestLabel) {}

    record View(LocalDate today,List<Item> items,Stats stats) {}

    record Event(long id,LocalDate day,String kind,long amount) {}

    record Repeat(LocalDate birthday,boolean skip) {}

    String budgetAlerts(long uid, LocalDate date);

    String analysis(long uid);

    LocalDateTime localTime(long uid);

    LocalDate today(long uid);

    Item get(long uid,long id);

    List<Event> events(long uid,long id);

    View view(long uid);

    Item save(long uid,Long id,Input body);

    Item change(long uid,long id,long revision,String action,long amount);

    Repeat repeat(long uid,long reminderId,LocalDate date);

    void undoPayment(long uid,long id,long revision);

    Item toggle(long uid,long id,long revision,int line);

    void remove(long uid,long id,long revision);
}
