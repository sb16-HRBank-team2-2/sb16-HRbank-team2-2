package com.codeit.hrbank.dto.request.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * null은 허용하고, 값이 있으면 다음을 거부한다.
 * - 공백만으로 이루어진 값 (줄바꿈 없는 공백 U+00A0, U+2007, U+202F와
 *   폭 없는 서식 문자 U+200B, U+FEFF 등 눈에 보이지 않는 문자만 있는 값 포함)
 * - 제어 문자(\n, \r, \t, U+0085 등)
 * - 유니코드 줄·문단 구분자(U+2028, U+2029)
 * 문자열을 한 번만 순회하므로 입력 길이에 비례하는 시간에 끝난다.
 */
public class NullOrNotBlankValidator implements ConstraintValidator<NullOrNotBlank, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        boolean hasVisibleCharacter = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (isLineBreakOrControl(c)) {
                return false;
            }
            if (!isInvisible(c)) {
                hasVisibleCharacter = true;
            }
        }
        return hasVisibleCharacter;
    }

    private static boolean isLineBreakOrControl(char c) {
        int type = Character.getType(c);
        return Character.isISOControl(c)
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }

    private static boolean isInvisible(char c) {
        return Character.isWhitespace(c)
                || Character.isSpaceChar(c)
                || Character.getType(c) == Character.FORMAT;
    }
}
