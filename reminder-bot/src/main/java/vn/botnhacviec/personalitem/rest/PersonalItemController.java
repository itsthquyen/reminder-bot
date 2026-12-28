package vn.botnhacviec.personalitem.rest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.personalitem.constants.PersonalItemApiMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.dto.PersonalItemEvent;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemOverview;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.util.List;

@RestController
@RequestMapping("/api/app/organizer")
public class PersonalItemController {
    private final PersonalItemService organizer;
    public PersonalItemController(PersonalItemService organizer){this.organizer=organizer;}
    public record Action(Long revision,String action,Long amount) {}

    @GetMapping
    public PersonalItemOverview view(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return organizer.view(uid);
    }
    @GetMapping("/{id}")
    public PersonalItemView get(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        return organizer.get(uid,id);
    }
    @GetMapping("/{id}/events")
    public List<PersonalItemEvent> history(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        return organizer.events(uid,id);
    }
    @PostMapping
    public PersonalItemView create(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody PersonalItemInput input) {
        if(PersonalItemKind.DOCUMENT.equals(input.kind())) throw ApiException.badRequest(PersonalItemApiMessages.HAY_TAI_TEP_LEN);
        return organizer.save(uid,null,input);
    }
    @PutMapping("/{id}")
    public PersonalItemView edit(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestBody PersonalItemInput input) {
        if(PersonalItemKind.DOCUMENT.equals(input.kind())) throw ApiException.badRequest(PersonalItemApiMessages.KHONG_SUA_NOI_DUNG_TEP);
        return organizer.save(uid,id,input);
    }
    @PostMapping("/{id}/action")
    public PersonalItemView act(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestBody Action body) {
        if(body.action()==null || body.revision()==null) throw ApiException.badRequest(PersonalItemApiMessages.THIEU_THAO_TAC_HOAC_PHIEN);
        if(body.action().equals(PersonalItemCodes.UNDO_PAY)) {
            organizer.undoPayment(uid,id,body.revision());
            return organizer.get(uid,id);
        }
        if(body.action().equals(PersonalItemCodes.CHECK) && body.amount()!=null && body.amount()>=0 && body.amount()<PersonalItemLimits.MAX_CHECKLIST_LINE)
            return organizer.toggle(uid,id,body.revision(),body.amount().intValue());
        return organizer.change(uid,id,body.revision(),body.action(),body.amount()==null?0:body.amount());
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestParam long revision) {
        organizer.remove(uid,id,revision);
    }
}
