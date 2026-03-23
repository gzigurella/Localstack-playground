package com.hr.analytics.career.infrastructure.rest;

import com.hr.analytics.career.application.handler.GetStateAtHandler;
import com.hr.analytics.career.application.handler.GetTimelineHandler;
import com.hr.analytics.career.application.service.ReplayApplicationService;
import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.career.domain.query.GetStateAtQuery;
import com.hr.analytics.career.domain.query.GetTimelineQuery;
import com.hr.analytics.career.infrastructure.rest.dto.EmployeeStateResponse;
import com.hr.analytics.career.infrastructure.rest.dto.TimelineResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.logging.Logger;

/**
 * REST resource for career timeline and replay operations.
 * 
 * <h2>Endpoints:</h2>
 * <ul>
 *   <li>GET /api/timeline/employee/{id} - Full timeline</li>
 *   <li>GET /api/timeline/employee/{id}?asOf=2024-06-01 - State at date</li>
 *   <li>POST /api/timeline/replay - Trigger full replay</li>
 *   <li>POST /api/timeline/snapshot - Create new snapshot</li>
 * </ul>
 */
@Path("/timeline")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TimelineResource {

    private static final Logger LOGGER = Logger.getLogger(TimelineResource.class.getName());

    @Inject
    private GetTimelineHandler timelineHandler;

    @Inject
    private GetStateAtHandler stateAtHandler;

    @Inject
    private ReplayApplicationService replayService;

    /**
     * Gets the complete timeline for an employee.
     * 
     * @param id the employee ID
     * @return the timeline response
     */
    @GET
    @Path("/employee/{id}")
    public Response getTimeline(@PathParam("id") String id) {
        try {
            LOGGER.info("Getting timeline for employee: " + id);
            
            GetTimelineQuery query = GetTimelineQuery.forEmployee(id);
            TimelineResponse response = timelineHandler.handle(query);
            
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting timeline: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "Timeline not found for employee: " + id
            );
            return Response.status(Response.Status.NOT_FOUND).entity(error).build();
        }
    }

    /**
     * Gets the employee state at a specific point in time.
     * 
     * @param id the employee ID
     * @param asOf the point in time (ISO-8601 format)
     * @return the employee state response
     */
    @GET
    @Path("/employee/{id}/state")
    public Response getStateAt(
            @PathParam("id") String id,
            @QueryParam("asOf") String asOf,
            @QueryParam("version") Long version) {
        try {
            LOGGER.info("Getting state for employee " + id + " at " + asOf);
            
            GetStateAtQuery query;
            
            if (asOf != null && !asOf.isBlank()) {
                Instant asOfInstant = Instant.parse(asOf);
                query = GetStateAtQuery.atTimestamp(id, asOfInstant);
            } else if (version != null) {
                query = GetStateAtQuery.atVersion(id, version);
            } else {
                query = GetStateAtQuery.current(id);
            }
            
            EmployeeStateResponse response = stateAtHandler.handle(query);
            
            return Response.ok(response).build();
        } catch (DateTimeParseException e) {
            LOGGER.warning("Invalid date format: " + asOf);
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                "Invalid date format. Use ISO-8601 format (e.g., 2024-06-01T00:00:00Z)"
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting state: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "State not found for employee: " + id
            );
            return Response.status(Response.Status.NOT_FOUND).entity(error).build();
        }
    }

    /**
     * Triggers a full replay for an employee.
     * 
     * @param request the replay request
     * @return the replay result
     */
    @POST
    @Path("/replay")
    public Response triggerReplay(ReplayRequest request) {
        try {
            if (request == null || request.getEmployeeId() == null || request.getEmployeeId().isBlank()) {
                ErrorResponse error = ErrorResponse.of(
                    Response.Status.BAD_REQUEST.getStatusCode(),
                    "Bad Request",
                    "Employee ID is required"
                );
                return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
            }

            LOGGER.info("Triggering replay for employee: " + request.getEmployeeId());
            
            EmployeeState state = replayService.replayCurrentState(request.getEmployeeId());
            CareerTimeline timeline = replayService.loadTimeline(request.getEmployeeId());
            
            ReplayResponse response = new ReplayResponse();
            response.setEmployeeId(request.getEmployeeId());
            response.setVersion(state.getVersion());
            response.setEventCount(timeline.getEventCount());
            response.setReplayedAt(Instant.now());
            response.setMessage("Replay completed successfully");
            
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error during replay: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                "Replay failed: " + e.getMessage()
            );
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(error).build();
        }
    }

    /**
     * Creates a new snapshot for an employee.
     * 
     * @param request the snapshot request
     * @return the created snapshot
     */
    @POST
    @Path("/snapshot")
    public Response createSnapshot(SnapshotRequest request) {
        try {
            if (request == null || request.getEmployeeId() == null || request.getEmployeeId().isBlank()) {
                ErrorResponse error = ErrorResponse.of(
                    Response.Status.BAD_REQUEST.getStatusCode(),
                    "Bad Request",
                    "Employee ID is required"
                );
                return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
            }

            LOGGER.info("Creating snapshot for employee: " + request.getEmployeeId());
            
            CareerTimeline timeline = replayService.loadTimeline(request.getEmployeeId());
            TimelineSnapshot.SnapshotReason reason = request.getReason() != null ?
                TimelineSnapshot.SnapshotReason.valueOf(request.getReason()) :
                TimelineSnapshot.SnapshotReason.MANUAL;
            
            TimelineSnapshot snapshot = replayService.createSnapshot(request.getEmployeeId(), reason);
            
            SnapshotResponse response = new SnapshotResponse();
            response.setSnapshotId(snapshot.getSnapshotId());
            response.setEmployeeId(snapshot.getEmployeeId());
            response.setVersion(snapshot.getVersion());
            response.setCapturedAt(snapshot.getCapturedAt());
            response.setReason(snapshot.getReason().name());
            response.setMessage("Snapshot created successfully");
            
            return Response.ok(response).build();
        } catch (IllegalArgumentException e) {
            LOGGER.warning("Invalid reason: " + request.getReason());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                "Invalid snapshot reason. Valid values: THRESHOLD_REACHED, MANUAL, SCHEDULED, MIGRATION, PRE_CHANGE"
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        } catch (Exception e) {
            LOGGER.severe("Error creating snapshot: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                "Snapshot creation failed: " + e.getMessage()
            );
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(error).build();
        }
    }

    /**
     * Gets timeline events within a time range.
     * 
     * @param id the employee ID
     * @param from the start timestamp
     * @param to the end timestamp
     * @return the timeline response
     */
    @GET
    @Path("/employee/{id}/events")
    public Response getEventsInRange(
            @PathParam("id") String id,
            @QueryParam("from") String from,
            @QueryParam("to") String to) {
        try {
            LOGGER.info("Getting events for employee " + id + " from " + from + " to " + to);
            
            GetTimelineQuery query;
            
            if (from != null && to != null) {
                Instant fromInstant = Instant.parse(from);
                Instant toInstant = Instant.parse(to);
                query = GetTimelineQuery.forTimeRange(id, fromInstant, toInstant);
            } else {
                query = GetTimelineQuery.forEmployee(id);
            }
            
            TimelineResponse response = timelineHandler.handle(query);
            
            return Response.ok(response).build();
        } catch (DateTimeParseException e) {
            LOGGER.warning("Invalid date format");
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                "Invalid date format. Use ISO-8601 format"
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting events: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "Events not found for employee: " + id
            );
            return Response.status(Response.Status.NOT_FOUND).entity(error).build();
        }
    }

    /**
     * Request DTO for replay operations.
     */
    public static class ReplayRequest {
        private String employeeId;

        public String getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(String employeeId) {
            this.employeeId = employeeId;
        }
    }

    /**
     * Response DTO for replay operations.
     */
    public static class ReplayResponse {
        private String employeeId;
        private long version;
        private int eventCount;
        private Instant replayedAt;
        private String message;

        public String getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(String employeeId) {
            this.employeeId = employeeId;
        }

        public long getVersion() {
            return version;
        }

        public void setVersion(long version) {
            this.version = version;
        }

        public int getEventCount() {
            return eventCount;
        }

        public void setEventCount(int eventCount) {
            this.eventCount = eventCount;
        }

        public Instant getReplayedAt() {
            return replayedAt;
        }

        public void setReplayedAt(Instant replayedAt) {
            this.replayedAt = replayedAt;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /**
     * Request DTO for snapshot operations.
     */
    public static class SnapshotRequest {
        private String employeeId;
        private String reason;

        public String getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(String employeeId) {
            this.employeeId = employeeId;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    /**
     * Response DTO for snapshot operations.
     */
    public static class SnapshotResponse {
        private String snapshotId;
        private String employeeId;
        private long version;
        private Instant capturedAt;
        private String reason;
        private String message;

        public String getSnapshotId() {
            return snapshotId;
        }

        public void setSnapshotId(String snapshotId) {
            this.snapshotId = snapshotId;
        }

        public String getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(String employeeId) {
            this.employeeId = employeeId;
        }

        public long getVersion() {
            return version;
        }

        public void setVersion(long version) {
            this.version = version;
        }

        public Instant getCapturedAt() {
            return capturedAt;
        }

        public void setCapturedAt(Instant capturedAt) {
            this.capturedAt = capturedAt;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /**
     * Error response DTO.
     */
    public static class ErrorResponse {
        private int status;
        private String error;
        private String message;

        public ErrorResponse(int status, String error, String message) {
            this.status = status;
            this.error = error;
            this.message = message;
        }

        public static ErrorResponse of(int status, String error, String message) {
            return new ErrorResponse(status, error, message);
        }

        public int getStatus() {
            return status;
        }

        public void setStatus(int status) {
            this.status = status;
        }

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
