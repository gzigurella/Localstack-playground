package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.persistence.EventStore;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MongoEmployeeRepository implements EmployeeRepository {

    private final EventStore eventStore;
    private final DomainEventSerializer eventSerializer;

    @Inject
    public MongoEmployeeRepository(EventStore eventStore, DomainEventSerializer eventSerializer) {
        this.eventStore = eventStore;
        this.eventSerializer = eventSerializer;
    }

    @Override
    public Optional<Employee> findById(EmployeeId employeeId) {
        try {
            List<com.hr.analytics.employee.domain.event.DomainEvent> events = 
                eventStore.loadEvents(employeeId.asString(), "Employee");
            
            if (events.isEmpty()) {
                return Optional.empty();
            }
            
            Employee employee = reconstituteFromEvents(events);
            return Optional.of(employee);
        } catch (Exception e) {
            throw new com.hr.analytics.employee.infrastructure.exception.PersistenceException(
                "Failed to find employee by id: " + employeeId.asString(), e);
        }
    }

    @Override
    public List<Employee> findByDepartment(DepartmentId departmentId) {
        return Collections.emptyList();
    }

    @Override
    public void save(Employee employee) {
        try {
            List<com.hr.analytics.employee.domain.event.DomainEvent> events = employee.pullPendingEvents();
            if (!events.isEmpty()) {
                long currentVersion = eventStore.getCurrentVersion(employee.getId().asString(), "Employee");
                eventStore.saveEvents(employee.getId().asString(), "Employee", events, currentVersion);
            }
        } catch (Exception e) {
            throw new com.hr.analytics.employee.infrastructure.exception.PersistenceException(
                "Failed to save employee: " + employee.getId().asString(), e);
        }
    }

    @Override
    public void delete(EmployeeId employeeId) {
        throw new UnsupportedOperationException("Delete not supported in event sourcing");
    }

    @Override
    public List<Employee> findAll() {
        return Collections.emptyList();
    }

    @Override
    public long count() {
        return 0;
    }

    @Override
    public long countByDepartment(DepartmentId departmentId) {
        return 0;
    }

    private Employee reconstituteFromEvents(List<com.hr.analytics.employee.domain.event.DomainEvent> events) {
        String employeeId = events.get(0).aggregateId();
        String firstName = "";
        String lastName = "";
        String email = "";
        String positionTitle = "";
        String level = "";
        String departmentId = "";
        String salaryAmount = "";
        String salaryCurrency = "";
        boolean terminated = false;
        Instant terminationDate = null;
        
        for (com.hr.analytics.employee.domain.event.DomainEvent event : events) {
            var data = event.eventData();
            
            if (event instanceof com.hr.analytics.employee.domain.event.EmployeeCreated created) {
                firstName = created.firstName();
                lastName = created.lastName();
                email = created.email();
                positionTitle = created.positionTitle();
                level = created.level();
                departmentId = created.departmentId();
                salaryAmount = created.salaryAmount();
                salaryCurrency = created.salaryCurrency();
            } else if (event instanceof com.hr.analytics.employee.domain.event.EmployeeTerminated terminatedEvent) {
                terminated = true;
                terminationDate = terminatedEvent.terminationDate();
            }
        }
        
        EmployeeId id = EmployeeId.of(employeeId);
        Level employeeLevel = Level.valueOf(level);
        DepartmentId deptId = DepartmentId.of(departmentId);
        Position position = Position.of(positionTitle, employeeLevel, deptId);
        Money salary = Money.of(java.math.BigDecimal.valueOf(Double.parseDouble(salaryAmount)), salaryCurrency);
        Instant hireDate = events.get(0).occurredAt();
        
        return Employee.reconstitute(id, firstName, lastName, email, position, salary, hireDate, 
            hireDate, terminated, terminationDate, events.size());
    }
}
