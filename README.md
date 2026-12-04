# Position Book

A Spring Boot REST service that keeps the real-time position for each trading account and security,
updated by buy, sell and cancel events.

## Prerequisites

- Java 21
- Maven 3.9 or later

## Build

```shell
mvn clean verify
```

## Run

```shell
mvn spring-boot:run
```

or, after building:

```shell
java -jar target/position-book-0.0.1-SNAPSHOT.jar
```

The service runs on <http://localhost:8080>.

## Test

```shell
mvn test
```

The coverage report is written to `target/site/jacoco/index.html`.

## REST API


| Method | Path | |
|---|---|---|
| `POST` | `/api/v1/trade-events` | Process a BUY, SELL or CANCEL event |
| `GET` | `/api/v1/positions` | All positions |
| `GET` | `/api/v1/positions/{account}/{security}` | One position with its events |


With the service running:

| URL | |
|---|---|
| <http://localhost:8080/swagger-ui.html> | Swagger UI, for sending requests from the browser |
| <http://localhost:8080/v3/api-docs> | OpenAPI specification  |
