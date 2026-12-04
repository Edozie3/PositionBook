# Position Book

A Spring Boot REST service that keeps the real-time position for each trading account and security,
updated by buy, sell and cancel events.

Assumptions:

- Clients may send events and read positions concurrently, so the book has to be thread-safe.

- The events arrive in order with no sequence number or timestamp, so they are processed in the order which they arrive.

- Since events arrive in order a cancel event must have a corresponding buy/sell event. A cancel for an unknown event is rejected.

- Only a buy or sell can be cancelled, and a cancelled trade can't be reinstated.

- Event ids for buys and sells are unique across positions, hence a buy/sell event with an id that has already been 
  processed should be ignored.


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
mvn verify
```

This runs all the tests, checks coverage and writes the coverage report to
`target/site/jacoco/index.html`.

## REST API


| Method | Path | |
|---|---|---|
| `POST` | `/api/v1/trade-events` | Process a BUY, SELL or CANCEL event |
| `GET` | `/api/v1/positions` | All positions |
| `GET` | `/api/v1/positions/{account}/{security}` | One position with its events |


| URL | |
|---|---|
| <http://localhost:8080/swagger-ui.html> | Swagger UI, for sending requests from the browser |
| <http://localhost:8080/v3/api-docs> | OpenAPI specification  |
