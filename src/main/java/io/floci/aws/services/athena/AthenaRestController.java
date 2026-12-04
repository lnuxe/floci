package io.floci.aws.services.athena;

import io.floci.aws.core.common.MediaTypes;
import io.floci.aws.core.common.RegionResolver;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Map;

/**
 * Athena over REST-JSON, which the AWS SDKs released on 2026-12-01 send instead of JSON 1.1
 * (Issue #10148). Both protocols stay served: the JSON 1.1 dispatcher and this controller share
 * {@link AthenaJsonHandler}, so an operation behaves the same whichever wire the client speaks.
 *
 * <p>The routes are the ones the SDK models declare, and a REST-JSON request carries its members
 * in three places: path parameters, the query string, and, for the operations that have one, a
 * JSON body. The controller reassembles all three into the single request document the dispatcher
 * reads, which is the only difference between the two wires.
 */
@Path("/_athena")
@Produces(MediaTypes.APPLICATION_JSON_UTF8)
@Consumes(MediaType.APPLICATION_JSON)
public class AthenaRestController {

    private final AthenaJsonHandler handler;
    private final RegionResolver regionResolver;
    private final ObjectMapper mapper;

    @Inject
    public AthenaRestController(AthenaJsonHandler handler, RegionResolver regionResolver,
                                ObjectMapper mapper) {
        this.handler = handler;
        this.regionResolver = regionResolver;
        this.mapper = mapper;
    }

    // ── Named queries ─────────────────────────────────────────────────────────

    @POST
    @Path("/named-queries")
    public Response createNamedQuery(@Context HttpHeaders headers, byte[] body) throws Exception {
        return dispatch("CreateNamedQuery", headers, body, Map.of(), null);
    }

    @GET
    @Path("/named-queries")
    public Response listNamedQueries(@Context HttpHeaders headers, @Context UriInfo uriInfo)
            throws Exception {
        return dispatch("ListNamedQueries", headers, null, Map.of(), uriInfo);
    }

    @POST
    @Path("/batch-get-named-queries")
    public Response batchGetNamedQuery(@Context HttpHeaders headers, byte[] body) throws Exception {
        return dispatch("BatchGetNamedQuery", headers, body, Map.of(), null);
    }

    @GET
    @Path("/named-queries/{namedQueryId}")
    public Response getNamedQuery(@Context HttpHeaders headers,
                                  @PathParam("namedQueryId") String namedQueryId) throws Exception {
        return dispatch("GetNamedQuery", headers, null, Map.of("NamedQueryId", namedQueryId), null);
    }

    @PATCH
    @Path("/named-queries/{namedQueryId}")
    public Response updateNamedQuery(@Context HttpHeaders headers,
                                     @PathParam("namedQueryId") String namedQueryId,
                                     byte[] body) throws Exception {
        return dispatch("UpdateNamedQuery", headers, body, Map.of("NamedQueryId", namedQueryId), null);
    }

    @DELETE
    @Path("/named-queries/{namedQueryId}")
    public Response deleteNamedQuery(@Context HttpHeaders headers,
                                     @PathParam("namedQueryId") String namedQueryId) throws Exception {
        return dispatch("DeleteNamedQuery", headers, null, Map.of("NamedQueryId", namedQueryId), null);
    }

    // ── Query executions ──────────────────────────────────────────────────────

    @POST
    @Path("/query-executions")
    public Response startQueryExecution(@Context HttpHeaders headers, byte[] body) throws Exception {
        return dispatch("StartQueryExecution", headers, body, Map.of(), null);
    }

    @GET
    @Path("/query-executions")
    public Response listQueryExecutions(@Context HttpHeaders headers, @Context UriInfo uriInfo)
            throws Exception {
        return dispatch("ListQueryExecutions", headers, null, Map.of(), uriInfo);
    }

    @GET
    @Path("/query-executions/{queryExecutionId}")
    public Response getQueryExecution(@Context HttpHeaders headers,
                                      @PathParam("queryExecutionId") String queryExecutionId)
            throws Exception {
        return dispatch("GetQueryExecution", headers, null,
                Map.of("QueryExecutionId", queryExecutionId), null);
    }

    @GET
    @Path("/query-executions/{queryExecutionId}/results")
    public Response getQueryResults(@Context HttpHeaders headers,
                                    @PathParam("queryExecutionId") String queryExecutionId,
                                    @Context UriInfo uriInfo) throws Exception {
        return dispatch("GetQueryResults", headers, null,
                Map.of("QueryExecutionId", queryExecutionId), uriInfo);
    }

    @POST
    @Path("/query-executions/{queryExecutionId}/stop")
    public Response stopQueryExecution(@Context HttpHeaders headers,
                                       @PathParam("queryExecutionId") String queryExecutionId)
            throws Exception {
        return dispatch("StopQueryExecution", headers, null,
                Map.of("QueryExecutionId", queryExecutionId), null);
    }

    // ── Work groups ───────────────────────────────────────────────────────────

    @GET
    @Path("/workgroups")
    public Response listWorkGroups(@Context HttpHeaders headers, @Context UriInfo uriInfo)
            throws Exception {
        return dispatch("ListWorkGroups", headers, null, Map.of(), uriInfo);
    }

    @POST
    @Path("/workgroups")
    public Response createWorkGroup(@Context HttpHeaders headers, byte[] body) throws Exception {
        return dispatch("CreateWorkGroup", headers, body, Map.of(), null);
    }

    @GET
    @Path("/workgroups/{workGroup}")
    public Response getWorkGroup(@Context HttpHeaders headers,
                                 @PathParam("workGroup") String workGroup) throws Exception {
        return dispatch("GetWorkGroup", headers, null, Map.of("WorkGroup", workGroup), null);
    }

    @PATCH
    @Path("/workgroups/{workGroup}")
    public Response updateWorkGroup(@Context HttpHeaders headers,
                                    @PathParam("workGroup") String workGroup, byte[] body)
            throws Exception {
        return dispatch("UpdateWorkGroup", headers, body, Map.of("WorkGroup", workGroup), null);
    }

    @DELETE
    @Path("/workgroups/{workGroup}")
    public Response deleteWorkGroup(@Context HttpHeaders headers,
                                    @PathParam("workGroup") String workGroup) throws Exception {
        return dispatch("DeleteWorkGroup", headers, null, Map.of("WorkGroup", workGroup), null);
    }

    // ── Data catalogs ─────────────────────────────────────────────────────────

    @GET
    @Path("/data-catalogs")
    public Response listDataCatalogs(@Context HttpHeaders headers, @Context UriInfo uriInfo)
            throws Exception {
        return dispatch("ListDataCatalogs", headers, null, Map.of(), uriInfo);
    }

    @POST
    @Path("/data-catalogs")
    public Response createDataCatalog(@Context HttpHeaders headers, byte[] body) throws Exception {
        return dispatch("CreateDataCatalog", headers, body, Map.of(), null);
    }

    @GET
    @Path("/data-catalogs/{name}")
    public Response getDataCatalog(@Context HttpHeaders headers,
                                   @PathParam("name") String name) throws Exception {
        return dispatch("GetDataCatalog", headers, null, Map.of("Name", name), null);
    }

    @PATCH
    @Path("/data-catalogs/{name}")
    public Response updateDataCatalog(@Context HttpHeaders headers,
                                      @PathParam("name") String name, byte[] body) throws Exception {
        return dispatch("UpdateDataCatalog", headers, body, Map.of("Name", name), null);
    }

    @DELETE
    @Path("/data-catalogs/{name}")
    public Response deleteDataCatalog(@Context HttpHeaders headers,
                                      @PathParam("name") String name) throws Exception {
        return dispatch("DeleteDataCatalog", headers, null, Map.of("Name", name), null);
    }

    @GET
    @Path("/data-catalogs/{catalogName}/databases")
    public Response listDatabases(@Context HttpHeaders headers,
                                  @PathParam("catalogName") String catalogName,
                                  @Context UriInfo uriInfo) throws Exception {
        return dispatch("ListDatabases", headers, null, Map.of("CatalogName", catalogName), uriInfo);
    }

    @GET
    @Path("/data-catalogs/{catalogName}/databases/{databaseName}/tables")
    public Response listTableMetadata(@Context HttpHeaders headers,
                                      @PathParam("catalogName") String catalogName,
                                      @PathParam("databaseName") String databaseName,
                                      @Context UriInfo uriInfo) throws Exception {
        return dispatch("ListTableMetadata", headers, null,
                Map.of("CatalogName", catalogName, "DatabaseName", databaseName), uriInfo);
    }

    @GET
    @Path("/data-catalogs/{catalogName}/databases/{databaseName}/tables/{tableName}")
    public Response getTableMetadata(@Context HttpHeaders headers,
                                     @PathParam("catalogName") String catalogName,
                                     @PathParam("databaseName") String databaseName,
                                     @PathParam("tableName") String tableName) throws Exception {
        return dispatch("GetTableMetadata", headers, null,
                Map.of("CatalogName", catalogName, "DatabaseName", databaseName,
                        "TableName", tableName), null);
    }

    // ── Tags ──────────────────────────────────────────────────────────────────

    @GET
    @Path("/tags/{resourceArn: .+}")
    public Response listTagsForResource(@Context HttpHeaders headers,
                                        @PathParam("resourceArn") String resourceArn) throws Exception {
        return dispatch("ListTagsForResource", headers, null, Map.of("ResourceARN", resourceArn), null);
    }

    @POST
    @Path("/tags/{resourceArn: .+}")
    public Response tagResource(@Context HttpHeaders headers,
                                @PathParam("resourceArn") String resourceArn, byte[] body)
            throws Exception {
        return dispatch("TagResource", headers, body, Map.of("ResourceARN", resourceArn), null);
    }

    @DELETE
    @Path("/tags/{resourceArn: .+}")
    public Response untagResource(@Context HttpHeaders headers,
                                  @PathParam("resourceArn") String resourceArn,
                                  @Context UriInfo uriInfo) throws Exception {
        return dispatch("UntagResource", headers, null, Map.of("ResourceARN", resourceArn), uriInfo);
    }

    /**
     * Rebuilds the request document a REST-JSON client split across path, query and body, then
     * hands it to the same dispatcher the JSON 1.1 endpoint uses.
     */
    private Response dispatch(String action, HttpHeaders headers, byte[] body,
                              Map<String, String> pathParameters, UriInfo uriInfo) throws Exception {
        ObjectNode request = mapper.createObjectNode();
        if (body != null && body.length > 0) {
            JsonNode parsed = mapper.readTree(body);
            if (!parsed.isObject()) {
                return handler.handle(action, parsed, regionResolver.resolveRegion(headers));
            }
            request.setAll((ObjectNode) parsed);
        }
        pathParameters.forEach(request::put);
        if (uriInfo != null) {
            copyQueryParameters(uriInfo.getQueryParameters(), request);
        }
        return handler.handle(action, request, regionResolver.resolveRegion(headers));
    }

    /**
     * REST-JSON puts the members an operation does not model in the body in the query string.
     * A repeated parameter is a list member; a numeric one has to stay numeric, since the
     * dispatcher validates {@code MaxResults} as an integer.
     */
    private void copyQueryParameters(MultivaluedMap<String, String> queryParameters, ObjectNode request) {
        queryParameters.forEach((name, values) -> {
            if (values == null || values.isEmpty() || "X-Amz-Signature".equals(name)
                    || name.startsWith("X-Amz-")) {
                return;
            }
            if (values.size() > 1) {
                ArrayNode array = request.putArray(name);
                values.forEach(array::add);
                return;
            }
            String value = values.get(0);
            Integer integral = integerOrNull(value);
            if (integral != null) {
                request.put(name, integral);
            } else {
                request.put(name, value);
            }
        });
    }

    private static Integer integerOrNull(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException notAnInteger) {
            return null;
        }
    }
}