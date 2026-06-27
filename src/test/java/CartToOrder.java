import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import groovyjarjarpicocli.CommandLine.Spec;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.emptyString;

class CartToOrder {

    // @Test
    // @DisplayName("Add item to cart and create an order with POST")
    // void createOrder() {

    //     var order = Map.of("productId", 101, "quantity", 2, "address", "somewhere");

    //     given()
    //         .spec(SpecFactory.cartRequestSpec)
    //         .body(order)
    //     .when()
    //         .post("")
    //     .then()
    //         .log().all()
    //         .spec(SpecFactory.postResponseSpec);

    //     String order_id  = given()
    //         .spec(SpecFactory.postRequestSpec)
    //         .body(order)
    //     .when()
    //         .post("")
    //     .then()
    //         .log().all()
    //         .spec(SpecFactory.postResponseSpec)
    //         .extract().path("id").toString();

    //     given()
    //         .spec(SpecFactory.postRequestSpec)
    //         .pathParam("id", order_id)
    //     .when()
    //         .get("/{id}")
    //     .then()
    //     .log().all()
    //         .spec(SpecFactory.jsonResponseSpec)
    //         .body("id.toString()", equalTo(order_id));
    // }

    @Test
    @DisplayName("Login, clear cart, add item to cart, place order")
    void LoginToOrder() {

        //login
        String token = given()
                            .spec(SpecFactory.authRequestSpec("/api/auth"))
                            .body(Map.of(
                                "email", "customer@example.com",
                                "password", "Password@123"
                            ))
                        .when()
                            .post("/login")
                        .then()
                            .log().all()
                            .spec(SpecFactory.jsonResponseSpec)
                            .body("token", notNullValue())
                            .body("user.email", equalTo("customer@example.com"))
                            .extract()
                            .path("token");
        //clear cart
        given()
            .spec(SpecFactory.clearCartRequestSpec("/api/cart", token))
        .when()
            .delete("")
        .then()
            .log().all()
            .spec(SpecFactory.clearCartResponseSpec);
        
        var order = Map.of("productId", 101, "quantity", 2, "address", "somewhere");
        //add to cart
        given()
            .spec(SpecFactory.cartRequestSpec("/api/cart/items", token))
            .body(order)
        .when()
            .post("")
        .then()
            .log().all()
            .spec(SpecFactory.postResponseSpec);
        
        //place order
        String order_id  = given()
            .spec(SpecFactory.postRequestSpec("/api/orders", token))
            .body(order)
        .when()
            .post("")
        .then()
            .log().all()
            .spec(SpecFactory.postResponseSpec)
            .extract().path("id").toString();
        
        //validate order
        given()
            .spec(SpecFactory.postRequestSpec("/api/orders", token))
            .pathParam("id", order_id)
        .when()
            .get("/{id}")
        .then()
            .log().all()
            .spec(SpecFactory.jsonResponseSpec)
            .body(matchesJsonSchemaInClasspath("json/order.schema.json"))
            .body("id.toString()", equalTo(order_id));
    }
}