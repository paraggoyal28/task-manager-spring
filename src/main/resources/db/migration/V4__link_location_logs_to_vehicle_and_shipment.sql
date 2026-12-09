-- Validate legacy string IDs before converting or adding constraints. Existing
-- telemetry is preserved; reconcile any unmatched values before rerunning.
DROP PROCEDURE IF EXISTS taskmanager_v4_validate_location_refs;

DELIMITER //
CREATE PROCEDURE taskmanager_v4_validate_location_refs()
BEGIN
    IF EXISTS (
        SELECT 1
        FROM location_logs l
        LEFT JOIN vehicles v
            ON l.vehicle_id REGEXP '^[0-9]+$'
            AND CAST(l.vehicle_id AS UNSIGNED) = v.vehicle_id
        WHERE v.vehicle_id IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 blocked: location vehicle IDs must match existing numeric vehicle IDs';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM location_logs l
        LEFT JOIN shipments s ON s.shipment_id = l.shipment_id
        WHERE l.shipment_id IS NOT NULL AND s.shipment_id IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 blocked: location shipment IDs must match existing shipments';
    END IF;
END//
DELIMITER ;

CALL taskmanager_v4_validate_location_refs();
DROP PROCEDURE taskmanager_v4_validate_location_refs;

ALTER TABLE location_logs
    MODIFY COLUMN vehicle_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_location_logs_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id),
    ADD CONSTRAINT fk_location_logs_shipment
        FOREIGN KEY (shipment_id) REFERENCES shipments (shipment_id);
