package vn.botnhacviec;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Giữ cấu trúc mã: service chỉ là interface, code ở Impl, SQL ở repository, câu chữ và mẫu nhận dạng ở constants.
 * Chỗ cũ chưa sửa kịp nằm trong code-debt.txt. Con số ở đó chỉ được giảm.
 * Ghi lại sau khi giảm: chạy test với -Dcode.debt.write=true
 */
class CodeRulesTest {

    private static final Path MAIN = Path.of("src/main/java/vn/botnhacviec");
    private static final Path DEBT = Path.of("src/test/resources/code-debt.txt");
    private static final int MAX_METHOD_LINES = 60;
    private static final int MAX_CLASS_LINES = 400;

    private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|(?m)^\\s*//.*$");
    private static final Pattern TEXT = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
    private static final Pattern VIETNAMESE = Pattern.compile("[à-ỹđÀ-ỸĐ]");
    private static final Pattern SQL = Pattern.compile("(?is)^\\s*(?:select\\s.+\\sfrom|insert into|update \\w+ set|delete from|merge into)\\b.*");
    private static final Pattern INLINE_REGEX = Pattern.compile("\\.(?:matches|replaceAll|replaceFirst)\\(\"[^\"]*[a-zA-Z]{2,}[^\"]*\"|Pattern\\.compile\\(\"");
    private static final Pattern TIME_NUMBER = Pattern.compile("getEpochSecond\\(\\) ?\\+ ?\\d{2,}|plusSeconds\\(\\d{2,}|\\bnow\\(\\) ?\\+ ?\\d{3,}");
    private static final Pattern HTTP_CODE = Pattern.compile("(?:new ApiException|ResponseEntity\\.status|setStatus)\\(\\d{3}");
    private static final Pattern METHOD = Pattern.compile("^ {4}(?! )(?:@\\w+(?:\\([^)]*\\))? )*(?:(?:public|private|protected|static|final|synchronized) )*[\\w<>\\[\\], .?]+ (\\w+)\\(.*\\{\\s*$");
    private static final Pattern STATEMENT = Pattern.compile("^ {4}(?:if|for|while|else|switch|try|return)\\b.*");

    /** Tên quy tắc | file → số chỗ vi phạm. */
    private final Map<String, Integer> found = new TreeMap<>();

    @Test
    void codeFollowsTheAgreedStructure() throws IOException {
        for (Path file : sources()) check(file);
        findPackageCycles();
        if (Boolean.getBoolean("code.debt.write")) writeDebt();
        Map<String, Integer> allowed = readDebt();
        List<String> worse = new ArrayList<>();
        found.forEach((key, count) -> {
            int limit = allowed.getOrDefault(key, 0);
            if (count > limit) worse.add(key + ": " + count + " chỗ, chỉ được " + limit);
        });
        assertThat(worse).as("Mã mới phạm quy tắc trong Documents/16-KE-HOACH-REFACTOR.md, mục 5").isEmpty();
    }

    private void check(Path file) throws IOException {
        String path = MAIN.relativize(file).toString().replace('\\', '/');
        String source = Files.readString(file);
        String code = COMMENT.matcher(source).replaceAll("");
        String name = file.getFileName().toString().replace(".java", "");
        boolean implementation = path.contains("/impl/");
        boolean constants = path.contains("/constants/");

        if (path.matches(".*/service/[^/]+\\.java") && !code.contains("public interface " + name)) add("service phải là interface", path, 1);
        if (code.contains("@Service") && !(path.contains("/service/impl/") && name.endsWith("Impl"))) add("@Service chỉ ở service/impl", path, 1);
        if (path.matches(".*/(?:service|repository)/impl/[^/]+\\.java") && !(name.endsWith("Impl") && code.contains(" implements "))) add("lớp xử lý phải có interface và tên ...Impl", path, 1);
        if (code.contains("@Component") && path.matches(".*/(?:service|utils)/.*")) add("lớp xử lý phải có interface và tên ...Impl", path, 1);
        if (!constants) add("mã HTTP phải có tên", path, count(HTTP_CODE, code));
        if (!path.contains("/repository/impl/") && code.contains("JdbcTemplate")) add("JdbcTemplate chỉ ở repository/impl", path, 1);
        if (!implementation && !path.startsWith("config/") && Pattern.compile("import .*\\.impl\\.").matcher(code).find()) add("không gọi thẳng lớp Impl", path, 1);

        int text = 0;
        int sql = 0;
        var strings = TEXT.matcher(code.replaceAll("log\\.\\w+\\([^;]*;", "").replaceAll("(?m)^\\s*@.*$", ""));
        while (strings.find()) {
            if (SQL.matcher(strings.group(1)).matches()) sql++;
            else if (VIETNAMESE.matcher(strings.group(1)).find() && strings.group(1).strip().length() > 1) text++;
        }
        if (!path.contains("/repository/") && !constants) add("SQL chỉ ở repository/impl", path, sql);
        if (!constants && !path.startsWith("config/") && !path.contains("/dto/")) add("câu chữ phải ở constants", path, text);
        if (!constants) add("mẫu nhận dạng phải ở constants", path, count(INLINE_REGEX, code));
        if (!constants) add("thời hạn phải có tên", path, count(TIME_NUMBER, code));

        List<String> lines = source.lines().toList();
        if (!constants && lines.size() > MAX_CLASS_LINES) add("lớp quá " + MAX_CLASS_LINES + " dòng", path, lines.size());
        int longMethods = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (!METHOD.matcher(lines.get(i)).matches() || STATEMENT.matcher(lines.get(i)).matches()) continue;
            int end = i + 1;
            while (end < lines.size() && !lines.get(end).startsWith("    }")) end++;
            if (end - i + 1 > MAX_METHOD_LINES) longMethods++;
        }
        add("hàm quá " + MAX_METHOD_LINES + " dòng", path, longMethods);
    }

    private void findPackageCycles() throws IOException {
        Map<String, TreeSet<String>> uses = new TreeMap<>();
        Pattern imported = Pattern.compile("import (?:static )?vn\\.botnhacviec\\.(\\w+)\\.");
        for (Path file : sources()) {
            Path relative = MAIN.relativize(file);
            if (relative.getNameCount() < 2) continue;
            String module = relative.getName(0).toString();
            var match = imported.matcher(Files.readString(file));
            while (match.find()) if (!match.group(1).equals(module)) uses.computeIfAbsent(module, k -> new TreeSet<>()).add(match.group(1));
        }
        uses.forEach((module, others) -> others.forEach(other -> {
            if (module.compareTo(other) < 0 && uses.getOrDefault(other, new TreeSet<>()).contains(module)) add("hai gói gọi vòng", module + " ↔ " + other, 1);
        }));
    }

    private static int count(Pattern pattern, String code) {
        int n = 0;
        var match = pattern.matcher(code);
        while (match.find()) n++;
        return n;
    }

    private void add(String rule, String where, int count) {
        if (count > 0) found.merge(rule + " | " + where, count, Integer::sum);
    }

    private static List<Path> sources() throws IOException {
        try (var files = Files.walk(MAIN)) {
            return files.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }

    private static Map<String, Integer> readDebt() throws IOException {
        Map<String, Integer> out = new TreeMap<>();
        for (String line : Files.readAllLines(DEBT)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            int cut = line.lastIndexOf(" | ");
            out.put(line.substring(0, cut), Integer.parseInt(line.substring(cut + 3).strip()));
        }
        return out;
    }

    private void writeDebt() throws IOException {
        var text = new StringBuilder("# Chỗ chưa theo quy tắc. Chỉ được giảm. Dạng: quy tắc | file | số chỗ\n");
        found.forEach((key, count) -> text.append(key).append(" | ").append(count).append('\n'));
        Files.writeString(DEBT, text);
    }
}
