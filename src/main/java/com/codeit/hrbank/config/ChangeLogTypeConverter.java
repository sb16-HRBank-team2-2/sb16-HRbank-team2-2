package com.codeit.hrbank.config;

import com.codeit.hrbank.entity.type.ChangeLogType;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/**
 * 요청 파라미터의 이력 유형을 ChangeLogType으로 바꾼다.
 * 화면은 유형 필터에서 "전체"를 고르면 type=ALL을 보낸다.
 * ALL과 빈 값은 유형 조건이 없는 것(null)으로 보고, 그 외 알 수 없는 값은 변환에 실패해 400으로 응답한다.
 */
@Component
public class ChangeLogTypeConverter implements Converter<String, ChangeLogType> {

    private static final String ALL = "ALL";

    @Override
    public ChangeLogType convert(String source) {
        String value = source.trim();
        if (value.isEmpty() || ALL.equals(value)) {
            return null;
        }
        return ChangeLogType.valueOf(value);
    }
}
