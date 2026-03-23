package com.hr.analytics.employee.infrastructure.rest.dto;

import com.hr.analytics.employee.domain.model.Level;
import java.time.Instant;
import java.math.BigDecimal;

public class EmployeeResponse {

    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String fullName;
    private String positionTitle;
    private Level level;
    private String departmentId;
    private BigDecimal salaryAmount;
    private String salaryCurrency;
    private Instant hireDate;
    private Instant lastSalaryChangeDate;
    private boolean terminated;
    private Instant terminationDate;
    private long version;

    public static EmployeeResponse from(com.hr.analytics.employee.domain.model.Employee employee) {
        EmployeeResponse response = new EmployeeResponse();
        response.id = employee.getId().asString();
        response.firstName = employee.getFirstName();
        response.lastName = employee.getLastName();
        response.email = employee.getEmail();
        response.fullName = employee.getFullName();
        response.positionTitle = employee.getTitle();
        response.level = employee.getLevel();
        response.departmentId = employee.getDepartmentId().asString();
        response.salaryAmount = employee.getSalary().getAmount();
        response.salaryCurrency = employee.getSalary().getCurrencyCode();
        response.hireDate = employee.getHireDate();
        response.lastSalaryChangeDate = employee.getLastSalaryChangeDate();
        response.terminated = employee.isTerminated();
        response.terminationDate = employee.getTerminationDate();
        response.version = employee.getVersion();
        return response;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public BigDecimal getSalaryAmount() {
        return salaryAmount;
    }

    public void setSalaryAmount(BigDecimal salaryAmount) {
        this.salaryAmount = salaryAmount;
    }

    public String getSalaryCurrency() {
        return salaryCurrency;
    }

    public void setSalaryCurrency(String salaryCurrency) {
        this.salaryCurrency = salaryCurrency;
    }

    public Instant getHireDate() {
        return hireDate;
    }

    public void setHireDate(Instant hireDate) {
        this.hireDate = hireDate;
    }

    public Instant getLastSalaryChangeDate() {
        return lastSalaryChangeDate;
    }

    public void setLastSalaryChangeDate(Instant lastSalaryChangeDate) {
        this.lastSalaryChangeDate = lastSalaryChangeDate;
    }

    public boolean isTerminated() {
        return terminated;
    }

    public void setTerminated(boolean terminated) {
        this.terminated = terminated;
    }

    public Instant getTerminationDate() {
        return terminationDate;
    }

    public void setTerminationDate(Instant terminationDate) {
        this.terminationDate = terminationDate;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
