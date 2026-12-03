package airrs;

import java.util.Map;

/**
 * Environmental safety hazards (Poor Lighting, Unmonitored Area, Damaged Infrastructure, etc.).
 */
public class HazardReport extends Report {
    private final String hazardType;

    public HazardReport(InitProps props, String hazardType) {
        super(props);
        if (hazardType == null || hazardType.trim().isEmpty()) {
            throw new InvalidReportException("Please select a hazard type.");
        }
        this.hazardType = hazardType.trim();
    }

    @Override
    public ReportType getType() {
        return ReportType.HAZARD;
    }

    @Override
    public String getCategory() {
        return hazardType;
    }

    @Override
    public int getBaseScore() {
        return switch (hazardType) {
            case "Exposed Wiring", "Electrical Hazard" -> 55;
            case "Open Manhole / Hole in Road" -> 52;
            case "Flooding / Drainage", "Flooding / Water Leakage" -> 45;
            case "Damaged Infrastructure" -> 44;
            case "Broken / Missing Streetlight", "Unsafe Crossing / No Pedestrian Lane" -> 42;
            case "Poor Lighting", "Unmonitored Area", "No CCTV / No Security Presence" -> 40;
            case "Slippery Surface" -> 32;
            case "Blocked Pathway / Sidewalk", "Obstructed Pathway" -> 28;
            case "Stray Animals" -> 25;
            case "Overgrown Vegetation" -> 22;
            default -> 20;
        };
    }

    @Override
    public Map<String, Object> getAuthorityView(int recurrenceCount) {
        Map<String, Object> m = super.getAuthorityView(recurrenceCount);
        m.put("hazardType", hazardType);
        return m;
    }

    @Override
    public Map<String, Object> toJSONRecord() {
        Map<String, Object> m = super.toJSONRecord();
        m.put("hazardType", hazardType);
        return m;
    }
}
