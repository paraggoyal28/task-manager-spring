SET @target_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema=DATABASE()
    AND table_name='vehicles'
    AND index_name='uk_vehicles_registration_number'
    AND non_unique=0
);

SET @old_index = (
    SELECT s.index_name
    FROM information_schema.statistics s
    WHERE s.table_schema=DATABASE()
    AND s.table_name='vehicles'
    AND s.column_name='registration_number'
    AND s.non_unique=0
    AND s.index_name <> 'PRIMARY'
    AND s.index_name IN (
        SELECT index_name
        FROM information_schema.statistics
        WHERE table_schema=DATABASE()
        AND table_name='vehicles'
        GROUP BY index_name
        HAVING COUNT(*) = 1
    )
    LIMIT 1
);

SET @migration_sql=CASE
    WHEN @target_index_exists > 0 THEN 'SELECT 1'
    WHEN @old_index is NOT NULL THEN CONCAT(
        'ALTER TABLE `vehicles` DROP INDEX `',
        REPLACE(@old_index, '`', '``'),
        '`, ADD CONSTRAINT `uk_vehicles_registration_number` UNIQUE(`registration_number`)'
    )
    ELSE 'ALTER TABLE `vehicles` ADD CONSTRAINT `uk_vehicles_registration_number` UNIQUE(`registration_number`)'
END;

PREPARE rename_registration_index from @migration_sql;
EXECUTE rename_registration_index;
DEALLOCATE PREPARE rename_registration_index;

