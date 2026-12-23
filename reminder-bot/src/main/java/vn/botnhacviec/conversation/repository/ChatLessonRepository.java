package vn.botnhacviec.conversation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.conversation.domain.ChatLesson;

import java.util.List;

public interface ChatLessonRepository extends JpaRepository<ChatLesson, Long> {
    List<ChatLesson> findByUserIdOrderByIdDesc(Long userId);

    @Modifying
    @Query("update ChatLesson l set l.userId = :target where l.userId = :source")
    int moveUser(@Param("source") Long source, @Param("target") Long target);
}
