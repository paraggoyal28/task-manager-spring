ALTER TABLE location_logs
    MODIFY COLUMN vehicle_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_location_logs_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id),
    ADD CONSTRAINT fk_location_logs_shipment
        FOREIGN KEY (shipment_id) REFERENCES shipments (shipment_id);
