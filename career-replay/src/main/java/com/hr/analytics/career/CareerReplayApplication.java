package com.hr.analytics.career;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

import java.util.HashSet;
import java.util.Set;

/**
 * Main application class for the Career Replay module.
 * 
 * <p>This JAX-RS application provides event replay functionality and
 * timeline queries for employee career history.</p>
 * 
 * <h2>Features:</h2>
 * <ul>
 *   <li>Load events from MongoDB (shared with employee-processing)</li>
 *   <li>Replay events to reconstruct employee state at any point in time</li>
 *   <li>Create snapshots every 50 events for performance</li>
 *   <li>Store snapshots in PostgreSQL and backup to S3</li>
 *   <li>Expose REST endpoints for timeline and state queries</li>
 * </ul>
 * 
 * <h2>Endpoints:</h2>
 * <ul>
 *   <li>GET /api/timeline/employee/{id} - Full timeline</li>
 *   <li>GET /api/timeline/employee/{id}/state?asOf=2024-06-01 - State at date</li>
 *   <li>POST /api/timeline/replay - Trigger full replay</li>
 *   <li>POST /api/timeline/snapshot - Create new snapshot</li>
 * </ul>
 */
@ApplicationPath("/api")
public class CareerReplayApplication extends Application {

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();
        classes.add(com.hr.analytics.career.infrastructure.rest.TimelineResource.class);
        return classes;
    }
}
