package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.constants.PersonalItemWords;
import vn.botnhacviec.personalitem.dto.Answer;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemTurn;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemRecordDialogue;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.personalitem.service.PersonalItemTalkService;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class PersonalItemRecordDialogueImpl implements PersonalItemRecordDialogue {

    private final PersonalItemTalkService talk;
    private final PersonalItemService book;
    private final VietnameseTimeParser parser;

    public PersonalItemRecordDialogueImpl(PersonalItemTalkService talk, PersonalItemService book, VietnameseTimeParser parser) {
        this.talk = talk;
        this.book = book;
        this.parser = parser;
    }

    @Override
    public Optional<Answer> handle(PersonalItemTurn t) {
        if(t.question() || PersonalItemConversationPatterns.KHONG_CHUA_DUNG_GHI.matcher(t.f()).matches()) return Answer.notMine();
        return remember(t).or(() -> birthday(t)).or(() -> newProject(t)).or(() -> completeTask(t)).or(() -> bill(t)).or(() -> goalChange(t));
    }

    /** Nhớ, sửa hoặc quên một điều về mình và người quen. */
    private Optional<Answer> remember(PersonalItemTurn t) {
        var fact=PersonalItemConversationPatterns.NGUOI_YEU_BAN_THAN.matcher(t.f());
        if(fact.matches() && !ChatLanguage.sensitive(t.text()) && !MoneyIntent.money(t.f())
                && !PersonalItemConversationPatterns.NAY_NO_DO.matcher(t.f()).matches()) {
            String label=fact.group(1)!=null?t.text().substring(0,
                    fact.end(1)):fact.group(2)!=null?PersonalItemConversationMessages.SO_THICH:fact.group(
                            3)!=null?PersonalItemConversationMessages.GIO_LAM_VIEC:PersonalItemConversationMessages.NGAY_NHAN_LUONG;
            var existing=talk.find(t.uid(),PersonalItemKind.MEMORY,label);
            if(existing!=null) return Answer.of(PersonalItemConversationMessages.DA_CO_MUC_DE_SUA.formatted(label, label));
            return Answer.of(talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(PersonalItemKind.MEMORY,label,t.text().substring(fact.start(5),fact.end(5)),null,null,null,null,
                    null,null,null),null));
        }
        var changeMemory=PersonalItemConversationPatterns.CAP_NHAT_BO_NHO.matcher(t.f());
        if(changeMemory.matches()) {
            var old=talk.find(t.uid(),PersonalItemKind.MEMORY,changeMemory.group(1));
            if(old==null) return Answer.of(PersonalItemConversationMessages.KHONG_CO_THONG_TIN_NAY);
            if(ChatLanguage.sensitive(t.text())) return Answer.of(PersonalItemConversationMessages.KHONG_LUU_THONG_TIN_BAO);
            return Answer.of(talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(PersonalItemKind.MEMORY,old.title(),t.text().substring(changeMemory.start(2)),null,null,null,null,
                    null,null,old.revision()),old.id()));
        }
        if(t.f().startsWith(PersonalItemWords.QUEN_THONG_TIN_)) {
            PersonalItemView item=talk.find(t.uid(),PersonalItemKind.MEMORY,t.f().substring("quen thong tin ".length()));
            return Answer.of(item==null?PersonalItemConversationMessages.KHONG_THAY_THONG_TIN_NAY:talk.pending(t.uid(),t.account(),item,
                    PersonalItemCodes.DELETE,0));
        }
        var info=PersonalItemConversationPatterns.NHO_GIUP_TOI_HAY.matcher(t.f());
        if(info.matches()) {
            if(ChatLanguage.sensitive(t.text())) return Answer.of(PersonalItemConversationMessages.KHONG_DUNG_BO_NHO_CA);
            String type=info.group(1).equals(PersonalItemWords.THEM_LIEN_HE)? PersonalItemKind.CONTACT:PersonalItemKind.MEMORY;
            String name=t.text().substring(info.start(2),info.end(2));
            var old=talk.find(t.uid(),type,name);
            if(old!=null) return Answer.of(PersonalItemConversationMessages.DA_CO_MUC_HAY_SUA.formatted(old.id()));
            return Answer.of(talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(type,name,t.text().substring(info.start(3)),null,null,null,null,null,null,null),null));
        }
        return Optional.empty();
    }

    /** Lưu sinh nhật. */
    private Optional<Answer> birthday(PersonalItemTurn t) {
        var birthday=PersonalItemConversationPatterns.SINH_NHAT_LA_NGAY.matcher(t.f());
        if(birthday.matches()) {
            String who=t.text().substring(birthday.start(1),birthday.end(1));
            String resolved = talk.person(t.uid(),who,t.ctx());
            if (resolved != null) who = resolved;
            else if (PersonalItemConversationPatterns.CUA_CO_AY_ANH.matcher(birthday.group(1)).matches())
                return Answer.of(PersonalItemConversationMessages.BAN_MUON_LUU_SINH_NHAT);
            var old=talk.find(t.uid(),PersonalItemKind.CONTACT,who);
            var day=LocalDate.of(PersonalItemLimits.ANY_YEAR,Integer.parseInt(birthday.group(3)),Integer.parseInt(birthday.group(2)));
            if(old!=null
                    && old.due()!=null) return Answer.of(PersonalItemConversationMessages.DA_LUU_SUA_NGAY_TREN.formatted(talk.describe(old,
                    book.today(t.uid()))));
            return Answer.of(talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(PersonalItemKind.CONTACT,who,old==null?"":old.detail(),day,null,null,null,null,null,
                    old==null?null:old.revision()),old==null?null:old.id()));
        }
        return Optional.empty();
    }

    /** Tạo dự án kèm danh sách việc, thêm việc vào dự án đang mở. */
    private Optional<Answer> newProject(PersonalItemTurn t) {
        var listed=PersonalItemConversationPatterns.TAO_DU_AN_GOM.matcher(t.f());
        if(listed.matches() && (t.text().equals(ChatLanguage.fold(t.text())) || PersonalItemConversationPatterns.GOM_CAC_VIEC.matcher(t.text()).matches())) {
            String title=t.text().substring(listed.start(1),listed.end(1));
            var works=Arrays.stream(PersonalItemConversationPatterns.VA.split(t.text().substring(listed.start(2)))).map(String::strip)
                    .filter(w->!w.isEmpty()).toList();
            if(works.size()>PersonalItemLimits.MAX_NEW_TASKS) return Answer.of(PersonalItemConversationMessages.MOI_LAN_TAO_TOI_DA);
            if(talk.find(t.uid(),PersonalItemKind.PROJECT,
                    title)!=null) return Answer.of(PersonalItemConversationMessages.DA_CO_DU_AN_NHAN.formatted(title, title));
            String done=talk.saved(t.uid(),t.account(),new PersonalItemInput(PersonalItemKind.PROJECT,title,"",null,null,null,null,null,null,null),null);
            var root=talk.find(t.uid(),PersonalItemKind.PROJECT,title);
            if(root==null) return Answer.of(done);
            for(String work:works) talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(PersonalItemKind.TASK,work,"",null,root.id(),null,2,null,null,null),null);
            talk.focus(t.uid(),t.account(),root,PersonalItemCodes.OPEN);
            return Answer.of(PersonalItemConversationMessages.DA_TAO_DU_AN_VOI.formatted(title, works.size(),
                    talk.list(talk.tasks(t.uid(),root.id()),book.today(t.uid()))));
        }
        if(t.f().startsWith(PersonalItemWords.TAO_DU_AN_)) return Answer.of(talk.saved(t.uid(),t.account(),
                new PersonalItemInput(PersonalItemKind.PROJECT,t.text().substring("tao du an ".length()),"",null,null,null,null,null,null,
                null),null));
        if(t.f().startsWith(PersonalItemWords.THEM_VIEC_) || t.f().startsWith(PersonalItemWords.THEM_CONG_VIEC_)) {
            if(t.ctx()==null) return Answer.of(PersonalItemConversationMessages.HAY_MO_DU_AN_TRUOC);
            var current=book.get(t.uid(),t.ctx().id());
            Long parent=current.kind().equals(PersonalItemKind.PROJECT)?Long.valueOf(current.id()):current.parent();
            if(parent==null) return Answer.of(PersonalItemConversationMessages.HAY_MO_DU_AN_TRUOC_2);
            String title=t.text().substring(t.f().startsWith(PersonalItemWords.THEM_VIEC_)?10:15);
            LocalDate date=null;
            int at=ChatLanguage.fold(title).lastIndexOf(" han ");
            if(at>=0) {
                var parsed=parser.parse(PersonalItemConversationMessages.CONG_VIEC.formatted(title.substring(at+5)),book.localTime(t.uid()));
                if(!parsed.ok()) return Answer.of(PersonalItemConversationMessages.CHUA_RO_HAN_VI_DU);
                date=parsed.eventAt().toLocalDate();
                title=title.substring(0,at);
            }
            return Answer.of(talk.saved(t.uid(),t.account(),new PersonalItemInput(PersonalItemKind.TASK,title,"",date,parent,null,2,null,null,null),null));
        }
        return Optional.empty();
    }

    /** Đánh dấu xong việc thứ mấy trong dự án đang mở. */
    private Optional<Answer> completeTask(PersonalItemTurn t) {
        var complete=PersonalItemConversationPatterns.VIEC_THU_DAU_TIEN.matcher(t.f());
        if(t.ctx()!=null && complete.matches()) {
            var current=book.get(t.uid(),t.ctx().id());
            Long parent=current.kind().equals(PersonalItemKind.PROJECT)?Long.valueOf(current.id()):current.parent();
            if(parent==null) return Answer.of(PersonalItemConversationMessages.MO_DU_AN_TRUOC_NHE);
            int index=switch(complete.group(1)){case PersonalItemWords.DAU_TIEN,
                    PersonalItemWords.NHAT ->1;case PersonalItemWords.HAI ->2;case PersonalItemWords.BA ->3;default->Integer.parseInt(complete.group(1));};
            var tasks=talk.tasks(t.uid(),parent);
            if(tasks.size()<index) return Answer.of(PersonalItemConversationMessages.DU_AN_KHONG_CO_VIEC);
            var task=tasks.get(index-1);
            return Answer.of(talk.pending(t.uid(),t.account(),task,PersonalItemCodes.DONE,0));
        }
        return Optional.empty();
    }

    /** Thêm và đóng hóa đơn định kỳ. */
    private Optional<Answer> bill(PersonalItemTurn t) {
        var monthly=PersonalItemConversationPatterns.MOI_THANG_NGAY_TOI.matcher(t.f());
        if(monthly.matches()) return Answer.of(talk.saved(t.uid(),t.account(),
                new PersonalItemInput(PersonalItemKind.BILL,t.text().substring(monthly.start(2),monthly.end(2)),"",null,null,null,null,
                talk.amount(monthly.group(3)),Integer.valueOf(monthly.group(1)),null),null));
        var bill=PersonalItemConversationPatterns.THEM_HOA_DON_MOI.matcher(t.f());
        if(bill.matches()) return Answer.of(talk.saved(t.uid(),t.account(),
                new PersonalItemInput(PersonalItemKind.BILL,t.text().substring(bill.start(1),bill.end(1)),"",null,null,null,null,
                talk.amount(bill.group(2)),Integer.valueOf(bill.group(3)),null),null));
        var pay=PersonalItemConversationPatterns.TOI_MINH_DA_DONG.matcher(t.f());
        if(pay.matches()) {
            var item=talk.find(t.uid(),PersonalItemKind.BILL,pay.group(1));
            if(item!=null) return Answer.of(talk.pending(t.uid(),t.account(),item,PersonalItemCodes.PAY,0));
        }
        if(PersonalItemConversationPatterns.THEM_HOA_DON_MOI_2.matcher(t.f()).matches() && !t.f().contains(PersonalItemWords.SAU_TRONG_)
                && !t.f().contains(PersonalItemWords.NHAC))
            return Answer.of(PersonalItemConversationMessages.CHUA_LUU_VI_DU_THEM);
        return Optional.empty();
    }

    /** Tạo mục tiêu, góp hoặc rút quỹ, lập và ghi thói quen. */
    private Optional<Answer> goalChange(PersonalItemTurn t) {
        var goal=PersonalItemConversationPatterns.TAO_MUC_TIEU_TOI.matcher(t.f());
        if(goal.matches()) return Answer.of(talk.saved(t.uid(),t.account(),
                new PersonalItemInput(PersonalItemKind.GOAL,t.text().substring(goal.start(1),goal.end(1)),"",
                book.today(t.uid()).plusMonths(Integer.parseInt(goal.group(3))),null,null,null,talk.amount(goal.group(2)),null,null),null));
        var contribution=PersonalItemConversationPatterns.TOI_MINH_VUA_GOP.matcher(t.f());
        if(contribution.matches()) {
            PersonalItemView goalItem=talk.find(t.uid(),PersonalItemKind.GOAL,contribution.group(3));
            if(goalItem==null) return Answer.of(PersonalItemConversationMessages.KHONG_THAY_QUY_NAY_CHUA);
            return Answer.of(talk.pending(t.uid(),t.account(),goalItem,contribution.group(1)
                    .equals(PersonalItemWords.RUT)?PersonalItemCodes.WITHDRAW:PersonalItemCodes.ADD,talk.amount(contribution.group(2))));
        }
        var habit=PersonalItemConversationPatterns.THEO_DOI_THOI_QUEN.matcher(t.f());
        if(habit.matches()) return Answer.of(talk.saved(t.uid(),t.account(),
                new PersonalItemInput(PersonalItemKind.HABIT,t.text().substring(habit.start(1),habit.end(1)),"",null,null,null,null,null,
                habit.group(2)==null?null:Integer.valueOf(habit.group(2)),null),null));
        var log=PersonalItemConversationPatterns.HOM_NAY_TOI_DA.matcher(t.f());
        if(log.matches() && !MoneyIntent.money(t.f()) || t.ctx()!=null && t.f().equals("hom nay xong roi")) {
            PersonalItemView item=t.ctx()!=null && t.f()
                    .equals("hom nay xong roi")?book.get(t.uid(),t.ctx().id()):talk.find(t.uid(),PersonalItemKind.HABIT,log.group(1));
            if(item!=null && item.kind().equals(PersonalItemKind.HABIT)) {
                var done=book.change(t.uid(),item.id(),item.revision(),PersonalItemCodes.LOG,0);
                talk.focus(t.uid(),t.account(),done,PersonalItemCodes.OPEN);
                return Answer.of(talk.describe(done,book.today(t.uid())));
            }
        }
        return Answer.notMine();
    }
}
