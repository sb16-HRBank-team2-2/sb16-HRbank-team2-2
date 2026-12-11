CREATE TABLE file_metadata (
    id BIGSERIAL PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL UNIQUE,
    purpose VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE department (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    established_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    backup_revision UUID DEFAULT gen_random_uuid()
);

CREATE TABLE employee (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    employee_number VARCHAR(30) NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    position VARCHAR(50) NOT NULL,
    hire_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    profile_image_id BIGINT UNIQUE,
    resigned_at DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_employee_department
        FOREIGN KEY (department_id) REFERENCES department (id) ON DELETE RESTRICT,
    CONSTRAINT fk_employee_profile_image
        FOREIGN KEY (profile_image_id) REFERENCES file_metadata (id) ON DELETE RESTRICT
);

-- 직원이 삭제되어도 이력이 남도록 사번과 이름을 저장한다.
CREATE TABLE change_log (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(20) NOT NULL,
    employee_number VARCHAR(30) NOT NULL,
    employee_name VARCHAR(50) NOT NULL,
    memo VARCHAR(500),
    ip_address VARCHAR(45) NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    backup_processed BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE change_log_diff (
    id BIGSERIAL PRIMARY KEY,
    change_log_id BIGINT NOT NULL,
    property_name VARCHAR(50) NOT NULL,
    before_value VARCHAR(500),
    after_value VARCHAR(500),
    CONSTRAINT fk_change_log_diff_change_log
        FOREIGN KEY (change_log_id) REFERENCES change_log (id) ON DELETE CASCADE
);

CREATE TABLE backup (
    id BIGSERIAL PRIMARY KEY,
    worker VARCHAR(45) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL,
    file_id BIGINT UNIQUE,
    CONSTRAINT fk_backup_file
        FOREIGN KEY (file_id) REFERENCES file_metadata (id) ON DELETE RESTRICT
);


CREATE INDEX idx_change_log_changed_at_id ON change_log (changed_at, id);
CREATE INDEX idx_change_log_backup_pending ON change_log (id) WHERE backup_processed = FALSE;
CREATE INDEX idx_change_log_ip_address_id ON change_log (ip_address, id);
CREATE INDEX idx_change_log_employee_number ON change_log (employee_number);
CREATE INDEX idx_change_log_diff_change_log_id ON change_log_diff (change_log_id);

CREATE SEQUENCE employee_number_seq
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    NO CYCLE;
