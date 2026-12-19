package org.acme;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.greaterThan;

@QuarkusTest
@TestSecurity(user = "test")
class HoldingResourceTest {

    @Test
    void listReturnsSeedData() {
        given()
                .when().get("/api/holdings")
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0));
    }

    @Test
    void createRejectsInvalidQuantity() {
        given()
                .contentType("application/json")
                .body("""
                {"portfolioName":"growth","symbol":"AAPL","quantity":-5,"averagePrice":100}
                """)
                .when().post("/api/holdings")
                .then()
                .statusCode(400);
    }

    @Test
    void unknownHoldingIs404() {
        given()
                .when().get("/api/holdings/99999")
                .then()
                .statusCode(404)
                .body("error", is("NOT_FOUND"));
    }
}
