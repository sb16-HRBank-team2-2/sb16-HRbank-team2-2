package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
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

    // 프로필 저장 로직
    private StoredFile saveProfile(MultipartFile profile) {
        if (profile == null || profile.isEmpty()) {
            return null;
        }

        String storagePath = UUID.randomUUID().toString();

        try (InputStream inputStream = profile.getInputStream()) {
            fileStorage.put(storagePath, inputStream);
            deleteProfileOnRollback(storagePath);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }

        StoredFile storedFile = new StoredFile(
                profile.getOriginalFilename(),
                profile.getContentType(),
                profile.getSize(),
                storagePath,
                StoredFile.Purpose.PROFILE_IMAGE
        );

        return storedFileRepository.save(storedFile);
    }

    // 저장 직후 직원의 정보 저장하기
    private void recordCreatedEmployee(Employee employee, String memo, String ipAddress) {
        Snapshot snapshot = new Snapshot(
                employee.getName(),
                employee.getEmail(),
                employee.getEmployeeNumber(),
                employee.getDepartment().getName(),
                employee.getPosition(),
                employee.getHireDate(),
                employee.getStatus().name()
        );

        changeLogService.record(ChangeLogType.CREATED, null, snapshot, memo, ipAddress);
    }

    // 직원 등록 중 Rollback 발생 시 등록한 profile 제거 로직
    private void deleteProfileOnRollback(String storagePath) {
        // 현재 트랜잭션이 끝났을 때 실행할 롤백을 spring에 등록하기
        // Transaction..Manager : Spring 클래스 : 드랜잭션 콜백 관리
        // registerSynchronization : 위 클래스의 static 메서드 : 콜백 객체를 현재 트랜잭션에 등록
        // TransactionSynchronization : Spring 인터페이스 : 트랜잭션의 여러 시점에 호출될 메서드를 정의(그 중 afterCompletion : 종료)
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
           @Override
           public void afterCompletion(int status) { // 트랜잭션이 끝나면
               if (status == TransactionSynchronization.STATUS_ROLLED_BACK) { // DB가 RollBack 됐다면
                   try {
                       fileStorage.delete(storagePath); // 디스크에 저장한 프로필 삭제
                   } catch (IOException e) {
                       // 오류가 났을때 어떤 파일이 남았는지 로그에 기록하는 방법
                       log.error("등록 롤백 후 프로필 파일 삭제 실패: {}", storagePath, e);
                   }
               }
           }
        });
    }
}
