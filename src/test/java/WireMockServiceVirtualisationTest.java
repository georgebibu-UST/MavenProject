import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;

import static io.restassured.RestAssured.given;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class WireMockServiceVirtualisationTest {

    @RegisterExtension
    static WireMockExtension wm = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private HttpClient client;

    //
    private static final String INVENTORY_PATH = "/get/inventory/";
    private static final String ORDER_PATH = "/orders/";

    @BeforeEach
    void pointConsumerAtWireMock() {
        io.restassured.RestAssured.baseURI = wm.baseUrl();
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    //
    private void verifyGet(String path) {
        wm.verify(getRequestedFor(urlEqualTo(path)));
    }

    //
    private HttpRequest buildRequest(String url, int timeoutSec) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSec))
                .GET()
                .build();
    }

    @Test
    @DisplayName("Stub inventory - first outcomes")
    void stubInventory1() {

        wm.stubFor(get(urlPathEqualTo(INVENTORY_PATH + "SKU-9"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"sku\":\"SKU-9\",\"qty\":5}")));

        given()
        .when()
            .get(INVENTORY_PATH + "SKU-9")
        .then()
            .statusCode(200)
            .header("Content-Type", equalTo("application/json")) //
            .body("sku", equalTo("SKU-9"))
            .body("qty", equalTo(5))
            .time(lessThan(2000L)); //

        verifyGet(INVENTORY_PATH + "SKU-9"); //
    }

    @Test
    @DisplayName("Stub inventory - second outcome")
    void stubInventory2() {

        wm.stubFor(get(urlEqualTo(INVENTORY_PATH + "SKU-0"))
                .willReturn(aResponse()
                        .withStatus(409)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"OUT_OF_STOCK\"}")));

        given()
        .when()
            .get(INVENTORY_PATH + "SKU-0")
        .then()
            .statusCode(409)
            .header("Content-Type", equalTo("application/json")) //
            .body("error", equalTo("OUT_OF_STOCK"))
            .time(lessThan(2000L)); //

        verifyGet(INVENTORY_PATH + "SKU-0"); //
    }

    @Test
    @DisplayName("Forced timeout")
    void shouldTimeoutWhenResponseIsSlow() throws Exception {

        wm.stubFor(get(urlEqualTo(ORDER_PATH + "slow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withFixedDelay(3000)
                        .withBody("{\"status\":\"DELAYED\"}")));

        HttpClient shortTimeoutClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();

        HttpRequest shortRequest = buildRequest(
                wm.baseUrl() + ORDER_PATH + "slow", 1);

        assertThrows(HttpTimeoutException.class, () ->
                shortTimeoutClient.send(shortRequest, HttpResponse.BodyHandlers.ofString()));

        HttpRequest longRequest = buildRequest(
                wm.baseUrl() + ORDER_PATH + "slow", 5);

        HttpResponse<String> response =
                client.send(longRequest, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"DELAYED\"}", response.body());
        assertEquals("application/json",
                response.headers().firstValue("Content-Type").orElse("")); //

        verifyGet(ORDER_PATH + "slow"); //
    }

    @Test
    @DisplayName("Stateful stubs")
    void shouldReturnDifferentStatesAcrossCalls() {

        wm.stubFor(get(urlEqualTo(ORDER_PATH + "42"))
                .inScenario("fulfillment")
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"PENDING\"}"))
                .willSetStateTo("CONFIRMED"));

        wm.stubFor(get(urlEqualTo(ORDER_PATH + "42"))
                .inScenario("fulfillment")
                .whenScenarioStateIs("CONFIRMED")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"CONFIRMED\"}")));

        given()
        .when()
            .get(ORDER_PATH + "42")
        .then()
            .statusCode(200)
            .header("Content-Type", equalTo("application/json")) //
            .body("status", equalTo("PENDING"));

        given()
        .when()
            .get(ORDER_PATH + "42")
        .then()
            .statusCode(200)
            .header("Content-Type", equalTo("application/json")) //
            .body("status", equalTo("CONFIRMED"));

        wm.verify(2, getRequestedFor(urlEqualTo(ORDER_PATH + "42"))); //
    }
}