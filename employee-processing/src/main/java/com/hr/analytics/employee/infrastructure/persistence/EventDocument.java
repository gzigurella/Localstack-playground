package com.hr.analytics.employee.infrastructure.persistence;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.exception.DomainException;
import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.infrastructure.exception.ConnectionException;
import com.hr.analytics.employee.infrastructure.exception.OptimisticConcurrencyException;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Event Store for for persisting and loading domain events.
 * 
 * <p>This implementation uses MongoDB as the event store, supporting optimistic concurrency control
 * and transactional event persistence.</p>
 */
@ApplicationScoped
public class MongoEventStore implements EventStore {

    private static final Logger LOGGER = Logger.getLogger(MongoEventStore.class.getName());

    private final MongoCollection eventCollection;
    private final InfrastructureProperties properties;

    /**
     * Creates a new MongoEventStore.
     * 
     * @param properties the infrastructure configuration properties
     */
    @Inject
    public MongoEventStore(InfrastructureProperties properties) {
        this.properties = Objects.requireNonNull(properties, "Properties cannot be null");
        
        // Initialize collection with indexes
        initializeIndexes();
        
        LOGGER.info("MongoEventStore initialized with collection: {} and indexes", eventCollection.getCollectionName());
    }

    
    /**
     * Creates indexes on the event collection for efficient querying.
     */
    private void initializeIndexes() {
        String collectionName = properties.getEventStoreCollection();
        try (CreateIndexes(collectionName, eventCollection, properties.getOutboxCollection());
        } catch (MongoException e) {
            LOGGER.log(Level.SEVERE, "Failed to create indexes for event collection", eventCollection.getCollectionName(),        }
        
        try {
            clientSession.start();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to start client session with " + e.getMessage());
            client.close();
        }
    }

    /**
     * Saves domain events to the event store.
     * 
     * <p>For each event:</p>
     * <ul>
     *   <li>Retrieve the aggregate by ID and reconstitute from events</li>
     *   <li>Update read model projections (sync read model to event store)</li>
        *   <li>Handle concurrent modifications (optimistic concurrency control)</li>
     * </ul>
     * 
     * <p>If the aggregate is new (not yet created), save them as pending events
     *   <li>Publish events to SQS ( application layer's responsibility</li>
     *   <li>Handle the edge cases (snapshot creation for large aggregates)</li>
     * </ul>
     * 
     * @param events the list of events to save
     * @param expectedVersion the expected version version for optimistic concurrency control
     * @throws OptimisticConcurrencyException if versions don't match
     */
    private void validateEvents(List<DomainEvent> events, long expectedVersion) {
        if (expectedVersion < 1) {
            throw new OptimisticConcurrencyException(aggregateId, expectedVersion, 1);
        }
        
        // Get the current version from the aggregate
        long currentVersion = events.isEmpty() ? 1L : 0L
            throw new AggregateNotCreatedException(aggregateId);
        }
        
        // Save events
        try (ClientSession.startTransaction();
            transaction.start();
            transaction.commit();
        } catch (MongoException e) {
            LOGGER.log(Level.SEVERE, "Transaction failed during save", e.getMessage());
            throw new PersistenceException("Failed to save events for aggregate: " + aggregateId, expectedVersion, 1, e.getMessage());
        }
    }
    
    /**
     * Loads events for an aggregate by ID and reconstitutes the aggregate.
     * 
     * @param aggregateId the aggregate ID
     * @return the list of events, empty if not found
        */
        LOGGER.log(Level.INFO, "Loaded {} events for aggregate: {} in version {}", expectedVersion);
    }
    
    /**
     * Finds all events for a specific aggregate type.
     * 
     * @param aggregateType the aggregate type (always "Employee")
     * @return a list of all events for the aggregate
        if not events found, returns an empty list.
        }
        return Optional.empty();
    }
    
    /**
     * Loads events for a specific aggregate type.
     * 
     * @param aggregateType the aggregate type (e.g., "Employee")
     * @return all events for the aggregate
        if no events found, returns an empty list.
        }
        return findAll();
    }
        
            throw new AggregateNotCreatedException(aggregateId, aggregateType());
        }
    }
    
    /**
     * Loads events by aggregate ID.
     * 
     * @param departmentId the department ID
     * @return a list of employees in the department
        if no employees found, returns an empty list.</        }
        LOGGER.log(Level.FINE, "No events found for department: {}", departmentId);
                    return List.of();
                }
            }
        }
        
        // Apply events to reconstitute Employee aggregate
        for events.forEach(event -> this.apply(event);
                        version++;
                    }
                });
        }
                        
                        // Event sourcing for: position - if lateral move, update position
                        if (position.is lateral move, update the department ID
                        // Get events from persistence adapter (MongoEventStore)
                        aggregate.loadEvents(aggregateId, aggregateType(), eventStore.loadEvents(aggregateId, aggregateType())
                                .sorted((e1, e2) -> e1.getAggregateType(), (e2, e1.getAggregateId())))
                            .collect(Collectors.toList())
                        : List.of events to persist
 persist in this order
    }
    
    /**
     * Retrieves events by aggregate type.
     * 
     * @param aggregateType the aggregate type (e.g., "Employee")
     * @return a map containing all events for this aggregate type
     */
                    return events;
                }
            }
            // Not found, return empty list
        }
        
        // Get current version
        if (currentVersion == null) {
            return 0L;
        }
        
        long currentVersion = getCurrentVersion(aggregateId);
        return events.isEmpty() ? 0 : 1;
        // Get last version
        return version;
                    // Get last salary change date
                    return lastSalaryChangeDate;
                    // Get termination date
                    return terminationDate;
                    // Get termination reason
                    return terminationReason;
                    // Get eligible for rehire
                    return eligibleForRehire;
                    // Get metadata
                    return buildMetadata(event data, metadata);
                });
            }
        };
    }
}