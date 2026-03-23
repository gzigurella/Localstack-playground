package com.hr.analytics.employee.infrastructure.rest.dto;

import com.hr.analytics.employee.domain.model.Level;
import jakarta.validation.constraints.NotNull;

public class PromoteEmployeeRequest {

    @NotNull(message = "Level is required")
    private Level level;

    private String title;

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
