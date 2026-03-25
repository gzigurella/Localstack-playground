package com.hr.analytics.datasets.parser;

 
import com.hr.analytics.datasets.model.EmployeeRecord;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
 
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.logging.Logger;

import java.util.stream.Stream;

 
public class CsvParser {
    
    private static final Logger LOGGER = Logger.getLogger(CsvParser.class.getName());
    
    public CsvParser() {
    }
    
    public ValidationResult validateStructure(Path csvPath) throws IOException {
        try (Reader reader = Files.newBufferedReader(csvPath)) {
                List<String[]> lines = new com.opencsv.CSVReaderBuilder(reader)
                        .withSkipLines(1)
                        .build()
                        .readAll();
                
                if (lines.isEmpty()) {
                    return ValidationResult.error("CSV file is empty");
                }
                
                String[] header = lines.get(0);
                String[] expectedHeaders = {
                    "job_title", "experience_years", "education_level", "skills_count",
                    "industry", "company_size", "location", "remote_work", "certifications", "salary"
                };
                
                for (String expected : expectedHeaders) {
                    boolean found = false;
                    for (String h : header) {
                        if (h.trim().equalsIgnoreCase(expected)) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        return ValidationResult.error("Missing required column: " + expected);
                    }
                }
                
                return ValidationResult.success(lines.size() - 1);
            }
        }
    }
    
    public ParseResult iterateRecords(Path csvPath, BiConsumer<Integer, EmployeeRecord> recordConsumer) throws IOException {
        try (Reader reader = Files.newBufferedReader(csvPath)) {
                CsvToBean<EmployeeRecord> csvToBean = new CsvToBeanBuilder<EmployeeRecord>(reader)
                        .withType(EmployeeRecord.class)
                        .withIgnoreLeadingWhiteSpace(true)
                        .withSkipLines(1)
                        .build();
                
                Iterator<EmployeeRecord> iterator = csvToBean.iterator();
                int[] indexHolder = {0};
                
                while (iterator.hasNext()) {
                    try {
                        EmployeeRecord record = iterator.next();
                        if (record != null && record.isValid()) {
                            recordConsumer.accept(indexHolder[0], record);
                        indexHolder[0]++;
                        } else {
                            LOGGER.warning("Skipping invalid record at line " + (indexHolder[0] + 2));
                        }
                    } catch (Exception e) {
                        LOGGER.warning("Error parsing record at line " + (indexHolder[0] + 2) + ": " + e.getMessage());
                        indexHolder[0]++;
                    }
                }
            }
        }
    }
    
    public List<EmployeeRecord> parseAll(Path csvPath) throws IOException {
        List<EmployeeRecord> records = new ArrayList<>();
        iterateRecords(csvPath, (index, record) -> records.add(record));
        return records;
    }
    
    public Stream<EmployeeRecord> stream(Path csvPath) throws IOException {
        List<EmployeeRecord> records = new ArrayList<>();
        iterateRecords(csvPath, (index, record) -> records.add(record));
        return records.stream();
    }
    
    public static class ValidationResult {
        private final boolean success;
        private final String errorMessage;
        private final int recordCount;
        
        private ValidationResult(boolean success, String errorMessage, int recordCount) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.recordCount = recordCount;
        }
        
        public static ValidationResult success(int recordCount) {
            return new ValidationResult(true, null, recordCount);
        }
        
        public static ValidationResult error(String errorMessage) {
            return new ValidationResult(false, errorMessage, 0);
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public String getErrorMessage() {
            return errorMessage;
        }
        
        public int getRecordCount() {
            return recordCount;
        }
    }
    
    public static class ParseResult {
        private final List<EmployeeRecord> records;
        private final int totalParsed;
        private final int skippedCount;
        
        public ParseResult(List<EmployeeRecord> records, int totalParsed, int skippedCount) {
            this.records = records;
            this.totalParsed = totalParsed;
            this.skippedCount = skippedCount;
        }
        
        public List<EmployeeRecord> getRecords() {
            return records;
        }
        
        public int getTotalParsed() {
            return totalParsed;
        }
        
        public int getSkippedCount() {
            return skippedCount;
        }
    }
}
