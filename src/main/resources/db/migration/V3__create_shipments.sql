CREATE TABLE shipments (
    shipment_id       VARCHAR(64)   NOT NULL PRIMARY KEY,
    pickup_latitude   DOUBLE        NOT NULL,
    pickup_longitude  DOUBLE        NOT NULL,
    dropoff_latitude  DOUBLE        NOT NULL,
    dropoff_longitude DOUBLE        NOT NULL,
    cargo_description VARCHAR(255)  NOT NULL,
    weight_kg         DECIMAL(10,2) NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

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
        CHECK (status IN ('CREATED', 'IN_TRANSIT', 'DELIVERED'))
) ENGINE=InnoDB;
