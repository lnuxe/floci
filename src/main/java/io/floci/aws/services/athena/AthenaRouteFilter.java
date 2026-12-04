package io.floci.aws.services.athena;

import io.floci.aws.core.common.ResolvedServiceCatalog;
import io.floci.aws.core.common.SignedServiceRoute;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.ext.Provider;

import java.util.List;

/**
 * Athena's REST-JSON routes are plain path segments, so S3's path-style wildcard claims them
 * first. A request signed for Athena is moved onto {@link #INTERNAL_PREFIX} where
 * {@link AthenaRestController} serves it, and anything else keeps its path and stays with S3
 * (Issue #10148).
 */
@Provider
@PreMatching
public class AthenaRouteFilter implements ContainerRequestFilter {

    static final String INTERNAL_PREFIX = "/_athena";

    /** The first path segment of every route the Athena REST-JSON model declares. */
    private static final List<String> PUBLIC_ROOTS = List.of(
            "/workgroups", "/named-queries", "/batch-get-named-queries",
            "/query-executions", "/data-catalogs", "/tags");

    private final SignedServiceRoute route;

    @Inject
    public AthenaRouteFilter(ResolvedServiceCatalog catalog) {
        route = new SignedServiceRoute(catalog, "athena", INTERNAL_PREFIX, AthenaRouteFilter::isAthenaPath);
    }

    @Override
    public void filter(ContainerRequestContext ctx) {
        route.apply(ctx);
    }

    private static boolean isAthenaPath(String path) {
        for (String root : PUBLIC_ROOTS) {
            if (path.equals(root) || path.startsWith(root + "/")) {
                return true;
            }
        }
        return false;
    }
}