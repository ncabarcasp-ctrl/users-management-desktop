CREATE TABLE IF NOT EXISTS users (
    id          VARCHAR(36)  NOT NULL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        ENUM('ADMIN', 'MEMBER', 'REVIEWER') NOT NULL,
    status      ENUM('ACTIVE', 'INACTIVE', 'PENDING', 'BLOCKED') NOT NULL DEFAULT 'PENDING',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS radios (
    id                 VARCHAR(36)   NOT NULL PRIMARY KEY,
    name               VARCHAR(100)  NOT NULL,
    frequency          DECIMAL(8,3)  NOT NULL,
    transmission_type  ENUM('AM', 'FM') NOT NULL,
    created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_radios_frequency CHECK (frequency > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS production_companies (
    rfc   VARCHAR(13)  NOT NULL PRIMARY KEY,
    name  VARCHAR(100) NOT NULL,
    CONSTRAINT uq_production_companies_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS company_phones (
    company_rfc  VARCHAR(13) NOT NULL,
    phone        VARCHAR(16) NOT NULL,
    PRIMARY KEY (company_rfc, phone),
    CONSTRAINT fk_company_phones_company FOREIGN KEY (company_rfc) REFERENCES production_companies (rfc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS people (
    national_id  VARCHAR(12)  NOT NULL PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    company_rfc  VARCHAR(13)  NOT NULL,
    CONSTRAINT fk_people_company FOREIGN KEY (company_rfc) REFERENCES production_companies (rfc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS programs (
    id                      VARCHAR(36)  NOT NULL PRIMARY KEY,
    name                    VARCHAR(100) NOT NULL,
    genre                   ENUM('PERIODISTICO', 'DEPORTIVO', 'MUSICAL', 'CULTURAL', 'VARIEDADES') NOT NULL,
    is_summary              BOOLEAN      NOT NULL DEFAULT FALSE,
    consortium_radio_id     VARCHAR(36)  NOT NULL,
    consortium_company_rfc  VARCHAR(13)  NOT NULL,
    CONSTRAINT fk_programs_radio   FOREIGN KEY (consortium_radio_id)    REFERENCES radios (id),
    CONSTRAINT fk_programs_company FOREIGN KEY (consortium_company_rfc) REFERENCES production_companies (rfc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS program_sources (
    program_id         VARCHAR(36) NOT NULL,
    source_program_id  VARCHAR(36) NOT NULL,
    PRIMARY KEY (program_id, source_program_id),
    CONSTRAINT fk_program_sources_program FOREIGN KEY (program_id)        REFERENCES programs (id),
    CONSTRAINT fk_program_sources_source  FOREIGN KEY (source_program_id) REFERENCES programs (id),
    CONSTRAINT chk_program_sources_different CHECK (program_id <> source_program_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS program_staff (
    program_id       VARCHAR(36) NOT NULL,
    person_id        VARCHAR(12) NOT NULL,
    role             ENUM('CONDUCTOR', 'OPERADOR', 'PRODUCTOR') NOT NULL,
    production_type  ENUM('PERIODISTICA', 'COMERCIAL') NULL,
    PRIMARY KEY (program_id, person_id, role),
    CONSTRAINT fk_program_staff_program FOREIGN KEY (program_id) REFERENCES programs (id),
    CONSTRAINT fk_program_staff_person  FOREIGN KEY (person_id)  REFERENCES people (national_id),
    CONSTRAINT chk_program_staff_type CHECK (production_type IS NULL OR role = 'PRODUCTOR')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS host_operator_preferences (
    host_id      VARCHAR(12) NOT NULL,
    operator_id  VARCHAR(12) NOT NULL,
    PRIMARY KEY (host_id, operator_id),
    CONSTRAINT fk_preferences_host     FOREIGN KEY (host_id)     REFERENCES people (national_id),
    CONSTRAINT fk_preferences_operator FOREIGN KEY (operator_id) REFERENCES people (national_id),
    CONSTRAINT chk_preferences_different CHECK (host_id <> operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS broadcasts (
    id                VARCHAR(36) NOT NULL PRIMARY KEY,
    program_id        VARCHAR(36) NOT NULL,
    radio_id          VARCHAR(36) NOT NULL,
    broadcast_date    DATE        NOT NULL,
    start_time        TIME        NOT NULL,
    duration_minutes  INT         NOT NULL,
    is_rerun          BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_broadcasts_program FOREIGN KEY (program_id) REFERENCES programs (id),
    CONSTRAINT fk_broadcasts_radio   FOREIGN KEY (radio_id)   REFERENCES radios (id),
    CONSTRAINT chk_broadcasts_duration CHECK (duration_minutes > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS surveys (
    id                 VARCHAR(36) NOT NULL PRIMARY KEY,
    broadcast_id       VARCHAR(36) NOT NULL,
    total_respondents  INT         NOT NULL,
    approvals          INT         NOT NULL,
    rejections         INT         NOT NULL,
    indifferences      INT         NOT NULL,
    CONSTRAINT fk_surveys_broadcast FOREIGN KEY (broadcast_id) REFERENCES broadcasts (id),
    CONSTRAINT chk_surveys_not_negative CHECK (approvals >= 0 AND rejections >= 0 AND indifferences >= 0),
    CONSTRAINT chk_surveys_total CHECK (total_respondents = approvals + rejections + indifferences)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
