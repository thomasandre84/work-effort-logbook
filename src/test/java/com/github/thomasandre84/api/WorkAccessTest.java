package com.github.thomasandre84.api;

import com.github.thomasandre84.service.UserService;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static com.github.thomasandre84.api.AuthTestSupport.as;
import static com.github.thomasandre84.api.AuthTestSupport.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

/**
 * Prüft, dass Benutzer nur ihre eigenen Works und WorkTimes sehen und ändern können
 * und dass ohne Anmeldung keine Daten erreichbar sind.
 */
@QuarkusTest
@QuarkusTestResource(H2DatabaseTestResource.class)
class WorkAccessTest {

    private static final String ALICE = "access-alice";
    private static final String BOB = "access-bob";
    private static final String PASSWORD = "secret";

    @Inject
    UserService userService;

    private String aliceSession;
    private String bobSession;

    @BeforeEach
    void setUp() {
        userService.createUserIfMissing(ALICE, PASSWORD);
        userService.createUserIfMissing(BOB, PASSWORD);
        aliceSession = login(ALICE, PASSWORD);
        bobSession = login(BOB, PASSWORD);
    }

    @Test
    void anonymous_cannotAccessWorksOrWorkTimes() {
        UUID someId = UUID.randomUUID();
        given().when().get(WorkResource.BASE_URL).then().statusCode(401);
        given().when().get(WorkResource.BASE_URL + "/" + someId).then().statusCode(401);
        given().contentType(ContentType.JSON).body("{\"name\":\"x\"}")
                .when().post(WorkResource.BASE_URL).then().statusCode(401);
        given().when().get(WorkTimeResource.BASE_URL + "/work/" + someId).then().statusCode(401);
    }

    @Test
    void user_seesOnlyOwnWorks() {
        UUID aliceWork = createWork(aliceSession, uniqueName("alice"));
        UUID bobWork = createWork(bobSession, uniqueName("bob"));

        List<String> aliceIds = as(aliceSession).when().get(WorkResource.BASE_URL)
                .then().statusCode(200).extract().jsonPath().getList("id");
        List<String> bobIds = as(bobSession).when().get(WorkResource.BASE_URL)
                .then().statusCode(200).extract().jsonPath().getList("id");

        org.hamcrest.MatcherAssert.assertThat(aliceIds, hasItem(aliceWork.toString()));
        org.hamcrest.MatcherAssert.assertThat(aliceIds, not(hasItem(bobWork.toString())));
        org.hamcrest.MatcherAssert.assertThat(bobIds, hasItem(bobWork.toString()));
        org.hamcrest.MatcherAssert.assertThat(bobIds, not(hasItem(aliceWork.toString())));
    }

    @Test
    void foreignWork_cannotBeReadUpdatedOrDeleted() {
        String name = uniqueName("alice");
        UUID aliceWork = createWork(aliceSession, name);

        as(bobSession).when().get(WorkResource.BASE_URL + "/" + aliceWork).then().statusCode(404);
        as(bobSession).contentType(ContentType.JSON).body("{\"name\":\"hacked\",\"status\":\"CANCELED\"}")
                .when().patch(WorkResource.BASE_URL + "/" + aliceWork).then().statusCode(404);
        as(bobSession).when().delete(WorkResource.BASE_URL + "/" + aliceWork).then().statusCode(404);

        // unverändert bei Alice
        as(aliceSession).when().get(WorkResource.BASE_URL + "/" + aliceWork)
                .then().statusCode(200)
                .body("name", equalTo(name))
                .body("status", equalTo("IN_PROGRESS"));
    }

    @Test
    void foreignWorkTimes_areNotAccessible() {
        UUID aliceWork = createWork(aliceSession, uniqueName("alice"));
        UUID aliceWorkTime = createWorkTime(aliceSession, aliceWork);

        as(bobSession).when().get(WorkTimeResource.BASE_URL + "/work/" + aliceWork).then().statusCode(404);
        as(bobSession).when().get(WorkTimeResource.BASE_URL + "/work/" + aliceWork + "/summary").then().statusCode(404);
        as(bobSession).contentType(ContentType.JSON).body("{\"workId\":\"" + aliceWork + "\"}")
                .when().post(WorkTimeResource.BASE_URL).then().statusCode(404);
        as(bobSession).contentType(ContentType.JSON)
                .body("{\"startTime\":\"2021-09-01T00:00:00Z\",\"endTime\":\"2021-09-01T01:00:00Z\"}")
                .when().put(WorkTimeResource.BASE_URL + "/" + aliceWorkTime).then().statusCode(404);
        as(bobSession).when().delete(WorkTimeResource.BASE_URL + "/" + aliceWorkTime).then().statusCode(404);

        as(aliceSession).when().get(WorkTimeResource.BASE_URL + "/work/" + aliceWork)
                .then().statusCode(200).body("size()", equalTo(1));
    }

    @Test
    void sameWorkName_isAllowedForDifferentUsers() {
        String name = uniqueName("shared");
        createWork(aliceSession, name);
        createWork(bobSession, name);
    }

    @Test
    void deleteWorkTime_keepsWork() {
        UUID work = createWork(aliceSession, uniqueName("alice"));
        UUID workTime = createWorkTime(aliceSession, work);

        as(aliceSession).when().delete(WorkTimeResource.BASE_URL + "/" + workTime).then().statusCode(202);

        as(aliceSession).when().get(WorkResource.BASE_URL + "/" + work).then().statusCode(200);
    }

    @Test
    void deleteWork_alsoDeletesItsWorkTimes() {
        UUID work = createWork(aliceSession, uniqueName("alice"));
        createWorkTime(aliceSession, work);

        as(aliceSession).when().delete(WorkResource.BASE_URL + "/" + work).then().statusCode(204);

        as(aliceSession).when().get(WorkResource.BASE_URL + "/" + work).then().statusCode(404);
    }

    @Test
    void unknownWork_returns404() {
        as(aliceSession).when().get(WorkResource.BASE_URL + "/" + UUID.randomUUID()).then().statusCode(404);
    }

    private static String uniqueName(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private static UUID createWork(String session, String name) {
        String id = as(session).contentType(ContentType.JSON).accept(ContentType.JSON)
                .body("{\"name\":\"" + name + "\"}")
                .when().post(WorkResource.BASE_URL)
                .then().statusCode(200)
                .extract().path("id");
        return UUID.fromString(id);
    }

    private static UUID createWorkTime(String session, UUID workId) {
        String id = as(session).contentType(ContentType.JSON).accept(ContentType.JSON)
                .body("{\"workId\":\"" + workId + "\"}")
                .when().post(WorkTimeResource.BASE_URL)
                .then().statusCode(200)
                .extract().path("id");
        return UUID.fromString(id);
    }
}
