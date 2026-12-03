package airrs;

/**
 * Interface for summarizing recurring safety report clusters.
 */
public interface Summarizer {
    AirrsModels.SummaryResult summarize(AirrsModels.ClusterSummaryInput cluster);
}
