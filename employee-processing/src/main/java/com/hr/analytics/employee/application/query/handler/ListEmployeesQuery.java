package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.domain.model.DepartmentId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Query to retrieve all employees or employees filtered by department.
 * 
 * <p>This query supports optional filtering by department ID.</p>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * QueryBus queryBus;
 * 
 * // Get all employees
 * List<Employee> all = queryBus.execute(ListEmployeesQuery.all());
 * 
 * // Get employees by department
 * List<Employee> deptEmployees = queryBus.execute(ListEmployeesQuery.byDepartment(departmentId));
 * }</pre>
 * 
 * @see QueryBus
 */
public final class ListEmployeesQuery implements QueryBus.Query<List<com.hr.analytics.employee.domain.model.Employee>> {

    private static final long serialVersionUID = 1L;

    private final DepartmentId departmentId;
    private final Instant createdAt;
    private final String correlationId;

    /**
     * Private constructor - use factory methods.
     */
    private ListEmployeesQuery(DepartmentId departmentId) {
        this.departmentId = departmentId;
        this.createdAt = Instant.now();
        this.correlationId = java.util.UUID.randomUUID().toString();
    }

    /**
     * Creates a query to retrieve all employees.
     * 
     * @return a new query for all employees
     */
    public static ListEmployeesQuery all() {
        return new ListEmployeesQuery(null);
    }

    /**
     * Creates a query to retrieve employees in a specific department.
     * 
     * @param departmentId the department ID to filter by
     * @return a new query for department employees
     */
    public static ListEmployeesQuery byDepartment(DepartmentId departmentId) {
        return new ListEmployeesQuery(Objects.requireNonNull(departmentId, "Department ID cannot be null"));
    }

    /**
     * Returns the department ID filter, if specified.
     * 
     * @return an Optional containing the department ID, or empty if not filtered
     */
    public Optional<DepartmentId> getDepartmentId() {
        return Optional.ofNullable(departmentId);
    }

    /**
     * Checks if this query is filtered by department.
     * 
     * @return true if filtering by department
     */
    public boolean hasDepartmentFilter() {
        return departmentId != null;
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
        ListEmployeesQuery that = (ListEmployeesQuery) o;
        return Objects.equals(departmentId, that.departmentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(departmentId);
    }

    @Override
    public String toString() {
        return "ListEmployeesQuery{departmentId=" + 
            (departmentId != null ? departmentId.asString() : "all") + '}';
    }
}
