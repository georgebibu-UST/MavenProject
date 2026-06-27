import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.emptyString;

class ProductCatalogBaselineTest {
    private static final String BASE_URL = System.getProperty(
            "baseUrl",
            System.getenv().getOrDefault("BASE_URL", "http://localhost:4000")
    );

    @BeforeAll
    static void setup() {
        RestAssured.baseURI = BASE_URL;
        RestAssured.basePath = "/api";
    }

    @Test
    @DisplayName("M1: GET /products returns 200 JSON with a populated collection")
    void getProducts_returnsHealthyJson() {
        given()
            .log().ifValidationFails()
        .when()
            .get("/products")
        .then()
            .log().ifValidationFails()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("items.size()", greaterThan(0));
    }
    
    @Test
    @DisplayName("M2: Headers, response time and body with Hamcrest")
    void getProducts_header() {
        given()
            .log().ifValidationFails()
        .when()
            .get("/products")
        .then()
            .log().ifValidationFails()
            .statusCode(200)
            .header("Content-Type", containsString("application/json"))
            .time(lessThan(800L))
            .contentType(ContentType.JSON)
            .body("items.size()", equalTo(12))
            .body("items[0].id", notNullValue())
            .body("items[0].name", instanceOf(String.class))
            .body("items[0].price", greaterThanOrEqualTo(0));
    }

    @Test
    @DisplayName("Path and Query parameters in RestAssured")
    void getProducts_params() {
        given()
            .pathParam("id", 110)
            .queryParam("category", "Fitness")
        .when()
            .get("/products/{id}")
        .then()
            .statusCode(200)
            .body("category", is("Fitness"));
    }

    @Test
    @DisplayName("Drill 1: Baseline GET /products")
    void drill_1() {
        given()
            .baseUri(BASE_URL)
        .when()
            .get("/products")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("items.size()", equalTo(12));
    }

    @Test
    @DisplayName("Drill 2: GET /products{id} with a path parameter")
    void drill_2() {
        given()
            .baseUri(BASE_URL)
            .pathParam("id", 110)
        .when()
            .get("/products/{id}")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("id", equalTo(110))
            .body("name", not(emptyString()))
            .body("price", greaterThanOrEqualTo(0));
    }

    @Test
    @DisplayName("Using specs")
    void specTest() {
        given()
            .spec(SpecFactory.testRequestSpec)
        .when()
            .get("")
        .then()
            .spec(SpecFactory.testResponseSpec);
    }

    @Test
    @DisplayName("Parse JSON into a record")
    void parseJson() {
        Product p = given()
            .spec(SpecFactory.jsonRequestSpec)
        .when()
            .get("/{id}", 110)
        .then()
            .spec(SpecFactory.jsonResponseSpec)
            .extract().as(Product.class);
        assertEquals(110, p.id());
    }
}