CREATE TABLE IF NOT EXISTS departments (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT NOT NULL,
    established_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS files (
    id BIGSERIAL PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS employees (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    employee_number VARCHAR(50) NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    position VARCHAR(100) NOT NULL,
    hire_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    profile_image_id BIGINT UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_employees_department
    FOREIGN KEY (department_id) REFERENCES departments (id)
    ON DELETE RESTRICT,
    CONSTRAINT fk_employees_profile_image
    FOREIGN KEY (profile_image_id) REFERENCES files (id)
);

CREATE TABLE IF NOT EXISTS change_logs (
    id BIGSERIAL PRIMARY KEY,
    employee_number VARCHAR(50) NOT NULL,
    employee_name VARCHAR(100) NOT NULL,
    profile_image_id BIGINT,
    type VARCHAR(20) NOT NULL,
    memo TEXT,
    ip_address VARCHAR(45) NOT NULL,
    at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_change_logs_profile_image
    FOREIGN KEY (profile_image_id) REFERENCES files (id)
    ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS change_log_diffs (
    id BIGSERIAL PRIMARY KEY,
    change_log_id BIGINT NOT NULL,
    property_name VARCHAR(100) NOT NULL,
    before_value TEXT,
    after_value TEXT,
    CONSTRAINT fk_change_log_diffs_change_log
    FOREIGN KEY (change_log_id) REFERENCES change_logs (id)
);

CREATE TABLE IF NOT EXISTS backups (
    id BIGSERIAL PRIMARY KEY,
    worker VARCHAR(45) NOT NULL,
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP,
    file_id BIGINT,
    CONSTRAINT fk_backups_file
    FOREIGN KEY (file_id) REFERENCES files (id)
);
