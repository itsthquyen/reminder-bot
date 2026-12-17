package vn.botnhacviec.assistant;

import vn.botnhacviec.parser.ChatLanguage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Lưu, đọc, tìm, xóa ghi chú cá nhân. Mã hóa/giải mã ở đây — phần còn lại của app chỉ thấy chữ thường. */
@Service
public class NoteService {

    public static final int MAX_TEXT = 4000;

    /** Từ phổ biến bỏ qua khi tìm theo từ khóa (dạng không dấu). */
    private static final Set<String> STOPWORDS = Set.of(
            "la", "gi", "cua", "cho", "minh", "toi", "tui", "nhi", "nhe", "co", "khong", "ko", "bao", "nhieu",
            "o", "dau", "nao", "the", "thi", "va", "voi", "may", "cai", "con", "duoc", "da", "dang", "se", "nay",
            "kia", "do", "ay", "a", "oi", "hay", "hoi", "tim", "gui", "lai", "xem", "ban", "em", "anh", "chi",
            "mot", "nhung", "cac", "ve", "tu", "den", "truoc", "sau", "khi", "nhu", "biet",
            "nho", "nhac", "giup", "kiem", "tra", "cuu", "vay", "nua", "hong", "chua");

    private final NoteRepository notes;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final Path mediaDir;
    private final vn.botnhacviec.web.AccountGuard guard;

    public NoteService(NoteRepository notes, CryptoService crypto, TimeProvider time, AppProperties props,
                       vn.botnhacviec.web.AccountGuard guard) {
        this.guard = guard;
        this.notes = notes;
        this.crypto = crypto;
        this.time = time;
        this.mediaDir = Path.of(props.notes().dataDir(), "media");
    }

    /** Ghi chú đã giải mã. */
    public record NoteView(long id, Note.Kind kind, String content, String aiText, String mediaChannel,
                           String mediaRef, String mediaType, boolean hasBackup, Instant createdAt) {

        public boolean isPhoto() {
            return kind == Note.Kind.PHOTO;
        }

        /** Toàn bộ chữ để tìm kiếm / đưa cho AI. */
        public String fullText() {
            return ((content == null ? "" : content) + " " + (aiText == null ? "" : aiText)).strip();
        }
    }

    public Optional<NoteView> latestPhoto(Long userId) {
        return notes.findFirstByUserIdAndKindOrderByCreatedAtDescIdDesc(userId, Note.Kind.PHOTO).map(this::view);
    }

    @Transactional
    public NoteView saveText(Long userId, String text) {
        Note n = notes.save(new Note(userId, Note.Kind.TEXT, crypto.encryptText(truncate(text)), time.now()));
        return view(n);
    }

    /**
     * Lưu ảnh: ghi chú + bản sao lưu đã mã hóa trên đĩa (nếu tải được ảnh).
     *
     * @param bytes ảnh gốc; null nếu không tải được (vẫn gửi lại được qua mã ảnh của nền tảng)
     */
    @Transactional
    public NoteView savePhoto(Long userId, String caption, String channel, String ref, byte[] bytes, String mediaType) {
        guard.lockRow(userId);
        long size = bytes == null ? 0 : bytes.length;
        if (size > 10_485_760 || size + guard.usage(userId) > guard.quota()) {
            throw new vn.botnhacviec.web.ApiException(413, "Ảnh vượt hạn mức. Xem dung lượng trong Cài đặt và xóa bớt ảnh nếu cần.");
        }
        String c = caption == null || caption.isBlank() ? null : crypto.encryptText(truncate(caption));
        Note n = notes.save(new Note(userId, Note.Kind.PHOTO, c, time.now()));
        String path = null;
        if (bytes != null) {
            Path file = mediaDir.resolve(String.valueOf(userId)).resolve(n.getId() + ".bin");
            try {
                Files.createDirectories(file.getParent());
                guard.cleanupIfRollback(file.toString());
                Files.write(file, crypto.encrypt(bytes));
                path = file.toString();
            } catch (IOException e) {
                throw new UncheckedIOException("Không lưu được ảnh", e);
            }
        }
        n.attachMedia(channel, ref, path, mediaType);
        n.mediaBytes(size);
        return view(n);
    }

    @Transactional
    public void setAiText(long noteId, String aiText) {
        notes.findById(noteId).ifPresent(n -> n.setAiTextEnc(crypto.encryptText(truncate(aiText))));
    }

    @Transactional(readOnly = true)
    public List<NoteView> all(Long userId) {
        return notes.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public Optional<NoteView> find(Long userId, long noteId) {
        return notes.findById(noteId).filter(n -> n.getUserId().equals(userId)).map(this::view);
    }

    @Transactional
    public boolean updateUnchanged(Long uid,long id,String text,Instant expected) {
        if(text.isBlank() || text.length()>MAX_TEXT) return false;
        var found=notes.lockOwned(id,uid).filter(n->n.getUpdatedAt().equals(expected));
        found.ifPresent(n->n.replaceContent(crypto.encryptText(text)));
        return found.isPresent();
    }

    @Transactional
    public boolean updateContent(Long userId, long noteId, String content) {
        if (content.isBlank() || content.length() > MAX_TEXT) return false;
        var owned = notes.findById(noteId).filter(n -> n.getUserId().equals(userId));
        owned.ifPresent(n -> n.replaceContent(crypto.encryptText(content)));
        return owned.isPresent();
    }

    @Transactional(readOnly = true)
    public long count(Long userId) {
        return notes.countByUserId(userId);
    }

    /** Ảnh gốc (giải mã từ bản sao lưu), nếu có. */
    public Optional<byte[]> readBackup(NoteView v) {
        Optional<Note> n = notes.findById(v.id());
        if (n.isEmpty() || n.get().getMediaPath() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(crypto.decrypt(Files.readAllBytes(Path.of(n.get().getMediaPath()))));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    public record DeletionTarget(boolean photo, Instant updatedAt) {}

    public Optional<DeletionTarget> deletionTarget(Long userId, long id) {
        return notes.findById(id).filter(n -> n.getUserId().equals(userId))
                .map(n -> new DeletionTarget(n.getKind() == Note.Kind.PHOTO, n.getUpdatedAt()));
    }

    @Transactional
    public boolean deleteUnchanged(Long userId, long id, Instant updatedAt) {
        return notes.lockOwned(id, userId).filter(n -> n.getUpdatedAt().equals(updatedAt)).isPresent()
                && delete(userId, id);
    }

    /** Xóa vĩnh viễn ghi chú và bản sao lưu ảnh. */
    @Transactional
    public boolean delete(Long userId, long noteId) {
        Optional<Note> n = notes.findById(noteId).filter(x -> x.getUserId().equals(userId));
        n.ifPresent(x -> {
            if (x.getMediaPath() != null) {
                guard.queueDeletion(x.getMediaPath());
            }
            notes.delete(x);
        });
        return n.isPresent();
    }

    /** Tìm theo từ khóa (không phân biệt dấu, hoa/thường). Trả về tối đa {@code limit} kết quả khớp nhất. */
    public List<NoteView> search(List<NoteView> all, String query, int limit) {
        Set<String> words = keywords(query);
        if (words.isEmpty()) {
            return List.of();
        }
        record Hit(NoteView note, int score) {
        }
        List<Hit> hits = new ArrayList<>();
        boolean specific = words.stream().anyMatch(w -> !LABELS.contains(w));
        for (NoteView n : all) {
            String hay = " " + fold(n.fullText()) + " ";
            if (words.contains("pass") && !hay.contains(" pass ")) continue;
            if (hay.contains(" pass ")) {
                if (!words.contains("pass") && !words.contains("wifi") && !words.contains("mang")) continue;
                if (words.stream().anyMatch(w -> !w.equals("mang") && !hay.contains(" " + w + " "))) continue;
            }
            int score = 0;
            boolean matchedSpecific = false;
            for (String w : words) {
                boolean label = LABELS.contains(w);
                if (hay.contains(" " + w + " ") || hay.contains(" " + w) && w.length() >= 4) {
                    score += label ? 1 : 3;
                    matchedSpecific |= !label;
                }
            }
            if (score > 0 && (!specific || matchedSpecific)) {
                hits.add(new Hit(n, score));
            }
        }
        return hits.stream().sorted(Comparator.comparingInt(Hit::score).reversed()
                        .thenComparing(h -> h.note().createdAt(), Comparator.reverseOrder())
                        .thenComparing(h -> h.note().id(), Comparator.reverseOrder()))
                .limit(limit).map(Hit::note).toList();
    }

    private static final Set<String> LABELS = Set.of("pass", "sdt", "stk", "taikhoan", "diachi", "sinhnhat",
            "email", "bienso", "wifi", "cccd");

    static Set<String> keywords(String q) {
        Set<String> out = new LinkedHashSet<>();
        // “vé” và từ nối “về” cùng thành “ve” sau khi bỏ dấu.
        if (q != null && java.util.regex.Pattern.compile("(?iU)\\bvé\\b").matcher(q).find()) out.add("ve");
        for (String w : fold(q).split("[^\\p{L}\\p{N}]+")) {
            if (!w.isBlank() && !STOPWORDS.contains(w) && (w.length() >= 2 || w.chars().allMatch(Character::isDigit))) {
                out.add(w);
            }
        }
        return out;
    }

    static String fold(String s) {
        return ChatLanguage.terms(s == null ? "" : s)
                .replaceAll("[^\\p{L}\\p{N}]+", " ");
    }

    private NoteView view(Note n) {
        return new NoteView(n.getId(), n.getKind(), crypto.decryptText(n.getContentEnc()),
                crypto.decryptText(n.getAiTextEnc()), n.getMediaChannel(), n.getMediaRef(), n.getMediaType(),
                n.getMediaPath() != null, n.getCreatedAt());
    }

    private static String truncate(String s) {
        return s == null || s.length() <= MAX_TEXT ? s : s.substring(0, MAX_TEXT);
    }
}
