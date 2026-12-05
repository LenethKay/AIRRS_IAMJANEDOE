package airrs;

/**
 * Interface for summarizing recurring safety report clusters and rolling overview metrics.
 */
public interface Summarizer {
    AirrsModels.SummaryResult summarize(AirrsModels.ClusterSummaryInput cluster);

    AirrsModels.SummaryResult summarizeOverview(AirrsModels.OverviewSummaryInput overview);
}
