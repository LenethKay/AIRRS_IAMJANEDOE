package airrs;

import java.util.Locale;

/**
 * Deterministic fallback summarizer so pattern summaries never fail if AI is offline.
 */
public class TemplateSummarizer implements Summarizer {
    @Override
    public AirrsModels.SummaryResult summarize(AirrsModels.ClusterSummaryInput cluster) {
        String levelText;
        if (cluster.highestThreatLevel == ThreatLevel.HIGH) {
            levelText = "high-priority safety review";
        } else if (cluster.highestThreatLevel == ThreatLevel.MEDIUM) {
            levelText = "elevated monitoring and patrol presence";
        } else {
            levelText = "preventive maintenance and inspection";
        }

        String text = cluster.reportCount + " "
            + cluster.category.toLowerCase(Locale.ROOT)
            + " reports were recorded at " + cluster.location
            + " within the past " + cluster.windowDays
            + " days. This recurring pattern indicates a need for "
            + levelText + " by the responsible office.";

        return new AirrsModels.SummaryResult(text, "template");
    }

    @Override
    public AirrsModels.SummaryResult summarizeOverview(AirrsModels.OverviewSummaryInput overview) {
        if (overview == null || overview.totalReports <= 0) {
            int days = overview == null ? 30 : overview.windowDays;
            String text = "No active safety reports were recorded within the past " + days
                + " days. Routine monitoring and preventive safety patrols remain recommended.";
            return new AirrsModels.SummaryResult(text, "template");
        }

        int high = overview.threatLevelCounts.getOrDefault("Level 3", 0);
        int medium = overview.threatLevelCounts.getOrDefault("Level 2", 0);
        int received = overview.statusCounts.getOrDefault(ReportStatus.RECEIVED.getLabel(), 0);
        int underReview = overview.statusCounts.getOrDefault(ReportStatus.UNDER_REVIEW.getLabel(), 0);
        int pending = received + underReview;

        String firstSentence = overview.totalReports + " active report"
            + (overview.totalReports == 1 ? " was" : "s were")
            + " recorded in the past " + overview.windowDays + " days ("
            + high + " high-threat, " + medium + " medium-threat, " + pending
            + " pending review) with " + overview.recurringClusterCount
            + " recurring cluster" + (overview.recurringClusterCount == 1 ? "" : "s") + ".";

        String topLocation = overview.topLocations.isEmpty()
            ? "reported areas"
            : overview.topLocations.get(0).name + " (" + overview.topLocations.get(0).count + ")";
        String topCategory = overview.topCategories.isEmpty()
            ? "safety concerns"
            : overview.topCategories.get(0).name.toLowerCase(Locale.ROOT)
                + " (" + overview.topCategories.get(0).count + ")";

        String secondSentence = "Activity is concentrated in " + topLocation
            + " and led by " + topCategory
            + ", indicating where authority follow-up and patrol visibility should be prioritized.";

        return new AirrsModels.SummaryResult(firstSentence + " " + secondSentence, "template");
    }
}
