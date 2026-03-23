package com.hr.analytics.employee.application.query;

/**
 * Interface for query handlers in the CQRS pattern.
 * 
 * <p>Query handlers are responsible for executing read-only operations and
 * returning results. They should never modify state - that's the responsibility
 * of command handlers.</p>
 * 
 * <p>Query handlers typically:</p>
 * <ul>
 *   <li>Read from read models or projections</li>
 *   <li>May also delegate to repositories for simple queries</li>
 *   <li>Transform results to DTOs if needed</li>
 *   <li>Handle pagination and filtering</li>
 * </ul>
 * 
 * <p>Implementation example:</p>
 * <pre>{@code
 * @ApplicationScoped
 * public class GetEmployeeHandler implements QueryHandler<GetEmployeeQuery, Optional<Employee>> {
 *     
 *     @Inject
 *     EmployeeRepository repository;
 *     
 *     @Override
 *     public Optional<Employee> handle(GetEmployeeQuery query) {
 *         return repository.findById(query.getEmployeeId());
 *     }
 * }
 * }</pre>
 * 
 * @param <Q> the type of query this handler processes
 * @param <R> the type of result this handler returns
 * @see QueryBus
 * @see QueryBus.Query
 */
@FunctionalInterface
public interface QueryHandler<Q extends QueryBus.Query<R>, R> {
    
    /**
     * Handles the given query and returns the result.
     * 
     * <p>This method should:</p>
     * <ul>
     *   <li>Execute the query efficiently</li>
     *   <li>Return the result in the expected format</li>
     *   <li>Not modify any state</li>
     * </ul>
     * 
     * <p>Implementations should be thread-safe and can be called concurrently.</p>
     * 
     * @param query the query to handle
     * @return the query result
     * @throws NullPointerException if query is null
     */
    R handle(Q query);
}
