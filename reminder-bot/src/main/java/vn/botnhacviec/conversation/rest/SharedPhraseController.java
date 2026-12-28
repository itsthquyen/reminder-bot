package vn.botnhacviec.conversation.rest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.common.utils.WebRequests;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.dto.SharedPhrase;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.guard.service.AccountGuardService;

import java.util.List;

/** Câu người dùng tự gửi để dạy bot, đã che số và tên, không kèm người gửi. Chỉ chủ bot xem được. */
@RestController
@RequestMapping("/api/app/account/admin/phrases")
public class SharedPhraseController {

    private final SharedPhraseService phrases;
    private final AccountGuardService guard;

    public SharedPhraseController(SharedPhraseService phrases, AccountGuardService guard) {
        this.phrases = phrases;
        this.guard = guard;
    }

    @GetMapping
    public List<SharedPhrase> list(@RequestAttribute(WebRequests.USER_ID) Long userId) {
        guard.requireAdmin(userId);
        return phrases.all(ConversationLimits.SHARED_PHRASES_SHOWN);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestAttribute(WebRequests.USER_ID) Long userId, @PathVariable long id) {
        guard.requireAdmin(userId);
        phrases.remove(id);
    }
}
