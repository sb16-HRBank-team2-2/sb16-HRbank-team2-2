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
        assertThat(memoViolations(null)).isEmpty();
    }

    @Test
    @DisplayName("공백이나 줄바꿈만 있는 메모는 거부한다")
    void blankMemoIsInvalid() {
        assertThat(memoViolations("   ")).isNotEmpty();
        assertThat(memoViolations("\n\n")).isNotEmpty();
        assertThat(memoViolations(" \t\r\n ")).isNotEmpty();
        assertThat(memoViolations("\u00A0\u3164")).isNotEmpty();
    }

    @Test
    @DisplayName("내용이 있는 여러 줄 메모와 탭은 허용한다")
    void multiLineMemoIsValid() {
        assertThat(memoViolations("부서 이동에 따른 직함 변경\n- 승인자: 박팀장")).isEmpty();
        assertThat(memoViolations("첫 줄\r\n둘째 줄")).isEmpty();
        assertThat(memoViolations("항목\t값")).isEmpty();
    }

    @Test
    @DisplayName("메모에 줄바꿈이 아닌 제어 문자가 있으면 거부한다")
    void memoWithOtherControlCharacterIsInvalid() {
        assertThat(memoViolations("메모\u0000")).isNotEmpty();
        assertThat(memoViolations("메모\u000B내용")).isNotEmpty();
    }

    @Test
    @DisplayName("이름은 기존처럼 줄바꿈을 허용하지 않는다")
    void nameStillRejectsLineBreak() {
        EmployeeUpdateRequest request = new EmployeeUpdateRequest("김\n철수", null, null, null, null, null, null);

        Set<ConstraintViolation<EmployeeUpdateRequest>> violations = validator.validate(request);

        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    private Set<ConstraintViolation<EmployeeUpdateRequest>> memoViolations(String memo) {
        EmployeeUpdateRequest request = new EmployeeUpdateRequest(null, null, null, null, null, null, memo);
        return validator.validateProperty(request, "memo");
    }
}
