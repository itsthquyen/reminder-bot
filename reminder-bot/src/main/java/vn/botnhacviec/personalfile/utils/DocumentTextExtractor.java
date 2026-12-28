package vn.botnhacviec.personalfile.utils;

import javax.xml.stream.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.personalfile.constants.DocumentTextExtractorMessages;
import vn.botnhacviec.personalfile.constants.DocumentTextExtractorPatterns;
import vn.botnhacviec.personalfile.constants.PersonalFileLimits;
import vn.botnhacviec.personalfile.constants.PersonalFileWords;

import java.util.List;
import java.util.Map;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.TreeMap;
import java.util.zip.*;

public final class DocumentTextExtractor {

    public static final int MAX=1800000;

    public static void check(boolean condition,String reason) {
        if(!condition) throw ApiException.badRequest(reason);
    }

    public static String extract(String name, byte[] bytes) {
        String file = name.toLowerCase(Locale.ROOT);
        check(bytes.length > 0 && bytes.length <= MAX, DocumentTextExtractorMessages.TEP_CAN_NHO_HON_1);
        try {
            if (file.endsWith(".pdf")) return pdf(bytes);
            if (file.endsWith(".txt") || file.endsWith(".csv")) return plain(bytes);
            boolean word = file.endsWith(".docx");
            check(word || file.endsWith(".xlsx"), DocumentTextExtractorMessages.HO_TRO_PDF_DOCX_XLSX);
            return office(officeParts(bytes, word));
        } catch (IOException | XMLStreamException | IndexOutOfBoundsException | NumberFormatException ex) {
            throw ApiException.badRequest(DocumentTextExtractorMessages.KHONG_DOC_DUOC_TEP_KIEM);
        }
    }

    private static String pdf(byte[] bytes) throws IOException {
        try(var pdf=Loader.loadPDF(bytes)) {
            check(!pdf.isEncrypted() && pdf.getNumberOfPages()<=PersonalFileLimits.MAX_PDF_PAGES,DocumentTextExtractorMessages.PDF_CAN_MO_KHOA_VA);
            PDFTextStripper reader=new PDFTextStripper();
            var buffer=new StringWriter(){
                @Override public void write(String s,int off,int len) {
                    if(getBuffer().length()<PersonalFileLimits.MAX_TEXT) super.write(s,off,Math.min(len,PersonalFileLimits.MAX_TEXT-getBuffer().length()));
                }
            };
            reader.writeText(pdf,buffer);
            return buffer.toString();
        }
    }

    private static String plain(byte[] bytes) throws IOException {
        var text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        check(!text.contains("\0"),DocumentTextExtractorMessages.CHI_NHAN_VAN_BAN_UTF);
        return text;
    }

    /** Tệp Office là tệp nén: chỉ lấy phần có chữ, và chặn tệp giải nén ra quá lớn. */
    private static TreeMap<String, byte[]> officeParts(byte[] bytes, boolean word) throws IOException {
        var parts=new TreeMap<String,byte[]>();
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))) {
            int total=0, count=0;
            for(ZipEntry e;(e=zip.getNextEntry())!=null;) {
                check(++count<=PersonalFileLimits.MAX_ZIP_PARTS,DocumentTextExtractorMessages.TEP_CHUA_QUA_NHIEU_PHAN);
                var data=zip.readNBytes(PersonalFileLimits.MAX_UNZIPPED_BYTES + 1-total);
                total+=data.length;
                check(total<=PersonalFileLimits.MAX_UNZIPPED_BYTES,DocumentTextExtractorMessages.TEP_GIAI_NEN_QUA_LON);
                if(word?e.getName().equals("word/document.xml"):DocumentTextExtractorPatterns.XL_SHAREDSTRINGS_WORKSHEETS_SHEET.matcher(e.getName()).matches())
                    parts.put(e.getName(),data);
            }
        }
        check(!parts.isEmpty(),DocumentTextExtractorMessages.KHONG_TIM_THAY_DU_LIEU);
        return parts;
    }

    private static String office(TreeMap<String, byte[]> parts) throws XMLStreamException {
        var xml=XMLInputFactory.newFactory();
        xml.setProperty(XMLInputFactory.SUPPORT_DTD,false);
        xml.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES,false);
        var strings=new ArrayList<String>();
        StringBuilder out=new StringBuilder();
        for(var part:parts.entrySet()) readPart(xml, part, strings, out);
        return out.toString();
    }

    /** Bảng tính giữ chữ ở phần sharedStrings, ô chỉ ghi số thứ tự của chữ. */
    private static void readPart(XMLInputFactory xml, Map.Entry<String, byte[]> part, List<String> strings, StringBuilder out) throws XMLStreamException {
        var r=xml.createXMLStreamReader(new ByteArrayInputStream(part.getValue()));
        boolean shared=part.getKey().contains("sharedStrings");
        StringBuilder cell=new StringBuilder();
        boolean index=false;
        while(r.hasNext() && out.length()<PersonalFileLimits.MAX_TEXT) {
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
                    case PersonalFileWords.SI -> {strings.add(cell.toString());cell.setLength(0);}
                    case "p","row" -> out.append('\n');
                    case "c" -> out.append('\t');
                }
            }
        }
        r.close();
    }

    public static String receipt(String text) {
        var amounts=new HashSet<Long>();
        for(String line:text.split("\\R")) {
            String f=ChatLanguage.fold(line);
            var m=DocumentTextExtractorPatterns.TOTAL_LINE.matcher(f);
            if(m.matches()) {
                String digits=m.group(1).replaceAll("\\D","");
                if(digits.length()<=PersonalFileLimits.MAX_AMOUNT_DIGITS && Long.parseLong(digits)>0) amounts.add(Long.parseLong(digits));
            }
        }
        return amounts.size()==1?DocumentTextExtractorMessages.CHI_HOA_DON.formatted(amounts.iterator().next()):"";
    }

    private DocumentTextExtractor() {
    }
}
