package airrs;

import java.util.List;

public final class AirrsConstants {
    private AirrsConstants() {
    }

    public static final List<String> INCIDENT_CATEGORIES = List.of(
        "Harassment",
        "Catcalling",
        "Threats",
        "Physical Assault",
        "Stalking",
        "Verbal Abuse",
        "Unwanted Touching / Groping",
        "Public Indecency / Exposure",
        "Voyeurism / Illegal Photo-Taking",
        "Online / Cyber Harassment",
        "Being Followed",
        "Theft / Snatching",
        "Intoxicated / Disorderly Person",
        "Suspicious Person",
        "Other"
    );

    public static final List<String> HAZARD_CATEGORIES = List.of(
        "Poor Lighting",
        "Unmonitored Area",
        "Damaged Infrastructure",
        "Slippery Surface",
        "Broken / Missing Streetlight",
        "Flooding / Drainage",
        "Open Manhole / Hole in Road",
        "Exposed Wiring",
        "Blocked Pathway / Sidewalk",
        "Stray Animals",
        "Unsafe Crossing / No Pedestrian Lane",
        "Overgrown Vegetation",
        "No CCTV / No Security Presence",
        "Other"
    );

    public static final List<String> PREDEFINED_LOCATIONS = List.of(
        // Batangas State University (Alangilan)
        "BSU Main Campus Entrance",
        "Library Walkway",
        "Campus Parking Area",
        "CICS Hallway",
        "Engineering Building Corridor",
        "Student Center",
        "BatStateU Alangilan Main Gate",
        "Alangilan Campus Oval / Grounds",
        "College of Engineering Building",
        "Student Canteen / Food Area",
        "Dormitory / Boarding Area Alley",
        // Barangays of Batangas City
        "Barangay Alangilan Main Road",
        "Alangilan",
        "Kumintang Ibaba",
        "Kumintang Ilaya",
        "Poblacion",
        "Pallocan West",
        "Pallocan East",
        "Sta. Rita Karsada",
        "Balagtas",
        "Bolbok",
        "Calicanto",
        "Cuta",
        "Gulod Labac",
        "Libjo",
        "Pinamucan",
        "San Jose Sico",
        "Sorosoro Ibaba",
        "Sorosoro Karsada",
        "Tinga Labac",
        "Wawa",
        "Dumantay",
        "Banaba",
        "Gulod Itaas",
        "Mahabang Dahilig",
        "Bucal",
        "Conde Itaas",
        "Malitam",
        "Haligue Silangan",
        // Malls / Commercial Areas
        "Near KFC / Commercial Strip",
        "SM City Batangas",
        "Robinsons Place Batangas",
        "Batangas City Public Market",
        "Capitol Site Commercial Strip",
        // Transport Hubs
        "Alangilan Waiting Shed",
        "Batangas City Grand Terminal",
        "Batangas International Port (Pier)",
        "Jeepney / Tricycle Terminal",
        "Bus Stop / Waiting Shed",
        // Schools and Public Places
        "Batangas City Plaza Mabini",
        "Batangas Provincial Capitol Grounds",
        "Batangas Medical Center Area",
        "Lyceum of the Philippines University-Batangas Area",
        "University of Batangas Area",
        "Public Park / Basketball Court",
        // Other
        "Other (specify in landmark)"
    );
}
