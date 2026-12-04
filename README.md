# Fleet Task Manager

A REST API built with Spring Boot for registering and querying fleet vehicles and tracking vehicle and shipment locations. Vehicle records include a registration number, model, capacity, and status. Location telemetry stores coordinates and timestamps, and can be queried by vehicle or shipment.

## Requirements

- Java 21
- MySQL

## Run locally

Create a MySQL database named `fleet_tracker`, then run the application from the `taskmanager/` directory:

```bash
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. The default datasource in `src/main/resources/application.properties` points to `localhost:3306` with username and password defined. Override settings with Spring environment variables for your local database, for example:

```bash
SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/fleet_tracker" \
SPRING_DATASOURCE_USERNAME="your-user" \
SPRING_DATASOURCE_PASSWORD="your-password" \
./mvnw spring-boot:run
```

The schema in `src/main/resources/schema.sql` initializes the `vehicles` and `location_logs` tables. Hibernate validates the mappings against that schema at startup.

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
| `GET` | `/api/shipments/{shipmentId}/locations` | Get a shipment's location route |

Vehicle statuses are `ACTIVE`, `INACTIVE`, and `MAINTENANCE`. Location requests require `vehicleId`, `latitude` (-90 to 90), and `longitude` (-180 to 180); `shipmentId` and `recordedAt` are optional. If omitted, `recordedAt` defaults to the current time.

Example location request:

```bash
curl -X POST http://localhost:8080/api/locations \
  -H "Content-Type: application/json" \
  -d '{"vehicleId":"truck-42","shipmentId":"shipment-7","latitude":37.7749,"longitude":-122.4194,"recordedAt":"2026-01-15T10:30:00Z"}'
```

Validation and malformed requests return `400`, missing records return `404`, and duplicate vehicle registration numbers return `409` with a structured error body.

## Build and tests

From `taskmanager/`:

```bash
./mvnw clean package
./mvnw test
```

Tests belong in `src/test/java`. The project currently has no test source tree.
