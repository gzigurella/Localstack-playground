package com.hr.analytics.datasets;

import com.hr.analytics.datasets.config.LoaderConfig;
import com.hr.analytics.datasets.parser.CsvParser;
import com.hr.analytics.datasets.publisher.EventPublisher;
import com.hr.analytics.datasets.publisher.EventPublisher.RecordIndexPair;
import com.hr.analytics.datasets.publisher.EventPublisher.PublishingStats;
import com.opencsv.exceptions.CsvException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Main entry point for the dataset loader application.
 * 
 * <p>This application reads employee records from a CSV file and publishes
 * EmployeeCreated events to an SQS queue.</p>
 * 
 * <h2>Usage:</h2>
 * <pre>
 * java -jar datasets.jar [options]
 * 
 * Options (via system properties):
 *   -Dloader.mode=burst|normal|batch    Loading mode (default: normal)
 *   -Dloader.csv.path=/path/to/csv      CSV file path
 *   -Dloader.batch.size=100             Batch size for batch mode
 *   -Dloader.batch.delay.ms=50          Delay between batches
 *   -Dloader.normal.delay.ms=10         Delay in normal mode
 *   -Dloader.threads=8                  Publisher threads
 *   -Dloader.max.records=-1             Max records (-1 for all)
 *   -Dloader.dry.run=false              Skip SQS publishing
 *   -Dloader.validate.only=false        Only validate CSV
 * 
 *   -Dlocalstack.enabled=true           Use LocalStack
 *   -Dlocalstack.endpoint=http://localhost:4566
 *   -Dsqs.queue.url=http://localhost:4566/000000000000/employee-events
 *   -Daws.region=us-east-1
 * </pre>
 * 
 * <h2>Loading Modes:</h2>
 * <ul>
 *   <li><strong>burst</strong>: Load all records as fast as possible (for testing)</li>
 *   <li><strong>normal</strong>: Simulate realistic time flow with delays</li>
 *   <li><strong>batch</strong>: Send in batches of configurable size</li>
 * </ul>
 */
public class DatasetLoader {

    private static final Logger LOGGER = Logger.getLogger(DatasetLoader.class.getName());
    
    private static final String BANNER = """
        
        ╔══════════════════════════════════════════════════════════════╗
        ║              HR Analytics - Dataset Loader                   ║
        ║                                                              ║
        ║  Loads employee records from CSV and publishes events to SQS ║
        ╚══════════════════════════════════════════════════════════════╝
        """;

    public static void main(String[] args) {
        LOGGER.info(BANNER);
        
        long startTime = System.currentTimeMillis();
        
        try {
            // Initialize components
            LoaderConfig config = new LoaderConfig();
            CsvParser parser = new CsvParser();
            EventPublisher publisher = new EventPublisher(config);
            
            // Validate and log configuration
            config.validate();
            config.logConfiguration();
            
            // Validate CSV file
            Path csvPath = Path.of(config.getCsvPath());
            validateCsvFile(csvPath, parser);
            
            // If validate-only mode, exit here
            if (config.isValidateOnly()) {
                LOGGER.info("Validation complete. Exiting (validate-only mode).");
                return;
            }
            
            // Parse and publish
            LoadingResult result = loadAndPublish(config, parser, publisher);
            
            // Report final statistics
            long totalDuration = System.currentTimeMillis() - startTime;
            reportFinalStatistics(result, totalDuration);
            
            // Shutdown
            publisher.shutdown();
            
            if (result.errors() > 0) {
                System.exit(1);
            }
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Fatal error during dataset loading", e);
            System.exit(2);
        }
    }

    private static void validateCsvFile(Path csvPath, CsvParser parser) throws IOException, CsvException {
        LOGGER.info("Validating CSV file: " + csvPath);
        
        if (!Files.exists(csvPath)) {
            throw new IOException("CSV file not found: " + csvPath);
        }
        
        CsvParser.ValidationResult validation = parser.validateStructure(csvPath);
        if (!validation.isSuccess()) {
            throw new IOException("CSV validation failed: " + validation.getErrorMessage());
        }
        
        LOGGER.info("CSV validation: " + validation.getErrorMessage());
    }

    private static LoadingResult loadAndPublish(
            LoaderConfig config, 
            CsvParser parser, 
            EventPublisher publisher) throws IOException {
        
        Path csvPath = Path.of(config.getCsvPath());
        int maxRecords = config.getMaxRecords();
        
        LOGGER.info("Starting data load with mode: " + config.getLoadingMode());
        
        // Collect records for publishing
        List<RecordIndexPair> records = new ArrayList<>();
        int[] indexHolder = {0};
        
        LOGGER.info("Parsing CSV file...");
        
        CsvParser.ParseResult parseResult = parser.iterateRecords(csvPath, (index, record) -> {
            // Check max records limit
            if (maxRecords > 0 && indexHolder[0] >= maxRecords) {
                return;
            }
            
            records.add(new RecordIndexPair(indexHolder[0], record));
            indexHolder[0]++;
        });
        
        LOGGER.info(String.format(
            "Parsed %,d records (%,d skipped, %,d errors) in %,d ms",
            records.size(), parseResult.getSkippedCount(), parseResult.getErrorCount(), parseResult.getElapsedMs()));
        
        if (records.isEmpty()) {
            LOGGER.warning("No valid records to publish!");
            return new LoadingResult(0, 0, 0, 0);
        }
        
        // Dry run - skip publishing
        if (config.isDryRun()) {
            LOGGER.info("Dry run mode - skipping SQS publishing");
            return new LoadingResult(records.size(), 0, parseResult.getSkippedCount(), parseResult.getElapsedMs());
        }
        
        // Publish to SQS
        LOGGER.info("Publishing to SQS queue: " + config.getSqsQueueUrl());
        
        PublishingStats publishStats = publisher.publishWithMode(records, config.getLoadingMode());
        publishStats.logSummary();
        
        return new LoadingResult(
            publishStats.published(),
            publishStats.errors() + parseResult.getErrorCount(),
            parseResult.getSkippedCount(),
            parseResult.getElapsedMs() + publishStats.totalDurationMs()
        );
    }

    private static void reportFinalStatistics(LoadingResult result, long totalDuration) {
        LOGGER.info("");
        LOGGER.info("╔══════════════════════════════════════════════════════════════╗");
        LOGGER.info("║                    FINAL STATISTICS                          ║");
        LOGGER.info("╠══════════════════════════════════════════════════════════════╣");
        LOGGER.info(String.format("║  Records Processed: %,10d                            ║", result.processed()));
        LOGGER.info(String.format("║  Records Skipped:   %,10d                            ║", result.skipped()));
        LOGGER.info(String.format("║  Errors:            %,10d                            ║", result.errors()));
        LOGGER.info(String.format("║  Total Duration:    %,10d ms                         ║", result.durationMs()));
        LOGGER.info(String.format("║  Throughput:        %,10.2f records/sec             ║", result.throughput()));
        LOGGER.info("╚══════════════════════════════════════════════════════════════╝");
        
        if (result.errors() == 0) {
            LOGGER.info("Dataset loading completed successfully!");
        } else {
            LOGGER.warning("Dataset loading completed with " + result.errors() + " errors");
        }
    }

    /**
     * Result of the loading operation.
     * 
     * @param processed number of records successfully processed
     * @param errors number of errors encountered
     * @param skipped number of records skipped
     * @param durationMs total duration in milliseconds
     */
    record LoadingResult(int processed, int errors, int skipped, long durationMs) {
        
        double throughput() {
            if (durationMs == 0) return 0;
            return (processed * 1000.0) / durationMs;
        }
        
        int total() {
            return processed + errors + skipped;
        }
    }
}
