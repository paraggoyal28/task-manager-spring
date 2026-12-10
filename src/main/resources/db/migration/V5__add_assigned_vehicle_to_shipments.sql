ALTER TABLE shipments
    ADD COLUMN assigned_vehicle_id BIGINT NULL,
    ADD INDEX idx_shipments_assigned_vehicle_id (assigned_vehicle_id),
    ADD CONSTRAINT fk_shipments_assigned_vehicle
        FOREIGN KEY (assigned_vehicle_id) REFERENCES vehicles (vehicle_id);