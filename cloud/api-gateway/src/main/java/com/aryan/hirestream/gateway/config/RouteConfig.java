package com.aryan.hirestream.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicate;
import org.springframework.web.servlet.function.RouterFunction;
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

    @Bean
    public RouterFunction<ServerResponse> authRoutes() {
        return serviceRoute("auth", "user-service", path("/auth/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> adminRoutes() {
        return serviceRoute("admin", "user-service", path("/api/admin/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> userRoutes() {
        return serviceRoute("users", "user-service", path("/api/users/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> companyRoutes() {
        return serviceRoute("companies", "company-service", path("/api/companies/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> jobRoutes() {
        return serviceRoute("jobs", "job-service",
                path("/api/jobs/**")
                        .or(path("/api/job-categories/**"))
                        .or(path("/api/job-skills/**"))
                        .or(path("/api/job-tags/**")));
    }

    @Bean
    public RouterFunction<ServerResponse> resumeRoutes() {
        return serviceRoute("resumes", "resume-service", path("/api/resumes/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> applicationRoutes() {
        return serviceRoute("applications", "application-service", path("/api/applications/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> preferenceRoutes() {
        return serviceRoute("preferences", "preference-service", path("/api/preferences/**"));
    }

    @Bean
    public RouterFunction<ServerResponse> aiRoutes() {
        return serviceRoute("ai", "ai-service", path("/api/ai/**"));
    }

    private RouterFunction<ServerResponse> serviceRoute(String id, String serviceId, RequestPredicate predicate) {
        return route(id)
                .route(predicate, http())
                .filter(lb(serviceId))
                .build();
    }
}
