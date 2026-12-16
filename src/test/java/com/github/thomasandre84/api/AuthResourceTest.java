package com.github.thomasandre84.api;

import com.github.thomasandre84.service.UserService;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.github.thomasandre84.api.AuthTestSupport.SESSION_COOKIE;
import static com.github.thomasandre84.api.AuthTestSupport.as;
import static com.github.thomasandre84.api.AuthTestSupport.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
@QuarkusTestResource(H2DatabaseTestResource.class)
class AuthResourceTest {

    private static final String USER = "auth-test-user";
    private static final String PASSWORD = "correct-horse";

    @Inject
    UserService userService;

    @BeforeEach
    void ensureUser() {
        userService.createUserIfMissing(USER, PASSWORD);
    }

    @Test
    void login_withValidCredentials_setsSessionCookie_andMeReturnsUsername() {
        String cookie = login(USER, PASSWORD);
        assertNotNull(cookie);

        as(cookie)
                .when().get(AuthResource.BASE_URL + "/me")
                .then()
                .statusCode(200)
                .body("username", equalTo(USER));
    }

    @Test
    void login_withSpecialCharactersInPassword_works() {
        String user = "auth-special-user";
        String password = "p+ss&w=rd @%";
        userService.createUserIfMissing(user, password);

        as(login(user, password))
                .when().get(AuthResource.BASE_URL + "/me")
                .then()
                .statusCode(200)
                .body("username", equalTo(user));
    }

    @Test
    void login_withWrongPassword_isRejected() {
        String cookie = given()
                .contentType("application/x-www-form-urlencoded")
                .formParam("j_username", USER)
                .formParam("j_password", "wrong")
                .when().post("/j_security_check")
                .then()
                .statusCode(401)
                .extract().cookie(SESSION_COOKIE);
        assertNull(cookie);
    }

    @Test
    void login_withUnknownUser_isRejected() {
        given()
                .contentType("application/x-www-form-urlencoded")
                .formParam("j_username", "does-not-exist")
                .formParam("j_password", PASSWORD)
                .when().post("/j_security_check")
                .then()
                .statusCode(401);
    }

    @Test
    void me_withoutLogin_returns401() {
        given()
                .when().get(AuthResource.BASE_URL + "/me")
                .then()
                .statusCode(401);
    }

    @Test
    void logout_clearsSessionCookie() {
        String cookie = login(USER, PASSWORD);

        String clearedCookie = as(cookie)
                .when().post(AuthResource.BASE_URL + "/logout")
                .then()
                .statusCode(204)
                .header("Set-Cookie", not(equalTo(null)))
                .extract().cookie(SESSION_COOKIE);

        assertTrue(clearedCookie == null || clearedCookie.isEmpty(), "session cookie must be cleared on logout");
    }

    @Test
    void createUserIfMissing_doesNotOverwriteExistingUser() {
        assertFalse(userService.createUserIfMissing(USER, "other-password"));
        // altes Passwort gilt weiterhin
        assertNotNull(login(USER, PASSWORD));
    }
}
