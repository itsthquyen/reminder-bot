package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemWords;
import vn.botnhacviec.personalitem.dto.Answer;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemTurn;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemConversationRepository;
import vn.botnhacviec.personalitem.service.PersonalItemQuestionDialogue;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.personalitem.service.PersonalItemTalkService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class PersonalItemQuestionDialogueImpl implements PersonalItemQuestionDialogue {

    private final PersonalItemTalkService talk;
    private final PersonalItemService book;
    private final PersonalItemConversationRepository repository;

    public PersonalItemQuestionDialogueImpl(PersonalItemTalkService talk, PersonalItemService book, PersonalItemConversationRepository repository) {
        this.talk = talk;
        this.book = book;
        this.repository = repository;
    }

    @Override
    public Optional<Answer> handle(PersonalItemTurn t) {
        return view(t).or(() -> moneyReport(t)).or(() -> memoryQuestion(t)).or(() -> goalAndHabit(t)).or(() -> preference(t))
                .or(() -> personQuestion(t)).or(() -> project(t));
    }

    /** Xem một mục hoặc cả danh sách theo loại. */
    private Optional<Answer> view(PersonalItemTurn t) {
        if(t.f().equals("/sotay") || t.f()
                .equals(PersonalItemWords.SO_TAY_CA_NHAN))
                    return Answer.of(PersonalItemConversationMessages.ANH_KEM_OCR_VOICE_TIENG.formatted(PersonalItemConversationPatterns.HELP));
        if(t.f().startsWith("/") || PersonalItemConversationPatterns.GHI_CHU_LUU_NOTE.matcher(t.f()).matches()) return Answer.notMine();
        if(PersonalItemConversationPatterns.XEM_MUC_XOA_CA.matcher(t.f()).matches()) {
            PersonalItemView item=book.get(t.uid(),Long.parseLong(t.f().substring(t.f().indexOf('#')+1)));
            if(t.f().startsWith(PersonalItemWords.XOA) && !t.question()) return Answer.of(talk.pending(t.uid(),t.account(),item,PersonalItemCodes.DELETE,0));
            talk.focus(t.uid(),t.account(),item,PersonalItemCodes.OPEN);
            return Answer.of(talk.describe(item,book.today(t.uid())));
        }
        String kind=switch(t.f()) {
            case PersonalItemWords.BAN_NHO_GI_VE_TOI,PersonalItemWords.BAN_DANG_NHO_NHUNG_GI_VE_TOI,PersonalItemWords.BO_NHO_CUA_TOI,
                    PersonalItemWords.XEM_BO_NHO ->PersonalItemKind.MEMORY;
            case PersonalItemWords.DANH_BA,PersonalItemWords.DANH_SACH_SINH_NHAT,PersonalItemWords.LIEN_HE_CUA_TOI ->PersonalItemKind.CONTACT;
            case PersonalItemWords.DU_AN_CUA_TOI,PersonalItemWords.DANH_SACH_DU_AN ->PersonalItemKind.PROJECT;
            case PersonalItemWords.HOA_DON_THANG_NAY,PersonalItemWords.CAC_KHOAN_CO_DINH,PersonalItemWords.HOA_DON_DINH_KY ->PersonalItemKind.BILL;
            case PersonalItemWords.MUC_TIEU_CUA_TOI,PersonalItemWords.CAC_QUY_TIET_KIEM,PersonalItemWords.TIEN_DO_TIET_KIEM ->PersonalItemKind.GOAL;
            case PersonalItemWords.THONG_KE_THOI_QUEN,PersonalItemWords.THOI_QUEN_CUA_TOI,PersonalItemWords.DANH_SACH_THOI_QUEN ->PersonalItemKind.HABIT;
            case PersonalItemWords.TAI_LIEU_CUA_TOI,PersonalItemWords.DANH_SACH_TAI_LIEU ->PersonalItemKind.DOCUMENT;
            default->null;
        };
        if(kind!=null) {
            var v=book.view(t.uid());
            return Answer.of(talk.list(v.items().stream().filter(i->i.kind().equals(kind)).toList(),v.today()));
        }
        return Optional.empty();
    }

    /** So sánh, báo cáo tài chính, tìm tài liệu. */
    private Optional<Answer> moneyReport(PersonalItemTurn t) {
        if (PersonalItemConversationPatterns.COMPARE.matcher(t.f()).matches()) {
            var stats = book.view(t.uid()).stats();
            long diff = stats.expense() - stats.previousExpense();
            return Answer.of(PersonalItemConversationMessages.THANG_NAY_CHI_CUNG_KY.formatted(money(stats.expense()),
                    (diff == 0 ? PersonalItemConversationMessages.BANG :
                    PersonalItemConversationMessages.SO_VOI.formatted((diff > 0 ? PersonalItemConversationMessages.NHIEU_HON
                            : PersonalItemConversationMessages.IT_HON) + money(Math.abs(diff)))), money(stats.previousExpense())));
        }
        if(t.f().equals(PersonalItemWords.BAO_CAO_TAI_CHINH) || t.f().equals(PersonalItemWords.PHAN_TICH_TAI_CHINH_THANG_NAY)) {
            var stats=book.view(t.uid()).stats();
            return Answer.of(PersonalItemConversationMessages.THANG_NAY_THU_CHI_CUNG.formatted(money(stats.income()),
                    money(stats.expense()), money(stats.previousExpense()), money(stats.forecast()), money(stats.fixed()),
                    money(stats.unpaid()), money(stats.saved()),
                    (stats.largest()>0?PersonalItemConversationMessages.KHOAN_CHI_GOC_LON_NHAT.formatted(stats.largestLabel(),
                    money(stats.largest())):"")));
        }
        if(t.f().startsWith(PersonalItemWords.TIM_TAI_LIEU_)) { 
            var v=book.view(t.uid());
            return Answer.of(talk.list(v.items().stream().filter(i->i.kind().equals(PersonalItemKind.DOCUMENT))
                    .filter(i->ChatLanguage.fold(i.title()+" "+book.get(t.uid(),i.id()).detail()).contains(t.f().substring(13))).toList(),v.today()));
        }
        return Optional.empty();
    }

    /** Hỏi lại lịch lương, giờ làm, sở thích của mình. */
    private Optional<Answer> memoryQuestion(PersonalItemTurn t) {
        if(PersonalItemConversationPatterns.BAO_GIO_KHI_NAO.matcher(t.f()).matches()) {
            boolean salary=t.f().contains(PersonalItemWords.LUONG);
            PersonalItemView stored=talk.find(t.uid(),PersonalItemKind.MEMORY,
                    salary?PersonalItemConversationMessages.NGAY_NHAN_LUONG:PersonalItemConversationMessages.GIO_LAM_VIEC);
            if(stored==null) return Answer.of(PersonalItemConversationMessages.CHUA_CO_THONG_TIN_NAY);
            if(salary && PersonalItemConversationPatterns.ROUTE_PATTERN_3.matcher(stored.detail()).matches()) {
                int day=Integer.parseInt(stored.detail());
                var date=book.today(t.uid());
                var month=YearMonth.from(date);
                var next=month.atDay(Math.min(day,month.lengthOfMonth()));
                if(next.isBefore(date)) {
                    month=month.plusMonths(1);
                    next=month.atDay(Math.min(day,month.lengthOfMonth()));
                }
                return Answer.of(PersonalItemConversationMessages.DU_KIEN_NHAN_LUONG_THEO.formatted(DAY.format(next)));
            }
            return Answer.of(talk.describe(stored,book.today(t.uid())));
        }
        if(PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG.matcher(t.f()).matches()) {
            var item=talk.find(t.uid(),PersonalItemKind.MEMORY,PersonalItemConversationMessages.SO_THICH);
            if(item!=null) return Answer.of(talk.describe(item,book.today(t.uid())));
        }
        return Optional.empty();
    }

    /** Hỏi tiến độ quỹ, góp thêm vào quỹ đang mở, đếm thói quen trong tuần. */
    private Optional<Answer> goalAndHabit(PersonalItemTurn t) {
        if(PersonalItemConversationPatterns.XEM_TIEN_DO_QUY.matcher(t.f()).matches()) {
            var goal=talk.find(t.uid(),PersonalItemKind.GOAL,PersonalItemConversationPatterns.XEM_TIEN_DO_QUY_2.matcher(t.f()).replaceFirst(""));
            if(goal==null) return Answer.of(PersonalItemConversationMessages.CHUA_CO_MUC_TIEU_NAY);
            talk.focus(t.uid(),t.account(),goal,PersonalItemCodes.OPEN);
            return Answer.of(talk.describe(goal,book.today(t.uid())));
        }
        if(t.ctx()!=null && t.f().startsWith(PersonalItemWords.GOP_THEM_) && !t.question()) {
            PersonalItemView current=book.get(t.uid(),t.ctx().id());
            if(current.kind().equals(PersonalItemKind.GOAL)) return Answer.of(talk.pending(t.uid(),t.account(),current,
                    PersonalItemCodes.ADD,talk.amount(t.f().substring(9))));
        }
        if(t.f().startsWith(PersonalItemWords.TUAN_NAY_) && PersonalItemConversationPatterns.MAY_HOM_NGAY_BAO.matcher(t.f()).matches()) {
            LocalDate today=book.today(t.uid()),monday=today.minusDays(today.getDayOfWeek().getValue()-1);
            var habits=book.view(t.uid()).items().stream()
                    .filter(i->i.kind().equals(PersonalItemKind.HABIT) && (" "+t.f()+" ").contains(" "+ChatLanguage.fold(i.title())+" "))
                    .toList();
            if(habits.size()!=1) return Answer.of(PersonalItemConversationMessages.GHI_RO_TEN_THOI_QUEN);
            var h=habits.getFirst();
            LocalDate start=h.created().isAfter(monday)?h.created():monday;
            long completed=repository.countPersonalEventByItemIdAndEventDay(h.id(), start, today);
            return Answer.of(PersonalItemConversationMessages.TUAN_NAY_DA_THUC_HIEN.formatted(h.title(), completed,
                    (ChronoUnit.DAYS.between(start,today)+1-completed)));
        }
        return Optional.empty();
    }

    /** Sở thích của người quen, gợi ý quà. */
    private Optional<Answer> preference(PersonalItemTurn t) {
        var gift = PersonalItemConversationPatterns.GIFT.matcher(t.f());
        var like = PersonalItemConversationPatterns.LIKE.matcher(t.f());
        if (gift.matches() || like.matches() && !PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG_2.matcher(like.group(1)).matches()
                && !t.f().contains(PersonalItemWords.SAU_THICH_CUA_)
                && !PersonalItemConversationPatterns.NHO_GIUP_HAY_GHI.matcher(t.f()).matches()) {
            String key = gift.matches() ? gift.group(1) : like.group(1);
            String name = talk.person(t.uid(),key,t.ctx());
            if (name == null) {
                if (gift.matches() || PersonalItemConversationPatterns.CO_AY_ANH_BAN_2.matcher(key).matches())
                    return Answer.of(PersonalItemConversationMessages.BAN_DANG_NOI_DEN_AI);
                return Answer.notMine();
            }
            PersonalItemView preference = talk.find(t.uid(),PersonalItemKind.MEMORY,PersonalItemConversationPatterns.PREF + name);
            if (gift.matches() || PersonalItemConversationPatterns.GI_NHUNG_CAI.matcher(like.group(2)).matches()) {
                PersonalItemView contact = talk.find(t.uid(),PersonalItemKind.CONTACT,name);
                if (preference == null) return Answer.of(PersonalItemConversationMessages.MINH_CHUA_BIET_SO_THICH.formatted(name));
                talk.focus(t.uid(),t.account(),preference,PersonalItemCodes.OPEN);
                String answer = PersonalItemConversationMessages.THICH.formatted(name, preference.detail());
                if (gift.matches()) answer += PersonalItemConversationMessages.BAN_CO_THE_CHON_QUA.formatted(preference.detail());
                if (contact != null && contact.due() != null) {
                    answer += PersonalItemConversationMessages.SINH_NHAT_NGAY.formatted(name, DAY.format(contact.due()));
                    if (gift.matches() && contact.due().isAfter(book.today(t.uid()).plusDays(2))) {
                        var date = contact.due().minusDays(2);
                        answer += PersonalItemConversationMessages.DE_NHAC_TRUOC_2_NGAY.formatted(date.getDayOfMonth(), date.getMonthValue(), name);
                    }
                }
                return Answer.of(answer);
            }
            if (t.question() || ChatLanguage.sensitive(t.text()) || MoneyIntent.money(t.f()) || ChatLanguage.negative(t.text())
                    || PersonalItemConversationPatterns.NEU_CHUA_KHONG_CO.matcher(t.f()).matches()) return Answer.notMine();
            if (preference != null) return Answer.of(PersonalItemConversationMessages.DA_CO_SO_THICH_DE.formatted(PersonalItemConversationPatterns.PREF, name));
            return Answer.of(talk.saved(t.uid(),t.account(),
                    new PersonalItemInput(PersonalItemKind.MEMORY,PersonalItemConversationPatterns.PREF + name,t.text()
                    .substring(like.start(2),like.end(2)),
                    null,null,null,null,null,null,null),null));
        }
        return Optional.empty();
    }

    /** Hỏi sinh nhật và thông tin đã nhớ. */
    private Optional<Answer> personQuestion(PersonalItemTurn t) {
        var recall=PersonalItemConversationPatterns.CON_BAO_LAU_DEN.matcher(t.f());
        if(recall.matches() && !PersonalItemConversationPatterns.ROUTE_PATTERN_2.matcher(t.f()).matches()) {
            String name = talk.person(t.uid(),recall.group(1),t.ctx());
            var item = name == null ? null : talk.find(t.uid(),PersonalItemKind.CONTACT,name);
            if (item != null) talk.focus(t.uid(),t.account(),item,PersonalItemCodes.OPEN);
            return Answer.of(item==null?PersonalItemConversationMessages.CHUA_CO_NGAY_SINH_NHAT:talk.describe(item,book.today(t.uid())));
        }
        if(PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG_3.matcher(t.f()).matches()) {
            String key=t.f().contains(PersonalItemWords.THICH)?PersonalItemConversationMessages.SO_THICH:PersonalItemConversationPatterns.TOI.split(t.f())[0];
            var item=talk.find(t.uid(),PersonalItemKind.MEMORY,key);
            if (item != null) talk.focus(t.uid(),t.account(),item,PersonalItemCodes.OPEN);
            return Answer.of(item==null?PersonalItemConversationMessages.MINH_CHUA_CO_THONG_TIN:talk.describe(item,book.today(t.uid())));
        }
        var lookup=PersonalItemConversationPatterns.CUA_TOI_MINH_LA.matcher(t.f());
        if(lookup.matches()) {
            var item=talk.find(t.uid(),PersonalItemKind.MEMORY,lookup.group(1));
            if(item!=null) return Answer.of(talk.describe(item,book.today(t.uid())));
        }
        return Optional.empty();
    }

    /** Tiến độ dự án. */
    private Optional<Answer> project(PersonalItemTurn t) {
        var project=PersonalItemConversationPatterns.TIEN_DO_DU_AN.matcher(t.f());
        if(project.matches() || t.ctx()!=null && PersonalItemConversationPatterns.TIEN_DO_SAO_ROI.matcher(t.f()).matches()) {
            PersonalItemView root=project.matches() && !t.f()
                    .equals(PersonalItemWords.DU_AN_DUOC_BAO_NHIEU_PHAN_TRAM_ROI)?talk.find(t.uid(),PersonalItemKind.PROJECT,
                    project.group(1)):t.ctx()==null?null:book.get(t.uid(),t.ctx().id());
            if(root!=null && root.kind().equals(PersonalItemKind.TASK)) root=book.get(t.uid(),root.parent());
            if(root==null || !root.kind().equals(PersonalItemKind.PROJECT)) return Answer.of(PersonalItemConversationMessages.CHON_DU_AN_BANG_MO);
            var tasks=talk.tasks(t.uid(),root.id());
            long done=tasks.stream().filter(i->i.stage().equals(PersonalItemCodes.DONE)).count();
            talk.focus(t.uid(),t.account(),root,PersonalItemCodes.OPEN);
            return Answer.of(root.title()+" · "+done+"/"+tasks.size()+" · "+(tasks.isEmpty()?0:Math.round(
                    done*100.0/tasks.size()))+"%\n"+talk.list(tasks,book.today(t.uid())));
        }
        return Optional.empty();
    }
}
