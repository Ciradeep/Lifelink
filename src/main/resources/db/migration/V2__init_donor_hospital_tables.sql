CREATE TABLE donors (
    user_id           BIGINT PRIMARY KEY,
    full_name         VARCHAR(120)   NOT NULL,
    phone             VARCHAR(20)    NOT NULL,
    blood_group       VARCHAR(3)     NOT NULL,
    latitude          DECIMAL(9,6)   NOT NULL,
    longitude         DECIMAL(9,6)   NOT NULL,
    available         BOOLEAN        NOT NULL DEFAULT TRUE,
    last_donation_date DATE          NULL,
    CONSTRAINT fk_donors_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_donors_blood_group_available ON donors (blood_group, available);
CREATE INDEX idx_donors_lat_lng ON donors (latitude, longitude);

CREATE TABLE hospitals (
    user_id          BIGINT PRIMARY KEY,
    name             VARCHAR(150)  NOT NULL,
    address          VARCHAR(255)  NOT NULL,
    phone            VARCHAR(20)   NOT NULL,
    latitude         DECIMAL(9,6)  NOT NULL,
    longitude        DECIMAL(9,6)  NOT NULL,
    license_no       VARCHAR(50)   NOT NULL,
    approval_status  VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_hospitals_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_hospitals_approval_status ON hospitals (approval_status);
