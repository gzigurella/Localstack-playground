package com.hr.analytics.datasets.model;

import com.opencsv.bean.CsvBindByName;

/**
 * CSV row mapping for the employee salary prediction dataset.
 * 
 * <p>This class maps directly to the CSV columns and is used by OpenCSV
 * for automatic parsing of the dataset.</p>
 * 
 * <p>CSV columns: job_title, experience_years, education_level, skills_count,
 * industry, company_size, location, remote_work, certifications, salary</p>
 */
public class EmployeeRecord {

    @CsvBindByName(column = "job_title")
    private String jobTitle;
    
    @CsvBindByName(column = "experience_years")
    private int experienceYears;
    
    @CsvBindByName(column = "education_level")
    private String educationLevel;
    
    @CsvBindByName(column = "skills_count")
    private int skillsCount;
    
    @CsvBindByName(column = "industry")
    private String industry;
    
    @CsvBindByName(column = "company_size")
    private String companySize;
    
    @CsvBindByName(column = "location")
    private String location;
    
    @CsvBindByName(column = "remote_work")
    private String remoteWork;
    
    @CsvBindByName(column = "certifications")
    private int certifications;
    
    @CsvBindByName(column = "salary")
    private long salary;

    /**
     * Default constructor required by OpenCSV.
     */
    public EmployeeRecord() {
        // Required by OpenCSV
    }

    /**
     * Full constructor for testing.
     */
    public EmployeeRecord(
            String jobTitle,
            int experienceYears,
            String educationLevel,
            int skillsCount,
            String industry,
            String companySize,
            String location,
            String remoteWork,
            int certifications,
            long salary) {
        this.jobTitle = jobTitle;
        this.experienceYears = experienceYears;
        this.educationLevel = educationLevel;
        this.skillsCount = skillsCount;
        this.industry = industry;
        this.companySize = companySize;
        this.location = location;
        this.remoteWork = remoteWork;
        this.certifications = certifications;
        this.salary = salary;
    }

    // Getters
    public String jobTitle() { return jobTitle; }
    public int experienceYears() { return experienceYears; }
    public String educationLevel() { return educationLevel; }
    public int skillsCount() { return skillsCount; }
    public String industry() { return industry; }
    public String companySize() { return companySize; }
    public String location() { return location; }
    public String remoteWork() { return remoteWork; }
    public int certifications() { return certifications; }
    public long salary() { return salary; }

    // Setters (required by OpenCSV)
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }
    public void setSkillsCount(int skillsCount) { this.skillsCount = skillsCount; }
    public void setIndustry(String industry) { this.industry = industry; }
    public void setCompanySize(String companySize) { this.companySize = companySize; }
    public void setLocation(String location) { this.location = location; }
    public void setRemoteWork(String remoteWork) { this.remoteWork = remoteWork; }
    public void setCertifications(int certifications) { this.certifications = certifications; }
    public void setSalary(long salary) { this.salary = salary; }

    /**
     * Derives the seniority level based on experience years.
     * 
     * @return the derived level string
     */
    public String deriveLevel() {
        if (experienceYears < 2) {
            return "Junior";
        } else if (experienceYears < 5) {
            return "Mid";
        } else if (experienceYears < 10) {
            return "Senior";
        } else if (experienceYears < 15) {
            return "Staff";
        } else {
            return "Principal";
        }
    }

    /**
     * Generates a unique employee ID based on record index.
     * 
     * @param rowIndex the row index in the CSV
     * @return a unique employee ID string
     */
    public String generateEmployeeId(int rowIndex) {
        return String.format("EMP-%06d", rowIndex);
    }

    /**
     * Generates a synthetic first name based on the row index.
     * 
     * @param rowIndex the row index
     * @return a synthetic first name
     */
    public String generateFirstName(int rowIndex) {
        String[] names = {"Alex", "Jordan", "Taylor", "Morgan", "Casey", 
                         "Riley", "Quinn", "Avery", "Blake", "Cameron",
                         "Drew", "Emery", "Finley", "Harper", "Hayden",
                         "Jamie", "Kennedy", "Logan", "Parker", "Peyton"};
        return names[rowIndex % names.length];
    }

    /**
     * Generates a synthetic last name based on the row index.
     * 
     * @param rowIndex the row index
     * @return a synthetic last name
     */
    public String generateLastName(int rowIndex) {
        String[] names = {"Smith", "Johnson", "Williams", "Brown", "Jones",
                         "Garcia", "Miller", "Davis", "Rodriguez", "Martinez",
                         "Anderson", "Taylor", "Thomas", "Moore", "Jackson",
                         "Martin", "Lee", "Thompson", "White", "Harris"};
        return names[(rowIndex / 20) % names.length];
    }

    /**
     * Generates a synthetic email based on names and row index.
     * 
     * @param rowIndex the row index
     * @return a synthetic email address
     */
    public String generateEmail(int rowIndex) {
        return String.format("%s.%s.%d@company.com", 
            generateFirstName(rowIndex).toLowerCase(),
            generateLastName(rowIndex).toLowerCase(),
            rowIndex);
    }

    /**
     * Derives a department ID from the industry.
     * 
     * @return a department ID string
     */
    public String deriveDepartmentId() {
        if (industry == null || industry.isBlank()) {
            return "DEPT-UNKNOWN";
        }
        return String.format("DEPT-%s", industry.toUpperCase()
            .replace(" ", "_")
            .replace("&", "AND")
            .substring(0, Math.min(industry.length(), 10)));
    }

    /**
     * Validates the record for data quality.
     * 
     * @return true if the record is valid
     */
    public boolean isValid() {
        return jobTitle != null && !jobTitle.isBlank()
            && experienceYears >= 0
            && educationLevel != null && !educationLevel.isBlank()
            && skillsCount >= 0
            && industry != null && !industry.isBlank()
            && companySize != null && !companySize.isBlank()
            && location != null && !location.isBlank()
            && remoteWork != null && !remoteWork.isBlank()
            && certifications >= 0
            && salary > 0;
    }

    /**
     * Returns a summary string for logging.
     * 
     * @return a summary of the record
     */
    public String summary() {
        return String.format("%s at %s (%s) - $%d/year", 
            jobTitle, industry, location, salary);
    }

    @Override
    public String toString() {
        return String.format("EmployeeRecord{jobTitle='%s', experienceYears=%d, salary=%d}", 
            jobTitle, experienceYears, salary);
    }
}
