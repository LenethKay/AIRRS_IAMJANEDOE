package airrs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RuleBasedClassifier uses polymorphic Report.getBaseScore(), keyword weights,
 * location risk context, and recurrence count to produce an explainable ThreatLevel.
 */
public class RuleBasedClassifier implements ThreatClassifier {
    private static final class KeywordWeight {
        final String keyword;
        final int weight;
        final String label;

        KeywordWeight(String keyword, int weight, String label) {
            this.keyword = keyword;
            this.weight = weight;
            this.label = label;
        }
    }

    private final List<KeywordWeight> keywordWeights = List.of(
        new KeywordWeight("weapon", 30, "Weapon mention"),
        new KeywordWeight("knife", 30, "Weapon mention"),
        new KeywordWeight("assault", 28, "Physical assault indicator"),
        new KeywordWeight("grabbed", 25, "Physical contact indicator"),
        new KeywordWeight("threat", 22, "Explicit threat indicator"),
        new KeywordWeight("kill", 30, "Severe violence indicator"),
        new KeywordWeight("followed", 18, "Following / stalking indicator"),
        new KeywordWeight("stalking", 20, "Stalking indicator"),
        new KeywordWeight("cornered", 22, "Restricted escape indicator"),
        new KeywordWeight("unwanted", 12, "Unwanted conduct indicator"),
        new KeywordWeight("exposed wire", 22, "Live electrical risk"),
        new KeywordWeight("spark", 20, "Electrical spark risk"),
        new KeywordWeight("dark", 10, "Low-visibility environment"),
        new KeywordWeight("unlit", 10, "Unlit area risk"),
        new KeywordWeight("alone", 10, "Isolated target vulnerability"),
        new KeywordWeight("evening", 8, "Low-visibility hours"),
        new KeywordWeight("night", 8, "Nighttime risk"),
        new KeywordWeight("grop", 26, "Unwanted physical contact"),
        new KeywordWeight("manhole", 18, "Open road hazard"),
        new KeywordWeight("snatch", 20, "Theft / snatching indicator"),
        new KeywordWeight("intoxicated", 14, "Disorderly person signal")
    );

    private static final int HIGH_THRESHOLD = 70;
    private static final int MEDIUM_THRESHOLD = 40;
    private String lastExplanation = "Awaiting classification.";

    @Override
    public AirrsModels.ThreatAssessment classify(Report report, int recentClusterCount) {
        int clusterCount = Math.max(1, recentClusterCount);
        List<AirrsModels.ThreatFactor> factors = new ArrayList<>();

        int baseScore = report.getBaseScore();
        factors.add(new AirrsModels.ThreatFactor(
            report.getCategory() + " base score",
            baseScore,
            "Polymorphic baseline score for " + report.getCategory() + "."
        ));

        int totalScore = baseScore;
        String text = (report.getTitle() + " " + report.getDescription()).toLowerCase(Locale.ROOT);

        List<String> matchedKeywords = new ArrayList<>();
        int keywordPoints = 0;
        for (KeywordWeight entry : keywordWeights) {
            if (text.contains(entry.keyword)) {
                keywordPoints += entry.weight;
                matchedKeywords.add(entry.label + " (+" + entry.weight + ")");
            }
        }

        if (keywordPoints > 0) {
            int cappedKeywordPoints = Math.min(keywordPoints, 45);
            totalScore += cappedKeywordPoints;
            factors.add(new AirrsModels.ThreatFactor(
                "Keyword risk signals",
                cappedKeywordPoints,
                String.join(", ", matchedKeywords)
            ));
        }

        String locationLower = report.getLocation().toLowerCase(Locale.ROOT);
        if (locationLower.contains("parking")
            || locationLower.contains("waiting shed")
            || locationLower.contains("walkway")
            || locationLower.contains("entrance")
            || locationLower.contains("gate")
            || locationLower.contains("terminal")
            || locationLower.contains("port")
            || locationLower.contains("market")
            || locationLower.contains("alley")) {
            totalScore += 10;
            factors.add(new AirrsModels.ThreatFactor(
                "High-footfall / transit area",
                10,
                report.getLocation() + " is a primary transit or perimeter zone."
            ));
        }

        if (clusterCount >= 3) {
            int recurrenceBonus = Math.min((clusterCount - 1) * 7, 25);
            totalScore += recurrenceBonus;
            factors.add(new AirrsModels.ThreatFactor(
                "Recurrence pattern bonus",
                recurrenceBonus,
                clusterCount + " similar reports recorded in this area within 30 days."
            ));
        }

        ThreatLevel level = ThreatLevel.LOW;
        if (totalScore >= HIGH_THRESHOLD) {
            level = ThreatLevel.HIGH;
        } else if (totalScore >= MEDIUM_THRESHOLD) {
            level = ThreatLevel.MEDIUM;
        }

        List<String> factorLabels = new ArrayList<>();
        for (AirrsModels.ThreatFactor f : factors) {
            factorLabels.add(f.label + " (+" + f.points + ")");
        }

        String summary = "Assigned " + level.getLabel()
            + " (score " + totalScore + "/100): "
            + String.join(" · ", factorLabels) + ".";
        this.lastExplanation = summary;

        return new AirrsModels.ThreatAssessment(
            level,
            Math.min(totalScore, 100),
            summary,
            factors
        );
    }

    @Override
    public String explain() {
        return lastExplanation;
    }
}
