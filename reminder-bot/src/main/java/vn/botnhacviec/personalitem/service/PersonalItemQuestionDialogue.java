package vn.botnhacviec.personalitem.service;

import vn.botnhacviec.personalitem.dto.Answer;
import vn.botnhacviec.personalitem.dto.PersonalItemTurn;

import java.util.Optional;

/** Câu hỏi về mục cá nhân: danh sách, báo cáo, sở thích, sinh nhật, tiến độ. */
public interface PersonalItemQuestionDialogue {

    /** Rỗng nếu câu không thuộc phần này. */
    Optional<Answer> handle(PersonalItemTurn turn);
}
