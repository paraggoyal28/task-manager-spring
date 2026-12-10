# Fleet Task Manager

A REST API built with Spring Boot for registering and querying fleet vehicles and tracking vehicle and shipment locations. Vehicle records include a registration number, model, capacity, and status. Location telemetry stores coordinates and timestamps, and can be queried by vehicle or shipment.

## Requirements

- Java 21
- MySQL

## Run locally

Create a MySQL database named `fleet_tracker`, set `DB_USERNAME` and `DB_PASSWORD` in your environment, then run the application from the `taskmanager/` directory. `DB_URL` is optional and defaults to the local `fleet_tracker` URL.

```bash
./mvnw spring-boot:run
```

On Windows PowerShell, configure credentials for the current terminal and start the service:

```powershell
$env:DB_USERNAME = "your-user"
$env:DB_PASSWORD = "your-password"
$env:DB_URL = "jdbc:mysql://localhost:3306/fleet_tracker"
.\mvnw.cmd spring-boot:run
```

On macOS/Linux, export the same variables and run `./mvnw spring-boot:run`. Do not commit local credentials.

Flyway applies database migrations from `src/main/resources/db/migration/` at startup. Hibernate validates the entity mappings against the migrated schema.

Migration V4 converts `vehicle_id` to a numeric vehicle foreign key and adds the shipment foreign key. It does not reconcile historical IDs automatically. Before applying V4 to a database with location history, run these queries and reconcile any returned rows first. Keep applied versioned migrations unchanged.

To find the rows that need reconciliation, run these queries before retrying:

```sql
SELECT l.id, l.vehicle_id
FROM location_logs l
LEFT JOIN vehicles v
  ON l.vehicle_id REGEXP '^[0-9]+$'
  AND CAST(l.vehicle_id AS UNSIGNED) = v.vehicle_id
WHERE v.vehicle_id IS NULL;

SELECT l.id, l.shipment_id
FROM location_logs l
LEFT JOIN shipments s ON s.shipment_id = l.shipment_id
WHERE l.shipment_id IS NOT NULL AND s.shipment_id IS NULL;
```

If a migration fails after you have reconciled the rows, run Flyway repair to clear its failed history entry, then restart the application. If Flyway reports a checksum mismatch, restore the migration file to the exact version already applied; use repair to accept changed migration content only for a disposable local development database.

## API overview

The server uses Spring Boot's default port, `8080`. JSON is used for request and response bodies.

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/vehicles` | Register a vehicle |
| `GET` | `/api/vehicles/{id}` | Get a vehicle by ID |
| `GET` | `/api/vehicles` | List vehicles, optionally filtered by `status`, `model`, or `registrationNumber`; supports `page` (default `0`) and `size` (default `20`, max `100`) |
| `PUT` | `/api/vehicles/{id}` | Update a vehicle |
| `POST` | `/api/locations` | Record a vehicle location |
| `GET` | `/api/vehicles/{vehicleId}/latest` | Get the latest location for a vehicle |
| `GET` | `/api/vehicles/{vehicleId}/locations` | Get a vehicle's location history, optionally filtered by ISO-8601 `from` and `to`, and paged with `pageNo` and `pageSize` |
| `POST` | `/api/shipments` | Create a shipment; the API generates its ID and starts it as `CREATED` |
| `GET` | `/api/shipments/{id}` | Get a shipment by ID |
| `GET` | `/api/shipments` | List shipments, optionally filtered by `status`; supports `page` (default `0`) and `size` (default `20`, max `100`) |
| `PUT` | `/api/shipments/{id}` | Update a shipment while it is `CREATED` and unassigned |
| `POST` | `/api/shipments/{id}/assign` | Assign the nearest eligible vehicle to a shipment |
| `PUT` | `/api/shipments/{id}/status?status={status}` | Advance a shipment through `CREATED` → `IN_TRANSIT` → `DELIVERED` |
| `GET` | `/api/shipments/{shipmentId}/locations` | Get a shipment's location route |
| `GET` | `/api/shipments/{shipmentId}/distance` | Calculate the shipment's traveled distance in kilometers from its recorded route points |

The shipment distance is the sum of straight-line distances between consecutive recorded coordinates. It estimates geographic distance and does not account for roads or the actual path traveled between telemetry updates.

Assignment is allowed for `CREATED` shipments. The service considers `IDLE` vehicles with capacity at least the shipment weight, no other undelivered assigned shipment, and a recorded location. It chooses the vehicle with the shortest straight-line distance to the pickup point. Capacity is interpreted as kilograms. No suitable vehicle returns `409 Conflict`.

An assigned vehicle is required before a shipment can transition to `IN_TRANSIT`. Vehicles assigned to `CREATED` or `IN_TRANSIT` shipments are considered busy.

Vehicle statuses are `IDLE`, `ASSIGNED`. Location requests require an existing numeric `vehicleId`, `latitude` (-90 to 90), and `longitude` (-180 to 180). `shipmentId` is optional; when provided, it must identify a shipment assigned to that same vehicle. `recordedAt` is also optional and defaults to the current time.

Example location request:

```bash
curl -X POST http://localhost:8080/api/locations \
  -H "Content-Type: application/json" \
  -d '{"vehicleId":1,"latitude":37.7749,"longitude":-122.4194,"recordedAt":"2026-01-15T10:30:00Z"}'
```

Validation and malformed requests return `400`, missing records return `404`, and duplicate vehicle registration numbers return `409` with a structured error body.

## Build and tests

From `taskmanager/`:

```bash
./mvnw clean package
./mvnw test
```

Tests are in `src/test/java` and run with the Maven test lifecycle.
