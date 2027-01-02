package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.*;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.service.StoredFileService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.support.TestProfileImages;
import com.codeit.hrbank.util.ProfileImageValidator;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class EmployeeProfileValidationTest {
    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final StoredFileService files = mock(StoredFileService.class);
    private final StoredFileRepository metadata = mock(StoredFileRepository.class);
    private final ChangeLogService logs = mock(ChangeLogService.class);
    private final ProfileImageValidator validator = mock(ProfileImageValidator.class);
    private final BasicEmployeeService service = new BasicEmployeeService(
            employees, departments, files, metadata, mock(EmployeeMapper.class), logs, validator);
    private final EmployeeCreateRequest request = new EmployeeCreateRequest(
            "직원", "profile@example.com", 1L, "개발자", LocalDate.of(2026, 12, 1), null);
    private final MockMultipartFile profile = new MockMultipartFile(
            "profile", "profile.png", "text/html", TestProfileImages.png("new"));

    @BeforeEach
    void setUp() {
        when(departments.findById(1L)).thenReturn(Optional.of(
                new Department("개발팀", null, request.hireDate())));
        when(employees.nextEmployeeNumber()).thenReturn(1L);
    }

    @Test
    void savesVerifiedMimeAndAllOriginalBytes() throws IOException {
        when(validator.validate(profile)).thenReturn("image/png");
        when(files.save(eq("profile.png"), anyString(), eq(profile.getSize()),
                eq(StoredFile.Purpose.PROFILE_IMAGE), any(InputStream.class)))
                .thenAnswer(invocation -> {
                    assertThat(invocation.<String>getArgument(1)).isEqualTo("image/png");
                    assertThat(invocation.<InputStream>getArgument(4).readAllBytes())
                            .isEqualTo(profile.getBytes());
                    return 10L;
                });
        when(metadata.getReferenceById(10L)).thenReturn(mock(StoredFile.class));
        when(employees.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(request, profile, "127.0.0.1");

        verify(validator).validate(profile);
        verify(files).save(eq("profile.png"), eq("image/png"), eq(profile.getSize()),
                eq(StoredFile.Purpose.PROFILE_IMAGE), any(InputStream.class));
    }

    @Test
    void invalidImageNeverReachesStorageOrEmployeeSave() throws IOException {
        when(validator.validate(profile)).thenThrow(new BusinessException(ErrorCode.INVALID_FILE_TYPE));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.create(request, profile, "127.0.0.1"));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_FILE_TYPE);
        verifyNoInteractions(files, metadata, logs);
        verify(employees, never()).save(any(Employee.class));
    }

    @Test
    void readFailureBecomesFileUploadFailed() throws IOException {
        when(validator.validate(profile)).thenThrow(new IOException("read failed"));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.create(request, profile, "127.0.0.1"));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        verifyNoInteractions(files, metadata, logs);
    }
}
