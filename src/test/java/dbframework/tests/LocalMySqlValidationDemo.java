package dbframework.tests;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dbframework.config.DatabaseConfig;
import dbframework.model.OrderRow;
import dbframework.support.ApiSupport;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dbframework.config.DatabaseConfig;
import dbframework.support.DbSupport;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public class LocalMySqlValidationDemo {
    private static final String TOKEN_URL_CLIENT_ID = DatabaseConfig.config("OAUTH_CLIENT_ID", "retail-ops-client");
    private static final String TOKEN_URL_CLIENT_SECRET = DatabaseConfig.config("OAUTH_CLIENT_SECRET", "ops-secret");


    private static final List<Long> createdOrderIds = new ArrayList<>();
    //private static OrderApiClient apiClient;
    private static DbSupport database;
    private static String token;
    private static RequestSpecification authedOrders;

    @BeforeAll
    static void setup() {
        //apiClient = new OrderApiClient(TestEnvironment.optional("BASE_URL", ))
        database = new DbSupport(DatabaseConfig.fromEnvironment());
        token = ApiSupport.fetchToken(TOKEN_URL_CLIENT_ID, TOKEN_URL_CLIENT_SECRET);
        authedOrders = ApiSupport.authed(token);
    }

    @AfterEach
    void cleanCreatedRows() throws Exception {
        for (long orderId : createdOrderIds) {
            database.deleteOrder(orderId);
        }
        createdOrderIds.clear();
    }

    @Test
    @DisplayName("M1: MySQL is reachable through JDBC")
    void localMySqlIsReachable() throws Exception {
        assertTrue(database.isReachable());
    }

    @Test
    @DisplayName("M2: Add order using api and check that the order is in the db and assert")
    void createdOrder() throws SQLException {
        Response response = given()
                                .spec(authedOrders)
                                .body(Map.of(
                                    "items", List.of(101, 107),
                                    "currency", "INR"
                                ))
                            .when()
                                .post("")
                            .then()
                            .log().all()
                                .statusCode(201)
                                .extract()
                                .response();
        Integer id = response.path("orderId");
        OrderRow row = database.findOrder(id);
        assertNotNull(row, "order must be persisted");
        assertEquals("CREATED", row.status());
        assertEquals(0, row.total().compareTo(response.jsonPath().getObject("total", BigDecimal.class)));
    }
}
