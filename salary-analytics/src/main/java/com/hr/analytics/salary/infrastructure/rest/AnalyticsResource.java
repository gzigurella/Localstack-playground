package com.hr.analytics.salary.infrastructure.rest;

import com.hr.analytics.salary.application.service.AnalyticsApplicationService;
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.infrastructure.rest.dto.StatisticsResponse;
import com.hr.analytics.salary.infrastructure.rest.dto.TrendResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

@Path("/api/analytics")
@ApplicationScoped
public class AnalyticsResource {

    private static final Logger LOG = Logger.getLogger(AnalyticsResource.class.getName());

    private final AnalyticsApplicationService analyticsService;

    @Inject
    public AnalyticsResource(AnalyticsApplicationService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GET
    @Path("/statistics")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getStatistics() {
        LOG.info("GET /api/analytics/statistics - Overall company statistics");

        try {
            Optional<SalaryStatistics> stats = analyticsService.getOverallStatistics();
            
            if (stats.isEmpty()) {
                return Response.status(Response.Status.NOT_FOUND)
                    .entity("No statistics available")
                    .build();
            }
            
            StatisticsResponse response = StatisticsResponse.from(stats.get());
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting statistics: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting statistics: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/statistics/department/{name}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getDepartmentStatistics(@PathParam("name") String name) {
        LOG.info("GET /api/analytics/statistics/department/" + name + " - Department statistics");
        
        try {
            Optional<SalaryStatistics> stats = analyticsService.getDepartmentStatistics(name);
            
            if (stats.isEmpty()) {
                return Response.status(Response.Status.NOT_FOUND)
                    .entity("Department not found: " + name)
                    .build();
            }
            
            StatisticsResponse response = StatisticsResponse.from(stats.get());
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting department statistics: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting department statistics: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/trends")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTrends(@QueryParam("period") String periodStr) {
        LOG.info("GET /api/analytics/trends - Salary trends for period: " + periodStr);
        
        try {
            java.time.Period period = parsePeriod(periodStr);
            SalaryTrend trend = analyticsService.getCompanyTrend(period);
            TrendResponse response = TrendResponse.from(trend);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting trends: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting trends: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/trends/department/{name}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getDepartmentTrend(
            @PathParam("name") String name,
            @QueryParam("period") String periodStr) {
        
        LOG.info("GET /api/analytics/trends/department/" + name + " - Department trends for period: " + periodStr);
        
        try {
            java.time.Period period = parsePeriod(periodStr);
            SalaryTrend trend = analyticsService.getDepartmentTrend(name, period);
            TrendResponse response = TrendResponse.from(trend);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting department trend: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting department trend: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/statistics/departments")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAllDepartmentStatistics() {
        LOG.info("GET /api/analytics/statistics/departments - All department statistics");
        
        try {
            Map<String, SalaryStatistics> stats = analyticsService.getAllDepartmentStatistics();
            Map<String, StatisticsResponse> response = new HashMap<>();
            stats.forEach((key, value) -> response.put(key, StatisticsResponse.from(value)));
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting all department statistics: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting all department statistics: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/statistics/locations")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAllLocationStatistics() {
        LOG.info("GET /api/analytics/statistics/locations - All location statistics");
        
        try {
            Map<String, SalaryStatistics> stats = analyticsService.getAllLocationStatistics();
            Map<String, StatisticsResponse> response = new HashMap<>();
            stats.forEach((key, value) -> response.put(key, StatisticsResponse.from(value)));
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting all location statistics: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting all location statistics: " + e.getMessage())
                .build();
        }
    }

    @GET
    @Path("/statistics/industries")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAllIndustryStatistics() {
        LOG.info("GET /api/analytics/statistics/industries - All industry statistics");
        
        try {
            Map<String, SalaryStatistics> stats = analyticsService.getAllIndustryStatistics();
            Map<String, StatisticsResponse> response = new HashMap<>();
            stats.forEach((key, value) -> response.put(key, StatisticsResponse.from(value)));
            return Response.ok(response).build();
        } catch (Exception e) {
            LOG.severe("Error getting all industry statistics: " + e.getMessage());
            return Response.serverError()
                .entity("Error getting all industry statistics: " + e.getMessage())
                .build();
        }
    }

    @POST
    @Path("/recalculate")
    @Produces(MediaType.APPLICATION_JSON)
    public CompletableFuture<Response> recalculateAll() {
        LOG.info("POST /api/analytics/recalculate - Starting full recalculation");
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                analyticsService.recalculateAll();
                return Response.accepted()
                    .entity("Recalculation started")
                    .build();
            } catch (Exception e) {
                LOG.severe("Error during recalculation: " + e.getMessage());
                return Response.serverError()
                    .entity("Error during recalculation: " + e.getMessage())
                    .build();
            }
        });
    }

    private java.time.Period parsePeriod(String periodStr) {
        if (periodStr == null || periodStr.isBlank()) {
            return java.time.Period.ofYears(1);
        }
        try {
            return java.time.Period.parse(periodStr);
        } catch (Exception e) {
            LOG.warning("Invalid period format: " + periodStr + ", using default P1Y");
            return java.time.Period.ofYears(1);
        }
    }
}
