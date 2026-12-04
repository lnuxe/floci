package io.floci.aws.services.athena;

import io.floci.aws.testing.RestAssuredJsonUtils;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

/**
 * The Athena operations the AWS SDKs released on 2026-12-01 reach over REST-JSON instead of
 * JSON 1.1 (Issue #10148). A REST-JSON request carries its members in the path, the query
 * string and, where the model has one, a body; the tests below place them all three ways, and
 * check that the JSON 1.1 endpoint still answers and that S3 keeps the paths for its own
 * requests.
 */
@QuarkusTest
class AthenaRestJsonIntegrationTest {

    private static final String REGION = "us-east-1";
    private static final String ACCOUNT = "000000000000";

    @BeforeAll
    static void configureRestAssured() {
        RestAssuredJsonUtils.configureAwsContentTypes();
    }

    /** A REST-JSON client signs for athena, which is how the route filter tells it from S3. */
    private static String auth(String service) {
        return "AWS4-HMAC-SHA256 Credential=" + ACCOUNT + "/20261205/" + REGION + "/" + service
                + "/aws4_request";
    }

    private static ValidatableResponse athenaGet(String path, Map<String, String> query) {
        return given().header("Authorization", auth("athena")).queryParams(query).get(path).then();
    }

    private static ValidatableResponse athenaDelete(String path) {
        return given().header("Authorization", auth("athena")).delete(path).then();
    }

    private static ValidatableResponse athenaPost(String path, String body) {
        return given().header("Authorization", auth("athena"))
                .contentType("application/json").body(body).post(path).then();
    }

    @Test
    void listWorkGroupsReadsTheWholeCollectionFromThePath() {
        athenaGet("/workgroups", Map.of())
                .statusCode(200)
                .body("WorkGroups.Name", hasItem("primary"));
    }

    @Test
    void getWorkGroupTakesItsNameFromThePath() {
        athenaGet("/workgroups/primary", Map.of())
                .statusCode(200)
                .body("WorkGroup.Name", equalTo("primary"));
    }

    @Test
    void listWorkGroupsHonoursMaxResultsFromTheQueryString() {
        athenaGet("/workgroups", Map.of("MaxResults", "1"))
                .statusCode(200)
                .body("WorkGroups.size()", equalTo(1));
    }

    @Test
    void queryExecutionTravelsFromBodyToPathAndBack() {
        String executionId = athenaPost("/query-executions",
                "{\"QueryString\":\"SELECT 1\",\"WorkGroup\":\"primary\"}")
                .statusCode(200)
                .body("QueryExecutionId", notNullValue())
                .extract().path("QueryExecutionId");

        athenaGet("/query-executions/" + executionId, Map.of())
                .statusCode(200)
                .body("QueryExecution.QueryExecutionId", equalTo(executionId));

        athenaGet("/query-executions/" + executionId + "/results", Map.of())
                .statusCode(200)
                .body("ResultSet", notNullValue());

        athenaGet("/query-executions", Map.of())
                .statusCode(200)
                .body("QueryExecutionIds", hasItem(executionId));
    }

    @Test
    void workGroupLifecycleReadsItsNameFromThePath() {
        String name = "rest-json-workgroup";
        athenaPost("/workgroups",
                "{\"Name\":\"" + name + "\",\"Description\":\"created over rest-json\"}")
                .statusCode(200);
        try {
            athenaGet("/workgroups/" + name, Map.of())
                    .statusCode(200)
                    .body("WorkGroup.Name", equalTo(name));
        } finally {
            athenaDelete("/workgroups/" + name).statusCode(200);
        }
    }

    @Test
    void dataCatalogNameTravelsInThePath() {
        String name = "rest-json-catalog";
        athenaPost("/data-catalogs", "{\"Name\":\"" + name + "\",\"Type\":\"GLUE\"}")
                .statusCode(200);
        try {
            athenaGet("/data-catalogs/" + name, Map.of())
                    .statusCode(200)
                    .body("DataCatalog.Name", equalTo(name));
            athenaGet("/data-catalogs", Map.of())
                    .statusCode(200)
                    .body("DataCatalogsSummary.CatalogName", hasItem(name));
        } finally {
            athenaDelete("/data-catalogs/" + name).statusCode(200);
        }
    }

    @Test
    void s3KeepsThePathsForRequestsSignedForIt() {
        given().header("Authorization", auth("s3"))
                .get("/workgroups").then()
                .statusCode(404)
                .body(containsString("NoSuchBucket"));
    }

    @Test
    void json11KeepsAnsweringTheSameOperation() {
        given().header("X-Amz-Target", "AmazonAthena.ListWorkGroups")
                .header("Authorization", auth("athena"))
                .contentType("application/x-amz-json-1.1")
                .body("{}")
                .post("/").then()
                .statusCode(200)
                .body("WorkGroups.Name", hasItem("primary"));
    }
}