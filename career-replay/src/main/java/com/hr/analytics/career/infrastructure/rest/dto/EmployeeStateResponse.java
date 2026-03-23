package com.hr.analytics.career.infrastructure.rest.dto;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.query.GetStateAtQuery;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * REST response DTO for employee state at a point in time.
 */
public class EmployeeStateResponse {

    // Employee Information
    private String employeeId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    
    // Position Information
    private String positionTitle;
    private String level;
    private String departmentId;
    
    // Compensation
    private BigDecimal salaryAmount;
    private String salaryCurrency;
    private String formattedSalary;
    
    // Status
    private boolean active;
    private boolean terminated;
    private Instant terminationDate;
    
    // Timeline Metadata
    private Instant hireDate;
    private Instant lastSalaryChangeDate;
    private long version;
    private Instant asOf;
    
    // Query Metadata
    private QueryMetadata queryMetadata;
    
    public static EmployeeStateResponse from(
            EmployeeState state,
            CareerTimeline timeline,
            GetStateAtQuery query) {
        
        EmployeeStateResponse response = new EmployeeStateResponse();
        
        // Employee Information
        response.employeeId = state.getEmployeeId();
        response.firstName = state.getFirstName();
        response.lastName = state.getLastName();
        response.fullName = state.getFullName();
        response.email = state.getEmail();
        
        // Position Information
        response.positionTitle = state.getPositionTitle();
        response.level = state.getLevel();
        response.departmentId = state.getDepartmentId();
        
        // Compensation
        response.salaryAmount = state.getSalaryAmount();
        response.salaryCurrency = state.getSalaryCurrency();
        response.formattedSalary = state.getFormattedSalary();
        
        // Status
        response.active = state.isActive();
        response.terminated = state.isTerminated();
        response.terminationDate = state.getTerminationDate();
        
        // Timeline Metadata
        response.hireDate = state.getHireDate();
        response.lastSalaryChangeDate = state.getLastSalaryChangeDate();
        response.version = state.getVersion();
        response.asOf = state.getAsOf();
        
        // Query Metadata
        response.queryMetadata = QueryMetadata.from(query, timeline);
        
        return response;
    }

    // Getters and Setters

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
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

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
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

    public String getFormattedSalary() {
        return formattedSalary;
    }

    public void setFormattedSalary(String formattedSalary) {
        this.formattedSalary = formattedSalary;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public Instant getAsOf() {
        return asOf;
    }

    public void setAsOf(Instant asOf) {
        this.asOf = asOf;
    }

    public QueryMetadata getQueryMetadata() {
        return queryMetadata;
    }

    public void setQueryMetadata(QueryMetadata queryMetadata) {
        this.queryMetadata = queryMetadata;
    }

    /**
     * Metadata about the query that produced this state.
     */
    public static class QueryMetadata {
        private String queryType;
        private Instant queryTimestamp;
        private Long queryVersion;
        private long timelineVersion;
        private int eventsReplayed;
        private boolean usedSnapshot;

        public static QueryMetadata from(GetStateAtQuery query, CareerTimeline timeline) {
            QueryMetadata metadata = new QueryMetadata();
            
            if (query.isPointInTimeQuery()) {
                metadata.queryType = "POINT_IN_TIME";
                metadata.queryTimestamp = query.getAsOf();
            } else if (query.isVersionQuery()) {
                metadata.queryType = "VERSION";
                metadata.queryVersion = query.getAtVersion();
            } else {
                metadata.queryType = "CURRENT";
            }
            
            metadata.timelineVersion = timeline.getCurrentVersion();
            metadata.eventsReplayed = timeline.getEventCount();
            metadata.usedSnapshot = timeline.getLatestSnapshot().isPresent();
            
            return metadata;
        }

        // Getters and Setters

        public String getQueryType() {
            return queryType;
        }

        public void setQueryType(String queryType) {
            this.queryType = queryType;
        }

        public Instant getQueryTimestamp() {
            return queryTimestamp;
        }

        public void setQueryTimestamp(Instant queryTimestamp) {
            this.queryTimestamp = queryTimestamp;
        }

        public Long getQueryVersion() {
            return queryVersion;
        }

        public void setQueryVersion(Long queryVersion) {
            this.queryVersion = queryVersion;
        }

        public long getTimelineVersion() {
            return timelineVersion;
        }

        public void setTimelineVersion(long timelineVersion) {
            this.timelineVersion = timelineVersion;
        }

        public int getEventsReplayed() {
            return eventsReplayed;
        }

        public void setEventsReplayed(int eventsReplayed) {
            this.eventsReplayed = eventsReplayed;
        }

        public boolean isUsedSnapshot() {
            return usedSnapshot;
        }

        public void setUsedSnapshot(boolean usedSnapshot) {
            this.usedSnapshot = usedSnapshot;
        }
    }
}
