package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.dto.request.validation.NullOrNotBlank;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import java.time.LocalDate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 직원 정보 수정 요청. 모든 필드는 선택이며 null이면 기존 값을 유지한다.
 * name, email, position, memo는 값을 보내면 공백만으로 이루어질 수 없다.
 * name, email, position은 줄바꿈과 제어 문자를 허용하지 않는다.
 * memo는 여러 줄 입력을 위해 줄바꿈과 탭만 허용한다.
 */
public record EmployeeUpdateRequest(
        @Size(max = 50) @NullOrNotBlank
        String name,
        @Email @Size(max = 255) @NullOrNotBlank
        String email,
        Long departmentId,
        @Size(max = 50) @NullOrNotBlank
        String position,
        LocalDate hireDate,
        EmployeeStatus status,
        @Size(max = 500)
        @NullOrNotBlank(allowLineBreaks = true, message = "메모는 공백만 입력하거나 제어 문자를 포함할 수 없습니다.")
        String memo
) {
}
