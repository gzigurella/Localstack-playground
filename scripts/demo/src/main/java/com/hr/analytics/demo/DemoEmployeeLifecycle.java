package com.hr.analytics.demo;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Demo showcasing the complete employee lifecycle from creation to termination.
 * 
 * <p>This demo demonstrates:</p>
 * <ul>
 *   <li>Employee creation with initial position and salary</li>
 *   <li>Salary changes over time</li>
 *   <li>Promotions through career levels</li>
 *   <li>Position changes and department transfers</li>
 *   <li>Employee termination</li>
 *   <li>Domain event generation for each action</li>
 * </ul>
 */
public class DemoEmployeeLifecycle {

    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_GREEN = "\u001B[32m";
    private static final String ANSI_YELLOW = "\u001B[33m";
    private static final String ANSI_BLUE = "\u001B[34m";
    private static final String ANSI_PURPLE = "\u001B[35m";
    private static final String ANSI_CYAN = "\u001B[36m";

    private final PrintStream out;
    private final List<DomainEvent> allEvents;

    public DemoEmployeeLifecycle() {
        this(System.out);
    }

    public DemoEmployeeLifecycle(PrintStream out) {
        this.out = out;
        this.allEvents = new ArrayList<>();
    }

    /**
     * Runs the complete employee lifecycle demo.
     */
    public void run() {
        printHeader("EMPLOYEE LIFECYCLE DEMO");
        
        // Step 1: Create employee
        Employee employee = createEmployee();
        
        // Step 2: Change salary (after 7 months simulated)
        changeSalary(employee);
        
        // Step 3: Promote employee
        promoteEmployee(employee);
        
        // Step 4: Change position (department transfer)
        changePosition(employee);
        
        // Step 5: Terminate employee
        terminateEmployee(employee);
        
        // Summary: Show all generated events
        showAllEvents();
        
        printFooter();
    }

    /**
     * Creates a new employee with initial position and salary.
     */
    private Employee createEmployee() {
        printStep(1, "Creating Employee");
        
        DepartmentId engineeringDept = DepartmentId.generate();
        Position position = Position.of("Software Engineer", Level.JUNIOR, engineeringDept);
        Money initialSalary = Money.ofUSD(new BigDecimal("75000.00"));
        
        Employee employee = Employee.create(
            "John",
            "Doe",
            "john.doe@company.com",
            position,
            initialSalary
        );
        
        collectEvents(employee);
        
        out.println(ANSI_CYAN + "  Created Employee:" + ANSI_RESET);
        out.println("    ID: " + employee.getId().asString());
        out.println("    Name: " + employee.getFullName());
        out.println("    Email: " + employee.getEmail());
        out.println("    Position: " + employee.getTitle());
        out.println("    Level: " + employee.getLevel().getDisplayName());
        out.println("    Department: " + employee.getDepartmentId().asString());
        out.println("    Salary: " + employee.getSalary());
        out.println("    Version: " + employee.getVersion());
        out.println();
        
        return employee;
    }

    /**
     * Changes the employee's salary (simulating 7+ months since hire).
     */
    private void changeSalary(Employee employee) {
        printStep(2, "Changing Salary");
        
        // In a real scenario, we'd wait 7 months. For demo, we show the concept.
        out.println(ANSI_YELLOW + "  Note: In production, 6 months must pass between salary changes" + ANSI_RESET);
        out.println("  Simulating salary increase after performance review...");
        
        Money newSalary = Money.ofUSD(new BigDecimal("85000.00"));
        
        // For demo purposes, we'll show what would happen
        out.println(ANSI_CYAN + "  Salary Change Details:" + ANSI_RESET);
        out.println("    Previous: " + employee.getSalary());
        out.println("    New: " + newSalary);
        out.println("    Increase: " + newSalary.percentageIncreaseFrom(employee.getSalary()).multiply(new BigDecimal("100")).setScale(2, java.math.RoundingMode.HALF_UP) + "%");
        out.println();
        
        // Note: In actual execution, this would require the time constraint to be met
        // employee.changeSalary(newSalary);
        // collectEvents(employee);
    }

    /**
     * Promotes the employee to the next level.
     */
    private void promoteEmployee(Employee employee) {
        printStep(3, "Promoting Employee");
        
        out.println("  Current Level: " + employee.getLevel().getDisplayName());
        out.println("  Promoting to: " + Level.MID.getDisplayName());
        
        employee.promote(Level.MID, "Software Engineer II");
        collectEvents(employee);
        
        out.println(ANSI_GREEN + "  Promotion successful!" + ANSI_RESET);
        out.println("    New Title: " + employee.getTitle());
        out.println("    New Level: " + employee.getLevel().getDisplayName());
        out.println("    Version: " + employee.getVersion());
        out.println();
    }

    /**
     * Changes the employee's position (department transfer).
     */
    private void changePosition(Employee employee) {
        printStep(4, "Changing Position (Department Transfer)");
        
        DepartmentId platformDept = DepartmentId.generate();
        out.println("  Transferring from department: " + employee.getDepartmentId().asString());
        out.println("  To new department: " + platformDept.asString());
        
        employee.transferToDepartment(platformDept, "Organizational restructuring");
        collectEvents(employee);
        
        out.println(ANSI_GREEN + "  Transfer successful!" + ANSI_RESET);
        out.println("    New Department: " + employee.getDepartmentId().asString());
        out.println("    Title (unchanged): " + employee.getTitle());
        out.println("    Version: " + employee.getVersion());
        out.println();
    }

    /**
     * Terminates the employee.
     */
    private void terminateEmployee(Employee employee) {
        printStep(5, "Terminating Employee");
        
        out.println(ANSI_YELLOW + "  Warning: This is a terminal operation!" + ANSI_RESET);
        
        String reason = "Voluntary resignation - Career opportunity elsewhere";
        employee.terminateNow(reason, true);
        collectEvents(employee);
        
        out.println(ANSI_PURPLE + "  Employee terminated:" + ANSI_RESET);
        out.println("    Reason: " + reason);
        out.println("    Eligible for Rehire: Yes");
        out.println("    Termination Date: " + employee.getTerminationDate());
        out.println("    Final Version: " + employee.getVersion());
        out.println();
    }

    /**
     * Shows all domain events generated during the lifecycle.
     */
    private void showAllEvents() {
        printStep(6, "All Generated Domain Events");
        
        out.println("  Total events generated: " + allEvents.size());
        out.println();
        
        for (int i = 0; i < allEvents.size(); i++) {
            DomainEvent event = allEvents.get(i);
            out.println(ANSI_BLUE + "  Event #" + (i + 1) + ": " + event.eventType() + ANSI_RESET);
            out.println("    Event ID: " + event.eventId());
            out.println("    Aggregate: " + event.aggregateType() + " (" + event.aggregateId() + ")");
            out.println("    Version: " + event.version());
            out.println("    Occurred At: " + event.occurredAt());
            
            Map<String, Object> data = event.eventData();
            out.println("    Data:");
            data.forEach((key, value) -> 
                out.println("      " + key + ": " + value));
            out.println();
        }
    }

    /**
     * Collects pending events from an employee aggregate.
     */
    private void collectEvents(Employee employee) {
        List<DomainEvent> events = employee.pullPendingEvents();
        allEvents.addAll(events);
    }

    // ==================== Helper Methods ====================

    private void printHeader(String title) {
        out.println();
        out.println(ANSI_GREEN + "╔════════════════════════════════════════════════════════════════╗" + ANSI_RESET);
        out.println(ANSI_GREEN + "║" + ANSI_RESET + "  " + ANSI_CYAN + title + ANSI_RESET + " ".repeat(Math.max(0, 58 - title.length())) + ANSI_GREEN + "║" + ANSI_RESET);
        out.println(ANSI_GREEN + "╚════════════════════════════════════════════════════════════════╝" + ANSI_RESET);
        out.println();
    }

    private void printStep(int step, String title) {
        out.println(ANSI_YELLOW + "┌─ Step " + step + ": " + title + ANSI_RESET);
        out.println(ANSI_YELLOW + "│" + ANSI_RESET);
    }

    private void printFooter() {
        out.println(ANSI_GREEN + "╔════════════════════════════════════════════════════════════════╗" + ANSI_RESET);
        out.println(ANSI_GREEN + "║" + ANSI_RESET + "  " + ANSI_CYAN + "Demo completed successfully!" + " ".repeat(31) + ANSI_GREEN + "║" + ANSI_RESET);
        out.println(ANSI_GREEN + "╚════════════════════════════════════════════════════════════════╝" + ANSI_RESET);
        out.println();
    }

    /**
     * Gets all events collected during the demo.
     */
    public List<DomainEvent> getAllEvents() {
        return List.copyOf(allEvents);
    }
}
