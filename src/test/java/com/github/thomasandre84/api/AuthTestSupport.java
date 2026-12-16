package com.github.thomasandre84.api;

import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * Hilfsmethoden für Tests mit echtem Form-Login statt {@code @TestSecurity}.
 */
final class AuthTestSupport {

    static final String SESSION_COOKIE = "quarkus-credential";

    private AuthTestSupport() {
    }

    /**
     * Meldet den Benutzer an und liefert den Wert des Sitzungs-Cookies.
     */
    static String login(String username, String password) {
        return given()
                .contentType("application/x-www-form-urlencoded")
                .formParam("j_username", username)
                .formParam("j_password", password)
                .when().post("/j_security_check")
                .then()
                .statusCode(200)
                .extract().cookie(SESSION_COOKIE);
    }

    static RequestSpecification as(String sessionCookie) {
        return given().cookie(SESSION_COOKIE, sessionCookie);
    }
}
