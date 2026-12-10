package com.codeit.hrbank.dto.request.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * null은 허용하고, 값이 있으면 다음을 거부한다.
 * - 공백만으로 이루어진 값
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
        boolean hasNonWhitespace = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (isLineBreakOrControl(c)) {
                return false;
            }
            if (!Character.isWhitespace(c)) {
                hasNonWhitespace = true;
            }
        }
        return hasNonWhitespace;
    }

    private static boolean isLineBreakOrControl(char c) {
        int type = Character.getType(c);
        return Character.isISOControl(c)
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }
}
