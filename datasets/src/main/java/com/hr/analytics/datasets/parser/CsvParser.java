package com.hr.analytics.datasets.parser;

import com.hr.analytics.datasets.model.EmployeeRecord;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.hr.analytics.datasets.publisher.EventPublisher;
import com.hr.analytics.datasets.publisher.EventPublisher.PublishingStats
import com.hr.analytics.datasets.publisher.EventPublisher.RecordIndexPair;
import com.hr.analytics.datasets.config.LoaderConfig.LoadingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
    java.nio.file.Files;
    java.nio.file.Path;
    java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
    java.util.function.BiConsumer;
    java.util.stream.Stream;

public class CsvParser {
    
    private static final Logger LOGGER = Logger.getLogger(CsvParser.class.getName());
    
    public CsvParser() {
    }
    
    public ValidationResult validateStructure(Path csvPath) throws IOException {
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
        int[] indexHolder = {0};
        int totalParsed = 0;
        int skippedCount = 0;
        int errorCount = 0;
        long elapsedMs = System.currentTimeMillis();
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
        
        return new ParseResult(records, totalParsed, skippedCount, errorCount, elapsedMs);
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
}