package airrs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AirrsModels {
    private AirrsModels() {
    }

    public static final class ThreatFactor {
        public final String label;
        public final int points;
        public final String detail;

        public ThreatFactor(String label, int points, String detail) {
            this.label = label;
            this.points = points;
            this.detail = detail;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", label);
            m.put("points", points);
            m.put("detail", detail);
            return m;
        }

        public static ThreatFactor fromMap(Map<String, Object> map) {
            return new ThreatFactor(
                JsonUtil.asString(map.get("label"), ""),
                JsonUtil.asInt(map.get("points"), 0),
                JsonUtil.asString(map.get("detail"), "")
            );
        }
    }

    public static final class ThreatAssessment {
        public final ThreatLevel level;
        public final int score;
        public final String summary;
        public final List<ThreatFactor> factors;

        public ThreatAssessment(ThreatLevel level, int score, String summary, List<ThreatFactor> factors) {
            this.level = level;
            this.score = score;
            this.summary = summary;
            this.factors = factors;
        }
    }

    public static final class EvidenceAttachment {
        public final String fileName;
        public final String mimeType;
        public final long sizeBytes;
        public final boolean metadataStripped;
        public final String previewDataUrl;

        public EvidenceAttachment(
            String fileName,
            String mimeType,
            long sizeBytes,
            boolean metadataStripped,
            String previewDataUrl
        ) {
            this.fileName = fileName;
            this.mimeType = mimeType;
            this.sizeBytes = sizeBytes;
            this.metadataStripped = metadataStripped;
            this.previewDataUrl = previewDataUrl;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fileName", fileName);
            m.put("mimeType", mimeType);
            m.put("sizeBytes", sizeBytes);
            m.put("metadataStripped", metadataStripped);
            if (previewDataUrl != null) {
                m.put("previewDataUrl", previewDataUrl);
            }
            return m;
        }

        public static EvidenceAttachment fromMap(Map<String, Object> map) {
            if (map == null) return null;
            return new EvidenceAttachment(
                JsonUtil.asString(map.get("fileName"), "attachment"),
                JsonUtil.asString(map.get("mimeType"), "application/octet-stream"),
                JsonUtil.asLong(map.get("sizeBytes"), 0L),
                JsonUtil.asBoolean(map.get("metadataStripped"), true),
                JsonUtil.asString(map.get("previewDataUrl"))
            );
        }
    }

    public static final class ClusterSummaryInput {
        public final String location;
        public final String category;
        public final int reportCount;
        public final int windowDays;
        public final ThreatLevel highestThreatLevel;
        public final List<String> titles;

        public ClusterSummaryInput(
            String location,
            String category,
            int reportCount,
            int windowDays,
            ThreatLevel highestThreatLevel,
            List<String> titles
        ) {
            this.location = location;
            this.category = category;
            this.reportCount = reportCount;
            this.windowDays = windowDays;
            this.highestThreatLevel = highestThreatLevel;
            this.titles = titles;
        }
    }

    public static final class NamedCount {
        public final String name;
        public final int count;

        public NamedCount(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    public static final class OverviewSummaryInput {
        public final int windowDays;
        public final int totalReports;
        public final Map<String, Integer> threatLevelCounts;
        public final Map<String, Integer> statusCounts;
        public final int recurringClusterCount;
        public final List<NamedCount> topLocations;
        public final List<NamedCount> topCategories;
        public final List<String> recentTitles;

        public OverviewSummaryInput(
            int windowDays,
            int totalReports,
            Map<String, Integer> threatLevelCounts,
            Map<String, Integer> statusCounts,
            int recurringClusterCount,
            List<NamedCount> topLocations,
            List<NamedCount> topCategories,
            List<String> recentTitles
        ) {
            this.windowDays = windowDays;
            this.totalReports = totalReports;
            this.threatLevelCounts = threatLevelCounts != null
                ? Map.copyOf(threatLevelCounts)
                : Map.of();
            this.statusCounts = statusCounts != null
                ? Map.copyOf(statusCounts)
                : Map.of();
            this.recurringClusterCount = recurringClusterCount;
            this.topLocations = topLocations != null
                ? List.copyOf(topLocations)
                : List.of();
            this.topCategories = topCategories != null
                ? List.copyOf(topCategories)
                : List.of();
            this.recentTitles = recentTitles != null
                ? List.copyOf(recentTitles)
                : List.of();
        }
    }

    public static final class SummaryResult {
        public final String text;
        public final String source;

        public SummaryResult(String text, String source) {
            this.text = text;
            this.source = source;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("text", text);
            m.put("source", source);
            return m;
        }
    }

    public static final class IncidentClusterDTO {
        public final String clusterId;
        public final String location;
        public final String category;
        public final int reportCount;
        public final int windowDays;
        public final ThreatLevel highestThreatLevel;
        public final String summary;
        public final String summarySource;
        public final String latestIncidentAt;
        public final List<String> reportIds;

        public IncidentClusterDTO(
            String clusterId,
            String location,
            String category,
            int reportCount,
            int windowDays,
            ThreatLevel highestThreatLevel,
            String summary,
            String summarySource,
            String latestIncidentAt,
            List<String> reportIds
        ) {
            this.clusterId = clusterId;
            this.location = location;
            this.category = category;
            this.reportCount = reportCount;
            this.windowDays = windowDays;
            this.highestThreatLevel = highestThreatLevel;
            this.summary = summary;
            this.summarySource = summarySource;
            this.latestIncidentAt = latestIncidentAt;
            this.reportIds = reportIds;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("clusterId", clusterId);
            m.put("location", location);
            m.put("category", category);
            m.put("reportCount", reportCount);
            m.put("windowDays", windowDays);
            m.put("highestThreatLevel", highestThreatLevel.getValue());
            m.put("summary", summary);
            m.put("summarySource", summarySource);
            m.put("latestIncidentAt", latestIncidentAt);
            m.put("reportIds", reportIds);
            return m;
        }
    }

    public static final class HotspotMatrixDTO {
        public final List<String> locations;
        public final List<String> categories;
        public final int[][] matrix;
        public final int[] rowTotals;
        public final int[] colTotals;
        public final int grandTotal;

        public HotspotMatrixDTO(
            List<String> locations,
            List<String> categories,
            int[][] matrix,
            int[] rowTotals,
            int[] colTotals,
            int grandTotal
        ) {
            this.locations = locations;
            this.categories = categories;
            this.matrix = matrix;
            this.rowTotals = rowTotals;
            this.colTotals = colTotals;
            this.grandTotal = grandTotal;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("locations", locations);
            m.put("categories", categories);
            m.put("matrix", matrix);
            m.put("rowTotals", rowTotals);
            m.put("colTotals", colTotals);
            m.put("grandTotal", grandTotal);
            return m;
        }
    }

    public static final class ModerationLogDTO {
        public final String logId;
        public final String reportId;
        public final String reportTitle;
        public final String category;
        public final String location;
        public final ModerationAction action;
        public final String moderatorName;
        public final String reason;
        public final int flagCountAtReview;
        public final String reviewedAt;

        public ModerationLogDTO(
            String logId,
            String reportId,
            String reportTitle,
            String category,
            String location,
            ModerationAction action,
            String moderatorName,
            String reason,
            int flagCountAtReview,
            String reviewedAt
        ) {
            this.logId = logId;
            this.reportId = reportId;
            this.reportTitle = reportTitle;
            this.category = category;
            this.location = location;
            this.action = action;
            this.moderatorName = moderatorName;
            this.reason = reason;
            this.flagCountAtReview = flagCountAtReview;
            this.reviewedAt = reviewedAt;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("logId", logId);
            m.put("reportId", reportId);
            m.put("reportTitle", reportTitle);
            m.put("category", category);
            m.put("location", location);
            m.put("action", action.name());
            m.put("moderatorName", moderatorName);
            m.put("reason", reason);
            m.put("flagCountAtReview", flagCountAtReview);
            m.put("reviewedAt", reviewedAt);
            return m;
        }

        public static ModerationLogDTO fromMap(Map<String, Object> map) {
            return new ModerationLogDTO(
                JsonUtil.asString(map.get("logId"), ""),
                JsonUtil.asString(map.get("reportId"), ""),
                JsonUtil.asString(map.get("reportTitle"), ""),
                JsonUtil.asString(map.get("category"), ""),
                JsonUtil.asString(map.get("location"), ""),
                ModerationAction.fromString(JsonUtil.asString(map.get("action"), "KEEP")),
                JsonUtil.asString(map.get("moderatorName"), "System Moderator"),
                JsonUtil.asString(map.get("reason"), ""),
                JsonUtil.asInt(map.get("flagCountAtReview"), 0),
                JsonUtil.asString(map.get("reviewedAt"), "")
            );
        }
    }

    public static final class HotlineContactDTO {
        public final String id;
        public final String name;
        public final String number;
        public final String availability;
        public final String scope;
        public final String description;

        public HotlineContactDTO(
            String id,
            String name,
            String number,
            String availability,
            String scope,
            String description
        ) {
            this.id = id;
            this.name = name;
            this.number = number;
            this.availability = availability;
            this.scope = scope;
            this.description = description;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("name", name);
            m.put("number", number);
            m.put("availability", availability);
            m.put("scope", scope);
            m.put("description", description);
            return m;
        }
    }

    public static List<Map<String, Object>> toFactorMaps(List<ThreatFactor> factors) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ThreatFactor f : factors) {
            out.add(f.toMap());
        }
        return out;
    }
}
