# 기능별 코드 지도

[KB 홈](../KNOWLEDGE_BASE.md) · [요청·응답 명세](../api-reference.md) · [검증 절차](verification.md)

6개 컨트롤러의 20개 엔드포인트를 업무별로 묶었다. 요청 필드와 오류 코드는 API 명세에서 관리하고 여기서는 **한 기능을 고쳤을 때 함께 확인할 동작**을 다룬다.

## 직원 관리 · 등록, 상세, 수정, 삭제, 목록

[EmployeeController](../../src/main/java/com/codeit/hrbank/controller/EmployeeController.java) → [BasicEmployeeService](../../src/main/java/com/codeit/hrbank/service/basic/BasicEmployeeService.java) → [EmployeeRepository](../../src/main/java/com/codeit/hrbank/repository/EmployeeRepository.java)

- 등록·수정 요청은 프로필을 포함할 수 있는 multipart 형식이다. 이메일 중복 검사와 사번 생성은 서비스에서 확인한다.
- 수정과 삭제는 `findByIdForUpdate`로 대상 직원을 읽는다. 수정 전 값을 먼저 보존해야 변경 이력에 이전 값이 남는다.
- 삭제는 직원 행을 제거한다. 퇴사는 행을 유지하므로 통계에 미치는 효과가 다르다. 프로필 교체 시 기존 파일과 새 파일의 처리 순서도 함께 검토한다.

## 부서 관리 · 등록, 상세, 수정, 삭제, 목록

[DepartmentController](../../src/main/java/com/codeit/hrbank/controller/DepartmentController.java) → [BasicDepartmentService](../../src/main/java/com/codeit/hrbank/service/basic/BasicDepartmentService.java) → [Department](../../src/main/java/com/codeit/hrbank/entity/Department.java) · [상세 코드 가이드](../department-api-guide.md)

등록은 이름 중복, 수정은 자기 자신을 제외한 이름 중복을 확인한다. 삭제 전 소속 직원 존재 여부를 확인한다. 부서 변경은 직원 행을 수정하지 않아도 직원 CSV에 영향을 줄 수 있다. 소속 직원이 있는 부서의 미처리 리비전이 백업 판단에 쓰인다. 설명·설립일 변경도 표시가 생길 수 있어 CSV 값이 같더라도 백업이 한 번 더 실행될 수 있다.

## 변경 이력 · 검색, 건수, 상세

[ChangeLogController](../../src/main/java/com/codeit/hrbank/controller/ChangeLogController.java) → [BasicChangeLogService](../../src/main/java/com/codeit/hrbank/service/basic/BasicChangeLogService.java) → [EmployeeDiffCalculator](../../src/main/java/com/codeit/hrbank/util/EmployeeDiffCalculator.java)

직원 서비스가 `record`에 등록 시 변경 후 값, 수정 시 전후 값, 삭제 시 변경 전 값을 전달한다. 요청 IP는 [ClientIpExtractor](../../src/main/java/com/codeit/hrbank/util/ClientIpExtractor.java)에서 얻는다. 직원 삭제 후에도 이력 상세를 확인할 수 있어야 한다. 목록에는 요약을, 상세에는 변경 필드를 확인한다. 이력의 백업 처리 표시는 이력 자체를 삭제하는 동작과 별개다.

## 대시보드 · 총원, 추이, 분포

[EmployeeCountController](../../src/main/java/com/codeit/hrbank/controller/EmployeeCountController.java) → [BasicEmployeeCountService](../../src/main/java/com/codeit/hrbank/service/basic/BasicEmployeeCountService.java) → `EmployeeRepository.countEmployeesOn`

추이는 각 구간의 마지막 날짜를 기준으로 입사일이 그날까지이고 퇴사일이 없거나 그날 이후인 직원을 집계한다. 예를 들어 12월 10일 퇴사자는 9일 집계에 포함되고 10일에는 제외된다. 삭제한 직원은 현재 행이 없어 과거 집계에서도 빠진다. 분포는 부서와 직함을 구분해 조회한다. 최근 백업 카드는 백업 컨트롤러의 latest를 사용한다.

## 파일 · 다운로드

[FileController](../../src/main/java/com/codeit/hrbank/controller/FileController.java) → [BasicStoredFileService](../../src/main/java/com/codeit/hrbank/service/basic/BasicStoredFileService.java) → [LocalFileStorage](../../src/main/java/com/codeit/hrbank/storage/local/LocalFileStorage.java)

파일 ID로 DB 메타데이터를 찾고 저장 경로로 실제 파일을 읽는다. 저장 중 롤백하면 새 파일 정리를 시도하고, 삭제 시 실제 파일은 커밋 후 정리한다. DB 행이 있어도 저장 경로가 달라지면 다운로드가 실패할 수 있다. 프로필·백업 CSV·실패 로그가 같은 경로를 사용하므로 수정 시 세 종류를 함께 확인한다.

## 백업 · 실행, 검색, 최근 이력

[BackupController](../../src/main/java/com/codeit/hrbank/controller/BackupController.java) 또는 [BackUpScheduler](../../src/main/java/com/codeit/hrbank/scheduler/BackUpScheduler.java) → [BasicBackupService](../../src/main/java/com/codeit/hrbank/service/basic/BasicBackupService.java)

1. 수동 요청은 요청자 IP, 스케줄러는 `system`을 전달한다. 실행권을 얻지 못하면 수동은 409, 자동은 해당 회차를 넘긴다. 변경 없음으로 저장하는 SKIPPED와 구분한다.
2. [BasicBackupRequirementService](../../src/main/java/com/codeit/hrbank/service/basic/BasicBackupRequirementService.java)가 미처리 변경과 최신 완료 파일을 검사한다. 불필요하면 SKIPPED를 남긴다.
3. [BasicBackupHistoryService](../../src/main/java/com/codeit/hrbank/service/basic/BasicBackupHistoryService.java)가 IN_PROGRESS를 먼저 커밋한다. 전체 실행에는 긴 트랜잭션을 유지하지 않으므로 파일 작성 중에도 이력을 조회할 수 있다.
4. 미처리 대상을 고정하고 [BasicEmployeeCsvExportService](../../src/main/java/com/codeit/hrbank/service/basic/BasicEmployeeCsvExportService.java)가 직원 ID 순으로 최대 500행씩 조회한다. 완료 시 파일을 연결하고 고정한 대상만 처리한다.
5. 실패하면 반환받은 미연결 CSV ID가 있을 때 정리를 시도하고 [BasicBackupFailureService](../../src/main/java/com/codeit/hrbank/service/basic/BasicBackupFailureService.java)가 실패 로그와 이력을 처리한다. 로그 저장 실패와 이력 저장 실패는 구분해 조사한다.

검색은 [BackupRepositoryImpl](../../src/main/java/com/codeit/hrbank/repository/BackupRepositoryImpl.java)에서 정렬값과 ID를 조합한다. 최근 이력에서 상태를 생략하면 COMPLETED 기준이다. [상세 백업 가이드](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Backup-API-Guide)
