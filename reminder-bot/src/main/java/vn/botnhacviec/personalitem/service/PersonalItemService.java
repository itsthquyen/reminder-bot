package vn.botnhacviec.personalitem.service;

import vn.botnhacviec.personalitem.dto.PersonalItemEvent;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemOverview;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.dto.RepeatDecision;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface PersonalItemService {







    String budgetAlerts(long uid, LocalDate date);

    String analysis(long uid);

    LocalDateTime localTime(long uid);

    LocalDate today(long uid);

    PersonalItemView get(long uid,long id);

    List<PersonalItemEvent> events(long uid,long id);

    PersonalItemOverview view(long uid);

    PersonalItemView save(long uid,Long id,PersonalItemInput body);

    PersonalItemView change(long uid,long id,long revision,String action,long amount);

    RepeatDecision repeat(long uid,long reminderId,LocalDate date);

    void undoPayment(long uid,long id,long revision);

    PersonalItemView toggle(long uid,long id,long revision,int line);

    void remove(long uid,long id,long revision);
}
