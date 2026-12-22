package vn.botnhacviec.team.rest;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.dto.TeamProgress;
import vn.botnhacviec.team.service.TeamService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Trang xem tiến độ nhóm qua link chia sẻ (lệnh /web trong nhóm): {@code /p/{token}} trả trang HTML,
 * trang gọi {@code /api/share/{token}} lấy dữ liệu. Link hết hạn sau 7 ngày.
 */
@RestController
public class ShareController {

    private final TeamService team;
    private final TimeProvider time;

    public ShareController(TeamService team, TimeProvider time) {
        this.team = team;
        this.time = time;
    }

    public record TaskView(long id, String title, String assignee, String deadline, String status) {
    }

    public record ProgressView(String group, String updatedAt, int done, int open, long overdue, List<TaskView> tasks) {
    }

    @GetMapping("/api/share/{token}")
    public ResponseEntity<ProgressView> data(@PathVariable String token) {
        return team.progressByToken(token)
                .map(p -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(view(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/p/{token}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<Resource> page(@PathVariable String token) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex")
                .contentType(new MediaType("text", "html", java.nio.charset.StandardCharsets.UTF_8))
                .body(new ClassPathResource("static/progress.html"));
    }

    public ProgressView view(TeamProgress p) {
        ZoneId zone = p.workspace().zone();
        LocalDate today = time.nowIn(zone).toLocalDate();
        List<TaskView> list = new ArrayList<>();
        for (Task t : p.open()) {
            list.add(new TaskView(t.getId(), t.getTitle(), team.nameOf(t.getAssigneeId()),
                    t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), zone), today),
                    t.isOverdue(p.now()) ? "overdue" : "open"));
        }
        for (Task t : p.recentlyDone()) {
            list.add(new TaskView(t.getId(), t.getTitle(), team.nameOf(t.getAssigneeId()),
                    t.getDeadline() == null ? null : VnFormat.when(LocalDateTime.ofInstant(t.getDeadline(), zone), today),
                    "done"));
        }
        return new ProgressView(p.workspace().getName(),
                VnFormat.when(time.nowIn(zone), today), p.recentlyDone().size(),
                (int) (p.open().size() - p.overdue()), p.overdue(), list);
    }
}
