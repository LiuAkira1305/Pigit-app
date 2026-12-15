package com.pigit.shared.time;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class VietnameseLunarCalendarServiceTest {

    private final VietnameseLunarCalendarService service = new VietnameseLunarCalendarService();

    @ParameterizedTest(name = "Tết Nguyên Đán {1}: solar {0} -> 01/01/{1}")
    @CsvSource({
            "2020-01-25, 2020",
            "2021-02-12, 2021",
            "2022-02-01, 2022",
            "2023-01-22, 2023",
            "2024-02-10, 2024",
            "2025-01-29, 2025",
            "2026-02-17, 2026",
            "2027-02-06, 2027",
            "2028-01-26, 2028",
            "2029-02-13, 2029",
            "2030-02-02, 2030"
    })
    void verifiesKnownVietnameseTetDates(LocalDate solarTet, int expectedLunarYear) {
        LunarDate lunar = service.toLunarDate(solarTet);
        assertThat(lunar.day()).isEqualTo(1);
        assertThat(lunar.month()).isEqualTo(1);
        assertThat(lunar.year()).isEqualTo(expectedLunarYear);
        assertThat(lunar.leap()).isFalse();

        DualDate dual = service.toDualDate(solarTet);
        assertThat(dual.solar()).isEqualTo(solarTet);
        assertThat(dual.lunar()).isEqualTo(String.format("01/01/%04d", expectedLunarYear));
    }

    @Test
    void followsVietnamUtcPlus7NotChinaUtcPlus8() {
        // 1985: Vietnam Tet was 21 Jan 1985 (UTC+7); China Tet was 20 Feb 1985 (UTC+8).
        LunarDate vnTet1985 = service.toLunarDate(LocalDate.of(1985, 1, 21));
        assertThat(vnTet1985).isEqualTo(new LunarDate(1, 1, 1985, false));

        // 2030: Vietnam Tet is 02 Feb 2030 (UTC+7); China Tet is 03 Feb 2030 (UTC+8).
        LunarDate vnTet2030 = service.toLunarDate(LocalDate.of(2030, 2, 2));
        assertThat(vnTet2030).isEqualTo(new LunarDate(1, 1, 2030, false));
    }

    @Test
    void handlesVietnameseLeapMonthsCorrectly() {
        // 2023 has leap month 2: 2023-03-22 is 01/02/2023 (nhuận)
        LunarDate leap2023 = service.toLunarDate(LocalDate.of(2023, 3, 22));
        assertThat(leap2023).isEqualTo(new LunarDate(1, 2, 2023, true));
        assertThat(leap2023.format()).isEqualTo("01/02/2023 (nhuận)");

        // 2025 has leap month 6: 2025-07-25 is 01/06/2025 (nhuận)
        LunarDate leap2025 = service.toLunarDate(LocalDate.of(2025, 7, 25));
        assertThat(leap2025).isEqualTo(new LunarDate(1, 6, 2025, true));
        assertThat(leap2025.format()).isEqualTo("01/06/2025 (nhuận)");
    }

    @Test
    void returnsNullForNullSolarDate() {
        assertThat(service.toDualDate(null)).isNull();
    }
}
