package vn.botnhacviec.assistant;

import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.parser.NoteLanguage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.LocalDate;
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
            "nho", "nhac", "giup", "kiem", "tra", "cuu", "vay", "nua", "hong", "chua",
            "rang","dum","gium","ho","vua","roi","duoi","tren","xin");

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

    /** Date filters refer to when the user saved a note, not dates mentioned in its body. */
    public List<NoteView> lookup(Long uid, ZoneId zone, String query, int limit) {
        String topic=NoteLanguage.topic(query);
        String period=NoteLanguage.period(query);
        LocalDate today=time.nowIn(zone).toLocalDate();
        boolean photos=query.matches("(?isuU).*\\b(?:ảnh|hình|photo)\\b.*") &&
                (ChatLanguage.fold(topic).matches("^(?:anh|hinh|photo)\\b.*") ||
                        query.matches("(?iuU)^(?:gửi|xem|tìm|mở)(?: lại)? (?:ảnh|hình|photo)\\b.*"));
        if (photos) topic=topic.replaceFirst("(?iuU)^(?:hình ảnh|hinh anh|ảnh|anh|hình|hinh|photo)\\s*","").strip();
        limit=NoteLanguage.resultLimit(query,limit);
        if (query.strip().endsWith("?") && !NoteLanguage.recall(query)
                && hasField(query) && !ChatLanguage.fold(query).matches("^(?:tim|xem|liet ke|gui).*")) limit=1;
        if (topic.matches("(?:#|so )\\d{1,18}")) {
            long id=Long.parseLong(topic.replaceFirst("^(?:#|so )",""));
            return find(uid,id).filter(n->!photos || n.isPhoto()).stream().toList();
        }
        var candidates=all(uid).stream().filter(n->!photos || n.isPhoto())
                .filter(n->period.isEmpty() || inPeriod(n.createdAt().atZone(zone).toLocalDate(),today,period))
                .sorted(Comparator.comparing(NoteView::createdAt).thenComparingLong(NoteView::id).reversed()).toList();
        if (topic.isBlank() && (NoteLanguage.recall(query) || photos))
            return candidates.stream().limit(limit).toList();
        return search(candidates,topic,limit);
    }

    private static boolean inPeriod(LocalDate date,LocalDate today,String period) {
        LocalDate monday=today.minusDays(today.getDayOfWeek().getValue()-1);
        return switch(period) {
            case "hom nay" -> date.equals(today);
            case "hom qua" -> date.equals(today.minusDays(1));
            case "hom kia" -> date.equals(today.minusDays(2));
            case "tuan nay" -> !date.isBefore(monday) && !date.isAfter(today);
            case "tuan truoc" -> !date.isBefore(monday.minusWeeks(1)) && date.isBefore(monday);
            case "thang nay" -> date.withDayOfMonth(1).equals(today.withDayOfMonth(1));
            case "thang truoc" -> date.withDayOfMonth(1).equals(today.withDayOfMonth(1).minusMonths(1));
            default -> {
                String[] parts=period.substring(period.indexOf(' ')+1).split("/");
                boolean day=period.startsWith("ngay ");
                int monthIndex=day?1:0;
                int year=parts.length>monthIndex+1?Integer.parseInt(parts[monthIndex+1]):today.getYear();
                yield date.getYear()==year && date.getMonthValue()==Integer.parseInt(parts[monthIndex])
                        && (!day || date.getDayOfMonth()==Integer.parseInt(parts[0]));
            }
        };
    }

    /** Tìm theo từ khóa (không phân biệt dấu, hoa/thường). Trả về tối đa {@code limit} kết quả khớp nhất. */
    public List<NoteView> search(List<NoteView> all, String query, int limit) {
        return rank(all,query,limit);
    }

    static List<NoteView> rank(List<NoteView> all, String query, int limit) {
        Set<String> words = keywords(query);
        if (words.isEmpty()) {
            return List.of();
        }
        record Hit(NoteView note, int score, boolean complete) {
        }
        List<Hit> hits = new ArrayList<>();
        boolean specific = words.stream().anyMatch(w -> !LABELS.contains(w));
        boolean typed = words.stream().anyMatch(LABELS::contains);
        String person=typed ? contactQuery(query) : "";
        var tags=tags(query);
        for (NoteView n : all) {
            if (!tags.isEmpty() && !tags(n.fullText()).containsAll(tags)) continue;
            String hay = " " + fold(n.fullText()) + " ";
            if (words.stream().anyMatch(w->LABELS.contains(w) && !hay.contains(" "+w+" "))) continue;
            if (!person.isBlank() && !n.isPhoto()) {
                var contact=NoteLanguage.contact(n.content());
                if(contact.isPresent() && words.contains(contact.get().field())) {
                    String stored=personKey(fold(contact.get().person()).strip());
                    if (!stored.equals(person) && (stored.startsWith(person+" ") || person.startsWith(stored+" "))) continue;
                }
            }
            if (hay.contains(" pass ")) {
                if (!words.contains("pass") && !words.contains("wifi") && !words.contains("mang")) continue;
                if (words.stream().anyMatch(w -> !w.equals("mang") && !hay.contains(" " + w + " "))) continue;
            }
            int score = 0, matched=0;
            boolean matchedSpecific = false;
            for (String w : words) {
                boolean label = LABELS.contains(w);
                boolean exact=hay.contains(" " + w + " ");
                if (exact || !typed && hay.contains(" " + w) && w.length() >= 4) {
                    score += exact ? (label ? 2 : 4) : 1;
                    matched++;
                    matchedSpecific |= !label;
                }
            }
            if (typed && matched<words.size() && !words.contains("pass")) continue;
            if (matched<words.size() && !words.contains("pass") && ChatLanguage.sensitive(n.fullText())) continue;
            if (score > 0 && (!specific || matchedSpecific)) {
                hits.add(new Hit(n, score,matched==words.size()));
            }
        }
        boolean complete=hits.stream().anyMatch(Hit::complete);
        return hits.stream().filter(h->!complete || h.complete()).sorted(Comparator.comparingInt(Hit::score).reversed()
                        .thenComparing(h -> h.note().createdAt(), Comparator.reverseOrder())
                        .thenComparing(h -> h.note().id(), Comparator.reverseOrder()))
                .limit(limit).map(Hit::note).toList();
    }

    private static final Set<String> LABELS = Set.of("pass", "sdt", "stk", "taikhoan", "diachi", "sinhnhat",
            "email", "bienso", "wifi", "cccd", "mssv", "mst", "hochieu", "chiakhoa", "madon",
            "madatcho", "mavan", "mahopdong", "link", "banglai", "baohanh", "macua", "maphong");

    private static final java.util.regex.Pattern TAG=java.util.regex.Pattern.compile("(?U)(?<!\\S)#([\\p{L}][\\p{L}\\d_-]*)");
    private static Set<String> tags(String text) {
        return TAG.matcher(ChatLanguage.fold(text)).results().map(m->m.group(1)).collect(java.util.stream.Collectors.toSet());
    }

    static boolean hasField(String question) {
        return keywords(question).stream().anyMatch(LABELS::contains);
    }

    private static String personKey(String s) {
        return s.replaceFirst("^(?:anh|chi|ban|co|chu|bac|em) ","");
    }

    private static String contactQuery(String query) {
        String f=fold(query).strip().replaceFirst("^(?:tim lai|tim|cho minh xin|cho toi xin) ","");
        if(!f.matches("^(?:sdt|email|sinhnhat|mssv) .+")) return "";
        return personKey(f.replaceFirst("^\\w+ (?:cua )?","")
                .replaceFirst(" (?:la gi|la j|la bao nhieu|bao nhieu|ngay nao|so may|la so may|khi nao|hom nao|la ngay nao)(?: nhi| vay)?$",""));
    }

    static Set<String> keywords(String q) {
        Set<String> out = new LinkedHashSet<>();
        // “vé” và từ nối “về” cùng thành “ve” sau khi bỏ dấu.
        if (q != null && java.util.regex.Pattern.compile("(?iU)\\bvé\\b").matcher(q).find()) out.add("ve");
        String cleaned=fold(q).replaceAll("\\b(?:ghi chu|ghi nho|luu lai|da luu|luu|tim lai|nhac lai|doc lai|xem lai|cho xem|tra cuu|o dau|cho nao|de dau|cat dau|de o dau|cat o dau|so may|ngay nao|hom nao|luc nao|ten gi|moi nhat|gan nhat)\\b"," ");
        cleaned=cleaned.replaceAll("\\b(?:de|cat|nam o|nam cho|vay ta|ta|nha ban|hom bua|thong tin|cho xin|nhac lai)\\b"," ");
        for (String w : cleaned.split("[^\\p{L}\\p{N}]+")) {
            if (!w.isBlank() && !STOPWORDS.contains(w) && (w.length() >= 2 || w.chars().allMatch(Character::isDigit))) {
                out.add(w);
            }
        }
        return out;
    }

    static String fold(String s) {
        String original=s==null?"":NoteLanguage.protectNames(s);
        return NoteVocabulary.normalize(ChatLanguage.terms(original)
                .replaceAll("\\b(?:so lien lac|so lien he|so di dong|hotline|phone|tel)\\b","sdt")
                .replaceAll("\\b(?:diachi email|hop thu dien tu|thu dien tu|e mail)\\b","email")
                .replaceAll("\\b(?:noi o|nha rieng|dia diem|dia chi nha)\\b","diachi")
                .replaceAll("\\b(?:chia khoa|chum chia|key)\\b","chiakhoa")
                .replaceAll("\\b(?:ho chieu|passport)\\b","hochieu")
                .replaceAll("\\b(?:bang lai(?: xe)?|giay phep lai xe|gplx)\\b","banglai")
                .replaceAll("\\b(?:ma don hang|ma don|ma dh|ma dhang|order id)\\b","madon")
                .replaceAll("\\b(?:ma van don|ma van chuyen|ma tra cuu don|tracking code|tracking)\\b","mavan")
                .replaceAll("\\b(?:ma dat cho|ma dat phong|ma dat ve|booking code|ma booking|booking|pnr)\\b","madatcho")
                .replaceAll("\\b(?:ma hop dong|so hop dong|ma hd)\\b","mahopdong")
                .replaceAll("\\b(?:ma vao cua|ma cua|ma khoa cua)\\b","macua")
                .replaceAll("\\b(?:so phong|ma phong|phong so)\\b","maphong")
                .replaceAll("\\b(?:duong link|duong dan|lien ket|url|link)\\b","link")
                .replaceAll("\\b(?:bao hanh|warranty)\\b","baohanh")
                .replaceAll("\\b(?:hoa don|bill|bien lai)\\b","hoadon")
                .replaceAll("\\b(?:bien ban hop|ghi chep cuoc hop|noi dung cuoc hop|cuoc hop|hop nhom)\\b","hop")
                .replaceAll("\\b(?:y tuong|idea)\\b","ytuong")
                .replaceAll("\\b(?:danh sach|checklist|list)\\b","danhsach")
                .replaceAll("\\b(?:do xe|gui xe|dau xe|bai xe|cho de xe|cho dau xe|vi tri xe)\\b","xe")
                .replaceAll("\\b(?:vi tien|bop tien|cai vi|cai bop)\\b","vi")
                .replaceAll("\\b(?:mat kinh|kinh mat|kinh can)\\b","kinh")
                .replaceAll("\\b(?:sac pin du phong|pin du phong)\\b","sac du phong")
                .replaceAll("[^\\p{L}\\p{N}]+", " "));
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
