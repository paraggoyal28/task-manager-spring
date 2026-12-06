CREATE TABLE IF NOT EXISTS location_logs (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id   VARCHAR(64)     NOT NULL,
    shipment_id  VARCHAR(64)     NULL,
    latitude     DOUBLE          NOT NULL,
    longitude    DOUBLE          NOT NULL,
    recorded_at  DATETIME(6)     NOT NULL,
    created_at   DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT chk_latitude_range  CHECK (latitude BETWEEN -90.0 AND 90.0),
    CONSTRAINT chk_longitude_range CHECK (longitude BETWEEN -180.0 AND 180.0),

    INDEX idx_location_logs_vehicle_time (vehicle_id, recorded_at),
    INDEX idx_location_logs_shipment_time (shipment_id, recorded_at)
);

CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id BIGINT  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    registration_number VARCHAR(64) NOT NULL,
    model VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT uk_vehicles_registration_number UNIQUE (registration_number)
);