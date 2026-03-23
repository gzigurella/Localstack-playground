package com.hr.analytics.employee.infrastructure.query;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.application.query.QueryHandler;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory implementation of the QueryBus using CDI.
 * 
 * <p>This implementation uses a {@link ConcurrentHashMap} for thread-safe
 * handler registration and query execution. Handlers are auto-discovered via
 * CDI injection and registered at startup.</p>
 * 
 * <p>Features:</p>
 * <ul>
 *   <li>Thread-safe handler registration using ConcurrentHashMap</li>
 *   <li>Automatic handler discovery via CDI</li>
 *   <li>Support for runtime handler registration</li>
 *   <li>Comprehensive logging</li>
 * </ul>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * QueryBus queryBus;
 * 
 * // Execute a query
 * Optional<Employee> employee = queryBus.execute(new GetEmployeeQuery(employeeId));
 * }</pre>
 * 
 * @see QueryBus
 * @see QueryHandler
 */
@ApplicationScoped
public class InMemoryQueryBus implements QueryBus {

    private static final Logger LOGGER = Logger.getLogger(InMemoryQueryBus.class.getName());

    private final Map<Class<?>, QueryHandler<?, ?>> handlers = new ConcurrentHashMap<>();
    
    private final Instance<QueryHandler<?, ?>> handlerInstances;

    /**
     * Creates a new InMemoryQueryBus.
     * 
     * @param handlerInstances CDI instance for auto-discovering handlers
     */
    @Inject
    public InMemoryQueryBus(Instance<QueryHandler<?, ?>> handlerInstances) {
        this.handlerInstances = handlerInstances;
    }

    /**
     * Auto-registers query handlers discovered via CDI.
     */
    @PostConstruct
    public void initialize() {
        LOGGER.log(Level.INFO, "Initializing InMemoryQueryBus with {0} handlers", 
            handlerInstances.stream().count());
        
        for (QueryHandler<?, ?> handler : handlerInstances) {
            registerHandlerFromInstance(handler);
        }
        
        LOGGER.log(Level.INFO, "InMemoryQueryBus initialized with {0} handlers", handlers.size());
    }

    /**
     * Extracts query type from handler and registers it.
     * 
     * @param handler the handler to register
     */
    @SuppressWarnings("unchecked")
    private void registerHandlerFromInstance(QueryHandler<?, ?> handler) {
        try {
            // Get the generic interface type
            Type[] genericInterfaces = handler.getClass().getGenericInterfaces();
            
            for (Type genericInterface : genericInterfaces) {
                if (genericInterface instanceof ParameterizedType paramType) {
                    if (paramType.getRawType() == QueryHandler.class) {
                        Type[] typeArgs = paramType.getActualTypeArguments();
                        if (typeArgs.length > 0 && typeArgs[0] instanceof Class<?> queryType) {
                            if (Query.class.isAssignableFrom(queryType)) {
                                handlers.put((Class<? extends Query<?>>) queryType, handler);
                                LOGGER.log(Level.FINE, "Auto-registered handler for query: {0}", 
                                    queryType.getSimpleName());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to auto-register handler: " + handler.getClass().getName(), e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <Q extends Query<R>, R> R execute(Q query) {
        Objects.requireNonNull(query, "Query cannot be null");
        
        Class<?> queryType = query.getClass();
        LOGGER.log(Level.FINE, "Executing query: {0}", queryType.getSimpleName());
        
        QueryHandler<Q, R> handler = (QueryHandler<Q, R>) handlers.get(queryType);
        
        if (handler == null) {
            LOGGER.log(Level.WARNING, "No handler found for query type: {0}", queryType.getName());
            throw new QueryHandlerNotFoundException((Class<? extends Query<?>>) queryType);
        }
        
        try {
            R result = handler.handle(query);
            LOGGER.log(Level.FINE, "Successfully executed query: {0}", queryType.getSimpleName());
            return result;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error executing query: " + queryType.getSimpleName(), e);
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new QueryExecutionException("Query execution failed: " + queryType.getSimpleName(), e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <Q extends Query<R>, R> void registerHandler(Class<Q> queryType, QueryHandler<Q, R> handler) {
        Objects.requireNonNull(queryType, "Query type cannot be null");
        Objects.requireNonNull(handler, "Handler cannot be null");
        
        handlers.put(queryType, handler);
        LOGGER.log(Level.INFO, "Registered handler for query: {0}", queryType.getSimpleName());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasHandlerFor(Class<? extends Query<?>> queryType) {
        return handlers.containsKey(queryType);
    }

    /**
     * Returns the number of registered handlers.
     * 
     * @return the handler count
     */
    public int getHandlerCount() {
        return handlers.size();
    }

    /**
     * Clears all registered handlers.
     * 
     * <p>This is primarily useful for testing.</p>
     */
    public void clearHandlers() {
        handlers.clear();
        LOGGER.log(Level.INFO, "Cleared all query handlers");
    }
}
