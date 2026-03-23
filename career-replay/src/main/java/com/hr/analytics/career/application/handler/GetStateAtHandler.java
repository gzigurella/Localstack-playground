package com.hr.analytics.career.application.handler;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.query.GetStateAtQuery;
import com.hr.analytics.career.domain.service.TimelineReplayService;
import com.hr.analytics.career.infrastructure.rest.dto.EmployeeStateResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.logging.Logger;

/**
 * Query handler for GetStateAtQuery.
 * 
 * <p>This handler processes point-in-time queries and returns the
 * employee state as it existed at a specific moment in time by
 * replaying events up to that point.</p>
 */
@ApplicationScoped
public class GetStateAtHandler {

    private static final Logger LOGGER = Logger.getLogger(GetStateAtHandler.class.getName());

    private final TimelineReplayService replayService;

    @Inject
    public GetStateAtHandler(TimelineReplayService replayService) {
        this.replayService = replayService;
    }

    /**
     * Handles the GetStateAtQuery and returns an EmployeeStateResponse.
     * 
     * @param query the query to handle
     * @return the employee state response
     * @throws TimelineReplayService.TimelineNotFoundException if timeline not found
     */
    public EmployeeStateResponse handle(GetStateAtQuery query) {
        LOGGER.info("Handling GetStateAtQuery for employee: " + query.getEmployeeId());

        EmployeeState state;

        if (query.isPointInTimeQuery()) {
            // Replay to specific timestamp
            LOGGER.fine("Replaying to timestamp: " + query.getAsOf());
            state = replayService.replayStateAt(query.getEmployeeId(), query.getAsOf());
        } else if (query.isVersionQuery()) {
            // Replay to specific version
            LOGGER.fine("Replaying to version: " + query.getAtVersion());
            state = replayService.replayStateAtVersion(query.getEmployeeId(), query.getAtVersion());
        } else {
            // Get current state
            LOGGER.fine("Getting current state");
            state = replayService.replayCurrentState(query.getEmployeeId());
        }

        // Get timeline metadata
        CareerTimeline timeline = replayService.loadTimeline(query.getEmployeeId());

        return EmployeeStateResponse.from(state, timeline, query);
    }

    /**
     * Handles a simple point-in-time query with just employee ID and timestamp.
     * 
     * @param employeeId the employee ID
     * @param asOf the point in time
     * @return the employee state response
     */
    public EmployeeStateResponse handle(String employeeId, Instant asOf) {
        return handle(GetStateAtQuery.atTimestamp(employeeId, asOf));
    }

    /**
     * Handles a query for the current state of an employee.
     * 
     * @param employeeId the employee ID
     * @return the current employee state response
     */
    public EmployeeStateResponse handleCurrent(String employeeId) {
        return handle(GetStateAtQuery.current(employeeId));
    }
}
