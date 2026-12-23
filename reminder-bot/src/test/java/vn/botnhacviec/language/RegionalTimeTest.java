package vn.botnhacviec.language;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.RegionalTime;
import vn.botnhacviec.medicine.constants.MedicinePatterns;

import static org.assertj.core.api.Assertions.assertThat;

class RegionalTimeTest {

    @Test
    void centralTimeWordsBecomeCommonOnes() {
        assertThat(RegionalTime.standard("tháng ni tui xài mấy")).isEqualTo("tháng này tui xài mấy");
        assertThat(RegionalTime.standard("Chiều ni có mưa không")).isEqualTo("chiều nay có mưa không");
        assertThat(RegionalTime.standard("bua ni an 50k")).isEqualTo("hôm nay an 50k");
    }

    @Test
    void whatPeopleAskToWriteDownIsKept() {
        assertThat(RegionalTime.standard("ghi: bữa ni mạ khỏe")).isEqualTo("ghi: bữa ni mạ khỏe");
    }

    /** Bỏ dấu thì “hộ chiếu chuyển sang két sắt” có đủ chữ chiều, sáng, sắt, nên từng bị ghi thành thuốc. */
    @Test
    void safesAndPassportsAreNotMedicine() {
        assertThat(MedicinePatterns.NOT_A_SCHEDULE.matcher(ChatLanguage.fold("hộ chiếu chuyển sang két sắt rồi")).matches()).isTrue();
        assertThat(MedicinePatterns.NOT_A_SCHEDULE.matcher(ChatLanguage.fold("uống sắt sáng và chiều")).matches()).isFalse();
    }
}
