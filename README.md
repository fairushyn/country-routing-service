# Country Routing Service

Spring Boot service that finds the shortest land route between two countries.

## Requirements

- Java 21+
- Maven 3.9+ (or use the included wrapper)
- Docker (optional)

## Build & Run

```bash
mvn clean package -DskipTests
java -jar target/country-routing-service-1.0.0.jar
```

Or with Docker:

```bash
docker build -t country-routing-service .
docker run -p 8080:8080 country-routing-service
```

## API

`GET /routing/{origin}/{destination}` — country codes are ISO 3166-1 alpha-3, case-insensitive.

```bash
curl http://localhost:8080/routing/CZE/ITA
# {"route":["CZE","AUT","ITA"]}

curl http://localhost:8080/routing/FRA/FRA
# {"route":["FRA"]}

curl http://localhost:8080/routing/GBR/FRA
# 400 — no land route

curl http://localhost:8080/routing/XXX/FRA
# 400 — unknown country
```

Swagger UI: http://localhost:8080/swagger-ui.html

Health check: http://localhost:8080/actuator/health

## Tests

```bash
mvn test
```

## How it works

Uses BFS on the country border graph — O(V+E) time, guarantees shortest path by number of border crossings.

Country data is fetched from GitHub at startup. If that fails (after retries with backoff), a bundled fallback file is used. The data is distributed to consumers via a Spring application event:

```
CountryDataService  --publishes-->  CountryDataLoadedEvent
                                        |
                          +-------------+-------------+
                          |                           |
                    RoutingService          CountryDataHealthIndicator
```

## Configuration

```bash
# custom data source
java -jar app.jar --countries.data.url=https://example.com/countries.json
```
