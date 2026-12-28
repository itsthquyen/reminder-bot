package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

/**
 * Một câu đang được đọc.
 *
 * @param depth lớn hơn 0 khi câu đã được viết lại, để không viết lại mãi
 * @param again đọc lại câu theo cách khác khi các bộ xử lý thấy mình hiểu chưa chắc
 */
public record ReadingTurn(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, int depth, Rereading again) {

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

    /** Câu không chắc hiểu đúng: nhờ các bộ đoán thử lần cuối. */
    public boolean understoodLate(String text) {
        return again.late(this, text);
    }

    /** Cách đọc lại một câu. */
    public interface Rereading {

        boolean late(ReadingTurn turn, String text);

        void feature(ReadingTurn turn, FeatureResult result);
    }
}
