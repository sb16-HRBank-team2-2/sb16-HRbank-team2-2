package com.codeit.hrbank.entity.type;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DepartmentSortFieldTest {

    @Test
    @DisplayName("\"name\"은 NAME으로 변환된다")
    void fromName() {
        // when
        DepartmentSortField result = DepartmentSortField.from("name");

        // then
        assertThat(result).isEqualTo(DepartmentSortField.NAME);
    }

    @Test
    @DisplayName("\"establishedDate\"는 ESTABLISHED_DATE로 변환된다")
    void fromEstablishedDate() {
        // when
        DepartmentSortField result = DepartmentSortField.from("establishedDate");

        // then
        assertThat(result).isEqualTo(DepartmentSortField.ESTABLISHED_DATE);
    }

    @Test
    @DisplayName("지원하지 않는 값이면 INVALID_SORT_FIELD 예외가 발생하고 details에 입력값이 담긴다")
    void fromInvalid() {
        // when & then
        assertThatThrownBy(() -> DepartmentSortField.from("employeeCount"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo(ErrorCode.INVALID_SORT_FIELD);
                    assertThat(be.getDetails()).isEqualTo("sortField: employeeCount");
                });
    }

    @Test
    @DisplayName("대소문자가 다르면(\"Name\") INVALID_SORT_FIELD 예외가 발생한다")
    void fromDifferentCase() {
        // when & then
        assertThatThrownBy(() -> DepartmentSortField.from("Name"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_SORT_FIELD);
    }

    @Test
    @DisplayName("null이면 INVALID_SORT_FIELD 예외가 발생한다")
    void fromNull() {
        // when & then
        assertThatThrownBy(() -> DepartmentSortField.from(null))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_SORT_FIELD);
    }
}
