package org.acme.graphql;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class HoldingGraphQLTest {

    @Test
    void queryReturnsOnlyRequestedFields() {
        String query = """
            { "query": "{ holdings(portfolio: \\"growth\\") { symbol quantity } }" }
            """;

        given()
                .contentType("application/json")
                .body(query)
                .when().post("/graphql")
                .then()
                .statusCode(200)
                .body("errors", nullValue())
                .body("data.holdings", not(empty()))
                .body("data.holdings[0].symbol", notNullValue())
                .body("data.holdings[0].quantity", notNullValue())
                .body("data.holdings[0].purchasePrice", nullValue());   // ada di schema, tapi tidak diminta
    }

    @Test
    void mutationCreatesHolding() {
        String mutation = """
            { "query": "mutation { openHolding(input: {portfolioName: \\"growth\\", symbol: \\"NVDA\\", quantity: 3, purchasePrice: 480.0}) { id symbol quantity } }" }
            """;

        given()
                .contentType("application/json")
                .body(mutation)
                .when().post("/graphql")
                .then()
                .statusCode(200)
                .body("errors", nullValue())
                .body("data.openHolding.symbol", is("NVDA"))
                .body("data.openHolding.quantity", is(3))
                .body("data.openHolding.id", notNullValue());
    }
}