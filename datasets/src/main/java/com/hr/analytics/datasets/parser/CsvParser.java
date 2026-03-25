package com.hr.analytics.datasets.parser;

import com.hr.analytics.datasets.model.EmployeeRecord;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.hr.analytics.datasets.publisher.EventPublisher;
import com.hr.analytics.datasets.publisher.EventPublisher.PublishingStats;
import com.hr.analytics.datasets.publisher.EventPublisher.RecordIndexPair;
import com.hr.analytics.datasets.config.LoaderConfig.LoadingMode;
import com.opencsv.exceptions.CsvException;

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
    
    public ValidationResult validateStructure(Path csvPath) throws IOException, CsvException {
        try (Reader reader = Files.newBufferedReader(csvPath)) {
            com.opencsv.CSVReader csvReader = new com.opencsv.CSVReaderBuilder(reader)
                .withSkipLines(1)
                .build();
            List<String[]> lines = csvReader.readAll();
            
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
    
    public ParseResult iterateRecords(Path csvPath, BiConsumer<Integer, EmployeeRecord> recordConsumer) throws IOException {
        long start = System.currentTimeMillis();
        List<EmployeeRecord> records = new ArrayList<>();
        int totalParsed = 0;
        int skippedCount = 0;
        int errorCount = 0;
        long elapsedMs = 0;
        
        try (Reader reader = Files.newBufferedReader(csvPath)) {
            CsvToBean<EmployeeRecord> csvToBean = new CsvToBeanBuilder<EmployeeRecord>(reader)
                .withType(EmployeeRecord.class)
                .withIgnoreLeadingWhiteSpace(true)
                .withSkipLines(1)
                .build();
            
            Iterator<EmployeeRecord> iterator = csvToBean.iterator();
            int index = 0;
            
            while (iterator.hasNext()) {
                try {
                    EmployeeRecord record = iterator.next();
                    if (record != null && record.isValid()) {
                        recordConsumer.accept(index, record);
                        records.add(record);
                        index++;
                        totalParsed++;
                    } else {
                        LOGGER.warning("Skipping invalid record at line " + (index + 2));
                        skippedCount++;
                    }
                } catch (Exception e) {
                    LOGGER.warning("Error parsing record at line " + (index + 2) + ": " + e.getMessage());
                    errorCount++;
                }
            }
            
            elapsedMs = System.currentTimeMillis() - start;
        }
        
        return new ParseResult(records, totalParsed, skippedCount, errorCount, elapsedMs);
    }
    
    public List<EmployeeRecord> parseAll(Path csvPath) throws IOException {
        List<EmployeeRecord> records = new ArrayList<>();
        iterateRecords(csvPath, (index, record) -> records.add(record));
        return records;
    }
    
    public Stream<EmployeeRecord> stream(Path csvPath) throws IOException {
        List<EmployeeRecord> records = parseAll(csvPath);
        return records.stream();
    }
    
    public static class ParseResult {
        private final List<EmployeeRecord> records;
        private final int totalParsed;
        private final int skippedCount;
        private final int errorCount;
        private final long elapsedMs;
        
        public ParseResult(List<EmployeeRecord> records, int totalParsed, int skippedCount, int errorCount, long elapsedMs) {
            this.records = records;
            this.totalParsed = totalParsed;
            this.skippedCount = skippedCount;
            this.errorCount = errorCount;
            this.elapsedMs = elapsedMs;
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
        
        public int getErrorCount() {
            return errorCount;
        }
        
        public long getElapsedMs() {
            return elapsedMs;
        }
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
}