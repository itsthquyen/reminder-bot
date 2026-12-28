package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.personalitem.service.ItemReminderService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.constants.PersonalItemMessages;
import vn.botnhacviec.personalitem.repository.PersonalItemRepository;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.service.UserService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;

@Service
public class ItemReminderServiceImpl implements ItemReminderService {

    private final PersonalItemRepository repository;
    private final TimeProvider time;
    private final UserService users;
    private final ReminderService reminders;

    public ItemReminderServiceImpl(PersonalItemRepository repository, TimeProvider time, UserService users,
            ReminderService reminders) {
        this.repository = repository;
        this.time = time;
        this.users = users;
        this.reminders = reminders;
    }

    @Override
    public Long schedule(long uid,String kind,String title,LocalDate due,Integer cycle) {
        var ctx=users.contextOf(uid);
        var now=time.nowIn(ctx.user().zone());
        LocalDateTime at;
        Recurrence rule=null;
        String label;
        switch(kind) {
            case PersonalItemKind.BILL -> {
                rule=Recurrence.monthly(cycle,PersonalItemLimits.MORNING);
                at=rule.nextAfter(now);
                label=PersonalItemMessages.DEN_HAN_THANH_TOAN.formatted(title);
            }
            case PersonalItemKind.HABIT -> {
                if(cycle==null) return null;
                rule=Recurrence.daily(LocalTime.of(cycle,0));
                at=rule.nextAfter(now);
                label=PersonalItemMessages.THOI_QUEN.formatted(title);
            }
            case PersonalItemKind.CONTACT -> {
                if(due==null) return null;
                at=PersonalItemServiceImpl.birthday(due,now.toLocalDate()).atTime(PersonalItemLimits.MORNING);
                if(!at.isAfter(now)) at=MonthDay.from(due).atYear(at.getYear()+1).atTime(PersonalItemLimits.MORNING);
                label=PersonalItemMessages.SINH_NHAT.formatted(title);
            }
            case PersonalItemKind.TASK,PersonalItemKind.GOAL -> {
                if(due==null) return null;
                at=due.atTime(PersonalItemLimits.TASK_TIME);
                if(!at.isAfter(now)) return null;
                label=(kind.equals(PersonalItemKind.TASK)?PersonalItemMessages.HAN_CONG_VIEC:PersonalItemMessages.HAN_TIET_KIEM)+title;
            }
            default -> {return null;}
        }
        var result=reminders.create(ctx,new ParseResult(at,rule,null,label,false,null),label);
        if(result instanceof ReminderService.CreateOutcome.Created c) return c.reminder().getId();
        throw ApiException.badRequest(PersonalItemMessages.KHONG_TAO_DUOC_LICH_HAY);
    }

    @Override
    public void cancel(long uid,Long id) {
        if(id!=null) repository.updateReminderStatusByIdAndUserIdAndStatus(id, uid);
    }
}
