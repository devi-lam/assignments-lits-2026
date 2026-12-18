# Assignment 14: Portfolio Valuation Microservices (Quarkus)

Two Quarkus services that work together:

- **market-data-service** returns (hard-coded) stock prices.
- **portfolio-service** stores portfolios and holdings in MySQL and values them by calling `market-data-service` through a REST client, protected by fault tolerance.

Stack: Quarkus 4.0.2, Maven, Java, Hibernate ORM with Panache, MySQL 8.4, SmallRye Fault Tolerance, SmallRye Health, Docker Compose.

## Architecture

```
curl / browser
      |
      v
portfolio-service (8081) ---- REST client + @Timeout/@Retry/@CircuitBreaker/@Fallback ----> market-data-service (8082)
      |
      v
  portfolio-db (MySQL)
```

| Service | Dev mode port | Container port | Host port (Compose) |
|---|---|---|---|
| market-data-service | 8082 | 8080 | 8082 |
| portfolio-service | 8081 | 8080 | 8081 |
| portfolio-db (MySQL) | Dev Services | 3306 | not exposed |

## Project structure

```
Assignment_14/
├── compose.yaml
├── market-data-service/
│   └── src/main/java/org/acme/market/
│       ├── PriceBook.java          # symbol -> price map
│       └── PriceResource.java      # GET /api/prices/{symbol}
└── portfolio-service/
    └── src/main/
        ├── java/org/acme/
        │   ├── entity/             # Portfolio, Holding (Panache entities)
        │   ├── market/             # MarketDataClient (REST client), PriceService (fault tolerance)
        │   └── rest/               # PortfolioResource (GET /api/portfolios/{name}/valuation)
        └── resources/
            ├── application.properties
            └── data.sql            # seed data
```

## Endpoints

| Service | Endpoint | Description |
|---|---|---|
| market-data-service | `GET /api/prices/{symbol}` | Price of a symbol (404 if unknown) |
| portfolio-service | `GET /api/portfolios/{name}/valuation` | Portfolio value (`totalValue`) and cost (`totalCost`) |
| both | `GET /q/health`, `/q/health/live`, `/q/health/ready` | Health checks |

Example response:

```json
{ "portfolio": "growth", "totalValue": 5646.2, "totalCost": 4560 }
```

`totalValue` is calculated from the prices returned by `market-data-service`. With the seed data used here the expected value is 5646.2.

## Prerequisites

- JDK matching the project's `maven.compiler.release`. The Docker base image must be the same Java version or newer.
- Maven wrapper (included) or Quarkus CLI
- Docker Desktop (needed for MySQL Dev Services in dev mode and for Compose)

## Activity 1: run both services in dev mode

Open two terminals:

```powershell
cd market-data-service
quarkus dev -Ddebug=5006      # 5006 avoids a debug-port clash

cd portfolio-service
quarkus dev
```

Check:

```powershell
curl.exe localhost:8082/api/prices/AAPL
curl.exe localhost:8081/q/health
```

Dev-mode ports are set with `%dev.quarkus.http.port` so that containers fall back to port 8080.

## Activity 2: REST client

`MarketDataClient` is a MicroProfile REST client interface registered with `configKey = "market-data"`. The target URL is configured in `application.properties`:

```properties
quarkus.rest-client.market-data.url=http://localhost:8082
```

`PortfolioResource` loads the holdings, asks for each price and sums `price * quantity`.

## Activity 3: fault tolerance

`PriceService` wraps the client call. The annotations are on a separate CDI bean because self-invocation would bypass the interceptors.

| Annotation | Setting | Effect |
|---|---|---|
| `@Timeout` | 2000 ms | A call longer than 2 s counts as failed |
| `@Retry` | 2 retries, 200 ms delay, 100 ms jitter | Up to 3 attempts per symbol |
| `@CircuitBreaker` | volume 4, failure ratio 0.5, open for 10 s, 2 successes to close | Stops calling a dead service |
| `@Fallback` | `fallbackPrice` returns `0` | Request still returns 200 |

Observed behaviour with `market-data-service` stopped:

1. Without fault tolerance: HTTP 500 (`Connection refused`).
2. Circuit still closed: HTTP 200, `totalValue: 0`, slow (about 1.3 to 2 s) because of retries. The log shows `Calling market-data for ...` repeated, then `Fallback for ...`.
3. Circuit open: HTTP 200, `totalValue: 0`, fast (tens of milliseconds). `Calling market-data...` no longer appears and only the fallback runs.
4. After restarting `market-data-service` and waiting about 10 s, the circuit goes half-open, closes after 2 successful calls, and `totalValue` returns to normal.

Test loop:

```powershell
1..15 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code} %{time_total}s`n" localhost:8081/api/portfolios/growth/valuation }
```

Known limitation: the fallback returns `0`, which silently under-reports the portfolio value. A production system should return 503 or mark the result as stale.

## Activity 4: health and containers

Both services use `quarkus-smallrye-health`. `portfolio-service` also gets an automatic datasource readiness check. Readiness deliberately does not depend on `market-data-service`, so `portfolio` stays up when its dependency fails.

Build the images (the names must match `compose.yaml`):

```powershell
cd market-data-service
.\mvnw.cmd package -DskipTests
docker build -f src/main/docker/Dockerfile.jvm -t your-user/market-data-service:1.0.0-SNAPSHOT .

cd ..\portfolio-service
.\mvnw.cmd package -DskipTests
docker build -f src/main/docker/Dockerfile.jvm -t your-user/portfolio-service:1.0.0-SNAPSHOT .
```

Start everything from the folder that contains `compose.yaml`:

```powershell
cd ..
docker compose up
```

`compose.yaml` highlights:

- `portfolio-db` has a MySQL healthcheck (`mysqladmin ping`), and `portfolio` uses `depends_on: condition: service_healthy`. This prevents `portfolio` from crashing when MySQL is not yet accepting connections on first start.
- Inside Compose, `localhost` is the container itself, so URLs are overridden with service names: `jdbc:mysql://portfolio-db:3306/portfolio` and `http://market-data:8080`.
- In prod mode, `QUARKUS_HIBERNATE_ORM_SCHEMA_MANAGEMENT_STRATEGY=drop-and-create` and `QUARKUS_HIBERNATE_ORM_DATA_MANAGEMENT_STRATEGY=create` create the tables and load `data.sql` (demo only).

Verify:

```powershell
curl.exe localhost:8081/api/portfolios/growth/valuation
curl.exe localhost:8081/q/health/ready
curl.exe localhost:8082/api/prices/AAPL
```

Fault tolerance inside containers:

```powershell
docker compose stop market-data     # valuation returns 200 with totalValue 0
docker compose start market-data    # after about 10 s, normal values return
```

Clean up with `docker compose down` (add `-v` to remove MySQL data).

## Troubleshooting notes

| Problem | Cause | Fix |
|---|---|---|
| `File is too small to be a valid ZIP archive` | Corrupted JAR in `~/.m2` | Delete that version folder and rebuild with `-U` |
| `sql-load-script` ambiguity error | Quarkus 4 renamed the property | Remove it; `data.sql` is loaded by the init-script behaviour |
| `pull access denied for your-user/...` | Image was never built locally | Build with the exact tag used in `compose.yaml` |
| `Empty reply from server` | App listens on 8081/8082 inside the container | Use `%dev.quarkus.http.port` or set `QUARKUS_HTTP_PORT=8080` |
| Fallback never triggers | Resource still calls the client directly | Resource must call `PriceService`, not `MarketDataClient` |

## Evidence

Screenshots are stored in the `screenshots/` folder, named by activity (for example `a1-dev-mode-terminals.png`).
