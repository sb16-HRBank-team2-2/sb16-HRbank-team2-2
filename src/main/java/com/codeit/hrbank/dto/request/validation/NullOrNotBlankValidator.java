package com.codeit.hrbank.dto.request.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * null은 허용하고, 값이 있으면 다음을 거부한다.
 * - 공백만으로 이루어진 값 (줄바꿈 없는 공백 U+00A0, U+2007, U+202F,
 *   폭 없는 서식 문자 U+200B, U+FEFF, U+E0001, 한글 채움 문자 U+3164 등
 *   눈에 보이지 않는 문자만 있는 값 포함)
 * - 제어 문자(\n, \r, \t, U+0085 등)
 * - 유니코드 줄·문단 구분자(U+2028, U+2029)
 * allowLineBreaks가 true면 \n, \r, \t, U+2028, U+2029는 허용하고 나머지 규칙은 그대로 적용한다.
 * 서로게이트 쌍으로 표현되는 문자도 한 문자로 판단하도록 코드 포인트 단위로 검사한다.
 * 문자열을 한 번만 순회하므로 입력 길이에 비례하는 시간에 끝난다.
 */
public class NullOrNotBlankValidator implements ConstraintValidator<NullOrNotBlank, String> {

    private boolean allowLineBreaks;

    @Override
    public void initialize(NullOrNotBlank constraintAnnotation) {
        this.allowLineBreaks = constraintAnnotation.allowLineBreaks();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        boolean hasVisibleCharacter = false;
        for (int i = 0; i < value.length(); ) {
            int codePoint = value.codePointAt(i);
            i += Character.charCount(codePoint);
            if (isForbidden(codePoint)) {
                return false;
            }
            if (!isInvisible(codePoint)) {
                hasVisibleCharacter = true;
            }
        }
        return hasVisibleCharacter;
    }

    private boolean isForbidden(int codePoint) {
        if (allowLineBreaks && isAllowedLineBreak(codePoint)) {
            return false;
        }
        return isLineBreakOrControl(codePoint);
    }

    private static boolean isAllowedLineBreak(int codePoint) {
        return codePoint == '\n'
                || codePoint == '\r'
                || codePoint == '\t'
                || codePoint == 0x2028
                || codePoint == 0x2029;
    }

    private static boolean isLineBreakOrControl(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isISOControl(codePoint)
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }

    private static boolean isInvisible(int codePoint) {
        return Character.isWhitespace(codePoint)
                || Character.isSpaceChar(codePoint)
                || Character.getType(codePoint) == Character.FORMAT
                || isBlankLookingLetter(codePoint);
    }

    /**
     * 글자로 분류되지만 화면에 아무것도 보이지 않는 문자.
     * 한글 채움 문자(U+115F, U+1160, U+3164, U+FFA0)와 점자 빈칸(U+2800).
     */
    private static boolean isBlankLookingLetter(int codePoint) {
        return codePoint == 0x115F
                || codePoint == 0x1160
                || codePoint == 0x3164
                || codePoint == 0xFFA0
                || codePoint == 0x2800;
    }
}
