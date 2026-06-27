import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import static io.restassured.RestAssured.config;
import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.oauth2;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.equalToIgnoringCase;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.emptyString;

public class AuthenticationTest {
    private static final String BASE_URL = System.getProperty(
            "baseUrl",
            System.getenv().getOrDefault("BASE_URL", "http://localhost:4000")
    );
    
    private static final String TOKEN_URL_CLIENT_ID = SpecFactory.config("OAUTH_CLIENT_ID", "retail-ops-client");
    private static final String TOKEN_URL_CLIENT_SECRET = SpecFactory.config("OAUTH_CLIENT_SECRET", "ops-secret");
    private static final String VIEWER_CLIENT_ID = SpecFactory.config("OAUTH_VIEWER_CLIENT_ID", "retail-viewer-client");
    private static final String VIEWER_CLIENT_SECRET = SpecFactory.config("OAUTH_VIEWER_CLIENT_SECRET", "viewer-secret");
    private static final String EXPIRED_CLIENT_ID = SpecFactory.config("OAUTH_EXPIRED_CLIENT_ID", "retail-expired-client");
    private static final String EXPIRED_CLIENT_SECRET = SpecFactory.config("OAUTH_EXPIRED_SECRET", "expired-secret");
    private static final String API_KEY = SpecFactory.config("RETAIL_API_KEY", "retail-demo-key");
    
    private static String token;
    private static String bad_token;
    private static String wrong_role_token;
    private static String expired_token;
    private static RequestSpecification authedOrders;
    private static RequestSpecification badTokenOrder;
    private static RequestSpecification wrongRoleOrder;
    private static RequestSpecification missingTokenOrder;
    private static RequestSpecification expiredTokenOrder;
    private static RequestSpecification apikeyorders;

    @BeforeAll
    static void setup() {
        token = SpecFactory.fetchToken(TOKEN_URL_CLIENT_ID, TOKEN_URL_CLIENT_SECRET);
        bad_token = SpecFactory.fetchToken(TOKEN_URL_CLIENT_ID, TOKEN_URL_CLIENT_SECRET) + "1";
        wrong_role_token = SpecFactory.fetchToken(VIEWER_CLIENT_ID, VIEWER_CLIENT_SECRET);
        expired_token = SpecFactory.fetchExpiredToken(EXPIRED_CLIENT_ID, EXPIRED_CLIENT_SECRET);
        authedOrders = SpecFactory.authed(token);
        badTokenOrder = SpecFactory.authed(bad_token);
        expiredTokenOrder = SpecFactory.authed(expired_token);
        wrongRoleOrder = SpecFactory.authed(wrong_role_token);
        missingTokenOrder = SpecFactory.missing_authed();
        apikeyorders = SpecFactory.retailKey(API_KEY);
    }

    @Test
    @DisplayName("Get product with Id 5001 with token")
    void securedGet() {
        given()
            .spec(authedOrders)
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(200)
            .body("id", equalTo(5001));
    }

    @Test
    @DisplayName("Get product with Id 5001 without token")
    void notSecuredGet() {
        given()
            .baseUri(BASE_URL)
            .basePath("/api/secure/orders")
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(401);
    }

    @Test
    @DisplayName("Build and reuse an authed spec")
    void reuseAuthedSpecForOrder() {
        given()
            .spec(authedOrders)
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(200)
            .body("id", equalTo(5001))
            .body("status", equalTo("Confirmed"));

        given()
            .spec(authedOrders)
        .when()
            .get("/{id}", 9999)
        .then()
            .statusCode(404)
            .body("id", equalTo(null));
    }

    @Test
    @DisplayName("Retail API Key usage")
    void retailApiKey() {
        given()
            .spec(apikeyorders)
        .when()
            .get("/{id}", 5001)
        .then()
        .log().all()
            .statusCode(200)
            .body("order.id", equalTo(5001))
            .body("order.status", equalTo("Confirmed"));
    }

    @Test
    @DisplayName("Negative auth matrix")
    void negativeAuthMatrix() {
        given()
            .spec(badTokenOrder)
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(401);

        given()
            .spec(expiredTokenOrder)
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(401);
        
        given()
            .spec(missingTokenOrder)
        .when()
            .get("/{id}", 5001)
        .then()
            .statusCode(401);
        
        given()
            .spec(wrongRoleOrder)
            .body(Map.of(
                "items", List.of(101, 107),
                 "currency", "INR"
             ))
        .when()
            .post("")
        .then()
            .statusCode(403);
    }
}
