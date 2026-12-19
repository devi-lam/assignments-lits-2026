package org.acme;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.acme.market.MarketDataClient;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.comparesEqualTo;

@QuarkusTest
@TestSecurity(user = "test")
class PortfolioValuationTest {

    @InjectMock
    @RestClient
    MarketDataClient marketData;

    @Test
    void valuationUsesMarketPrices() {
        Mockito.when(marketData.quote("AAPL"))
                .thenReturn(new MarketDataClient.Quote("AAPL", new BigDecimal("200.00")));
        Mockito.when(marketData.quote("MSFT"))
                .thenReturn(new MarketDataClient.Quote("MSFT", new BigDecimal("400.00")));

        given()
                .when().get("/api/portfolios/growth/valuation")
                .then()
                .statusCode(200)
                .body("totalValue", comparesEqualTo(18000.0f));
    }
}