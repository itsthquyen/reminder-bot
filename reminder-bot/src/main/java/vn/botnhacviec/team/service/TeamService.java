package vn.botnhacviec.team.service;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.team.domain.ShareLink;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.dto.MyTask;
import vn.botnhacviec.team.dto.TaskAssignment;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Nghiệp vụ nhóm: tạo nhóm, giao việc, hoàn thành, tiến độ, link chia sẻ. */
public interface TeamService {

    sealed interface ChangeOutcome {
        record Ok(Task task) implements ChangeOutcome {
        }

        record NotFound() implements ChangeOutcome {
        }

        record Forbidden() implements ChangeOutcome {
        }

        record AlreadyClosed(Task task) implements ChangeOutcome {
        }
    }

    // ------------------------------------------------------------------ nhóm

    /** Tìm (hoặc tạo) workspace nhóm cho nhóm chat này; người nhắn trở thành thành viên. */
    Workspace ensureGroup(Channel channel, String chatId, String title, AppUser actor);

    void deactivate(Channel channel, String chatId);

    Optional<WorkspaceChat> chatOf(Long workspaceId);

    Optional<Workspace> workspace(Long id);

    /** Giao việc và tạo sẵn các nhắc trước hạn cho người được giao. */
    TaskAssignment assign(Workspace ws, AppUser actor, AppUser assignee, String title, Instant deadline);

    Optional<Task> reschedule(Workspace ws,AppUser actor,long id,Instant expected,Instant deadline);

    /**
     * Đánh dấu xong. Người được giao, người giao, chủ/quản trị nhóm mới được làm.
     *
     * @param workspaceId nếu khác null: việc phải thuộc nhóm này (lệnh gõ trong nhóm)
     */
    ChangeOutcome complete(long taskId, AppUser actor, Long workspaceId);

    /** Hủy việc. Chỉ người giao hoặc chủ/quản trị nhóm. */
    ChangeOutcome cancel(long taskId, AppUser actor, Long workspaceId);

    TeamProgress progress(Long workspaceId);

    /** Tiền tố nút xem việc của riêng mình trong nhóm. */
    String MINE_BUTTON = "team:mine";

    List<MyTask> openTasksOf(Long userId);

    /** Tên để hiển thị trong nhóm: "@username" nếu có, không thì tên hiển thị. */
    String nameOf(Long userId);

    // ------------------------------------------------------------------ chia sẻ
    ShareLink createShareLink(Long workspaceId, Long userId);

    Optional<TeamProgress> progressByToken(String token);

    String shareUrl(ShareLink link);
}
