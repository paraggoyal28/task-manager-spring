CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id BIGINT  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    registration_number VARCHAR(64) NOT NULL,
    model VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT uk_vehicles_registration_number UNIQUE (registration_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS shipments (
    shipment_id       VARCHAR(64)   NOT NULL PRIMARY KEY,
    pickup_latitude   DOUBLE        NOT NULL,
    pickup_longitude  DOUBLE        NOT NULL,
    dropoff_latitude  DOUBLE        NOT NULL,
    dropoff_longitude DOUBLE        NOT NULL,
    cargo_description VARCHAR(255)  NOT NULL,
    weight_kg         DECIMAL(10,2) NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    assigned_vehicle_id BIGINT null,

    CONSTRAINT chk_shipments_pickup_latitude_range
        CHECK (pickup_latitude BETWEEN -90.0 AND 90.0),
    CONSTRAINT chk_shipments_pickup_longitude_range
        CHECK (pickup_longitude BETWEEN -180.0 AND 180.0),
    CONSTRAINT chk_shipments_dropoff_latitude_range
        CHECK (dropoff_latitude BETWEEN -90.0 AND 90.0),
    CONSTRAINT chk_shipments_dropoff_longitude_range
        CHECK (dropoff_longitude BETWEEN -180.0 AND 180.0),
    CONSTRAINT chk_shipments_positive_weight
        CHECK (weight_kg > 0),
    CONSTRAINT chk_shipments_status
        CHECK (status IN ('CREATED', 'IN_TRANSIT', 'DELIVERED')),
    CONSTRAINT fk_shipments_assigned_vehicle
        FOREIGN KEY(assigned_vehicle_id) REFERENCES vehicles(vehicle_id),
    INDEX idx_shipments_assigned_vehicle_id(assigned_vehicle_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS location_logs (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id   BIGINT          NOT NULL,
    shipment_id  VARCHAR(64)     NULL,
    latitude     DOUBLE          NOT NULL,
    longitude    DOUBLE          NOT NULL,
    recorded_at  DATETIME(6)     NOT NULL,
    created_at   DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT chk_latitude_range  CHECK (latitude BETWEEN -90.0 AND 90.0),
    CONSTRAINT chk_longitude_range CHECK (longitude BETWEEN -180.0 AND 180.0),
    CONSTRAINT fk_location_logs_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id),
    CONSTRAINT fk_location_logs_shipment
        FOREIGN KEY (shipment_id) REFERENCES shipments (shipment_id),

    INDEX idx_location_logs_vehicle_time (vehicle_id, recorded_at),
    INDEX idx_location_logs_shipment_time (shipment_id, recorded_at)
) ENGINE=InnoDB;
