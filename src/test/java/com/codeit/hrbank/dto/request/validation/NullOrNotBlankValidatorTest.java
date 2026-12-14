package com.codeit.hrbank.dto.request.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NullOrNotBlankValidatorTest {

    private final NullOrNotBlankValidator validator = new NullOrNotBlankValidator();

    @Test
    @DisplayName("null은 변경 없음으로 보고 통과한다")
    void nullIsValid() {
        // when & then
        assertTrue(validator.isValid(null, null));
    }

    @Test
    @DisplayName("일반 값과 앞뒤 공백이 있는 값은 통과한다")
    void normalValue() {
        // when & then
        assertTrue(validator.isValid("김철수", null));
        assertTrue(validator.isValid("  대리  ", null));
        assertTrue(validator.isValid("kim.cs@hrbank.com", null));
    }

    @Test
    @DisplayName("서로게이트 쌍으로 표현되는 보이는 문자는 통과한다")
    void supplementaryVisibleCharacterIsValid() {
        // when & then
        assertTrue(validator.isValid("\uD83D\uDE00", null));
        assertTrue(validator.isValid("\uD842\uDFB7", null));
    }

    @Test
    @DisplayName("빈 문자열과 공백만 있는 값은 거부한다")
    void blankIsInvalid() {
        // when & then
        assertFalse(validator.isValid("", null));
        assertFalse(validator.isValid("   ", null));
    }

    @Test
    @DisplayName("줄바꿈 없는 유니코드 공백만 있는 값은 거부한다")
    void nonBreakingSpaceOnlyIsInvalid() {
        // when & then
        assertFalse(validator.isValid("\u00A0", null));
        assertFalse(validator.isValid("\u2007", null));
        assertFalse(validator.isValid("\u202F", null));
        assertFalse(validator.isValid(" \u00A0\u3000 ", null));
    }

    @Test
    @DisplayName("폭 없는 서식 문자만 있는 값은 거부하고, 글자와 섞이면 통과한다")
    void formatCharacterOnlyIsInvalid() {
        // when & then
        assertFalse(validator.isValid("\u200B", null));
        assertFalse(validator.isValid("\uFEFF\u200B", null));
        assertTrue(validator.isValid("김\u200B철수", null));
        assertTrue(validator.isValid("김\u00A0철수", null));
    }

    @Test
    @DisplayName("서로게이트 쌍으로 표현되는 서식 문자만 있는 값은 거부한다")
    void supplementaryFormatCharacterOnlyIsInvalid() {
        // when & then
        assertFalse(validator.isValid("\uDB40\uDC01", null));
        assertFalse(validator.isValid("\uDB40\uDC20", null));
        assertFalse(validator.isValid("\uDB40\uDC01\uDB40\uDC20 ", null));
        assertTrue(validator.isValid("김\uDB40\uDC01철수", null));
    }

    @Test
    @DisplayName("한글 채움 문자와 점자 빈칸만 있는 값은 거부한다")
    void blankLookingLetterOnlyIsInvalid() {
        // when & then
        assertFalse(validator.isValid("\u3164", null));
        assertFalse(validator.isValid("\u115F\u1160", null));
        assertFalse(validator.isValid("\uFFA0", null));
        assertFalse(validator.isValid("\u2800", null));
        assertTrue(validator.isValid("김\u3164철수", null));
    }

    @Test
    @DisplayName("줄바꿈이 포함된 값은 거부한다")
    void newlineIsInvalid() {
        // when & then
        assertFalse(validator.isValid("김\n철수", null));
        assertFalse(validator.isValid("김철수\r\n", null));
    }

    @Test
    @DisplayName("유니코드 줄 구분자와 문단 구분자가 섞인 값은 거부한다")
    void unicodeLineSeparatorIsInvalid() {
        // when & then
        assertFalse(validator.isValid("김\u2028철수", null));
        assertFalse(validator.isValid("김\u2029철수", null));
    }

    @Test
    @DisplayName("탭, NEL 등 제어 문자가 섞인 값은 거부한다")
    void controlCharacterIsInvalid() {
        // when & then
        assertFalse(validator.isValid("김\t철수", null));
        assertFalse(validator.isValid("김\u0085철수", null));
        assertFalse(validator.isValid("김\u000B철수", null));
        assertFalse(validator.isValid("김\u000C철수", null));
    }

    @Test
    @DisplayName("매우 긴 입력도 입력 길이에 비례하는 시간에 끝난다")
    void longInputIsFast() {
        // given
        String longValue = "a".repeat(1_000_000) + "\n";

        // when & then
        assertTimeoutPreemptively(Duration.ofMillis(500),
                () -> assertFalse(validator.isValid(longValue, null)));
    }
}
