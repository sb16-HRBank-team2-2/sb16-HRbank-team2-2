package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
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
import com.codeit.hrbank.service.EmployeeService;
import com.codeit.hrbank.service.StoredFileService;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import com.codeit.hrbank.util.ProfileImageValidator;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicEmployeeService implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final StoredFileService storedFileService;
    private final StoredFileRepository storedFileRepository;
    private final EmployeeMapper employeeMapper;
    private final ChangeLogService changeLogService;
    private final ProfileImageValidator profileImageValidator;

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
    public EmployeeDto update(Long id, EmployeeUpdateRequest request, MultipartFile profile, String ipAddress) {
        // 동시 수정이 서로의 변경을 덮어쓰지 않도록 직원 행을 잠그고 조회한다.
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
        replaceProfileIfPresent(employee, profile);
        flushTranslatingEmailConflict();

        changeLogService.record(ChangeLogType.UPDATED, before, Snapshot.from(employee),
                request.memo(), ipAddress);
        return employeeMapper.toDto(employee);
    }

    /**
     * 직원을 삭제하고 삭제 이력을 남긴다.
     * - 동시에 진행 중인 수정과 부딪히지 않도록 직원 행을 잠그고 조회한다.
     * - 삭제 후에는 직원 정보를 읽을 수 없으므로 삭제 전에 스냅샷을 만들어 이력에 기록한다.
     * - 직원이 프로필 파일을 참조하므로 직원을 먼저 지운 뒤 프로필 파일을 지운다.
     *   파일 정보는 같은 트랜잭션에서, 실제 파일은 커밋 후에 지워진다(StoredFileService.delete).
     */
    @Override
    @Transactional
    public void delete(Long id, String ipAddress) {
        Employee employee = employeeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMPLOYEE_NOT_FOUND));

        Snapshot before = Snapshot.from(employee);
        Long profileImageId = employee.getStoredFile() != null ? employee.getStoredFile().getId() : null;

        changeLogService.record(ChangeLogType.DELETED, before, null, null, ipAddress);
        employeeRepository.delete(employee);
        deleteProfileIfPresent(profileImageId);
    }


    @Override
    public CursorPageResponse<EmployeeDto> search(EmployeeSearchRequest searchRequest,
                                                  EmployeePageRequest pageRequest
    ) {
        if (searchRequest.hireDateFrom() != null && searchRequest.hireDateTo() != null
                && searchRequest.hireDateFrom().isAfter(searchRequest.hireDateTo())) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }

        int size = pageRequest.size();
        List<Employee> rows = employeeRepository.searchPage(searchRequest, pageRequest);

        // 요청한 개수보다 한 건 더 옴 -> 다음 페이지 있음
        boolean hasNext = rows.size() > size;
        // size 만큼 페이지 or 나머지 전부
        List<Employee> page = hasNext ? rows.subList(0, size) : rows;

        String nextCursor = null;
        Long nextIdAfter = null;

        if (hasNext) {
            Employee last = page.getLast(); // 마지막 직원

            nextCursor = switch (pageRequest.sortField()) {
                case "name" -> last.getName();
                case "employeeNumber" -> last.getEmployeeNumber();
                case "hireDate" -> last.getHireDate().toString();
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 기준입니다.");
            };
            nextIdAfter = last.getId();
        }

        List<EmployeeDto> content = page.stream()
                .map(employeeMapper::toDto)
                .toList();

        long totalElements = employeeRepository.countBySearchConditions(searchRequest);

        return new CursorPageResponse<>(
                content, nextCursor, nextIdAfter, content.size(), totalElements, hasNext
        );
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

    // 다른 직원과 동시에 같은 이메일로 바꿔 사전 검사를 통과한 경우, DB 고유 제약 위반을 DUPLICATE_EMAIL로 바꾼다.
    private void flushTranslatingEmailConflict() {
        try {
            employeeRepository.flush();
        } catch (DataIntegrityViolationException e) {
            if (isEmailUniqueViolation(e)) {
                throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
            }
            throw e;
        }
    }

    private boolean isEmailUniqueViolation(DataIntegrityViolationException e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && violation.getConstraintName().toLowerCase(Locale.ROOT).contains("email")) {
                return true;
            }
            String message = cause.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains("(email)")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    // 프로필 저장 로직
    private StoredFile saveProfile(MultipartFile profile) {
        if (profile == null || profile.isEmpty()) {
            return null;
        }

        try {
            String verifiedContentType = profileImageValidator.validate(profile);
            try (InputStream inputStream = profile.getInputStream()) {
                Long fileId = storedFileService.save(
                        profile.getOriginalFilename(),
                        verifiedContentType,
                        profile.getSize(),
                        StoredFile.Purpose.PROFILE_IMAGE,
                        inputStream
                );
                return storedFileRepository.getReferenceById(fileId);
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    /**
     * 새 프로필 이미지가 있으면 저장해 직원에 연결하고, 예전 프로필 파일은 지운다.
     * - 새 이미지가 없으면 기존 프로필을 그대로 둔다.
     * - 예전 파일 정보는 같은 트랜잭션에서, 실제 파일은 커밋 후에 지워진다.
     */
    private void replaceProfileIfPresent(Employee employee, MultipartFile profile) {
        StoredFile newProfile = saveProfile(profile);
        if (newProfile == null) {
            return;
        }
        Long oldProfileId = employee.getStoredFile() != null ? employee.getStoredFile().getId() : null;
        employee.changeProfile(newProfile);
        deleteProfileIfPresent(oldProfileId);
    }

    // 삭제된 직원의 프로필 파일 정리
    private void deleteProfileIfPresent(Long profileImageId) {
        if (profileImageId != null) {
            storedFileService.delete(profileImageId);
        }
    }

    // 저장 직후 직원의 정보 저장하기
    private void recordCreatedEmployee(Employee employee, String memo, String ipAddress) {
        changeLogService.record(ChangeLogType.CREATED, null, Snapshot.from(employee), memo, ipAddress);
    }
}
