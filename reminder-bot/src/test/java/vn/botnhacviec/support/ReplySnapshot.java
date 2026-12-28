package vn.botnhacviec.support;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.service.CryptoService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Ảnh chụp để refactor: chạy kiểm thử với -Dreply.snapshot=thư-mục thì mọi tin bot gửi và dữ liệu còn lại
 * trong cơ sở dữ liệu được ghi ra file, mỗi lớp test một file. Chụp trước và sau khi sửa rồi so hai thư mục.
 * Không đặt thuộc tính này thì lớp không làm gì. Xem scripts/reply-snapshot.sh.
 */
public class ReplySnapshot implements BeforeAllCallback, BeforeEachCallback, AfterAllCallback {

    private static final String FOLDER = System.getProperty("reply.snapshot");
    /** Mã sinh ngẫu nhiên và giờ thật của máy. Mỗi dòng một loại. */
    private static final Pattern RANDOM_ID = Pattern.compile(String.join("|",
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
            "\\b[0-9a-f]{64}\\b",
            "\\b(?=[0-9a-f]*[a-f0-9])[0-9a-f]{8}\\b",
            "(?<=/lich/|/lich/le/|/ngan-hang/|/p/|login\\?t=|mật: )[\\w-]{20,}",
            "(?<=\"encrypted\":\")[^\"]+",
            "(?<=opt:)[a-z0-9]+(?=:)|(?<=\"token\":\")\\w+",
            "(?<=Mã mời vào [^:]{1,40}: |Mã mời: |“vào ví )[A-Z0-9]{8}",
            "(?<=bạn: |/lienket |xác nhận )\\d{6}\\b",
            "2026-12-[23]\\dT[\\d:.]+\\.\\d{3,}Z",
            // Số chat và tên giả do các test tự bốc thăm
            "(?<![\\d.=])\\d{7,13}(?![\\d.])|(?<=[a-zA-Z])\\d{6,13}\\b",
            // SharedFeaturesTest cho nhiều người chi quỹ cùng lúc, thứ tự trả lời không cố định
            "(?<=mua nước\\. Quỹ còn )[\\d.]+"));
    /** Cột đổi theo mỗi lần chạy: mã ngẫu nhiên, mật khẩu băm, giờ thật của máy. */
    private static final Pattern VOLATILE_COLUMN = Pattern.compile("id|.*_hash|.*token.*|code|salt|created_at|updated_at|talk_value|.*secret.*");
    private static final List<String> lines = new ArrayList<>();
    private static final Map<String, String> names = new HashMap<>();

    static void sent(String chatId, OutgoingMessage message) {
        write("bot " + chatId + ": " + message.text() + message.buttons().stream().flatMap(List::stream)
                .map(b -> " [" + b.label() + "|" + b.data() + "]").collect(Collectors.joining()));
    }

    static void acknowledged(String chatId, String toast, String append) {
        write("nút " + chatId + ": " + toast + " / " + append);
    }

    static void photo(String chatId, String caption) {
        write("ảnh " + chatId + ": " + caption);
    }

    private static synchronized void write(String line) {
        if (FOLDER != null) lines.add(stable(line).replace("\n", "\\n"));
    }

    /** Mã ngẫu nhiên đổi thành số thứ tự xuất hiện để hai lần chạy so được với nhau. */
    private static String stable(String text) {
        return RANDOM_ID.matcher(text).replaceAll(m -> m.group().contains(".") ? "~" : names.computeIfAbsent(m.group(), k -> "U" + names.size()));
    }

    @Override
    public synchronized void beforeAll(ExtensionContext context) {
        lines.clear();
        names.clear();
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        write("## " + context.getRequiredTestMethod().getName() + " " + context.getDisplayName());
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (FOLDER == null || lines.stream().noneMatch(l -> l.startsWith("bot ")) || context.getRequiredTestClass().isMemberClass()) return;
        try {
            Path folder = Files.createDirectories(Path.of(FOLDER));
            String name = context.getRequiredTestClass().getSimpleName();
            Files.write(folder.resolve(name + ".replies.txt"), lines);
            if (org.springframework.test.context.TestContextAnnotationUtils.findMergedAnnotation(context.getRequiredTestClass(),
                    org.springframework.boot.test.context.SpringBootTest.class) != null)
                Files.write(folder.resolve(name + ".rows.txt"), rows(SpringExtension.getApplicationContext(context)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> rows(ApplicationContext spring) {
        var db = spring.getBean(JdbcTemplate.class);
        var crypto = spring.getBean(CryptoService.class);
        var all = new ArrayList<String>();
        for (String table : db.queryForList("select table_name from information_schema.tables where lower(table_schema)='public' order by 1", String.class)) {
            if (table.startsWith("flyway")) continue;
            var found = db.query("select * from " + table, (row, n) -> {
                var cells = new StringBuilder(table);
                for (int i = 1; i <= row.getMetaData().getColumnCount(); i++) {
                    String column = row.getMetaData().getColumnLabel(i).toLowerCase();
                    if (VOLATILE_COLUMN.matcher(column).matches()) continue;
                    Object value = row.getObject(i);
                    if (value instanceof byte[]) value = "bytes";
                    else if (value != null && column.endsWith("_enc") || "payload".equals(column)) value = open(crypto, row.getString(i));
                    cells.append(" | ").append(column).append('=').append(value instanceof String text ? column.startsWith("external_") ? "~" : RANDOM_ID.matcher(text).replaceAll("~") : value);
                }
                return cells.toString().replace("\n", "\\n");
            });
            found.stream().sorted().forEach(all::add);
        }
        return all;
    }

    private static String open(CryptoService crypto, String value) {
        try {
            return value == null ? null : crypto.decryptText(value);
        } catch (RuntimeException notEncrypted) {
            return value.matches("[A-Za-z0-9+/=]{24,}") ? "mã hóa" : value;
        }
    }
}
