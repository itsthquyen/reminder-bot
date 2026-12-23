package vn.botnhacviec.note.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.note.domain.Note;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    java.util.Optional<Note> findFirstByUserIdAndKindOrderByCreatedAtDescIdDesc(Long userId, Note.Kind kind);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Note n where n.id = :id and n.userId = :userId")
    java.util.Optional<Note> lockOwned(@Param("id") long id, @Param("userId") Long userId);

    long countByUserId(Long userId);

    @Modifying
    @Query("update Note n set n.userId = :to where n.userId = :from")
    int moveUser(@Param("from") Long from, @Param("to") Long to);
}
