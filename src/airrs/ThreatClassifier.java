package airrs;

/**
 * Strategy interface for explainable threat classification.
 */
public interface ThreatClassifier {
    AirrsModels.ThreatAssessment classify(Report report, int recentClusterCount);

    String explain();
}
