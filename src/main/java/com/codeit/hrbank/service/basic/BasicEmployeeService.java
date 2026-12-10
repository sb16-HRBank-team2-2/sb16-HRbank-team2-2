package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import com.codeit.hrbank.service.EmployeeService;
import com.codeit.hrbank.storage.FileStorage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicEmployeeService implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final FileStorage fileStorage;
    private final StoredFileRepository storedFileRepository;
    private final EmployeeMapper employeeMapper;
    private final ChangeLogService changeLogService;

    @Override
    @Transactional
    public EmployeeDto create(EmployeeCreateRequest request, MultipartFile profile, String ipAddress) {
        validateDuplicateEmail(request.email());

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        String employeeNumber = generateEmployeeNumber(request.hireDate());
        StoredFile storedFile = saveProfile(profile);

        Employee employee = new Employee(
                request.name(),
                request.email(),
                employeeNumber,
                department,
                request.position(),
                request.hireDate(),
                storedFile
        );

        Employee savedEmployee = employeeRepository.save(employee);
        recordCreatedEmployee(savedEmployee, request.memo(), ipAddress);
        return employeeMapper.toDto(savedEmployee);
    }

    @Override
    public EmployeeDto get(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMPLOYEE_NOT_FOUND));

        return employeeMapper.toDto(employee);
    }

    @Override
    @Transactional
    public EmployeeDto update(Long id, EmployeeUpdateRequest request, MultipartFile profile,
                              String ipAddress) {
        Employee employee = employeeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMPLOYEE_NOT_FOUND));

        // 이력 비교를 위해 값을 바꾸기 "전" 상태를 먼저 남긴다.
        Snapshot before = Snapshot.from(employee);

        validateEmailChange(employee, request.email());
        Department department = findDepartmentIfPresent(request.departmentId());

        employee.update(
                request.name(),
                request.email(),
                department,
                request.position(),
                request.hireDate(),
                request.status()
        );
        replaceProfile(employee, profile);

        changeLogService.record(ChangeLogType.UPDATED, before, Snapshot.from(employee),
                request.memo(), ipAddress);
        return employeeMapper.toDto(employee);
    }

    // 이메일 중복 검사
    public void validateDuplicateEmail(String email) {
        if (employeeRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    // 직원 번호 자동 생성
    public String generateEmployeeNumber(LocalDate hireDate) {
        int year = hireDate.getYear() % 100;
        long sequence = employeeRepository.nextEmployeeNumber();
        return String.format(Locale.ROOT, "EMP-%02d%04d", year, sequence);
    }

    // 이메일을 다른 값으로 바꿀 때만 중복 검사
    private void validateEmailChange(Employee employee, String email) {
        if (email == null || email.equals(employee.getEmail())) {
            return;
        }
        validateDuplicateEmail(email);
    }

    // 부서를 바꿀 때만 부서 조회
    private Department findDepartmentIfPresent(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
    }

    // 프로필 저장 로직
    private StoredFile saveProfile(MultipartFile profile) {
        if (profile == null || profile.isEmpty()) {
            return null;
        }

        String storagePath = UUID.randomUUID().toString();

        try (InputStream inputStream = profile.getInputStream()) {
            fileStorage.put(storagePath, inputStream);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
        // 이후 메타데이터 저장이나 다른 처리에서 롤백되면 방금 저장한 파일을 지운다.
        deleteFileOnRollback(storagePath);

        StoredFile storedFile = new StoredFile(
                profile.getOriginalFilename(),
                profile.getContentType(),
                profile.getSize(),
                storagePath,
                StoredFile.Purpose.PROFILE_IMAGE
        );

        return storedFileRepository.save(storedFile);
    }

    // 새 프로필이 오면 교체하고, 기존 프로필 메타데이터와 파일을 정리한다.
    private void replaceProfile(Employee employee, MultipartFile profile) {
        StoredFile newProfile = saveProfile(profile);
        if (newProfile == null) {
            return;
        }
        StoredFile oldProfile = employee.getStoredFile();
        employee.changeProfile(newProfile);

        if (oldProfile != null) {
            storedFileRepository.delete(oldProfile);
            deleteFileAfterCommit(oldProfile.getStoragePath());
        }
    }

    // 트랜잭션이 커밋된 뒤에 파일을 지운다. 롤백되면 기존 파일은 그대로 남는다.
    private void deleteFileAfterCommit(String storagePath) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteFileQuietly(storagePath);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteFileQuietly(storagePath);
            }
        });
    }

    // 트랜잭션이 롤백되면 이번 요청에서 새로 저장한 파일을 지운다.
    private void deleteFileOnRollback(String storagePath) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    deleteFileQuietly(storagePath);
                }
            }
        });
    }

    private void deleteFileQuietly(String storagePath) {
        try {
            fileStorage.delete(storagePath);
        } catch (IOException e) {
            log.warn("프로필 파일 삭제에 실패했습니다. storagePath={}", storagePath, e);
        }
    }

    // 저장 직후 직원의 정보 저장하기
    private void recordCreatedEmployee(Employee employee, String memo, String ipAddress) {
        changeLogService.record(ChangeLogType.CREATED, null, Snapshot.from(employee), memo, ipAddress);
    }
}
