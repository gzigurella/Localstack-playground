package com.hr.analytics.employee.application.query;

/**
 * Interface for executing queries in the CQRS pattern.
 * 
 * <p>The QueryBus is responsible for routing queries to their appropriate
 * handlers. Unlike commands (which change state), queries only read state
 * and return results.</p>
 * 
 * <p>The query bus provides:</p>
 * <ul>
 *   <li>Decoupling of query senders from handlers</li>
 *   <li>Thread-safe query execution</li>
 *   <li>Type-safe result handling</li>
 * </ul>
 * 
 * <p>Usage example:</p>
 * <pre>{@code
 * @Inject
 * QueryBus queryBus;
 * 
 * // Execute a query
 * Optional<Employee> employee = queryBus.execute(new GetEmployeeQuery(employeeId));
 * }</pre>
 * 
 * @see QueryHandler
 * @see Query
 */
public interface QueryBus {
    
    /**
     * Executes a query and returns the result.
     * 
     * <p>The query bus will locate the appropriate handler based on the
     * query type and invoke it. The result type is determined by the
     * query's generic type parameter.</p>
     * 
     * @param <Q> the type of query
     * @param <R> the type of result
     * @param query the query to execute
     * @return the query result
     * @throws NullPointerException if query is null
     * @throws QueryHandlerNotFoundException if no handler is registered for the query type
     * @throws QueryExecutionException if the handler throws an exception
     */
    <Q extends Query<R>, R> R execute(Q query);
    
    /**
     * Registers a handler for a specific query type.
     * 
     * <p>Only one handler can be registered per query type. If a handler
     * is already registered for the query type, it will be replaced.</p>
     * 
     * @param <Q> the type of query
     * @param <R> the type of result
     * @param queryType the class of the query
     * @param handler the handler to register
     * @throws NullPointerException if queryType or handler is null
     */
    <Q extends Query<R>, R> void registerHandler(Class<Q> queryType, QueryHandler<Q, R> handler);
    
    /**
     * Checks if a handler is registered for the given query type.
     * 
     * @param queryType the query type to check
     * @return true if a handler is registered
     */
    boolean hasHandlerFor(Class<? extends Query<?>> queryType);
    
    /**
     * Base interface for all queries.
     * 
     * <p>Queries are read-only operations that return data without modifying
     * state. Each query defines its return type through the generic parameter.</p>
     * 
     * @param <R> the type of result returned by this query
     */
    interface Query<R> {
        
        /**
         * Returns the timestamp when this query was created.
         * 
         * @return the query creation timestamp
         */
        default java.time.Instant createdAt() {
            return java.time.Instant.now();
        }
        
        /**
         * Returns a correlation ID for tracing this query.
         * 
         * @return the correlation ID
         */
        default String correlationId() {
            return java.util.UUID.randomUUID().toString();
        }
    }
    
    /**
     * Exception thrown when no handler is found for a query type.
     */
    final class QueryHandlerNotFoundException extends RuntimeException {
        
        private static final long serialVersionUID = 1L;
        
        public QueryHandlerNotFoundException(Class<? extends Query<?>> queryType) {
            super("No handler registered for query type: " + queryType.getName());
        }
    }
    
    /**
     * Exception thrown when query execution fails.
     */
    final class QueryExecutionException extends RuntimeException {
        
        private static final long serialVersionUID = 1L;
        
        public QueryExecutionException(String message, Throwable cause) {
            super(message, cause);
        }
        
        public QueryExecutionException(String message) {
            super(message);
        }
    }
}
