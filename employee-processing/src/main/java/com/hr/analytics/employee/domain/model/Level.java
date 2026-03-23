package com.hr.analytics.employee.domain.model;

/**
 * Enumeration representing employee seniority levels.
 * 
 * <p>Levels are ordered and must be traversed sequentially during promotion.
 * The ordinal order represents career progression.</p>
 * 
 * <p>Promotion path: JUNIOR → MID → SENIOR → PRINCIPAL (no skipping allowed)</p>
 * <p>Management track: MANAGER → DIRECTOR</p>
 */
public enum Level {
    
    JUNIOR(1, "Junior"),
    MID(2, "Mid-Level"),
    SENIOR(3, "Senior"),
    PRINCIPAL(4, "Principal"),
    STAFF(5, "Staff"),
    MANAGER(6, "Manager"),
    DIRECTOR(7, "Director");
    
    private final int order;
    private final String displayName;
    
    Level(int order, String displayName) {
        this.order = order;
        this.displayName = displayName;
    }
    
    public int getOrder() {
        return order;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    /**
     * Checks if this level can be promoted to the target level.
     * 
     * <p>Technical track: JUNIOR → MID → SENIOR → PRINCIPAL (sequential only)</p>
     * <p>Management track allows different transitions</p>
     * 
     * @param targetLevel the level to promote to
     * @return true if promotion is valid
     */
    public boolean canPromoteTo(Level targetLevel) {
        if (targetLevel == null) {
            return false;
        }
        
        // Same level is not a promotion
        if (this == targetLevel) {
            return false;
        }
        
        // Must be a higher level
        if (targetLevel.order <= this.order) {
            return false;
        }
        
        // Technical track: must be next immediate level (no skipping)
        // JUNIOR → MID → SENIOR → PRINCIPAL
        if (isTechnicalTrack() && targetLevel.isTechnicalTrack()) {
            return targetLevel.order == this.order + 1;
        }
        
        // Management transitions have different rules
        // Staff can become Manager, Principal can become Manager
        if (targetLevel == MANAGER) {
            return this == PRINCIPAL || this == STAFF || this == SENIOR;
        }
        
        // Manager can become Director
        if (targetLevel == DIRECTOR) {
            return this == MANAGER;
        }
        
        return false;
    }
    
    /**
     * Checks if this level is on the technical track.
     * 
     * @return true if technical track
     */
    public boolean isTechnicalTrack() {
        return this == JUNIOR || this == MID || this == SENIOR || this == PRINCIPAL;
    }
    
    /**
     * Checks if this level is on the management track.
     * 
     * @return true if management track
     */
    public boolean isManagementTrack() {
        return this == MANAGER || this == DIRECTOR;
    }
    
    /**
     * Returns the next level in the technical track.
     * 
     * @return the next level, or null if at the top
     */
    public Level nextTechnicalLevel() {
        return switch (this) {
            case JUNIOR -> MID;
            case MID -> SENIOR;
            case SENIOR -> PRINCIPAL;
            case PRINCIPAL, STAFF, MANAGER, DIRECTOR -> null;
        };
    }
}
