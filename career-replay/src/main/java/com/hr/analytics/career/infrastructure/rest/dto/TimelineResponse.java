package com.hr.analytics.career.infrastructure.rest.dto;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.TimelineSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * REST response DTO for timeline data.
 */
public class TimelineResponse {

    private String employeeId;
    private long currentVersion;
    private int eventCount;
    private Instant firstEventAt;
    private Instant lastEventAt;
    private List<TimelineEventResponse> events;
    private SnapshotInfo latestSnapshot;

    public static TimelineResponse from(
            CareerTimeline timeline,
            List<CareerTimeline.TimelineEvent> events,
            Optional<TimelineSnapshot> snapshot) {
        
        TimelineResponse response = new TimelineResponse();
        response.employeeId = timeline.getEmployeeId();
        response.currentVersion = timeline.getCurrentVersion();
        response.eventCount = events.size();
        response.firstEventAt = timeline.getFirstEventTimestamp().orElse(null);
        response.lastEventAt = timeline.getLastEventTimestamp().orElse(null);
        response.events = events.stream()
            .map(TimelineEventResponse::from)
            .toList();
        
        snapshot.ifPresent(s -> response.latestSnapshot = SnapshotInfo.from(s));
        
        return response;
    }

    // Getters and Setters

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public long getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(long currentVersion) {
        this.currentVersion = currentVersion;
    }

    public int getEventCount() {
        return eventCount;
    }

    public void setEventCount(int eventCount) {
        this.eventCount = eventCount;
    }

    public Instant getFirstEventAt() {
        return firstEventAt;
    }

    public void setFirstEventAt(Instant firstEventAt) {
        this.firstEventAt = firstEventAt;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    public void setLastEventAt(Instant lastEventAt) {
        this.lastEventAt = lastEventAt;
    }

    public List<TimelineEventResponse> getEvents() {
        return events;
    }

    public void setEvents(List<TimelineEventResponse> events) {
        this.events = events;
    }

    public SnapshotInfo getLatestSnapshot() {
        return latestSnapshot;
    }

    public void setLatestSnapshot(SnapshotInfo latestSnapshot) {
        this.latestSnapshot = latestSnapshot;
    }

    /**
     * DTO for individual timeline events.
     */
    public static class TimelineEventResponse {
        private String eventId;
        private long version;
        private String eventType;
        private Instant occurredAt;
        private java.util.Map<String, Object> eventData;

        public static TimelineEventResponse from(CareerTimeline.TimelineEvent event) {
            TimelineEventResponse response = new TimelineEventResponse();
            response.eventId = event.eventId();
            response.version = event.version();
            response.eventType = event.eventType();
            response.occurredAt = event.occurredAt();
            response.eventData = event.eventData();
            return response;
        }

        public String getEventId() {
            return eventId;
        }

        public void setEventId(String eventId) {
            this.eventId = eventId;
        }

        public long getVersion() {
            return version;
        }

        public void setVersion(long version) {
            this.version = version;
        }

        public String getEventType() {
            return eventType;
        }

        public void setEventType(String eventType) {
            this.eventType = eventType;
        }

        public Instant getOccurredAt() {
            return occurredAt;
        }

        public void setOccurredAt(Instant occurredAt) {
            this.occurredAt = occurredAt;
        }

        public java.util.Map<String, Object> getEventData() {
            return eventData;
        }

        public void setEventData(java.util.Map<String, Object> eventData) {
            this.eventData = eventData;
        }
    }

    /**
     * DTO for snapshot information.
     */
    public static class SnapshotInfo {
        private String snapshotId;
        private long version;
        private Instant capturedAt;
        private int eventsSinceLastSnapshot;
        private String reason;

        public static SnapshotInfo from(TimelineSnapshot snapshot) {
            SnapshotInfo info = new SnapshotInfo();
            info.snapshotId = snapshot.getSnapshotId();
            info.version = snapshot.getVersion();
            info.capturedAt = snapshot.getCapturedAt();
            info.eventsSinceLastSnapshot = snapshot.getEventsSinceLastSnapshot();
            info.reason = snapshot.getReason().name();
            return info;
        }

        public String getSnapshotId() {
            return snapshotId;
        }

        public void setSnapshotId(String snapshotId) {
            this.snapshotId = snapshotId;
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

        public int getEventsSinceLastSnapshot() {
            return eventsSinceLastSnapshot;
        }

        public void setEventsSinceLastSnapshot(int eventsSinceLastSnapshot) {
            this.eventsSinceLastSnapshot = eventsSinceLastSnapshot;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
