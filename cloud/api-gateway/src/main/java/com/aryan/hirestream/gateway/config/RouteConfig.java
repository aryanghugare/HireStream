package com.aryan.hirestream.gateway.config;

import com.aryan.hirestream.gateway.security.AuthFilters;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicate;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

/**
 * Path -> service routing table.
 * lb("user-service") = ask Eureka for a live instance of user-service and forward there
 * (client-side load balancing, so no hardcoded host:port).
 */
@Configuration
public class RouteConfig {

    /** Who may call a route. */
    enum Access { PUBLIC, AUTHENTICATED, ADMIN }

    private final AuthFilters auth;

    public RouteConfig(AuthFilters auth) {
        this.auth = auth;
    }

    @Bean
    public RouterFunction<ServerResponse> authRoutes() {
        return serviceRoute("auth", "user-service", Access.PUBLIC, path("/auth/**"));
    }

    // Admin routes: each service owns its own /api/admin/<resource> endpoints. All need ROLE_ADMIN.

    @Bean
    public RouterFunction<ServerResponse> adminUserRoutes() {
        return serviceRoute("admin-users", "user-service", Access.ADMIN, path("/api/admin/users/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> adminCompanyRoutes() {
        return serviceRoute("admin-companies", "company-service", Access.ADMIN, path("/api/admin/companies/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> adminJobRoutes() {
        return serviceRoute("admin-jobs", "job-service", Access.ADMIN,
                path("/api/admin/jobs/**")
                        .or(path("/api/admin/job-categories/**"))
                        .or(path("/api/admin/job-skills/**"))
                        .or(path("/api/admin/job-tags/**")));
    }

    @Bean
    public RouterFunction<ServerResponse> userRoutes() {
        return serviceRoute("users", "user-service", Access.AUTHENTICATED, path("/api/users/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> companyRoutes() {
        return serviceRoute("companies", "company-service", Access.AUTHENTICATED, path("/api/companies/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> jobRoutes() {
        return serviceRoute("jobs", "job-service", Access.AUTHENTICATED,
                path("/api/jobs/**")
                        .or(path("/api/job-categories/**"))
                        .or(path("/api/job-skills/**"))
                        .or(path("/api/job-tags/**")));
    }

    @Bean
    public RouterFunction<ServerResponse> resumeRoutes() {
        return serviceRoute("resumes", "resume-service", Access.AUTHENTICATED, path("/api/resumes/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> applicationRoutes() {
        return serviceRoute("applications", "application-service", Access.AUTHENTICATED, path("/api/applications/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> preferenceRoutes() {
        return serviceRoute("preferences", "preference-service", Access.AUTHENTICATED, path("/api/preferences/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> aiRoutes() {
        return serviceRoute("ai", "ai-service", Access.AUTHENTICATED, path("/api/ai/**"));
    }

    private RouterFunction<ServerResponse> serviceRoute(String id, String serviceId, Access access,
                                                        RequestPredicate predicate) {
        // Filters run in the order they are added.
        RouterFunctions.Builder builder = route(id)
                .route(predicate, http())
                // always first: drop any identity headers the client tried to send
                .before(auth::stripIdentityHeaders);

        if (access != Access.PUBLIC) {
            builder = builder.before(auth::authenticate);
        }
        if (access == Access.ADMIN) {
            builder = builder.before(auth::requireAdmin);
        }
        // last: only authorised requests get as far as looking the service up in Eureka
        return builder.filter(lb(serviceId)).build();
    }
}
