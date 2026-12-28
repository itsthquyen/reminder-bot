package vn.botnhacviec.planner;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.planner.service.impl.SpokenCommandServiceImpl;
import java.nio.file.*;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class PlannerLanguageTest {
    @Test void recognitionIsStableUnderVietnameseSpellingAndPoliteness() throws Exception {
        var model=new SpokenCommandServiceImpl();
        var examples=Files.readAllLines(Path.of("src/test/resources/corpus/planner-chat.psv"));
        assertThat(examples).hasSize(50);
        int feature=67;
        for(String row:examples) {
            feature++;
            String phrase=row.split("\\|")[0].split(" >> ")[0];
            for(String s:List.of(phrase,"Bot ơi, "+phrase+" nhé!","Mình muốn "+phrase.toLowerCase(Locale.ROOT),
                    ChatLanguage.fold(phrase),"Giúp mình "+phrase+" với")) {
                var prediction=model.parse(s,null);
                assertThat(prediction).as(s).isNotNull();
                assertThat(prediction.action().command().split("\\|")[0]).as(s).isEqualTo(String.valueOf(feature));
            }
        }
    }

    @Test void ambiguousTextAndNegativesNeverSelectAnActionOnTheirOwn() throws Exception {
        var model=new SpokenCommandServiceImpl();
        for(String s:List.of("Mình không muốn đặt cọc 1tr","Đừng đặt lịch hẹn ăn trưa","Nói chung là mệt","Mai tôi có hẹn rồi",
                "Chưa cần chia sẻ danh sách","Ví dụ đặt cọc 1tr cho A","Đừng dời lịch họp sang mai","Ăn sáng 35k",
                "Chưa mua vé","Đổi thành 200k","Còn mai thì sao?","Hôm nay ai đi đón con cũng được",
                "Còn khoảng 4 ngày nữa thôi","thu nhập 12tr","lưu","đồng ý","hủy","thôi","tôi mua gạo 2kg","hôm qua xài hết 500k"))
            assertThat(model.parse(s,null)).as(s).isNull();
    }

    @Test void keepMeaningfulAccentsAndOptionalParticles() throws Exception {
        var model=new SpokenCommandServiceImpl();
        assertThat(model.parse("Dùng Hội thảo làm mẫu dự án",null).action().key()).isEqualTo("luumau");
        assertThat(model.parse("Đừng dùng Hội thảo làm mẫu dự án",null)).isNull();
        assertThat(model.parse("Chờ Hội duyệt thiết kế đến mai",null).action().key()).isEqualTo("cho");
        assertThat(model.parse("Lúc 17h30 nhé","hen").values()).containsEntry(2,"17h30");
        assertThat(model.parse("Đến thứ hai nhé","cho").values()).containsEntry(2,"thứ hai");
    }

    @Test void contextChangesMeaningAndSlotPosition() throws Exception {
        var model=new SpokenCommandServiceImpl();
        for(String action:List.of("hen","trong","trung","dong","mua","aidon","tai","trungkhoan")) {
            var guess=model.parse("còn mai thì sao?",action);
            assertThat(guess).as(action).isNotNull();
            assertThat(guess.continuation()).isTrue();
            assertThat(guess.action().key()).isEqualTo(action);
            assertThat(guess.values()).containsEntry(Set.of("hen","mua","aidon").contains(action)?1:0,"mai");
        }
        assertThat(model.parse("à ý mình là 350k","coc").values()).containsEntry(1,"350k");
        assertThat(model.parse("à ý mình là 350k","kiemvi").values()).containsEntry(0,"350k");
        assertThat(model.parse("à ý mình là 350k","trong")).isNull();
    }
}
