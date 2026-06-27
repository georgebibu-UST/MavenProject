import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.oauth2;

import io.restassured.builder.RequestSpecBuilder.*;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder.*;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

class SpecFactory {
    private static final String BASE_URL = System.getProperty(
            "baseUrl",
            System.getenv().getOrDefault("BASE_URL", "http://localhost:4000")
    );

    static RequestSpecification authenticatedJsonSpec(String basePath, String token) {
        return new RequestSpecBuilder()
                .setBasePath(basePath)
                .setAccept(ContentType.JSON)
                .setContentType(ContentType.JSON)
                .addHeader("Authorization", "Bearer " + token)
                .build();
    }

    static RequestSpecification testRequestSpec = new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath("/api/products")
                                            .build();

    static RequestSpecification jsonRequestSpec = new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath("/api/products")
                                            .build();

    static RequestSpecification authRequestSpec(String basePath) {
                                        return new RequestSpecBuilder()
                                        .setBasePath(basePath)
                                            .setBaseUri(BASE_URL)
                                            .setContentType(ContentType.JSON)
                                            .setBasePath("/api/auth")
                                            .build();
    }

    static RequestSpecification clearCartRequestSpec(String basePath, String token) {
                                        return new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath(basePath)
                                            .addHeader("Authorization", "Bearer " + token)
                                            .build();
    }

    static RequestSpecification postRequestSpec(String basePath, String token) {
                                        return new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath(basePath)
                                            .setContentType(ContentType.JSON)
                                            .addHeader("Authorization", "Bearer " + token)
                                            .build();
    }

    static RequestSpecification cartRequestSpec(String basePath, String token) {
                                        return new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath(basePath)
                                            .setContentType(ContentType.JSON)
                                            .addHeader("Authorization", "Bearer " + token)
                                            .build();
    }

    static RequestSpecification xmlRequestSpec = new RequestSpecBuilder()
                                            .setBaseUri(BASE_URL)
                                            .setBasePath("/api/legacy/products")
                                            .setContentType(ContentType.XML)
                                            .build();

    static ResponseSpecification testResponseSpec = new ResponseSpecBuilder()
                                            .expectStatusCode(200)
                                            .expectContentType(ContentType.JSON)
                                            .expectResponseTime(lessThan(800L))
                                            .build();

    static ResponseSpecification clearCartResponseSpec = new ResponseSpecBuilder()
                                            .expectStatusCode(204)
                                            .expectResponseTime(lessThan(800L))
                                            .build();

    static ResponseSpecification jsonResponseSpec = new ResponseSpecBuilder()
                                            .expectStatusCode(200)
                                            .expectContentType(ContentType.JSON)
                                            .expectResponseTime(lessThan(800L))
                                            .build();

    static ResponseSpecification postResponseSpec = new ResponseSpecBuilder()
                                            .expectStatusCode(201)
                                            .expectHeader("Content-Type", "application/json; charset=utf-8")
                                            .expectContentType(ContentType.JSON)
                                            .expectResponseTime(lessThan(800L))
                                            .build();

    static String config(String value, String fallBack) {
        String keyBoardValue = System.getProperty(value);
        if(keyBoardValue != null && !keyBoardValue.isEmpty()) {
            return keyBoardValue;
        }
        String envValue = System.getenv(value);
        return envValue == null || envValue.isBlank() ? fallBack : envValue;
    }

    static RequestSpecification authed(String token) {
        return new RequestSpecBuilder()
                    .setBaseUri(BASE_URL)
                    .setBasePath("api/secure/orders")
                    .setAccept(ContentType.JSON)
                    .setAuth(oauth2(token))
                    .build();
    }

    static RequestSpecification retailKey(String API_KEY) {
        return new RequestSpecBuilder()
                    .setBaseUri(BASE_URL)
                    .setBasePath("/api/partner/orders/")
                    .setAccept(ContentType.JSON)
                    .addHeader("x-api-key", API_KEY)
                    .build();
    }

    static RequestSpecification missing_authed() {
        return new RequestSpecBuilder()
                    .setBaseUri(BASE_URL)
                    .setBasePath("api/secure/orders")
                    .setAccept(ContentType.JSON)
                    .build();
    }

    static String fetchToken(String id, String secret) {
        return given()
            .baseUri(BASE_URL)
            .contentType("application/x-www-form-urlencoded; charset=UTF-8")
            .auth().preemptive().basic(id, secret)
            .formParam("grant_type", "client_credentials")
        .when()
            .post("/api/oauth/token")
        .then()
            .statusCode(200)
            .body("token_type", equalToIgnoringCase("Bearer"))
            .body("expires_in", greaterThan(0))
            .body("access_token", not(emptyOrNullString()))
            .extract()
            .path("access_token");
    }

    static String fetchExpiredToken(String id, String secret) {
        return given()
            .baseUri(BASE_URL)
            .contentType("application/x-www-form-urlencoded; charset=UTF-8")
            .auth().preemptive().basic(id, secret)
            .formParam("grant_type", "client_credentials")
        .when()
            .post("/api/oauth/token")
        .then()
            .statusCode(200)
            .body("token_type", equalToIgnoringCase("Bearer"))
            .body("access_token", not(emptyOrNullString()))
            .extract()
            .path("access_token");
    }
}