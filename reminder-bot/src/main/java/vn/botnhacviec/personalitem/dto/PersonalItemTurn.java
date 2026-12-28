package vn.botnhacviec.personalitem.dto;

import vn.botnhacviec.personalitem.constants.PersonalItemCodes;

/**
 * Một câu nói về mục cá nhân.
 *
 * @param f   câu đã bỏ dấu, viết thường
 * @param ctx mục đang nói tới, null nếu không có
 */
public record PersonalItemTurn(long uid, long account, String text, String f, boolean question, PersonalItemFocus ctx) {

    /** Chỉ giữ mục đang xem. Việc chờ xác nhận mà không được trả lời thì coi như bỏ. */
    public PersonalItemTurn viewing(long now) {
        boolean open = ctx != null && ctx.step().equals(PersonalItemCodes.OPEN) && ctx.expires() > now;
        return new PersonalItemTurn(uid, account, text, f, question, open ? ctx : null);
    }
}
