package vn.botnhacviec.personalitem.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.constants.PersonalItemWords;
import vn.botnhacviec.personalitem.dto.Answer;
import vn.botnhacviec.personalitem.dto.PersonalItemFocus;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemTurn;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemConversationRepository;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.personalitem.service.PersonalItemQuestionDialogue;
import vn.botnhacviec.personalitem.service.PersonalItemRecordDialogue;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.personalitem.service.PersonalItemTalkService;

import java.time.DateTimeException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class PersonalItemConversationServiceImpl implements PersonalItemConversationService {
    private final PersonalItemTalkService talk;
    private final PersonalItemQuestionDialogue questions;
    private final PersonalItemRecordDialogue records;
    private final PersonalItemService book;
    private final PersonalItemConversationRepository repository;
    private final TransactionTemplate tx;
    private final CryptoService crypto;
    private final AccountGuardService guard;
    public PersonalItemConversationServiceImpl(PersonalItemService book, PersonalItemConversationRepository repository,
            TransactionTemplate tx, CryptoService crypto,
            AccountGuardService guard, PersonalItemTalkService talk, PersonalItemQuestionDialogue questions, PersonalItemRecordDialogue records) {
        this.questions = questions;
        this.records = records;
        this.talk = talk;
        this.book=book;this.repository = repository;this.tx=tx;this.crypto=crypto;this.guard=guard;    }

    @Override
    @Scheduled(fixedDelay=300000)
    public void expire() {
        repository.deletePersonalContextByExpires(talk.now());
        repository.deletePersonalReceiptByExpires(talk.now());
    }
    @Override
    public Optional<Long> lookup(long uid,String kind,String title) {
        String key=ChatLanguage.fold(title).strip();
        return book.view(uid).items().stream().filter(i->i.kind().equals(kind) && ChatLanguage.fold(i.title()).equals(key))
                .map(PersonalItemView::id).findFirst();
    }
    @Override
    public String focused(long uid,long account) {
        var ids=repository.findItemIdOfPersonalContextByAccountIdAndUserIdAndStep(account, uid, talk.now());
        if(ids.isEmpty()) return "";
        var item=book.view(uid).items().stream().filter(i->i.id()==ids.getFirst()).findFirst().orElse(null);
        if(item==null) return "";
        if(!item.kind().equals(PersonalItemKind.TASK)) return item.kind()+"|"+item.title();
        return book.view(uid).items().stream().filter(i->Objects.equals(i.id(),item.parent())).findFirst().map(p->"PROJECT|"+p.title()).orElse("");
    }
    @Override
    public List<String> taskTitles(long uid,String project) {
        var root=talk.find(uid,PersonalItemKind.PROJECT,project);
        return root==null?List.of():talk.tasks(uid,root.id()).stream().map(PersonalItemView::title).toList();
    }

    @Override
    public String handle(long uid,long account,String source,String raw) {
        if(raw.isBlank() || raw.contains("\n")) {talk.clear(account);return null;}
        String text=TextNormalizer.nfc(raw).strip().replaceAll("\\s+"," ");
        String f=PersonalItemConversationPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        if(PersonalItemConversationPatterns.TAO_MUC_TIEU_THEM.matcher(f).matches() &&
                (text.contains("?") || ChatLanguage.negative(text))) return PersonalItemConversationMessages.CHUA_LUU_HAY_GUI_MOT;
        if(!PersonalItemConversationPatterns.TOPIC.matcher(f).matches()
                && !PersonalItemConversationPatterns.TAICHINH_DU_BAO_NGAN.matcher(f).matches() && !f.contains(PersonalItemWords.SAU_CUA_)
                && !f.contains(PersonalItemWords.SAU_QUY_)
                && !f.contains(PersonalItemWords.SAU_THICH_) && !f.contains(PersonalItemWords.SAU_TANG_)
                        && !PersonalItemConversationPatterns.COMPARE.matcher(f).matches()
                && !PersonalItemConversationPatterns.PERSONAL_EDIT.matcher(f).matches()
                        && !PersonalItemConversationPatterns.PERSONAL_DELETE.matcher(f).matches()) {
            talk.clear(account);
            return null;
        }
        try {
            return tx.execute(status->{
                guard.lockRow(uid);
                if(source!=null) {
                    var cache=repository.findAnswerEncOfPersonalReceiptByAccountIdAndSourceIdAndExpires(account, source, talk.now());
                    if(!cache.isEmpty()) return crypto.decryptText(cache.getFirst());
                }
                var contexts=repository.findPersonalContextByAccountIdAndUserId(account, uid);
                PersonalItemFocus ctx=contexts.isEmpty()?null:contexts.getFirst();
                if(ctx!=null) talk.clear(account);
                String result=route(uid,account,text,f,ctx);
                if(result==null) return null;
                if(result.length()>PersonalItemLimits.MAX_REPLY) result=PersonalItemConversationMessages.XEM_DAY_DU_TREN_WEB.formatted(
                        result.substring(0,PersonalItemLimits.CUT_REPLY));
                if(source!=null) repository.insertPersonalReceipt(account, source, crypto.encryptText(result), talk.now()+TalkTimeouts.REPLAY_SECONDS);
                return result;
            });
        } catch(ApiException ex) {talk.clear(account);return ex.getMessage();}
        catch(IllegalArgumentException|DateTimeException|ArithmeticException ex) {talk.clear(
                account);return PersonalItemConversationMessages.KIEM_TRA_LAI_NGAY_SO;}
    }

    /** Thứ tự là thứ tự ưu tiên: việc chờ xác nhận, sửa mục đang mở, câu hỏi, rồi mới ghi mới. */
    private String route(long uid,long account,String text,String f,PersonalItemFocus ctx) {
        var turn = new PersonalItemTurn(uid, account, text, f, text.contains("?"), ctx);
        var viewing = turn.viewing(talk.now());
        return confirm(turn).or(() -> correct(viewing)).or(() -> questions.handle(viewing)).or(() -> records.handle(viewing))
                .map(Answer::text).orElse(null);
    }

    /** Trả lời “xác nhận”, “hủy” cho việc đang chờ. */
    private Optional<Answer> confirm(PersonalItemTurn t) {
        if (PersonalItemConversationPatterns.TAICHINH_DU_BAO_NGAN.matcher(t.f()).matches()) return Answer.of(book.analysis(t.uid()));
        if (t.ctx() != null && t.ctx().step().equals(PersonalItemCodes.DELETE) && t.f().equals(PersonalItemWords.XAC_NHAN_XOA) && !t.question()) {
            if (t.ctx().expires() <= talk.now()) return Answer.of(PersonalItemConversationMessages.YEU_CAU_DA_HET_HAN);
            book.remove(t.uid(),t.ctx().id(),t.ctx().version());
            return Answer.of(PersonalItemConversationMessages.DA_XOA_MUC.formatted(t.ctx().id()));
        }
        if(t.ctx()!=null && !t.ctx().step().equals(PersonalItemCodes.OPEN) && !t.question()
                && PersonalItemConversationPatterns.DONG_XAC_NHAN_OK.matcher(t.f()).matches()) {
            if(PersonalItemConversationPatterns.HUY_THOI_KHONG.matcher(t.f())
                    .matches()) return Answer.of(PersonalItemConversationMessages.DA_HUY_KHONG_THAY_DOI);
            if(t.ctx().expires()<=talk.now()) return Answer.of(PersonalItemConversationMessages.YEU_CAU_DA_HET_HAN_2);
            if(t.ctx().step().equals(PersonalItemCodes.DELETE)) {
                book.remove(t.uid(),t.ctx().id(),t.ctx().version());
                return Answer.of(PersonalItemConversationMessages.DA_XOA_MUC.formatted(t.ctx().id()));
            }
            long value=PersonalItemConversationPatterns.SIGNED_NUMBER.matcher(t.ctx().step()).matches()?Long.parseLong(t.ctx().step()):0;
            PersonalItemView item=book.change(t.uid(),t.ctx().id(),t.ctx().version(),
                    value>0?PersonalItemCodes.ADD:value<0?PersonalItemCodes.WITHDRAW:t.ctx().step(),Math.abs(value));
            talk.focus(t.uid(),t.account(),item,PersonalItemCodes.OPEN);
            return Answer.of(PersonalItemConversationMessages.DA_CAP_NHAT.formatted(talk.describe(item,book.today(t.uid()))));
        }
        return Optional.empty();
    }

    /** Sửa hoặc xóa mục đang mở. */
    private Optional<Answer> correct(PersonalItemTurn t) {
        var edit = PersonalItemConversationPatterns.PERSONAL_EDIT.matcher(t.f());
        if (t.ctx() != null && (PersonalItemConversationPatterns.PERSONAL_DELETE.matcher(t.f()).matches() || edit.matches())) {
            if (t.question() || ChatLanguage.sensitive(t.text())) return Answer.of(PersonalItemConversationMessages.CHUA_THAY_DOI_GI_HAY);
            PersonalItemView item = book.get(t.uid(),t.ctx().id());
            if (item.revision() != t.ctx().version()) return Answer.of(PersonalItemConversationMessages.MUC_DA_THAY_DOI_HAY);
            if (!edit.matches()) return Answer.of(talk.pending(t.uid(),t.account(),item,PersonalItemCodes.DELETE,0));
            boolean rename = edit.group(1).equals(PersonalItemWords.DOI_TEN);
            if (rename ? !Set.of(PersonalItemKind.TASK,PersonalItemKind.PROJECT,PersonalItemKind.GOAL,PersonalItemKind.HABIT,
                    PersonalItemKind.BILL).contains(item.kind())
                       : !item.kind().equals(PersonalItemKind.MEMORY))
                return Answer.of(PersonalItemConversationMessages.CHUA_SUA_DUNG_DOI_TEN);
            if (ChatLanguage.negative(t.text()) || PersonalItemConversationPatterns.DUOC_KHONG_KO_HAY.matcher(t.f()).matches())
                return Answer.of(PersonalItemConversationMessages.CHUA_SUA_HAY_GUI_LAI);
            String value = t.text().substring(edit.start(2),edit.end(2));
            return Answer.of(talk.saved(t.uid(),t.account(),new PersonalItemInput(item.kind(),rename ? value : item.title(),rename ? item.detail() : value,
                    item.due(),item.parent(),item.blockedBy(),item.priority(),item.amount(),item.cycleDay(),item.revision()),item.id()));
        }
        return Optional.empty();
    }

    @Override
    public void clear(long account) {
        talk.clear(account);
    }
}
