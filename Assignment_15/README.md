# Assignment 15: GraphQL with Quarkus and SmallRye

A portfolio API built **code-first** with SmallRye GraphQL. It exposes `Holding` data through queries and mutations, and adds a nested `quote` field that pulls live prices from a second service. The assignment compares a per-item resolver (N+1) with a batch resolver.

## Architecture

```
GraphQL UI / PowerShell / tests            REST
┌───────────────────────┐   /graphql   ┌─────────────────────┐  /api/prices  ┌──────────────────────┐
│ Client                │────────────▶│ portfolio-service   │─────────────▶│ market-data-service  │
└───────────────────────┘              │ :8081  (MySQL)      │               │ :8082  (PriceBook)   │
                                       └─────────────────────┘               └──────────────────────┘
```

| Service | Port | Role |
|---|---|---|
| `portfolio-service` | 8081 | GraphQL API (`holdings`, `holding`, `openHolding`, `closeHolding`, nested `quote`) |
| `market-data-service` | 8082 | REST prices, plus a call counter used to compare resolvers |

## Tech stack

- Quarkus 4.0.2, Java 25, Maven
- SmallRye GraphQL (`quarkus-smallrye-graphql`), GraphQL UI pinned to **2.18.6**
- Hibernate ORM with Panache, MySQL
- REST Client (`quarkus-rest-client-jackson`)
- Tests: `@QuarkusTest`, REST Assured

## Project layout

```
Assignment_15/
├── portfolio-service/
│   ├── pom.xml
│   └── src/
│       ├── main/java/org/acme/
│       │   ├── entity/          Holding.java, Portfolio.java
│       │   └── graphql/         HoldingGraphQLApi.java, HoldingInput.java,
│       │                        QuoteResolver.java, Quote.java, MarketDataClient.java
│       ├── main/resources/      application.properties, data.sql
│       └── test/java/org/acme/graphql/HoldingGraphQLTest.java
└── market-data-service/
    └── src/main/java/org/acme/market/
                                 PriceResource.java, PriceBook.java, CallCounterFilter.java
```

## Prerequisites

- JDK 25 and Maven 3.9+
- A running MySQL instance, or Docker Desktop so Quarkus Dev Services can start one
- Windows PowerShell (commands below use `Invoke-RestMethod`)

## Configuration

`portfolio-service/src/main/resources/application.properties`:

```properties
quarkus.http.port=8081
quarkus.hibernate-orm.schema-management.strategy=drop-and-create
quarkus.rest-client.market-data.url=http://localhost:8082
quarkus.smallrye-graphql.ui.always-include=true

# Tests: random port so tests do not clash with the running app
%test.quarkus.http.test-port=0
```

`market-data-service` must run on port 8082 (`quarkus.http.port=8082`).

### GraphQL UI pin (`pom.xml`)

The pin sits in `dependencyManagement` **before** the Quarkus BOM import, and the artifact is also declared in `dependencies`:

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>io.smallrye</groupId>
      <artifactId>smallrye-graphql-ui-graphiql</artifactId>
      <version>2.18.6</version>
    </dependency>
    <!-- quarkus-bom import below -->
  </dependencies>
</dependencyManagement>
```

Verify it took effect:

```powershell
mvn dependency:tree | findstr graphiql
```

### Seed data (`data.sql`)

Quarkus 4 loads `src/main/resources/data.sql` automatically. Do **not** also set `quarkus.hibernate-orm.sql-load-script`, which makes the configuration ambiguous and fails the build.

The seed inserts one portfolio (`growth`) and five holdings with ids 1 to 5. MySQL has no sequences, so Hibernate keeps the next id in the `Holding_SEQ` and `Portfolio_SEQ` tables. The script moves them past the seed ids so new holdings never get an id that clashes with the seed:

```sql
UPDATE Holding_SEQ SET next_val = 56;    -- max id (5) + 1 + allocation size (50)
UPDATE Portfolio_SEQ SET next_val = 52;
```

> `drop-and-create` rebuilds the schema and reloads `data.sql` on every start and every dev-mode reload. Holdings created through mutations disappear after a reload.

## Run

Open three terminals.

```powershell
# Terminal 1
cd portfolio-service
mvn quarkus:dev

# Terminal 2
cd market-data-service
mvn quarkus:dev

# Terminal 3: free terminal for the PowerShell commands below
```

| URL | Purpose |
|---|---|
| http://localhost:8081/q/graphql-ui | GraphQL UI |
| http://localhost:8081/graphql | GraphQL endpoint (POST) |
| http://localhost:8081/graphql/schema.graphql | Generated schema |
| http://localhost:8082/api/prices/AAPL | One price |
| http://localhost:8082/api/prices?symbols=AAPL,MSFT | Batch prices |
| http://localhost:8082/api/stats | Call counter |

---

## Activity 1: First query

Query `holdings` and vary the field set; the response contains only what you ask for.

```graphql
{ holdings { id symbol quantity purchasePrice } }
```
```graphql
{ holdings { symbol } }
```
```graphql
{ holdings(portfolio: "growth") { symbol portfolio { name } } }
```
```graphql
{ holding(id: 1) { symbol quantity } }
```

## Activity 2: Mutations

```graphql
mutation {
  openHolding(input: {
    portfolioName: "growth", symbol: "GOOG", quantity: 3, purchasePrice: 170.5
  }) { id symbol quantity }
}
```
```graphql
mutation { closeHolding(id: 56) }   # use the id returned by openHolding
```

- The new holding gets an id above the seed ids, thanks to the `UPDATE Holding_SEQ` line.
- `quantity <= 0` and an unknown portfolio return a GraphQL error instead of a server failure.
- `closeHolding` returns `true` when a row was deleted and `false` otherwise.

## Activity 3: Nested field `quote` (`@Source`)

`QuoteResolver` adds a `quote` field to `Holding` without touching the entity. The resolver calls `market-data-service` through `MarketDataClient`.

**Version A: per-item (N+1)**

```java
public Quote quote(@Source Holding holding) {
    return marketData.getQuote(holding.symbol);
}
```

**Version B: batch**

```java
public List<Quote> quote(@Source List<Holding> holdings) {
    String symbols = holdings.stream()
            .map(h -> h.symbol.trim().toUpperCase())
            .distinct()
            .collect(Collectors.joining(","));
    Map<String, Quote> bySymbol = marketData.getQuotes(symbols).stream()
            .collect(Collectors.toMap(q -> q.symbol.toUpperCase(), Function.identity(), (a, b) -> a));
    return holdings.stream()
            .map(h -> bySymbol.get(h.symbol.trim().toUpperCase()))
            .toList();
}
```

Only one `quote` resolver may be active at a time; two resolvers for the same field make schema building fail. A batch resolver must return a list with the same size and order as its input.

### Measuring the calls

`CallCounterFilter` counts every HTTP request to `/api/prices...`. Run this from terminal 3 (the GraphQL UI cannot read the counter, it lives on port 8082):

```powershell
Invoke-RestMethod -Method Post http://localhost:8082/api/stats/reset

$body = @{ query = "{ holdings { id symbol quantity quote { price } } }" } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/graphql -Method Post -ContentType "application/json" -Body $body | Out-Null

Invoke-RestMethod http://localhost:8082/api/stats
```

Run the query once per reset. For the 0-call baseline, drop `quote` from the query.

### Results (5 holdings)

| Query | Calls to market-data-service |
|---|---|
| `holdings` without `quote` | **0** |
| `holdings { quote }`, per-item resolver | **5** |
| `holdings { quote }`, batch resolver | **1** |

Takeaways:

- The nested resolver runs only when `quote` is requested.
- Per-item makes one call per holding (N calls for N holdings); batch makes one call per request, with unique symbols only.
- The GraphQL response is identical in both versions. Only the load on the downstream service differs.
- Per-item turns an unknown symbol into a `System error` for that holding (the price service returns 404). Batch skips unknown symbols and returns `quote: null`.

## Activity 4: Tests

`portfolio-service/src/test/java/org/acme/graphql/HoldingGraphQLTest.java` contains two `@QuarkusTest` tests:

1. `queryReturnsOnlyRequestedFields`: `holdings(portfolio: "growth")` returns rows, and a field that was not requested (`purchasePrice`) is absent.
2. `mutationCreatesHolding`: `openHolding` returns the new holding with its symbol, quantity and id.

Both assert `errors` is null, because GraphQL reports validation problems with HTTP 200.

```powershell
cd portfolio-service
mvn clean test -Dtest=HoldingGraphQLTest
```

Expected: `Tests run: 2, Failures: 0, Errors: 0` and `BUILD SUCCESS`.

Notes:

- Test classes must live in `src/test/java`. In `src/main/java` the compiler cannot see JUnit or REST Assured.
- Stop `quarkus:dev` before running tests so they do not compete for the database.
- Use a separate database for tests (for example `quarkus_test` via `%test.quarkus.datasource.*`), or enable Docker for Dev Services. `drop-and-create` wipes the database it is pointed at.

**Optional:** a GraphQL client in a second service (typesafe `@GraphQLClientApi` interface calling `http://localhost:8081/graphql`).

---

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `package org.eclipse.microprofile.graphql does not exist` | `quarkus-smallrye-graphql` is missing from `pom.xml` |
| `Persistence unit ... ambiguous ... sql-load-script` | Remove `quarkus.hibernate-orm.sql-load-script`; `data.sql` loads on its own |
| `Port already bound: 8080` or `8081` | An older instance is still running, or a `%dev` property overrides the port. `netstat -ano \| findstr :8081`, then `taskkill /PID <pid> /F` |
| GraphQL UI stuck on "Loading" or `does not provide an export named 'cn'` | Wrong UI version in use. Confirm the 2.18.6 pin with `mvn dependency:tree` and hard-refresh (Ctrl+F5) |
| UI shows `"GraphQL Sc..." is not valid JSON` | A display problem in the UI; query the endpoint with PowerShell to see the real response |
| `holdings` returns `[]` | `data.sql` did not load. Its columns must match the entities (`portfolio_id`, `purchasePrice`) |
| `Duplicate entry` on `openHolding` | The `UPDATE ..._SEQ` lines are missing or too small |
| `quote` is `null` or `System error` | The symbol is not in `PriceBook`; use a known symbol |
| `calls` always 0 | `CallCounterFilter` and `PriceResource` must be in the same package (`org.acme.market`) |
| `Unable to connect to the remote server` | The target service is not running; keep each `quarkus:dev` terminal open |
| `rm -rf` fails | PowerShell: use `Remove-Item -Recurse -Force <path>` |

## Design notes

- `Long` ids and `long` quantities map to the `BigInteger` scalar, so numbers are typed plainly in queries.
- `Holding` extends `PanacheEntity`; Panache helper methods can show up as extra fields in the generated schema, which is harmless here.
- Prices use `BigDecimal` in `market-data-service` and `double` in the `Quote` type exposed by `portfolio-service`.
