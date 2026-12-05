package airrs;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * PatternAnalyzer groups reports by place and category within a rolling time window
 * and builds a 2D array (place x category) for the Hotspot Matrix.
 */
public class PatternAnalyzer {
    private final int windowDays;
    private final int threshold;
    private final Summarizer clusterSummarizer;

    public PatternAnalyzer() {
        this(30, 3, new TemplateSummarizer());
    }

    public PatternAnalyzer(int windowDays, int threshold) {
        this(windowDays, threshold, new TemplateSummarizer());
    }

    public PatternAnalyzer(int windowDays, int threshold, Summarizer clusterSummarizer) {
        this.windowDays = windowDays;
        this.threshold = threshold;
        this.clusterSummarizer = clusterSummarizer != null ? clusterSummarizer : new TemplateSummarizer();
    }

    public int getWindowDays() {
        return windowDays;
    }

    public int getThreshold() {
        return threshold;
    }

    public boolean isWithinWindow(String isoDate) {
        return isWithinWindow(isoDate, Instant.now());
    }

    public boolean isWithinWindow(String isoDate, Instant referenceNow) {
        if (isoDate == null || isoDate.isBlank()) {
            return false;
        }
        try {
            Instant parsed = Instant.parse(isoDate);
            long diffMs = referenceNow.toEpochMilli() - parsed.toEpochMilli();
            double diffDays = diffMs / (1000.0 * 60.0 * 60.0 * 24.0);
            return diffDays >= -1.0 && diffDays <= windowDays;
        } catch (Exception e) {
            return false;
        }
    }

    public int countMatchingInWindow(List<Report> reports, String location, String category) {
        int count = 0;
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()
                && r.getLocation().equalsIgnoreCase(location)
                && r.getCategory().equalsIgnoreCase(category)
                && isWithinWindow(r.getCreatedAt())) {
                count++;
            }
        }
        return count;
    }

    public List<AirrsModels.IncidentClusterDTO> detectClusters(List<Report> reports) {
        Map<String, List<Report>> grouped = new LinkedHashMap<>();

        for (Report report : reports) {
            if (report.isHiddenFromFeed()) {
                continue;
            }
            if (!isWithinWindow(report.getCreatedAt())) {
                continue;
            }
            String key = report.getLocation() + "||" + report.getCategory();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(report);
        }

        List<AirrsModels.IncidentClusterDTO> clusters = new ArrayList<>();
        for (Map.Entry<String, List<Report>> entry : grouped.entrySet()) {
            List<Report> items = entry.getValue();
            if (items.size() < threshold) {
                continue;
            }

            String[] parts = entry.getKey().split("\\|\\|", 2);
            String location = parts[0];
            String category = parts[1];

            List<Report> sorted = new ArrayList<>(items);
            sorted.sort((a, b) -> Long.compare(parseEpoch(b.getCreatedAt()), parseEpoch(a.getCreatedAt())));

            ThreatLevel highestThreat = ThreatLevel.LOW;
            List<String> titles = new ArrayList<>();
            List<String> reportIds = new ArrayList<>();
            for (Report r : sorted) {
                if (r.getThreatLevel().getValue() > highestThreat.getValue()) {
                    highestThreat = r.getThreatLevel();
                }
                titles.add(r.getTitle());
                reportIds.add(r.getId());
            }

            AirrsModels.SummaryResult summaryResult = clusterSummarizer.summarize(
                new AirrsModels.ClusterSummaryInput(
                    location,
                    category,
                    sorted.size(),
                    windowDays,
                    highestThreat,
                    titles
                )
            );

            String clusterId = slugify(location) + "-" + slugify(category);
            clusters.add(new AirrsModels.IncidentClusterDTO(
                clusterId,
                location,
                category,
                sorted.size(),
                windowDays,
                highestThreat,
                summaryResult.text,
                summaryResult.source,
                sorted.get(0).getCreatedAt(),
                reportIds
            ));
        }

        clusters.sort((a, b) -> {
            if (b.highestThreatLevel.getValue() != a.highestThreatLevel.getValue()) {
                return Integer.compare(b.highestThreatLevel.getValue(), a.highestThreatLevel.getValue());
            }
            return Integer.compare(b.reportCount, a.reportCount);
        });

        return clusters;
    }

    /**
     * Builds a 2D array (locations x categories) representing report counts per cell.
     */
    public AirrsModels.HotspotMatrixDTO buildHotspotMatrix(List<Report> reports) {
        List<Report> activeReports = new ArrayList<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                activeReports.add(r);
            }
        }

        Set<String> locationSet = new LinkedHashSet<>(AirrsConstants.PREDEFINED_LOCATIONS);
        for (Report r : activeReports) {
            locationSet.add(r.getLocation());
        }
        List<String> locations = new ArrayList<>(locationSet);

        Set<String> categorySet = new LinkedHashSet<>();
        for (String c : AirrsConstants.INCIDENT_CATEGORIES) {
            if (!"Other".equals(c)) categorySet.add(c);
        }
        for (String c : AirrsConstants.HAZARD_CATEGORIES) {
            if (!"Other".equals(c)) categorySet.add(c);
        }
        for (Report r : activeReports) {
            categorySet.add(r.getCategory());
        }
        List<String> categories = new ArrayList<>(categorySet);

        int[][] matrix = new int[locations.size()][categories.size()];
        for (Report r : activeReports) {
            int rowIdx = locations.indexOf(r.getLocation());
            int colIdx = categories.indexOf(r.getCategory());
            if (rowIdx != -1 && colIdx != -1) {
                matrix[rowIdx][colIdx] += 1;
            }
        }

        int[] rowTotals = new int[locations.size()];
        int[] colTotals = new int[categories.size()];
        int grandTotal = 0;

        for (int row = 0; row < locations.size(); row++) {
            int rowSum = 0;
            for (int col = 0; col < categories.size(); col++) {
                int val = matrix[row][col];
                rowSum += val;
                colTotals[col] += val;
            }
            rowTotals[row] = rowSum;
            grandTotal += rowSum;
        }

        return new AirrsModels.HotspotMatrixDTO(
            locations,
            categories,
            matrix,
            rowTotals,
            colTotals,
            grandTotal
        );
    }

    private static long parseEpoch(String isoDate) {
        try {
            return Instant.parse(isoDate).toEpochMilli();
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String slugify(String raw) {
        return raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }
}
