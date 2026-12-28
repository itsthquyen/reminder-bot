package vn.botnhacviec.personalitem.service;

import vn.botnhacviec.personalitem.dto.Answer;
import vn.botnhacviec.personalitem.dto.PersonalItemTurn;

import java.util.Optional;

/** Ghi mới và thay đổi mục cá nhân. */
public interface PersonalItemRecordDialogue {

    /** Rỗng nếu câu không thuộc phần này. */
    Optional<Answer> handle(PersonalItemTurn turn);
}
