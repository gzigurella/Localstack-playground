package com.hr.analytics.employee.infrastructure.persistence;

import com.hr.analytics.employee.domain.event.DomainEvent;

import java.util.List;

public interface EventStore {
    
    void saveEvents(String aggregateId, String aggregateType, List<DomainEvent> events, long expectedVersion);
    
    List<DomainEvent> loadEvents(String aggregateId, String aggregateType);
    
    long getCurrentVersion(String aggregateId, String aggregateType);
}
