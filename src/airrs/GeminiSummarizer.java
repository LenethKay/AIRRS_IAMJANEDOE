package airrs;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Optional advisory summarizer backed by the Gemini REST API,
 * always falling back to TemplateSummarizer when GEMINI_API_KEY is unset or unavailable.
 */
public class GeminiSummarizer implements Summarizer {
    private static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static final int MAX_TITLES = 5;

    private final Summarizer fallback;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    public GeminiSummarizer() {
        this(new TemplateSummarizer());
    }

    public GeminiSummarizer(Summarizer fallback) {
        this.fallback = fallback != null ? fallback : new TemplateSummarizer();
    }

    @Override
    public AirrsModels.SummaryResult summarize(AirrsModels.ClusterSummaryInput cluster) {
        if (cluster == null) {
            return fallback.summarize(null);
        }

        List<String> recentTitles = limitSanitizedTitles(cluster.titles);
        String prompt = String.join("\n",
            "Write a concise, objective 2-sentence plain-language safety advisory summary for campus/barangay authorities.",
            "Do not invent facts or assign blame. Keep it supportive, clear, and actionable.",
            "Location: " + safeField(cluster.location),
            "Category: " + safeField(cluster.category),
            "Count in last " + cluster.windowDays + " days: " + cluster.reportCount,
            "Highest Threat Level: " + (cluster.highestThreatLevel != null ? cluster.highestThreatLevel.getValue() : 1),
            "Recent report titles: " + (recentTitles.isEmpty() ? "None" : String.join("; ", recentTitles))
        );

        return callGemini(prompt, () -> fallback.summarize(cluster));
    }

    @Override
    public AirrsModels.SummaryResult summarizeOverview(AirrsModels.OverviewSummaryInput overview) {
        if (overview == null || overview.totalReports <= 0) {
            return fallback.summarizeOverview(overview);
        }

        List<String> recentTitles = limitSanitizedTitles(overview.recentTitles);
        String prompt = String.join("\n",
            "Write a concise, objective 2-sentence plain-language safety overview summary of the past "
                + overview.windowDays + " days for campus/barangay authorities.",
            "Do not invent facts, do not assign blame, and do not identify anyone.",
            "Total active reports: " + overview.totalReports,
            "Threat level counts: " + formatCountsMap(overview.threatLevelCounts),
            "Status counts: " + formatCountsMap(overview.statusCounts),
            "Recurring clusters detected: " + overview.recurringClusterCount,
            "Top locations: " + formatNamedCounts(overview.topLocations),
            "Top categories: " + formatNamedCounts(overview.topCategories),
            "Recent report titles: " + (recentTitles.isEmpty() ? "None" : String.join("; ", recentTitles))
        );

        return callGemini(prompt, () -> fallback.summarizeOverview(overview));
    }

    private AirrsModels.SummaryResult callGemini(
        String prompt,
        Supplier<AirrsModels.SummaryResult> fallbackSupplier
    ) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (isMissingOrPlaceholderKey(apiKey)) {
            return fallbackSupplier.get();
        }
        String trimmedKey = apiKey.trim();

        String model = System.getenv("GEMINI_MODEL");
        if (model == null || model.isBlank()) {
            model = DEFAULT_MODEL;
        } else {
            model = model.trim();
        }

        try {
            Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                    Map.of(
                        "parts", List.of(
                            Map.of("text", prompt)
                        )
                    )
                )
            );

            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                + URLEncoder.encode(model, StandardCharsets.UTF_8)
                + ":generateContent";

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", trimmedKey)
                .header("User-Agent", "airrs-java-webapp")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.stringify(requestBody), StandardCharsets.UTF_8))
                .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                String safeBody = resp.body() == null ? "" : resp.body().replace(trimmedKey, "[REDACTED]");
                System.out.println("Gemini HTTP " + resp.statusCode() + ": " + safeBody);
                return fallbackSupplier.get();
            }

            Map<String, Object> json = JsonUtil.parseObject(resp.body());
            List<Object> candidates = JsonUtil.asList(json.get("candidates"));
            if (candidates.isEmpty()) {
                return fallbackSupplier.get();
            }
            Map<String, Object> firstCandidate = JsonUtil.asMap(candidates.get(0));
            if (firstCandidate == null) {
                return fallbackSupplier.get();
            }
            Map<String, Object> content = JsonUtil.asMap(firstCandidate.get("content"));
            if (content == null) {
                return fallbackSupplier.get();
            }
            List<Object> parts = JsonUtil.asList(content.get("parts"));
            if (parts.isEmpty()) {
                return fallbackSupplier.get();
            }
            Map<String, Object> firstPart = JsonUtil.asMap(parts.get(0));
            String text = firstPart == null ? null : JsonUtil.asString(firstPart.get("text"));
            if (text == null || text.isBlank()) {
                return fallbackSupplier.get();
            }

            return new AirrsModels.SummaryResult(text.trim(), "gemini");
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            System.out.println("Gemini failed: " + e.getClass().getSimpleName());
            return fallbackSupplier.get();
        }
    }

    private static boolean isMissingOrPlaceholderKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return true;
        }
        String trimmed = apiKey.trim();
        return "MY_GEMINI_API_KEY".equalsIgnoreCase(trimmed)
            || "YOUR_GEMINI_API_KEY".equalsIgnoreCase(trimmed)
            || "YOUR_API_KEY".equalsIgnoreCase(trimmed);
    }

    private static List<String> limitSanitizedTitles(List<String> titles) {
        if (titles == null || titles.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String title : titles) {
            if (title != null && !title.isBlank()) {
                out.add(safeField(title));
                if (out.size() >= MAX_TITLES) {
                    break;
                }
            }
        }
        return out;
    }

    private static String safeField(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\r\\n]+", " ").trim();
    }

    private static String formatCountsMap(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return "None";
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            parts.add(safeField(entry.getKey()) + "=" + entry.getValue());
        }
        return String.join(", ", parts);
    }

    private static String formatNamedCounts(List<AirrsModels.NamedCount> items) {
        if (items == null || items.isEmpty()) {
            return "None";
        }
        List<String> parts = new ArrayList<>();
        for (AirrsModels.NamedCount item : items) {
            parts.add(safeField(item.name) + " (" + item.count + ")");
        }
        return String.join(", ", parts);
    }
}
