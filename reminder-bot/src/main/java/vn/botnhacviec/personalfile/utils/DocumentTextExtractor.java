package vn.botnhacviec.personalfile.utils;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

public final class DocumentTextExtractor {

    public static final int MAX=1800000;

    public static void check(boolean condition,String reason) {
        if(!condition) throw ApiException.badRequest(reason);
    }

    public static String extract(String name,byte[] bytes) {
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

    public static String receipt(String text) {
        var amounts=new HashSet<Long>();
        for(String line:text.split("\\R")) {
            String f=ChatLanguage.fold(line);
            var m=java.util.regex.Pattern.compile("^(?:tong cong|tong tien|thanh tien|can thanh toan|total|tong thanh toan)\\s*[:=]?\\s*([0-9]{1,3}(?:[., ]\\d{3})+|\\d{4,12})\\s*(?:d|vnd|dong|₫)?$").matcher(f);
            if(m.matches()) {
                String digits=m.group(1).replaceAll("\\D","");
                if(digits.length()<=12 && Long.parseLong(digits)>0) amounts.add(Long.parseLong(digits));
            }
        }
        return amounts.size()==1?"chi hóa đơn "+amounts.iterator().next()+"đ":"";
    }

    private DocumentTextExtractor() {
    }
}
