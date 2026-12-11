package com.codeit.hrbank.dto.request.validation;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE_USE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * null은 "변경 없음"으로 허용하고, 값이 있으면 공백만으로 이루어지거나
 * 줄바꿈·제어 문자를 포함한 값을 거부한다.
 * 부분 수정(PATCH) 요청처럼 보내지 않은 필드는 그대로 두는 곳에서 사용한다.
 */
@Documented
@Constraint(validatedBy = NullOrNotBlankValidator.class)
@Target({FIELD, METHOD, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
public @interface NullOrNotBlank {

    String message() default "공백만 입력하거나 줄바꿈·제어 문자를 포함할 수 없습니다.";

    /**
     * true면 여러 줄 입력을 위해 줄바꿈(\n, \r, U+2028, U+2029)과 탭을 허용한다.
     * 공백만 있는 값과 그 외 제어 문자는 계속 거부한다.
     */
    boolean allowLineBreaks() default false;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
