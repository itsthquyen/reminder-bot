package vn.botnhacviec.spending;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.web.AuthInterceptor;
import vn.botnhacviec.web.ApiException;
import java.util.List;

@RestController
@RequestMapping("/api/app/organizer")
public class OrganizerController {
    private final Organizer organizer;
    OrganizerController(Organizer organizer){this.organizer=organizer;}
    public record Action(Long revision,String action,Long amount) {}

    @GetMapping
    public Organizer.View view(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return organizer.view(uid);
    }
    @GetMapping("/{id}")
    public Organizer.Item get(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        return organizer.get(uid,id);
    }
    @GetMapping("/{id}/events")
    public List<Organizer.Event> history(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        return organizer.events(uid,id);
    }
    @PostMapping
    public Organizer.Item create(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody Organizer.Input input) {
        if("DOCUMENT".equals(input.kind())) throw ApiException.badRequest("Hãy tải tệp lên.");
        return organizer.save(uid,null,input);
    }
    @PutMapping("/{id}")
    public Organizer.Item edit(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestBody Organizer.Input input) {
        if("DOCUMENT".equals(input.kind())) throw ApiException.badRequest("Không sửa nội dung tệp gốc.");
        return organizer.save(uid,id,input);
    }
    @PostMapping("/{id}/action")
    public Organizer.Item act(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestBody Action body) {
        if(body.action()==null || body.revision()==null) throw ApiException.badRequest("Thiếu thao tác hoặc phiên bản.");
        if(body.action().equals("UNDO_PAY")) {
            organizer.undoPayment(uid,id,body.revision());
            return organizer.get(uid,id);
        }
        if(body.action().equals("CHECK") && body.amount()!=null && body.amount()>=0 && body.amount()<3000)
            return organizer.toggle(uid,id,body.revision(),body.amount().intValue());
        return organizer.change(uid,id,body.revision(),body.action(),body.amount()==null?0:body.amount());
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestParam long revision) {
        organizer.remove(uid,id,revision);
    }
}
