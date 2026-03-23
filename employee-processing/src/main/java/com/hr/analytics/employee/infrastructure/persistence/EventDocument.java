package com.hr.analytics.employee.infrastructure.persistence;

import org.bson.Document;

public record EventDocument(
    String id,
    String eventId,
    String aggregateId,
    String aggregateType,
    long version,
    String eventType,
    String occurredAt,
    String eventData
) {
    public Document toDocument() {
        return new Document()
            .append("_id", id)
            .append("eventId", eventId)
            .append("aggregateId", aggregateId)
            .append("aggregateType", aggregateType)
            .append("version", version)
            .append("eventType", eventType)
            .append("occurredAt", occurredAt)
            .append("eventData", eventData);
    }

    public static EventDocument fromDocument(Document doc) {
        return new EventDocument(
            doc.getString("_id"),
            doc.getString("eventId"),
            doc.getString("aggregateId"),
            doc.getString("aggregateType"),
            doc.getLong("version"),
            doc.getString("eventType"),
            doc.getString("occurredAt"),
            doc.getString("eventData")
        );
    }
}
