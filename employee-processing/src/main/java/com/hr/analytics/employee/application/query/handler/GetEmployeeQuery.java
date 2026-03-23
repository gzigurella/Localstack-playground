package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.domain.model.EmployeeId;

import java.time.Instant;
import java.util.Objects;

/**
 * Query to retrieve a single employee by their unique identifier.
 * 
 * <p>This is a read-only query that returns the employee aggregate or
 * an empty optional if not found.</p>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * QueryBus queryBus;
 * 
 * GetEmployeeQuery query = new GetEmployeeQuery(employeeId);
 * Optional<Employee> employee = queryBus.execute(query);
 * }</pre>
 * 
 * @see QueryBus
 */
public final class GetEmployeeQuery implements QueryBus.Query<java.util.Optional<com.hr.analytics.employee.domain.model.Employee>> {

    private static final long serialVersionUID = 1L;

    private final EmployeeId employeeId;
    private final Instant createdAt;
    private final String correlationId;

    /**
     * Creates a new GetEmployeeQuery.
     * 
     * @param employeeId the employee ID to look up
     * @throws NullPointerException if employeeId is null
     */
    public GetEmployeeQuery(EmployeeId employeeId) {
        this.employeeId = Objects.requireNonNull(employeeId, "Employee ID cannot be null");
        this.createdAt = Instant.now();
        this.correlationId = java.util.UUID.randomUUID().toString();
    }

    /**
     * Creates a new GetEmployeeQuery for the given employee ID.
     * 
     * @param employeeId the employee ID to look up
     * @return a new query instance
     */
    public static GetEmployeeQuery of(EmployeeId employeeId) {
        return new GetEmployeeQuery(employeeId);
    }

    /**
     * Creates a new GetEmployeeQuery for the given employee ID string.
     * 
     * @param employeeId the employee ID string to look up
     * @return a new query instance
     */
    public static GetEmployeeQuery of(String employeeId) {
        return new GetEmployeeQuery(EmployeeId.of(employeeId));
    }

    /**
     * Returns the employee ID to look up.
     * 
     * @return the employee ID
     */
    public EmployeeId getEmployeeId() {
        return employeeId;
    }

    @Override
    public Instant createdAt() {
        return createdAt;
    }

    @Override
    public String correlationId() {
        return correlationId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GetEmployeeQuery that = (GetEmployeeQuery) o;
        return Objects.equals(employeeId, that.employeeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId);
    }

    @Override
    public String toString() {
        return "GetEmployeeQuery{employeeId=" + employeeId.asString() + '}';
    }
}
