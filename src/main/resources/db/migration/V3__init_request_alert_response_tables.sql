CREATE TABLE requests (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    hospital_id   BIGINT        NOT NULL,
    blood_group   VARCHAR(3)    NOT NULL,
    units_needed  INT           NOT NULL,
    radius_km     DECIMAL(5,2)  NOT NULL DEFAULT 10.00,
    status        VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    notes         VARCHAR(500)  NULL,
    expires_at    DATETIME(6)   NOT NULL,
    created_at    DATETIME(6)   NOT NULL,
    updated_at    DATETIME(6)   NOT NULL,
    CONSTRAINT fk_requests_hospital FOREIGN KEY (hospital_id) REFERENCES hospitals (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_requests_hospital_id ON requests (hospital_id);
CREATE INDEX idx_requests_status_expires_at ON requests (status, expires_at);

CREATE TABLE alerts (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id      BIGINT      NOT NULL,
    donor_id        BIGINT      NOT NULL,
    delivered_live  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      DATETIME(6) NOT NULL,
    CONSTRAINT fk_alerts_request FOREIGN KEY (request_id) REFERENCES requests (id),
    CONSTRAINT fk_alerts_donor FOREIGN KEY (donor_id) REFERENCES donors (user_id),
    CONSTRAINT uq_alerts_request_donor UNIQUE (request_id, donor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_alerts_donor_created_at ON alerts (donor_id, created_at);

CREATE TABLE responses (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id    BIGINT      NOT NULL,
    donor_id      BIGINT      NOT NULL,
    decision      VARCHAR(10) NOT NULL,
    responded_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_responses_request FOREIGN KEY (request_id) REFERENCES requests (id),
    CONSTRAINT fk_responses_donor FOREIGN KEY (donor_id) REFERENCES donors (user_id),
    CONSTRAINT uq_responses_request_donor UNIQUE (request_id, donor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_responses_request_id ON responses (request_id);
