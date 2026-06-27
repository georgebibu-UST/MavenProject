import io.restassured.response.Response;
import io.restassured.http.ContentType;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static io.restassured.matcher.RestAssuredMatchers.matchesXsdInClasspath;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import java.util.Map;

public class SchemaTest {
    @Test
    @DisplayName("M1: product detail matches product JSON schema")
    void productDetail_matchesJsonSchema() {
        given()
            .spec(SpecFactory.jsonRequestSpec)
        .when()
            .get("/{id}", 101)
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesJsonSchemaInClasspath("json/product.schema.json"));
    }

    @Test
    @DisplayName("M2: match with a list schema")
    void matchWithListSchema() {
        given()
            .spec(SpecFactory.jsonRequestSpec)
        .when()
            .get("")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body(matchesJsonSchemaInClasspath("json/product-list.schema.json"));
    }

    @Test
    @DisplayName("M3: match with an XSD")
    void matchWithXsd() {
        given()
            .spec(SpecFactory.xmlRequestSpec)
        .when()
            .get("/101.xml")
        .then()
            .statusCode(200)
            .contentType(ContentType.XML)
            .body(matchesXsdInClasspath("xsd/product.xsd"));
    }

    @Test
    @DisplayName("Validate order using a schema")
    void validate_order() {
        var order = Map.of("productId", 101, "quantity", 2, "address", "somewhere");

        given()
            .spec(SpecFactory.cartRequestSpec("/api/cart/items", "demo-1-token-token"))
            .body(order)
        .when()
            .post("")
        .then()
            .spec(SpecFactory.postResponseSpec);

        given()
            .spec(SpecFactory.postRequestSpec("/api/orders", "demo--1-token-token"))
            .body(order)
        .when()
            .post("")
        .then()
            .spec(SpecFactory.postResponseSpec)
            .body(matchesJsonSchemaInClasspath("json/order.schema.json"));
    }
}
