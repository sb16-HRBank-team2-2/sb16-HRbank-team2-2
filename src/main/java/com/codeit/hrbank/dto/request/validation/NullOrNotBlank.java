package com.codeit.hrbank.dto.request.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * null은 "변경 없음"으로 허용하고, 값이 있으면 공백만으로 이루어지거나 줄바꿈을 포함할 수 없다.
 * 정규식 없이 문자열을 한 번만 검사하므로 입력 길이에 비례하는 시간에 끝난다.
 */
@Documented
@Constraint(validatedBy = NullOrNotBlankValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NullOrNotBlank {

    String message() default "공백만 입력하거나 줄바꿈·제어 문자를 포함할 수 없습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
