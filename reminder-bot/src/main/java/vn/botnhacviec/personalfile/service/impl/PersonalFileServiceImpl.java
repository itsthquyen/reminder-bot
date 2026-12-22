package vn.botnhacviec.personalfile.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalfile.utils.DocumentTextExtractor;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;
import javax.xml.stream.*;

@Service
public class PersonalFileServiceImpl implements PersonalFileService {
    private final PersonalItemService book;
    private final CryptoService crypto;
    private final JdbcTemplate db;
    private final AccountGuardService guard;
    private final String ocr,whisper;
    private final java.util.concurrent.Semaphore slots=new java.util.concurrent.Semaphore(1);

    public PersonalFileServiceImpl(PersonalItemService book,CryptoService crypto,JdbcTemplate db,AccountGuardService guard,
                  @Value("${APP_TESSERACT:}") String ocr,@Value("${APP_WHISPER:}") String whisper) {
        this.book=book; this.crypto=crypto; this.db=db; this.guard=guard; this.ocr=ocr; this.whisper=whisper;
    }



    @Override
    @Transactional
    public PersonalItemService.Item store(long uid,String filename,byte[] data) {
        guard.lockRow(uid);
        String name=Objects.toString(filename,"").replaceAll("[\\p{Cntrl}\\\\/]","_").strip();
        DocumentTextExtractor.check(!name.isBlank() && name.length()<=150,"Tên tệp tối đa 150 ký tự.");
        DocumentTextExtractor.check(guard.usage(uid)+data.length<=guard.quota(),"Không đủ dung lượng.");
        String text=DocumentTextExtractor.extract(name,data).strip();
        if(text.length()>30000)text=text.substring(0,30000);
        var item=book.save(uid,null,new PersonalItemService.Input("DOCUMENT",name,text,null,null,null,null,null,null,null));
        db.update("insert into personal_document(item_id,data_enc,file_size,media_type) values(?,?,?,?)",
                item.id(),Base64.getEncoder().encodeToString(crypto.encrypt(data)),data.length,"application/octet-stream");
        return item;
    }

    @Override
    public Download download(long uid,long id) {
        var item=book.get(uid,id);
        var rows=db.queryForList("select data_enc from personal_document where item_id=?",String.class,id);
        if(rows.isEmpty()) throw ApiException.notFound("Không có tệp.");
        return new Download(item.title(),crypto.decrypt(Base64.getDecoder().decode(rows.getFirst())));
    }

    @Override
    public Reading recognize(boolean voice,byte[] data) {
        String binary=voice?whisper:ocr;
        Path local=Path.of("media-runtime","read.mjs").toAbsolutePath();
        if(binary.isBlank()) {
            DocumentTextExtractor.check(Files.isRegularFile(local) && Files.isDirectory(local.getParent().resolve("node_modules")),
                    "Máy chủ chưa cấu hình nhận dạng. Hãy gửi văn bản.");
        }
        DocumentTextExtractor.check(data.length>0 && data.length<=DocumentTextExtractor.MAX,"Tệp nhận dạng tối đa 1,8 MB.");
        DocumentTextExtractor.check(slots.tryAcquire(),"Đang đọc một tệp khác. Hãy thử lại sau.");
        Path dir=null;
        Process process=null;
        try {
            dir=Files.createTempDirectory("bot-read-");
            Path in=dir.resolve(voice?"voice.ogg":"receipt.png");
            Path output=dir.resolve(voice?"voice.txt":"receipt.txt");
            Files.write(in,data);
            List<String> args=voice?List.of(binary,in.toString(),"--language","vi","--model","base","--output_format","txt","--output_dir",dir.toString()):
                    List.of(binary,in.toString(),dir.resolve("receipt").toString(),"-l","vie+eng");
            if(binary.isBlank()) args=List.of("node",local.toString(),voice?"voice":"receipt",in.toString(),output.toString());
            var builder=new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD).redirectOutput(ProcessBuilder.Redirect.DISCARD);
            if(binary.isBlank()) {
                // Trên Linux, thư viện nhận giọng nói cần biết chỗ đặt tệp .so đi kèm
                String arch=System.getProperty("os.arch").matches("aarch64|arm64")?"arm64":"x64";
                String old=builder.environment().getOrDefault("LD_LIBRARY_PATH","");
                builder.environment().put("LD_LIBRARY_PATH",local.getParent().resolve("node_modules").resolve("sherpa-onnx-linux-"+arch)+(old.isBlank()?"":":"+old));
            }
            process=builder.start();
            DocumentTextExtractor.check(process.waitFor(60,TimeUnit.SECONDS) && process.exitValue()==0 && Files.isRegularFile(output) && Files.size(output)<200000,"Không nhận dạng được. Hãy thử tệp rõ hơn.");
            String text=Files.readString(output).strip();
            DocumentTextExtractor.check(!text.isEmpty(),"Không tìm thấy nội dung.");
            String hint=voice?text.substring(0,Math.min(text.length(),800)):DocumentTextExtractor.receipt(text);
            return new Reading(text.substring(0,Math.min(2500,text.length())),hint);
        } catch(IOException ex) {throw ApiException.badRequest("Kiểm tra công cụ nhận dạng trên máy chủ.");}
        catch(InterruptedException ex) {Thread.currentThread().interrupt();throw ApiException.badRequest("Đã dừng nhận dạng.");}
        finally {
            slots.release();
            if(process!=null && process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
            if(dir!=null) try(var files=Files.list(dir)) {
                for(Path path:files.toList()) Files.deleteIfExists(path);
            } catch(IOException ignored) {}
            if(dir!=null) try {Files.deleteIfExists(dir);} catch(IOException ignored) {}
        }
    }

}
