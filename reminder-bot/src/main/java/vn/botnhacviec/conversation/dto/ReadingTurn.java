package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

/** Một câu đang được đọc. {@code depth} lớn hơn 0 khi câu đã được viết lại, để không viết lại mãi. */
public record ReadingTurn(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, int depth) {

    public AppUser user() {
        return ctx.user();
    }

    public long uid() {
        return ctx.user().getId();
    }

    public long account() {
        return ctx.account().getId();
    }

    public void say(String text) {
        reply.send(ReplyBuilder.text(text));
    }
}
