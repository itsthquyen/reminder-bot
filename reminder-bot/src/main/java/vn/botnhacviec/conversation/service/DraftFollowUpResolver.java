package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;

/** Sửa bản xem trước của nhiều khoản: đổi số tiền, bỏ dòng, thêm dòng, đồng ý. */
public interface DraftFollowUpResolver {

    PhraseStep draft(long uid, long account, String s, String g, String f);
}
