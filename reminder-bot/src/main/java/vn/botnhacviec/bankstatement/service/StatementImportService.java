package vn.botnhacviec.bankstatement.service;

import vn.botnhacviec.bankstatement.domain.StatementImport;
import vn.botnhacviec.bankstatement.domain.StatementRow;
import vn.botnhacviec.bankstatement.dto.ColumnLayout;
import vn.botnhacviec.bankstatement.dto.CommitSummary;
import vn.botnhacviec.bankstatement.dto.StatementLine;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Bản nháp nhập sao kê: tạo, chỉnh, ghi vào sổ, hoàn tác. */
public interface StatementImportService {

    /** Lần nhập cùng tệp này còn hiệu lực. */
    Optional<StatementImport> sameFile(long userId, String hash);

    /** Đọc xong tệp thì cất thành bản nháp, đánh dấu dòng nghi trùng và gợi ý nhóm. */
    StatementImport create(long userId, String hash, List<StatementLine> lines);

    Optional<StatementImport> draft(long userId);

    /** Lần đã ghi gần nhất. */
    Optional<StatementImport> latest(long userId);

    List<StatementRow> rows(StatementImport statement);

    /** Sửa những dòng thỏa điều kiện, trả về số dòng đã sửa. */
    int change(StatementImport statement, Predicate<StatementRow> which, Consumer<StatementRow> change);

    /** Xếp nhóm cho mọi dòng của người bán; đã ghi rồi thì sửa cả khoản đã ghi. */
    int categorize(StatementImport statement, long userId, String merchant, String category);

    /** Nhóm chi gợi ý theo lời dặn của người dùng, rồi tới danh sách người bán hay gặp; null nếu không rõ. */
    String suggest(long userId, String description);

    void remember(long userId, String merchant, String category);

    CommitSummary commit(long userId, StatementImport statement, boolean onlySure, LocalDate today);

    void cancel(StatementImport statement);

    int undo(long userId, StatementImport statement);

    Optional<ColumnLayout> layout(long userId);

    void saveLayout(long userId, ColumnLayout layout);
}
