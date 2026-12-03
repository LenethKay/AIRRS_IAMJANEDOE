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
}
