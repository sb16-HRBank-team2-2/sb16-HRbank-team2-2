package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.dto.request.validation.NullOrNotBlank;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import java.time.LocalDate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 직원 정보 수정 요청. 모든 필드는 선택이며 null이면 기존 값을 유지한다.
 * name, email, position은 값을 보내면 공백만으로 이루어질 수 없고, 줄바꿈과 제어 문자를 허용하지 않는다.
 * memo는 선택 입력이므로 비어 있거나 허용된 공백(스페이스, 탭, 줄바꿈)만 있으면 "메모 없음"(null)으로 바꾼다.
 * 화면은 메모를 비워 두면 빈 문자열을 보내기 때문이다.
 * 그 외 제어 문자가 섞인 메모는 바꾸지 않고 검증에서 거부한다.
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

    public EmployeeUpdateRequest {
        if (memo != null && memo.isBlank() && !containsForbiddenControl(memo)) {
            memo = null;
        }
    }

    // isBlank()는 \u000B, \f 같은 제어 문자도 공백으로 보므로, 메모에서 허용하는 탭과 줄바꿈 외의 제어 문자가 있으면 정규화하지 않는다.
    private static boolean containsForbiddenControl(String value) {
        return value.chars().anyMatch(c -> Character.isISOControl(c) && c != '\t' && c != '\n' && c != '\r');
    }
}
