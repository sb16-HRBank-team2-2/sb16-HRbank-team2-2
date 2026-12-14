package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmployeeCsvWriterTest {

    private final EmployeeCsvWriter csvWriter = new EmployeeCsvWriter();

    @Test
    @DisplayName("같은 출력에 헤더와 직원 행을 순서대로 이어 쓴다")
    void writesHeaderAndEmployeeRow() throws IOException {
        // given
        StringWriter output = new StringWriter();

        // when
        csvWriter.writeRow(output, List.of("이름", "부서"));
        csvWriter.writeRow(output, List.of("김하늘", "인사"));

        // then
        assertThat(output.toString()).isEqualTo("이름,부서\r\n김하늘,인사\r\n");
    }

    @Test
    @DisplayName("쉼표와 따옴표, 개행이 들어간 값도 각각 한 셀로 작성한다")
    void escapesSpecialCharacters() throws IOException {
        // given
        StringWriter output = new StringWriter();

        // when
        // 각 값이 여러 열이나 행으로 갈라지지 않도록 CSV 이스케이프를 검증한다.
        csvWriter.writeRow(output, List.of("인사,총무", "김\"하늘", "첫 줄\n둘째 줄", ""));

        // then
        assertThat(output.toString())
                .isEqualTo("\"인사,총무\",\"김\"\"하늘\",\"첫 줄\n둘째 줄\",\r\n");
    }
}
