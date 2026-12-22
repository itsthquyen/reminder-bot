package vn.botnhacviec.spending;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.web.*;
import javax.xml.stream.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;

@Service
public class PersonalFiles {
    public record Download(String name,byte[] data) {}
    public record Reading(String text,String suggestion) {}
    private final Organizer book;
    private final CryptoService crypto;
    private final JdbcTemplate db;
    private final AccountGuard guard;
    private final String ocr,whisper;
    private final java.util.concurrent.Semaphore slots=new java.util.concurrent.Semaphore(1);
    private static final int MAX=1800000;

    PersonalFiles(Organizer book,CryptoService crypto,JdbcTemplate db,AccountGuard guard,
                  @Value("${APP_TESSERACT:}") String ocr,@Value("${APP_WHISPER:}") String whisper) {
        this.book=book; this.crypto=crypto; this.db=db; this.guard=guard; this.ocr=ocr; this.whisper=whisper;
    }

    private static void check(boolean condition,String reason) {
        if(!condition) throw ApiException.badRequest(reason);
    }

    static String extract(String name,byte[] bytes) {
        String file=name.toLowerCase(Locale.ROOT);
        check(bytes.length>0 && bytes.length<=MAX,"Tệp cần nhỏ hơn 1,8 MB.");
        try {
            if(file.endsWith(".pdf")) {
                try(var pdf=Loader.loadPDF(bytes)) {
                    check(!pdf.isEncrypted() && pdf.getNumberOfPages()<=80,"PDF cần mở khóa và tối đa 80 trang.");
                    PDFTextStripper reader=new PDFTextStripper();
                    var buffer=new StringWriter(){
                        @Override public void write(String s,int off,int len) {
                            if(getBuffer().length()<30000) super.write(s,off,Math.min(len,30000-getBuffer().length()));
                        }
                    };
                    reader.writeText(pdf,buffer);
                    return buffer.toString();
                }
            }
            if(file.endsWith(".txt") || file.endsWith(".csv")) {
                var text=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                check(!text.contains("\0"),"Chỉ nhận văn bản UTF-8.");
                return text;
            }
            boolean word=file.endsWith(".docx");
            check(word || file.endsWith(".xlsx"),"Hỗ trợ PDF, DOCX, XLSX, CSV và TXT.");
            var parts=new TreeMap<String,byte[]>();
            try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))) {
                int total=0, count=0;
                for(ZipEntry e;(e=zip.getNextEntry())!=null;) {
                    check(++count<=400,"Tệp chứa quá nhiều phần.");
                    var data=zip.readNBytes(8000001-total);
                    total+=data.length;
                    check(total<=8000000,"Tệp giải nén quá lớn.");
                    if(word?e.getName().equals("word/document.xml"):e.getName().matches("xl/(sharedStrings|worksheets/sheet\\d+)\\.xml"))
                        parts.put(e.getName(),data);
                }
            }
            check(!parts.isEmpty(),"Không tìm thấy dữ liệu trong tệp.");
            var xml=XMLInputFactory.newFactory();
            xml.setProperty(XMLInputFactory.SUPPORT_DTD,false);
            xml.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES,false);
            var strings=new ArrayList<String>();
            StringBuilder out=new StringBuilder();
            for(var part:parts.entrySet()) {
                var r=xml.createXMLStreamReader(new ByteArrayInputStream(part.getValue()));
                boolean shared=part.getKey().contains("sharedStrings");
                StringBuilder cell=new StringBuilder();
                boolean index=false;
                while(r.hasNext() && out.length()<30000) {
                    int event=r.next();
                    if(event==XMLStreamConstants.START_ELEMENT) {
                        switch(r.getLocalName()) {
                            case "c" -> index="s".equals(r.getAttributeValue(null,"t"));
                            case "t","v" -> {
                                String value=r.getElementText();
                                if(shared) cell.append(value);
                                else if(index && r.getLocalName().equals("v")) out.append(strings.get(Integer.parseInt(value)));
                                else out.append(value);
                            }
                        }
                    } else if(event==XMLStreamConstants.END_ELEMENT) {
                        switch(r.getLocalName()) {
                            case "si" -> {strings.add(cell.toString());cell.setLength(0);}
                            case "p","row" -> out.append('\n');
                            case "c" -> out.append('\t');
                        }
                    }
                }
                r.close();
            }
            return out.toString();
        } catch(IOException|XMLStreamException|IndexOutOfBoundsException|NumberFormatException ex) {
            throw ApiException.badRequest("Không đọc được tệp. Kiểm tra định dạng và mật khẩu.");
        }
    }

    @Transactional
    public Organizer.Item store(long uid,String filename,byte[] data) {
        guard.lockRow(uid);
        String name=Objects.toString(filename,"").replaceAll("[\\p{Cntrl}\\\\/]","_").strip();
        check(!name.isBlank() && name.length()<=150,"Tên tệp tối đa 150 ký tự.");
        check(guard.usage(uid)+data.length<=guard.quota(),"Không đủ dung lượng.");
        String text=extract(name,data).strip();
        if(text.length()>30000)text=text.substring(0,30000);
        var item=book.save(uid,null,new Organizer.Input("DOCUMENT",name,text,null,null,null,null,null,null,null));
        db.update("insert into personal_document(item_id,data_enc,file_size,media_type) values(?,?,?,?)",
                item.id(),Base64.getEncoder().encodeToString(crypto.encrypt(data)),data.length,"application/octet-stream");
        return item;
    }

    public Download download(long uid,long id) {
        var item=book.get(uid,id);
        var rows=db.queryForList("select data_enc from personal_document where item_id=?",String.class,id);
        if(rows.isEmpty()) throw ApiException.notFound("Không có tệp.");
        return new Download(item.title(),crypto.decrypt(Base64.getDecoder().decode(rows.getFirst())));
    }

    public Reading recognize(boolean voice,byte[] data) {
        String binary=voice?whisper:ocr;
        Path local=Path.of("media-runtime","read.mjs").toAbsolutePath();
        if(binary.isBlank()) {
            check(Files.isRegularFile(local) && Files.isDirectory(local.getParent().resolve("node_modules")),
                    "Máy chủ chưa cấu hình nhận dạng. Hãy gửi văn bản.");
        }
        check(data.length>0 && data.length<=MAX,"Tệp nhận dạng tối đa 1,8 MB.");
        check(slots.tryAcquire(),"Đang đọc một tệp khác. Hãy thử lại sau.");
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
            check(process.waitFor(60,TimeUnit.SECONDS) && process.exitValue()==0 && Files.isRegularFile(output) && Files.size(output)<200000,"Không nhận dạng được. Hãy thử tệp rõ hơn.");
            String text=Files.readString(output).strip();
            check(!text.isEmpty(),"Không tìm thấy nội dung.");
            String hint=voice?text.substring(0,Math.min(text.length(),800)):receipt(text);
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

    static String receipt(String text) {
        var amounts=new HashSet<Long>();
        for(String line:text.split("\\R")) {
            String f=vn.botnhacviec.parser.ChatLanguage.fold(line);
            var m=java.util.regex.Pattern.compile("^(?:tong cong|tong tien|thanh tien|can thanh toan|total|tong thanh toan)\\s*[:=]?\\s*([0-9]{1,3}(?:[., ]\\d{3})+|\\d{4,12})\\s*(?:d|vnd|dong|₫)?$").matcher(f);
            if(m.matches()) {
                String digits=m.group(1).replaceAll("\\D","");
                if(digits.length()<=12 && Long.parseLong(digits)>0) amounts.add(Long.parseLong(digits));
            }
        }
        return amounts.size()==1?"chi hóa đơn "+amounts.iterator().next()+"đ":"";
    }
}
