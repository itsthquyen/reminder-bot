package vn.botnhacviec.assistant;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.domain.Note;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.NoteSearchRanker;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class NoteLanguageTest {
    static List<String[]> corpus() throws Exception {
        var rows=new java.util.ArrayList<String[]>();
        for(String file:List.of("note-dialogues.psv","note-scenarios.psv")) {
            rows.addAll(read(file));
        }
        return rows;
    }

    private static List<String[]> read(String file) throws Exception {
        try(var r=new BufferedReader(new InputStreamReader(
                NoteLanguageTest.class.getResourceAsStream("/"+file),StandardCharsets.UTF_8))) {
            return r.lines().filter(line->!line.startsWith("#")).map(line->line.split("\\|")).toList();
        }
    }

    static Stream<Arguments> saves() throws Exception {
        return corpus().stream().flatMap(row->Stream.of("ghi: ","note: ","ghi chú lại ","lưu giúp mình ",
                "lưu hộ tôi ","lưu giùm tui ","lưu lại cho mình ","ghi nhanh ","note lại giúp mình ",
                "tạo một ghi chú mới: ","thêm ghi chú ","lưu vào ghi chú ","bot ơi, lưu lại ","viết ghi chú ",
                "luu lai giup minh ","ghi nhớ: ","ghi vào sổ tay ","chép lại vào ghi chú ",
                "lưu giúp mình vào sổ tay ","tạo một bản note ","note nhanh ","phiền bạn lưu lại ",
                "bạn giúp mình ghi lại ","thêm vào mục ghi chú ").map(prefix->Arguments.of(prefix+row[0],row[0])));
    }

    @ParameterizedTest(name="{0}")
    @MethodSource("saves")
    void keepsText(String input,String expected) {
        assertThat(NoteLanguage.save(input)).as(input).hasValue(expected);
    }

    static Stream<Arguments> recalls() throws Exception {
        return corpus().stream().flatMap(row->Stream.of(row[1]+"?",row[2],"tìm ghi chú về "+row[2],
                "đọc lại ghi chú "+row[2],"cho mình xem ghi chú "+row[2],"tìm lại ghi chú có từ khóa "+row[2],
                "ghi chú nào có nhắc đến "+row[2]+"?","mình từng ghi gì về "+row[2]+"?",
                "tìm trong ghi chú "+row[2],"bot ơi, cho mình coi lại note về "+row[2]+" nhé",
                "trước đây mình đã lưu gì về "+row[2]+"?","mình muốn xem lại ghi chú về "+row[2])
                .map(input->Arguments.of(input,row[0])));
    }

    static NoteService.NoteView note(long id,String value) {
        return new NoteService.NoteView(id,Note.Kind.TEXT,value,null,null,null,null,false,Instant.EPOCH);
    }

    @ParameterizedTest(name="{0}")
    @MethodSource("recalls")
    void matchesStoredNote(String input,String expected) {
        assertThat(NoteLanguage.save(input)).as(input).isEmpty();
        if(input.contains("ghi chú") || input.contains("note về") || input.contains("từng ghi gì") || input.contains("đã lưu gì"))
            assertThat(NoteLanguage.recall(input)).as(input).isTrue();
        var notes=List.of(note(3,"Số điện thoại bạn Quỳnh 0900000099"),note(2,"Email của Quỳnh là demo@example.org"),
                note(1,expected));
        var matches=NoteSearchRanker.rank(notes,NoteLanguage.topic(input),5);
        assertThat(matches).as(input).isNotEmpty();
        assertThat(matches.getFirst().content()).as(input).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings={"đừng lưu số điện thoại này","lưu gì rồi?","ghi chú của tôi","ghi chú mới nhất",
            "ghi chú hôm qua","ghi lại sau","xem ghi chú thứ hai","bạn đã lưu gì về Lan?",
            "ghi giúp tôi chi 200k mua sách","ghi hộ t khoản thu 1tr","nhắc tôi mai 8h lưu tài liệu",
            "tìm lại ghi chú mật khẩu","tôi có lưu mã cửa chưa?","ghi chú số 12","ghi chú về hợp đồng ở đâu?",
            "nhổ răng khôn 850k","nho răng khôn 850k","nhổ răng hết 1tr","nho rang khon 850k"})
    void notASave(String input) {
        assertThat(NoteLanguage.save(input)).isEmpty();
    }
}
