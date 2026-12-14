package com.codeit.hrbank.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.entity.type.ChangeLogType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChangeLogTypeConverterTest {

    private final ChangeLogTypeConverter converter = new ChangeLogTypeConverter();

    @Test
    @DisplayName("ALL과 빈 값은 유형 조건 없음(null)으로 바꾼다")
    void allAndBlankBecomeNull() {
        // when & then
        assertThat(converter.convert("ALL")).isNull();
        assertThat(converter.convert("")).isNull();
        assertThat(converter.convert("  ")).isNull();
    }

    @Test
    @DisplayName("CREATED, UPDATED, DELETED는 해당 유형으로 바꾼다")
    void knownTypes() {
        // when & then
        assertThat(converter.convert("CREATED")).isEqualTo(ChangeLogType.CREATED);
        assertThat(converter.convert("UPDATED")).isEqualTo(ChangeLogType.UPDATED);
        assertThat(converter.convert("DELETED")).isEqualTo(ChangeLogType.DELETED);
    }

    @Test
    @DisplayName("알 수 없는 값은 변환에 실패한다")
    void unknownTypeFails() {
        // when & then
        assertThatThrownBy(() -> converter.convert("FOO"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
