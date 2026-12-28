package vn.botnhacviec.note.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.config.NotesProperties;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.constants.NoteLimits;
import vn.botnhacviec.note.constants.NoteMessages;
import vn.botnhacviec.note.constants.NotePatterns;
import vn.botnhacviec.note.constants.NoteWords;
import vn.botnhacviec.note.domain.Note;
import vn.botnhacviec.note.dto.NoteDeletionTarget;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.repository.NoteRepository;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.NoteSearchRanker;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class NoteServiceImpl implements NoteService {

    private final NoteRepository notes;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final Path mediaDir;
    private final AccountGuardService guard;

    public NoteServiceImpl(NoteRepository notes, CryptoService crypto, TimeProvider time, NotesProperties notesSettings,
                       AccountGuardService guard) {
        this.guard = guard;
        this.notes = notes;
        this.crypto = crypto;
        this.time = time;
        this.mediaDir = Path.of(notesSettings.dataDir(), "media");
    }

    @Override
    public Optional<NoteView> latestPhoto(Long userId) {
        return notes.findFirstByUserIdAndKindOrderByCreatedAtDescIdDesc(userId, Note.Kind.PHOTO).map(this::view);
    }

    @Override
    @Transactional
    public NoteView saveText(Long userId, String text) {
        Note n = notes.save(new Note(userId, Note.Kind.TEXT, crypto.encryptText(truncate(text)), time.now()));
        return view(n);
    }

    @Override
    @Transactional
    public NoteView savePhoto(Long userId, String caption, String channel, String ref, byte[] bytes, String mediaType) {
        guard.lockRow(userId);
        long size = bytes == null ? 0 : bytes.length;
        if (size > NoteLimits.MAX_IMAGE_BYTES || size + guard.usage(userId) > guard.quota()) {
            throw new ApiException(HttpCodes.CONTENT_TOO_LARGE, NoteMessages.ANH_VUOT_HAN_MUC_XEM);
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
                throw new UncheckedIOException(NoteMessages.KHONG_LUU_DUOC_ANH, e);
            }
        }
        n.attachMedia(channel, ref, path, mediaType);
        n.mediaBytes(size);
        return view(n);
    }

    @Override
    @Transactional
    public void setAiText(long noteId, String aiText) {
        notes.findById(noteId).ifPresent(n -> n.setAiTextEnc(crypto.encryptText(truncate(aiText))));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteView> all(Long userId) {
        return notes.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream().map(this::view).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NoteView> find(Long userId, long noteId) {
        return notes.findById(noteId).filter(n -> n.getUserId().equals(userId)).map(this::view);
    }

    @Override
    @Transactional
    public boolean updateUnchanged(Long uid,long id,String text,Instant expected) {
        if(text.isBlank() || text.length()>NoteSearchRanker.MAX_TEXT) return false;
        var found=notes.lockOwned(id,uid).filter(n->n.getUpdatedAt().equals(expected));
        found.ifPresent(n->n.replaceContent(crypto.encryptText(text)));
        return found.isPresent();
    }

    @Override
    @Transactional
    public boolean updateContent(Long userId, long noteId, String content) {
        if (content.isBlank() || content.length() > NoteSearchRanker.MAX_TEXT) return false;
        var owned = notes.findById(noteId).filter(n -> n.getUserId().equals(userId));
        owned.ifPresent(n -> n.replaceContent(crypto.encryptText(content)));
        return owned.isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(Long userId) {
        return notes.countByUserId(userId);
    }

    @Override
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

    @Override
    public Optional<NoteDeletionTarget> deletionTarget(Long userId, long id) {
        return notes.findById(id).filter(n -> n.getUserId().equals(userId))
                .map(n -> new NoteDeletionTarget(n.getKind() == Note.Kind.PHOTO, n.getUpdatedAt()));
    }

    @Override
    @Transactional
    public boolean deleteUnchanged(Long userId, long id, Instant updatedAt) {
        return notes.lockOwned(id, userId).filter(n -> n.getUpdatedAt().equals(updatedAt)).isPresent()
                && delete(userId, id);
    }

    @Override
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

    @Override
    public List<NoteView> lookup(Long uid, ZoneId zone, String query, int limit) {
        String topic=NoteLanguage.topic(query);
        String period=NoteLanguage.period(query);
        LocalDate today=time.nowIn(zone).toLocalDate();
        boolean photos=NotePatterns.ANH_HINH_PHOTO.matcher(query).matches() &&
                (NotePatterns.ANH_HINH_PHOTO_2.matcher(ChatLanguage.fold(topic)).matches() ||
                        NotePatterns.GUI_XEM_TIM_MO.matcher(query).matches());
        if (photos) topic=NotePatterns.HINH_ANH_PHOTO.matcher(topic).replaceFirst("").strip();
        limit=NoteLanguage.resultLimit(query,limit);
        if (query.strip().endsWith("?") && !NoteLanguage.recall(query)
                && NoteSearchRanker.hasField(query) && !NotePatterns.TIM_XEM_LIET_KE.matcher(ChatLanguage.fold(query)).matches()) limit=1;
        if (NotePatterns.SO.matcher(topic).matches()) {
            long id=Long.parseLong(NotePatterns.SO_2.matcher(topic).replaceFirst(""));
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
            case NoteWords.HOM_NAY -> date.equals(today);
            case NoteWords.HOM_QUA -> date.equals(today.minusDays(1));
            case NoteWords.HOM_KIA -> date.equals(today.minusDays(2));
            case NoteWords.TUAN_NAY -> !date.isBefore(monday) && !date.isAfter(today);
            case NoteWords.TUAN_TRUOC -> !date.isBefore(monday.minusWeeks(1)) && date.isBefore(monday);
            case NoteWords.THANG_NAY -> date.withDayOfMonth(1).equals(today.withDayOfMonth(1));
            case NoteWords.THANG_TRUOC -> date.withDayOfMonth(1).equals(today.withDayOfMonth(1).minusMonths(1));
            default -> {
                String[] parts=period.substring(period.indexOf(' ')+1).split("/");
                boolean day=period.startsWith(NoteWords.NGAY_);
                int monthIndex=day?1:0;
                int year=parts.length>monthIndex+1?Integer.parseInt(parts[monthIndex+1]):today.getYear();
                yield date.getYear()==year && date.getMonthValue()==Integer.parseInt(parts[monthIndex])
                        && (!day || date.getDayOfMonth()==Integer.parseInt(parts[0]));
            }
        };
    }

    @Override
    public List<NoteView> search(List<NoteView> all, String query, int limit) {
        return NoteSearchRanker.rank(all,query,limit);
    }

    private NoteView view(Note n) {
        return new NoteView(n.getId(), n.getKind(), crypto.decryptText(n.getContentEnc()),
                crypto.decryptText(n.getAiTextEnc()), n.getMediaChannel(), n.getMediaRef(), n.getMediaType(),
                n.getMediaPath() != null, n.getCreatedAt());
    }

    private static String truncate(String s) {
        return s == null || s.length() <= NoteSearchRanker.MAX_TEXT ? s : s.substring(0, NoteSearchRanker.MAX_TEXT);
    }
}
