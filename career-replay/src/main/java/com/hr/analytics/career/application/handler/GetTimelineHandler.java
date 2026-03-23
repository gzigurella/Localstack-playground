package com.hr.analytics.career.application.handler;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.career.domain.query.GetTimelineQuery;
import com.hr.analytics.career.domain.service.TimelineReplayService;
import com.hr.analytics.career.infrastructure.rest.dto.TimelineResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Collections;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Query handler for GetTimelineQuery.
 * 
 * <p>This handler processes timeline queries and returns the complete
 * event history for an employee, with optional filtering by time range
 * or version range.</p>
 */
@ApplicationScoped
public class GetTimelineHandler {

    private static final Logger LOGGER = Logger.getLogger(GetTimelineHandler.class.getName());

    private final TimelineReplayService replayService;

    @Inject
    public GetTimelineHandler(TimelineReplayService replayService) {
        this.replayService = replayService;
    }

    /**
     * Handles the GetTimelineQuery and returns a TimelineResponse.
     * 
     * @param query the query to handle
     * @return the timeline response
     * @throws TimelineReplayService.TimelineNotFoundException if timeline not found
     */
    public TimelineResponse handle(GetTimelineQuery query) {
        LOGGER.info("Handling GetTimelineQuery for employee: " + query.getEmployeeId());

        CareerTimeline timeline = replayService.loadTimeline(query.getEmployeeId());

        // Filter events based on query parameters
        var events = filterEvents(timeline, query);

        // Get latest snapshot if requested
        Optional<TimelineSnapshot> snapshot = Optional.empty();
        if (query.isIncludeSnapshots()) {
            snapshot = replayService.getLatestSnapshot(query.getEmployeeId());
        }

        return TimelineResponse.from(timeline, events, snapshot);
    }

    private java.util.List<CareerTimeline.TimelineEvent> filterEvents(
            CareerTimeline timeline,
            GetTimelineQuery query) {
        
        var allEvents = timeline.getEvents();

        if (!query.hasTimeRange() && !query.hasVersionRange()) {
            return allEvents;
        }

        return allEvents.stream()
            .filter(event -> {
                // Time range filter
                if (query.getFromTimestamp() != null && 
                    event.occurredAt().isBefore(query.getFromTimestamp())) {
                    return false;
                }
                if (query.getToTimestamp() != null && 
                    event.occurredAt().isAfter(query.getToTimestamp())) {
                    return false;
                }

                // Version range filter
                if (query.getFromVersion() != null && 
                    event.version() < query.getFromVersion()) {
                    return false;
                }
                if (query.getToVersion() != null && 
                    event.version() > query.getToVersion()) {
                    return false;
                }

                return true;
            })
            .toList();
    }
}
