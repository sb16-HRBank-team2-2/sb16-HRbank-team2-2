package com.codeit.hrbank.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmployeeUpdateRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("메모가 null이면 통과한다")
    void nullMemoIsValid() {
        // when & then
        assertThat(memoViolations(null)).isEmpty();
    }

    @Test
    @DisplayName("빈 메모와 공백·줄바꿈만 있는 메모는 null로 바뀌고 통과한다")
    void blankMemoBecomesNull() {
        // when & then
        for (String blank : new String[] {"", "   ", "\n\n", " \t\r\n "}) {
            EmployeeUpdateRequest request = requestWithMemo(blank);

            assertThat(request.memo()).isNull();
            assertThat(validator.validate(request)).isEmpty();
        }
    }

    @Test
    @DisplayName("화면처럼 모든 칸과 빈 메모를 보내도 검증을 통과한다")
    void fullRequestWithEmptyMemoIsValid() {
        // given
        EmployeeUpdateRequest request = new EmployeeUpdateRequest(
                "박민수", "park@hrbank.com", 1L, "대리", null, null, "");

        // when & then
        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.memo()).isNull();
    }

    @Test
    @DisplayName("보이지 않는 특수 문자만 있는 메모는 거부한다")
    void invisibleOnlyMemoIsInvalid() {
        // when & then
        assertThat(memoViolations("\u00A0\u3164")).isNotEmpty();
    }

    @Test
    @DisplayName("내용이 있는 여러 줄 메모와 탭은 그대로 허용한다")
    void multiLineMemoIsValid() {
        // given
        String memo = "부서 이동에 따른 직함 변경\n- 승인자: 박팀장";

        // when & then
        assertThat(memoViolations(memo)).isEmpty();
        assertThat(requestWithMemo(memo).memo()).isEqualTo(memo);
        assertThat(memoViolations("첫 줄\r\n둘째 줄")).isEmpty();
        assertThat(memoViolations("항목\t값")).isEmpty();
    }

    @Test
    @DisplayName("메모에 줄바꿈이 아닌 제어 문자가 있으면 거부한다")
    void memoWithOtherControlCharacterIsInvalid() {
        // when & then
        assertThat(memoViolations("메모\u0000")).isNotEmpty();
        assertThat(memoViolations("메모\u000B내용")).isNotEmpty();
    }

    @Test
    @DisplayName("금지된 제어 문자만 있는 메모는 null로 바꾸지 않고 거부한다")
    void controlOnlyMemoIsNotNormalized() {
        // when & then
        for (String memo : new String[] {"\u000B", "\f", " \u000B ", "\u001C"}) {
            EmployeeUpdateRequest request = requestWithMemo(memo);

            assertThat(request.memo()).isEqualTo(memo);
            assertThat(validator.validate(request)).isNotEmpty();
        }
    }

    @Test
    @DisplayName("이름은 기존처럼 줄바꿈을 허용하지 않는다")
    void nameStillRejectsLineBreak() {
        // given
        EmployeeUpdateRequest request = new EmployeeUpdateRequest("김\n철수", null, null, null, null, null, null);

        // when
        Set<ConstraintViolation<EmployeeUpdateRequest>> violations = validator.validate(request);

        // then
        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    private EmployeeUpdateRequest requestWithMemo(String memo) {
        return new EmployeeUpdateRequest(null, null, null, null, null, null, memo);
    }

    private Set<ConstraintViolation<EmployeeUpdateRequest>> memoViolations(String memo) {
        return validator.validateProperty(requestWithMemo(memo), "memo");
    }
}
