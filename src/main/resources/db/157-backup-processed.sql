-- 기존 PostgreSQL에는 앱 재시작 전에 적용한다.
-- 기존 이력도 대기로 두어 첫 성공 백업에서 현재 직원 데이터를 한 번 더 보존한다.
ALTER TABLE change_log ADD COLUMN IF NOT EXISTS backup_processed BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_change_log_backup_pending ON change_log (id)
    WHERE backup_processed = FALSE;

-- 이미 생성한 DB에서도 부서의 미반영 변경을 보존한다.
ALTER TABLE department ADD COLUMN IF NOT EXISTS backup_revision UUID DEFAULT gen_random_uuid();
