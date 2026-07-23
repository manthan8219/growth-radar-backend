package com.growthradar.discovery.provider;

import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.configuration.properties.AppProperties;
import com.growthradar.discovery.dto.DiscoveredBusiness;
import com.growthradar.discovery.dto.DiscoveryRequest;
import com.growthradar.discovery.exception.DiscoveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Discovers businesses by reading a CSV file placed at
 * {@code {app.discovery.csv.base-path}/{campaignId}.csv}.
 *
 * <p><strong>Availability:</strong> Always available as a provider type; returns an empty list
 * when no CSV file is found for the campaign (not an error — just no data).
 *
 * <h2>CSV format</h2>
 * First row must be a header with column names (order matters):
 * <pre>
 * name,category,phone,email,websiteUrl,address,city,state,country,postalCode,latitude,longitude
 * </pre>
 * All columns except {@code name} are optional — leave blank to omit.
 *
 * <h2>Adding CSV data for a campaign</h2>
 * Drop a file named {@code {campaignId}.csv} into the configured base path and restart
 * (or trigger a re-discovery). The file is re-read on every discovery run.
 */
@Slf4j
@Component
public class CsvDiscoveryProvider implements BusinessDiscoveryProvider {

    private static final int COL_NAME        = 0;
    private static final int COL_CATEGORY    = 1;
    private static final int COL_PHONE       = 2;
    private static final int COL_EMAIL       = 3;
    private static final int COL_WEBSITE     = 4;
    private static final int COL_ADDRESS     = 5;
    private static final int COL_CITY        = 6;
    private static final int COL_STATE       = 7;
    private static final int COL_COUNTRY     = 8;
    private static final int COL_POSTAL      = 9;
    private static final int COL_LAT         = 10;
    private static final int COL_LNG         = 11;

    private final Path basePath;

    public CsvDiscoveryProvider(AppProperties appProperties) {
        this.basePath = Paths.get(appProperties.discovery().csv().basePath());
    }

    @Override
    public DiscoveryProvider providerType() {
        return DiscoveryProvider.CSV;
    }

    @Override
    public boolean isAvailable() {
        return true; // always registered; returns empty list when no file found
    }

    @Override
    public List<DiscoveredBusiness> discover(DiscoveryRequest request) {
        Path file = basePath.resolve(request.campaignId() + ".csv");

        if (!Files.exists(file)) {
            log.debug("[CSV] No CSV file found at {} — skipping", file);
            return List.of();
        }

        log.info("[CSV] Reading businesses from {}", file);

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            List<DiscoveredBusiness> results = new ArrayList<>();
            String line;
            boolean firstLine = true;
            int row = 0;

            while ((line = reader.readLine()) != null && results.size() < request.maxResults()) {
                row++;
                if (firstLine) {
                    firstLine = false; // skip header
                    continue;
                }
                if (line.isBlank()) continue;

                try {
                    String[] cols = parseCsvLine(line);
                    results.add(new DiscoveredBusiness(
                            "csv-" + request.campaignId() + "-" + row,  // externalId
                            col(cols, COL_NAME),
                            col(cols, COL_CATEGORY),
                            col(cols, COL_PHONE),
                            col(cols, COL_EMAIL),
                            col(cols, COL_WEBSITE),
                            col(cols, COL_ADDRESS),
                            col(cols, COL_CITY),
                            col(cols, COL_STATE),
                            col(cols, COL_COUNTRY),
                            col(cols, COL_POSTAL),
                            parseDouble(cols, COL_LAT),
                            parseDouble(cols, COL_LNG),
                            null,  // googleRating — not in CSV
                            null,  // reviewCount  — not in CSV
                            DiscoveryProvider.CSV.name()
                    ));
                } catch (Exception e) {
                    log.warn("[CSV] Skipping malformed row {} in {}: {}", row, file, e.getMessage());
                }
            }

            log.info("[CSV] Loaded {} businesses from {}", results.size(), file);
            return results;

        } catch (IOException e) {
            throw new DiscoveryException("Failed to read CSV file " + file + ": " + e.getMessage(), e);
        }
    }

    // ── CSV parsing helpers ──────────────────────────────────────────────────

    /**
     * Splits a single CSV line respecting double-quoted fields.
     * A field enclosed in {@code "…"} may contain commas and escaped quotes ({@code ""}).
     */
    private String[] parseCsvLine(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder sb    = new StringBuilder();
        boolean inQuotes    = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++; // skip escaped quote
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                tokens.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        tokens.add(sb.toString().trim()); // last token
        return tokens.toArray(new String[0]);
    }

    private String col(String[] cols, int index) {
        if (index >= cols.length) return null;
        String v = cols[index];
        return (v == null || v.isBlank()) ? null : v;
    }

    private Double parseDouble(String[] cols, int index) {
        String v = col(cols, index);
        if (v == null) return null;
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
