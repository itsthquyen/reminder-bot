package vn.botnhacviec.personalfile.service.impl;

import javax.xml.stream.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.personalfile.constants.PersonalFileLimits;
import vn.botnhacviec.personalfile.constants.PersonalFileMessages;
import vn.botnhacviec.personalfile.constants.PersonalFilePatterns;
import vn.botnhacviec.personalfile.dto.FileDownload;
import vn.botnhacviec.personalfile.dto.MediaReading;
import vn.botnhacviec.personalfile.repository.PersonalFileRepository;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalfile.utils.DocumentTextExtractor;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.io.IOException;
import java.nio.file.*;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;

@Service
public class PersonalFileServiceImpl implements PersonalFileService {
    private final PersonalItemService book;
    private final CryptoService crypto;
    private final PersonalFileRepository repository;
    private final AccountGuardService guard;
    private final String ocr,whisper;
    private final Semaphore slots=new Semaphore(1,true);

    public PersonalFileServiceImpl(PersonalItemService book,CryptoService crypto,PersonalFileRepository repository,AccountGuardService guard,
                  @Value("${APP_TESSERACT:}") String ocr,@Value("${APP_WHISPER:}") String whisper) {
        this.book=book; this.crypto=crypto; this.repository = repository; this.guard=guard; this.ocr=ocr; this.whisper=whisper;
    }

    @Override
    @Transactional
    public PersonalItemView store(long uid,String filename,byte[] data) {
        guard.lockRow(uid);
        String name=PersonalFilePatterns.UNSAFE_NAME_CHARS.matcher(Objects.toString(filename,"")).replaceAll("_").strip();
        DocumentTextExtractor.check(!name.isBlank() && name.length()<=PersonalFileLimits.MAX_FILE_NAME,PersonalFileMessages.TEN_TEP_TOI_DA_KY);
        DocumentTextExtractor.check(guard.usage(uid)+data.length<=guard.quota(),PersonalFileMessages.KHONG_DU_DUNG_LUONG);
        String text=DocumentTextExtractor.extract(name,data).strip();
        if(text.length()>PersonalFileLimits.MAX_TEXT)text=text.substring(0,PersonalFileLimits.MAX_TEXT);
        var item=book.save(uid,null,new PersonalItemInput(PersonalItemKind.DOCUMENT,name,text,null,null,null,null,null,null,null));
        repository.insertPersonalDocument(item.id(), Base64.getEncoder().encodeToString(crypto.encrypt(data)), data.length);
        return item;
    }

    @Override
    public FileDownload download(long uid,long id) {
        var item=book.get(uid,id);
        var rows=repository.findDataEncOfPersonalDocumentByItemId(id);
        if(rows.isEmpty()) throw ApiException.notFound(PersonalFileMessages.KHONG_CO_TEP);
        return new FileDownload(item.title(),crypto.decrypt(Base64.getDecoder().decode(rows.getFirst())));
    }

    private static Path reader() {
        return Path.of("media-runtime","read.mjs").toAbsolutePath();
    }

    @Override
    public boolean canRead(boolean voice) {
        return !(voice?whisper:ocr).isBlank() || Files.isRegularFile(reader()) && Files.isDirectory(reader().getParent().resolve("node_modules"));
    }

    /** Máy nhỏ chỉ đọc một tệp mỗi lúc; tệp sau chờ một lát rồi mới báo bận. */
    private boolean waitTurn() {
        try {
            return slots.tryAcquire(PersonalFileLimits.QUEUE_SECONDS,TimeUnit.SECONDS);
        } catch(InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public MediaReading recognize(boolean voice,byte[] data) {
        String binary=voice?whisper:ocr;
        Path local=reader();
        DocumentTextExtractor.check(canRead(voice),PersonalFileMessages.MAY_CHU_CHUA_CAU_HINH);
        DocumentTextExtractor.check(data.length>0 && data.length<=DocumentTextExtractor.MAX,PersonalFileMessages.TEP_NHAN_DANG_TOI_DA);
        DocumentTextExtractor.check(waitTurn(),PersonalFileMessages.DANG_DOC_MOT_TEP_KHAC);
        Path dir=null;
        Process process=null;
        try {
            dir=Files.createTempDirectory("bot-read-");
            Path in=dir.resolve(voice?"voice.ogg":"receipt.png");
            Path output=dir.resolve(voice?"voice.txt":"receipt.txt");
            Files.write(in,data);
            List<String> args = command(binary, voice, dir, in, output, local);
            var builder=new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD).redirectOutput(ProcessBuilder.Redirect.DISCARD);
            if(binary.isBlank()) {
                // Trên Linux, thư viện nhận giọng nói cần biết chỗ đặt tệp .so đi kèm
                String arch=PersonalFilePatterns.AARCH_ARM.matcher(System.getProperty("os.arch")).matches()?"arm64":"x64";
                String old=builder.environment().getOrDefault("LD_LIBRARY_PATH","");
                builder.environment().put("LD_LIBRARY_PATH",local.getParent().resolve("node_modules")
                        .resolve("sherpa-onnx-linux-"+arch)+(old.isBlank()?"":":"+old));
            }
            process=builder.start();
            DocumentTextExtractor.check(process.waitFor(PersonalFileLimits.READER_SECONDS,TimeUnit.SECONDS) && process.exitValue()==0
                    && Files.isRegularFile(output) && Files.size(output)<200000,PersonalFileMessages.KHONG_NHAN_DANG_DUOC_HAY);
            String text=Files.readString(output).strip();
            DocumentTextExtractor.check(!text.isEmpty(),PersonalFileMessages.KHONG_TIM_THAY_NOI_DUNG);
            String hint=voice?text.substring(0,Math.min(text.length(),PersonalFileLimits.MAX_VOICE_HINT)):DocumentTextExtractor.receipt(text);
            return new MediaReading(text.substring(0,Math.min(PersonalFileLimits.MAX_READING,text.length())),hint);
        } catch(IOException ex) {throw ApiException.badRequest(PersonalFileMessages.KIEM_TRA_CONG_CU_NHAN);}
        catch(InterruptedException ex) {Thread.currentThread().interrupt();throw ApiException.badRequest(PersonalFileMessages.DA_DUNG_NHAN_DANG);}
        finally {
            slots.release();
            stop(process);
            deleteFolder(dir);
        }
    }

    private static void stop(Process process) {
        if (process == null || !process.isAlive()) return;
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    /** Tệp tạm chứa dữ liệu riêng nên luôn xóa ngay, xóa không được thì thôi. */
    private static void deleteFolder(Path dir) {
        if (dir == null) return;
        try (var files = Files.list(dir)) {
            for (Path path : files.toList()) Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // thử xóa thư mục ở dưới
        }
        try {
            Files.deleteIfExists(dir);
        } catch (IOException ignored) {
            // hệ điều hành sẽ dọn thư mục tạm
        }
    }

    private static List<String> command(String binary, boolean voice, Path dir, Path in, Path output, Path local) {
        if (binary.isBlank()) return List.of("node", local.toString(), voice ? "voice" : "receipt", in.toString(), output.toString());
        return voice ? List.of(binary, in.toString(), "--language", "vi", "--model", "base", "--output_format", "txt", "--output_dir", dir.toString())
                : List.of(binary, in.toString(), dir.resolve("receipt").toString(), "-l", "vie+eng");
    }
}
