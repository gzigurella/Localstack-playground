-- PostgreSQL initialization for HR Analytics

CREATE SCHEMA IF NOT EXISTS employee_processing;
CREATE SCHEMA IF NOT EXISTS salary_analytics;
CREATE SCHEMA IF NOT EXISTS career_replay;

-- Employee Processing Read Models
CREATE TABLE IF NOT EXISTS employee_processing.employee_summary (
    employee_id VARCHAR(36) PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    current_position VARCHAR(100),
    department VARCHAR(50),
    current_salary DECIMAL(15,2),
    experience_years INTEGER DEFAULT 0,
    education_level VARCHAR(50),
    skills_count INTEGER DEFAULT 0,
    industry VARCHAR(50),
    company_size VARCHAR(50),
    location VARCHAR(50),
    remote_work VARCHAR(20),
    certifications INTEGER DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_employee_department ON employee_processing.employee_summary(department);
CREATE INDEX IF NOT EXISTS idx_employee_location ON employee_processing.employee_summary(location);
CREATE INDEX IF NOT EXISTS idx_employee_industry ON employee_processing.employee_summary(industry);

-- Salary History
CREATE TABLE IF NOT EXISTS employee_processing.salary_history (
    id SERIAL PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL REFERENCES employee_processing.employee_summary(employee_id),
    old_salary DECIMAL(15,2),
    new_salary DECIMAL(15,2),
    change_reason VARCHAR(200),
    change_type VARCHAR(20),
    percent_change DECIMAL(5,2),
    occurred_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_salary_history_employee ON employee_processing.salary_history(employee_id);
CREATE INDEX IF NOT EXISTS idx_salary_history_date ON employee_processing.salary_history(occurred_at);

-- Salary Analytics Projections
CREATE TABLE IF NOT EXISTS salary_analytics.department_statistics (
    department VARCHAR(50) PRIMARY KEY,
    employee_count INTEGER DEFAULT 0,
    total_salary DECIMAL(20,2) DEFAULT 0,
    average_salary DECIMAL(15,2),
    min_salary DECIMAL(15,2),
    max_salary DECIMAL(15,2),
    median_salary DECIMAL(15,2),
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS salary_analytics.location_statistics (
    location VARCHAR(50) PRIMARY KEY,
    employee_count INTEGER DEFAULT 0,
    total_salary DECIMAL(20,2) DEFAULT 0,
    average_salary DECIMAL(15,2),
    min_salary DECIMAL(15,2),
    max_salary DECIMAL(15,2),
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS salary_analytics.industry_statistics (
    industry VARCHAR(50) PRIMARY KEY,
    employee_count INTEGER DEFAULT 0,
    total_salary DECIMAL(20,2) DEFAULT 0,
    average_salary DECIMAL(15,2),
    min_salary DECIMAL(15,2),
    max_salary DECIMAL(15,2),
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS salary_analytics.salary_trends (
    id SERIAL PRIMARY KEY,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    metric_type VARCHAR(50) NOT NULL,
    metric_value DECIMAL(15,2),
    previous_value DECIMAL(15,2),
    change_percent DECIMAL(5,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_trends_period ON salary_analytics.salary_trends(period_start, period_end);
CREATE INDEX IF NOT EXISTS idx_trends_type ON salary_analytics.salary_trends(metric_type);

-- Career Replay Snapshots
CREATE TABLE IF NOT EXISTS career_replay.employee_snapshots (
    id SERIAL PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    snapshot_version BIGINT NOT NULL,
    snapshot_data JSONB NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(employee_id, snapshot_version)
);

CREATE INDEX IF NOT EXISTS idx_snapshots_employee ON career_replay.employee_snapshots(employee_id);
CREATE INDEX IF NOT EXISTS idx_snapshots_version ON career_replay.employee_snapshots(snapshot_version);

-- Event Store Metadata
CREATE TABLE IF NOT EXISTS employee_processing.event_metadata (
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
    version BIGINT NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_id VARCHAR(36) PRIMARY KEY,
    occurred_at TIMESTAMP NOT NULL,
    processed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_event_aggregate ON employee_processing.event_metadata(aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_event_type ON employee_processing.event_metadata(event_type);
CREATE INDEX IF NOT EXISTS idx_event_occurred ON employee_processing.event_metadata(occurred_at);
