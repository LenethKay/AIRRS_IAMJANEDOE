package airrs;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Thread-safe repository for AIRRS reports, corroboration/flag tracking,
 * role-based staff accounts, moderation audit logs, and JSON persistence.
 */
public class ReportRepository {
    private static final Set<String> SEEDED_USERNAMES = Set.of(
        "campus.security",
        "gad.office",
        "barangay.vaw",
        "airrs.admin"
    );

    private static final Pattern DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern TIME_PATTERN = Pattern.compile(
        "^([01]\\d|2[0-3]):[0-5]\\d(\\s?(AM|PM))?$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern DATA_IMAGE_PATTERN = Pattern.compile(
        "^data:image/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$"
    );
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._-]{3,32}$");

    private final List<Report> reports = new ArrayList<>();
    private final Map<String, Report> codeIndex = new HashMap<>();
    private final Map<String, Set<String>> corroborationSessions = new HashMap<>();
    private final Map<String, Set<String>> flagSessions = new HashMap<>();
    private final Map<String, User> users = new LinkedHashMap<>();
    private final List<AirrsModels.ModerationLogDTO> moderationLogs = new ArrayList<>();

    private static final long AI_COOLDOWN_MS = 10_000L;

    private final PrivacyFilter privacyFilter = new PrivacyFilter();
    private final ThreatClassifier classifier = new RuleBasedClassifier();
    private final PatternAnalyzer patternAnalyzer;
    private final Summarizer advisorySummarizer;
    private final Map<String, Long> lastAiRequestMsByUser = new HashMap<>();
    private final Path storePath;

    public ReportRepository() {
        this(true, resolveDefaultStorePath(), new TemplateSummarizer(), new TemplateSummarizer());
    }

    public ReportRepository(Summarizer advisorySummarizer) {
        this(true, resolveDefaultStorePath(), advisorySummarizer, new TemplateSummarizer());
    }

    public ReportRepository(Summarizer advisorySummarizer, Summarizer clusterSummarizer) {
        this(true, resolveDefaultStorePath(), advisorySummarizer, clusterSummarizer);
    }

    public ReportRepository(boolean persistToDisk, Path customStorePath) {
        this(persistToDisk, customStorePath, new TemplateSummarizer(), new TemplateSummarizer());
    }

    public ReportRepository(
        boolean persistToDisk,
        Path customStorePath,
        Summarizer advisorySummarizer,
        Summarizer clusterSummarizer
    ) {
        this.storePath = persistToDisk ? customStorePath : null;
        this.advisorySummarizer = advisorySummarizer != null ? advisorySummarizer : new TemplateSummarizer();
        this.patternAnalyzer = new PatternAnalyzer(
            30,
            3,
            clusterSummarizer != null ? clusterSummarizer : new TemplateSummarizer()
        );
        seedUsers();
        boolean loaded = loadFromDisk();
        if (!loaded) {
            seedDemoReports();
            saveToDisk();
        }
    }

    private static Path resolveDefaultStorePath() {
        if (Files.exists(Path.of("..", "server.ts"))) {
            return Path.of("..", "data", "airrs-java-store.json").normalize();
        }
        return Path.of("data", "airrs-java-store.json").normalize();
    }

    public static String routeOfficeByLocation(String location, ReportType type) {
        String loc = location == null ? "" : location.toLowerCase(Locale.ROOT);
        boolean isBsuCampus = loc.contains("bsu")
            || loc.contains("batstateu")
            || loc.contains("alangilan campus")
            || loc.contains("library")
            || loc.contains("cics")
            || loc.contains("engineering")
            || loc.contains("student")
            || loc.contains("campus parking")
            || loc.contains("dormitory");

        if (isBsuCampus) {
            if (type == ReportType.HAZARD) {
                return "BSU Campus Security & Facilities";
            }
            if (loc.contains("cics")
                || loc.contains("library")
                || loc.contains("student")
                || loc.contains("dormitory")) {
                return "BSU GAD Office & Campus Security";
            }
            return "BSU Campus Security Office";
        }

        if (loc.contains("alangilan") || loc.contains("kfc") || loc.contains("waiting shed")) {
            return type == ReportType.INCIDENT
                ? "Barangay Alangilan VAW Desk"
                : "Barangay Alangilan Safety & Engineering";
        }

        if (loc.contains("sm city")
            || loc.contains("robinsons")
            || loc.contains("terminal")
            || loc.contains("port")
            || loc.contains("market")
            || loc.contains("plaza")
            || loc.contains("capitol")
            || loc.contains("medical")
            || loc.contains("lyceum")
            || loc.contains("university of batangas")) {
            return type == ReportType.INCIDENT
                ? "Batangas City PNP Women & Children Desk"
                : "Batangas City Engineering & Public Safety Office";
        }

        return type == ReportType.INCIDENT
            ? "Batangas City Barangay VAW & PNP Desk"
            : "Batangas City Barangay Safety & Engineering";
    }

    private void seedUsers() {
        String defaultAuthorityPass = System.getenv("AUTHORITY_PASSCODE");
        if (defaultAuthorityPass == null || defaultAuthorityPass.isBlank()) {
            defaultAuthorityPass = "AirrsAuthority!2026";
        }
        String defaultAdminPass = System.getenv("ADMIN_PASSCODE");
        if (defaultAdminPass == null || defaultAdminPass.isBlank()) {
            defaultAdminPass = "AirrsAdmin!2026";
        }

        String[][] authSeeds = {
            {
                "auth-campus-sec",
                "campus.security",
                "Officer Elena Ramos",
                "BSU Campus Security Office",
                "BSU Main Campus Perimeter & Facilities"
            },
            {
                "auth-gad",
                "gad.office",
                "Dr. Clarisse Mendoza",
                "BSU GAD Office",
                "Campus Safe Spaces & Student Support"
            },
            {
                "auth-vaw",
                "barangay.vaw",
                "Desk Officer Marites Cruz",
                "Barangay Alangilan VAW Desk",
                "Barangay Alangilan & Commercial Strip"
            }
        };

        for (String[] row : authSeeds) {
            Authority auth = new Authority(
                row[0],
                row[1],
                row[2],
                SecurityUtil.hashPassword(defaultAuthorityPass),
                row[3],
                row[4],
                true
            );
            users.put(auth.getUsername(), auth);
        }

        Admin admin = new Admin(
            "admin-airrs-1",
            "airrs.admin",
            "System Moderator",
            SecurityUtil.hashPassword(defaultAdminPass),
            true
        );
        users.put(admin.getUsername(), admin);
    }

    private static final class DemoSeed {
        final String code;
        final ReportType type;
        final String category;
        final String title;
        final String location;
        final String date;
        final String time;
        final String desc;
        final int daysAgo;
        final ReportStatus status;
        final String publicNote;
        final int corroborations;
        final int flagCount;
        final List<String> flagReasons;
        final String offenderNotes;

        DemoSeed(
            String code,
            ReportType type,
            String category,
            String title,
            String location,
            String date,
            String time,
            String desc,
            int daysAgo,
            ReportStatus status,
            String publicNote,
            int corroborations,
            int flagCount,
            List<String> flagReasons,
            String offenderNotes
        ) {
            this.code = code;
            this.type = type;
            this.category = category;
            this.title = title;
            this.location = location;
            this.date = date;
            this.time = time;
            this.desc = desc;
            this.daysAgo = daysAgo;
            this.status = status;
            this.publicNote = publicNote;
            this.corroborations = corroborations;
            this.flagCount = flagCount;
            this.flagReasons = flagReasons;
            this.offenderNotes = offenderNotes;
        }
    }

    private void seedDemoReports() {
        Instant now = Instant.now();
        List<DemoSeed> demoEntries = List.of(
            new DemoSeed(
                "AIR-2026-00001",
                ReportType.INCIDENT,
                "Harassment",
                "Uncomfortable Encounter Near the Campus Entrance",
                "BSU Main Campus Entrance",
                "2026-11-24",
                "09:15 AM",
                "An individual was reportedly making unwanted comments toward students passing through the campus entrance. The behavior made some students uncomfortable, particularly those walking alone. Reported to encourage appropriate attention to the area.",
                3,
                ReportStatus.UNDER_REVIEW,
                "The reported concern is currently being assessed by BSU Campus Security and the GAD Office.",
                8,
                0,
                List.of(),
                "Witnesses noted a male loitering near the outer pedestrian gate wearing a dark jacket."
            ),
            new DemoSeed(
                "AIR-2026-00002",
                ReportType.HAZARD,
                "Poor Lighting",
                "Poor Lighting Along the Library Walkway",
                "Library Walkway",
                "2026-11-23",
                "07:40 PM",
                "The walkway near the library has insufficient lighting during evening hours. Several sections appear completely dark, making it difficult for pedestrians to see their surroundings clearly.",
                4,
                ReportStatus.ACTION_TAKEN,
                "Facilities team has inspected two non-functional lamp posts and scheduled bulb replacement.",
                15,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00003",
                ReportType.INCIDENT,
                "Catcalling",
                "Catcalling Reported Outside Commercial Strip",
                "Near KFC / Commercial Strip",
                "2026-11-22",
                "06:08 PM",
                "Multiple commuters walking toward the waiting area experienced persistent whistling and unwanted remarks from a group standing near the sidewalk.",
                5,
                ReportStatus.RECEIVED,
                "Routed to Barangay Alangilan VAW Desk for evening tanod visibility.",
                6,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00004",
                ReportType.HAZARD,
                "Poor Lighting",
                "Flickering Streetlight Behind Library Annex",
                "Library Walkway",
                "2026-11-18",
                "08:15 PM",
                "Another lamp post along the library walkway goes completely dark after 7 PM, leaving the corner blind.",
                9,
                ReportStatus.UNDER_REVIEW,
                "Linked with Library Walkway lighting maintenance batch.",
                5,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00005",
                ReportType.HAZARD,
                "Poor Lighting",
                "Unlit Side Path Between Library and Gazebo",
                "Library Walkway",
                "2026-11-14",
                "07:10 PM",
                "Evening students exiting review sessions have to use phone flashlights along the narrow path near the library hedges.",
                13,
                ReportStatus.RESOLVED,
                "Temporary floodlight installed while permanent wiring repair completes.",
                11,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00006",
                ReportType.INCIDENT,
                "Harassment",
                "Followed and Cornered Near Main Gate Turnstile",
                "BSU Main Campus Entrance",
                "2026-11-19",
                "06:50 PM",
                "Someone repeatedly followed a lone student from the waiting shed to the campus entrance and refused to step back until a guard approached.",
                8,
                ReportStatus.UNDER_REVIEW,
                "CCTV footage from Gate 1 is under review by security personnel.",
                12,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00007",
                ReportType.INCIDENT,
                "Harassment",
                "Persistent Unwanted Remarks at Campus Entrance",
                "BSU Main Campus Entrance",
                "2026-11-12",
                "05:35 PM",
                "A bystander near the main entrance repeatedly shouted unwanted personal comments at students waiting for rides.",
                15,
                ReportStatus.ACTION_TAKEN,
                "Additional evening guard stationed at Main Gate crossing from 5 PM to 8 PM.",
                9,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00008",
                ReportType.INCIDENT,
                "Harassment",
                "Intrusive Recording Near Entrance Pedestrian Lane",
                "BSU Main Campus Entrance",
                "2026-11-08",
                "04:45 PM",
                "An unidentified person aimed a phone camera closely at passing students near the entrance lane and followed one student briefly.",
                19,
                ReportStatus.UNDER_REVIEW,
                "Incident logged with Campus Security and GAD Office.",
                7,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00009",
                ReportType.INCIDENT,
                "Catcalling",
                "Repeated Catcalling Near Campus Parking Area",
                "Campus Parking Area",
                "2026-11-21",
                "05:50 PM",
                "Two riders parked near the perimeter repeatedly whistled and made unwanted remarks toward students walking alone across the parking lot.",
                6,
                ReportStatus.RECEIVED,
                "Your report has been received and queued for Campus Security patrol.",
                4,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00010",
                ReportType.INCIDENT,
                "Catcalling",
                "Evening Catcalling Incident in Parking Lot Row B",
                "Campus Parking Area",
                "2026-11-16",
                "06:20 PM",
                "Unwanted verbal remarks directed at students leaving late laboratory classes.",
                11,
                ReportStatus.UNDER_REVIEW,
                "Security roving schedule updated for Parking Area Row B.",
                5,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00011",
                ReportType.INCIDENT,
                "Catcalling",
                "Verbal Harassment Near Parking Exit",
                "Campus Parking Area",
                "2026-11-10",
                "06:10 PM",
                "Passing students reported repeated catcalling from loiterers beside the parking exit.",
                17,
                ReportStatus.RECEIVED,
                "Added to Campus Parking Area recurrence monitoring.",
                3,
                0,
                List.of(),
                null
            ),
            new DemoSeed(
                "AIR-2026-00012",
                ReportType.HAZARD,
                "Unmonitored Area",
                "Unmonitored Blind Corner Behind Engineering Building",
                "Engineering Building Corridor",
                "2026-11-15",
                "07:05 PM",
                "The back corridor near the stairwell has no CCTV visibility and minimal foot traffic after 6 PM.",
                12,
                ReportStatus.RESOLVED,
                "Convex mirror and additional LED fixture mounted.",
                10,
                1,
                List.of("Duplicate of earlier maintenance request — verify if still active"),
                null
            )
        );

        for (DemoSeed item : demoEntries) {
            String codeHash = SecurityUtil.hashTrackingCode(item.code);
            PrivacyFilter.SanitizeResult san = privacyFilter.sanitize(item.desc);
            String createdAt = now.minus(item.daysAgo, ChronoUnit.DAYS).toString();

            Report.InitProps props = new Report.InitProps();
            props.reportId = "rep-" + item.code.toLowerCase(Locale.ROOT);
            props.codeHash = codeHash;
            props.trackingPrefix = item.code;
            props.title = item.title;
            props.description = san.sanitized;
            props.location = item.location;
            props.incidentDate = item.date;
            props.incidentTime = item.time;
            props.assignedOffice = routeOfficeByLocation(item.location, item.type);
            props.maskedEntitiesCount = san.maskedCount;
            props.createdAt = createdAt;
            props.updatedAt = createdAt;
            props.status = item.status;
            props.publicNote = item.publicNote;
            props.corroborations = item.corroborations;
            props.flagCount = item.flagCount;
            props.flagReasons = new ArrayList<>(item.flagReasons);

            Report report = item.type == ReportType.INCIDENT
                ? new IncidentReport(props, item.category, item.offenderNotes)
                : new HazardReport(props, item.category);

            reports.add(report);
            codeIndex.put(codeHash, report);
        }

        // Second pass classification with full recurrence counts
        for (Report report : reports) {
            int clusterCount = patternAnalyzer.countMatchingInWindow(
                reports,
                report.getLocation(),
                report.getCategory()
            );
            AirrsModels.ThreatAssessment assessment = classifier.classify(report, clusterCount);
            report.applyThreatAssessment(assessment);
        }

        // Seed one historical moderation record so Admin Moderation History is populated
        moderationLogs.add(new AirrsModels.ModerationLogDTO(
            "mod-seed-1",
            "rep-seed-removed",
            "Unverified Rumor Post Near Waiting Shed",
            "Other",
            "Alangilan Waiting Shed",
            ModerationAction.REMOVE,
            "System Moderator",
            "Confirmed fabricated spam submission containing personal targeting.",
            4,
            now.minus(2, ChronoUnit.DAYS).toString()
        ));
    }

    private boolean loadFromDisk() {
        if (storePath == null || !Files.exists(storePath)) {
            return false;
        }
        try {
            String raw = Files.readString(storePath, StandardCharsets.UTF_8);
            Map<String, Object> parsed = JsonUtil.parseObject(raw);
            List<Object> rawReports = JsonUtil.asList(parsed.get("reports"));
            if (rawReports.isEmpty()) {
                return false;
            }

            for (Object obj : rawReports) {
                Map<String, Object> rec = JsonUtil.asMap(obj);
                if (rec == null) continue;

                ReportType type = ReportType.fromString(JsonUtil.asString(rec.get("type"), "INCIDENT"));
                Report.InitProps props = new Report.InitProps();
                props.reportId = JsonUtil.asString(rec.get("reportId"));
                props.codeHash = JsonUtil.asString(rec.get("codeHash"));
                props.trackingPrefix = JsonUtil.asString(rec.get("trackingPrefix"));
                props.title = JsonUtil.asString(rec.get("title"));
                props.description = JsonUtil.asString(rec.get("description"));
                props.location = JsonUtil.asString(rec.get("location"));
                props.landmarkNote = JsonUtil.asString(rec.get("landmarkNote"));
                props.incidentDate = JsonUtil.asString(rec.get("incidentDate"));
                props.incidentTime = JsonUtil.asString(rec.get("incidentTime"));
                props.assignedOffice = JsonUtil.asString(rec.get("assignedOffice"));
                props.maskedEntitiesCount = JsonUtil.asInt(rec.get("maskedEntitiesCount"), 0);
                props.evidence = AirrsModels.EvidenceAttachment.fromMap(JsonUtil.asMap(rec.get("evidence")));
                props.createdAt = JsonUtil.asString(rec.get("createdAt"));
                props.updatedAt = JsonUtil.asString(rec.get("updatedAt"));
                props.status = ReportStatus.fromString(JsonUtil.asString(rec.get("status"), "Received"));
                props.publicNote = JsonUtil.asString(rec.get("publicNote"));
                props.corroborations = JsonUtil.asInt(rec.get("corroborations"), 0);
                props.flagCount = JsonUtil.asInt(rec.get("flagCount"), 0);
                props.flagReasons = JsonUtil.asStringList(rec.get("flagReasons"));
                props.hiddenFromFeed = JsonUtil.asBoolean(rec.get("hiddenFromFeed"), false);
                props.threatLevel = ThreatLevel.fromInt(JsonUtil.asInt(rec.get("threatLevel"), 1));
                props.threatExplanation = JsonUtil.asString(rec.get("threatExplanation"), "");

                List<AirrsModels.ThreatFactor> factors = new ArrayList<>();
                for (Object factorObj : JsonUtil.asList(rec.get("threatFactors"))) {
                    Map<String, Object> fMap = JsonUtil.asMap(factorObj);
                    if (fMap != null) {
                        factors.add(AirrsModels.ThreatFactor.fromMap(fMap));
                    }
                }
                props.threatFactors = factors;
                props.overriddenBy = JsonUtil.asString(rec.get("overriddenBy"));
                props.overrideReason = JsonUtil.asString(rec.get("overrideReason"));

                String category = JsonUtil.asString(rec.get("category"), "Other");
                String offenderNotes = JsonUtil.asString(rec.get("offenderNotes"));
                Report report = type == ReportType.INCIDENT
                    ? new IncidentReport(props, category, offenderNotes)
                    : new HazardReport(props, category);

                reports.add(report);
                codeIndex.put(report.getCodeHash(), report);
            }

            for (Object logObj : JsonUtil.asList(parsed.get("moderationLogs"))) {
                Map<String, Object> logMap = JsonUtil.asMap(logObj);
                if (logMap != null) {
                    moderationLogs.add(AirrsModels.ModerationLogDTO.fromMap(logMap));
                }
            }

            for (Object uObj : JsonUtil.asList(parsed.get("extraUsers"))) {
                Map<String, Object> uMap = JsonUtil.asMap(uObj);
                if (uMap == null) continue;
                String roleStr = JsonUtil.asString(uMap.get("role"), "");
                String uname = JsonUtil.asString(uMap.get("username"), "");
                if ("AUTHORITY".equals(roleStr) && !uname.isBlank() && !users.containsKey(uname)) {
                    Authority auth = new Authority(
                        JsonUtil.asString(uMap.get("userId"), "auth-custom"),
                        uname,
                        JsonUtil.asString(uMap.get("displayName"), "Authority Officer"),
                        JsonUtil.asString(uMap.get("passwordHash"), ""),
                        JsonUtil.asString(uMap.get("agency"), "Safety Office"),
                        JsonUtil.asString(uMap.get("jurisdiction"), "Campus"),
                        JsonUtil.asBoolean(uMap.get("active"), true)
                    );
                    users.put(auth.getUsername(), auth);
                }
            }

            Map<String, Object> activeOverrides = JsonUtil.asMap(parsed.get("userActiveOverrides"));
            if (activeOverrides != null) {
                for (Map.Entry<String, Object> entry : activeOverrides.entrySet()) {
                    User u = users.get(entry.getKey());
                    if (u != null) {
                        u.setActive(JsonUtil.asBoolean(entry.getValue(), true));
                    }
                }
            }

            Map<String, Object> corMap = JsonUtil.asMap(parsed.get("corroborations"));
            if (corMap != null) {
                for (Map.Entry<String, Object> entry : corMap.entrySet()) {
                    corroborationSessions.put(
                        entry.getKey(),
                        new LinkedHashSet<>(JsonUtil.asStringList(entry.getValue()))
                    );
                }
            }

            Map<String, Object> flagMap = JsonUtil.asMap(parsed.get("flagSessions"));
            if (flagMap != null) {
                for (Map.Entry<String, Object> entry : flagMap.entrySet()) {
                    flagSessions.put(
                        entry.getKey(),
                        new LinkedHashSet<>(JsonUtil.asStringList(entry.getValue()))
                    );
                }
            }

            return !reports.isEmpty();
        } catch (Exception e) {
            reports.clear();
            codeIndex.clear();
            moderationLogs.clear();
            return false;
        }
    }

    private void saveToDisk() {
        if (storePath == null) return;
        try {
            Path parent = storePath.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }

            List<Map<String, Object>> reportRecords = new ArrayList<>();
            for (Report r : reports) {
                reportRecords.add(r.toJSONRecord());
            }

            List<Map<String, Object>> modRecords = new ArrayList<>();
            for (AirrsModels.ModerationLogDTO log : moderationLogs) {
                modRecords.add(log.toMap());
            }

            List<Map<String, Object>> extraUsers = new ArrayList<>();
            Map<String, Object> userActiveOverrides = new LinkedHashMap<>();
            for (User u : users.values()) {
                userActiveOverrides.put(u.getUsername(), u.isActive());
                if (!SEEDED_USERNAMES.contains(u.getUsername()) && u instanceof Authority auth) {
                    Map<String, Object> uMap = new LinkedHashMap<>();
                    uMap.put("userId", auth.getId());
                    uMap.put("username", auth.getUsername());
                    uMap.put("displayName", auth.getDisplayName());
                    uMap.put("passwordHash", auth.getPasswordHash());
                    uMap.put("role", auth.getRole().name());
                    uMap.put("agency", auth.getAgency());
                    uMap.put("jurisdiction", auth.getJurisdiction());
                    uMap.put("active", auth.isActive());
                    extraUsers.add(uMap);
                }
            }

            Map<String, Object> corMap = new LinkedHashMap<>();
            for (Map.Entry<String, Set<String>> entry : corroborationSessions.entrySet()) {
                corMap.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }

            Map<String, Object> flagMap = new LinkedHashMap<>();
            for (Map.Entry<String, Set<String>> entry : flagSessions.entrySet()) {
                flagMap.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("reports", reportRecords);
            payload.put("moderationLogs", modRecords);
            payload.put("extraUsers", extraUsers);
            payload.put("userActiveOverrides", userActiveOverrides);
            payload.put("corroborations", corMap);
            payload.put("flagSessions", flagMap);

            Path tmpPath = Path.of(storePath.toString() + ".tmp");
            Files.writeString(tmpPath, JsonUtil.stringify(payload), StandardCharsets.UTF_8);
            Files.move(tmpPath, storePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ignored) {
            // Non-fatal storage warning in read-only environments
        }
    }

    private String generateUniqueTrackingCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            int num = SecurityUtil.randomInt(10000, 99999);
            String code = "AIR-2026-" + num;
            String hash = SecurityUtil.hashTrackingCode(code);
            if (!codeIndex.containsKey(hash)) {
                return code;
            }
        }
        String suffix = SecurityUtil.randomHex(3).toUpperCase(Locale.ROOT);
        return "AIR-2026-" + suffix;
    }

    public synchronized Map<String, Object> createReport(Map<String, Object> body) {
        String rawType = JsonUtil.asString(body.get("type"), "");
        ReportType type;
        if ("INCIDENT".equalsIgnoreCase(rawType)) {
            type = ReportType.INCIDENT;
        } else if ("HAZARD".equalsIgnoreCase(rawType)) {
            type = ReportType.HAZARD;
        } else {
            throw new InvalidReportException("Report type must be INCIDENT or HAZARD.");
        }

        String cleanRawTitle = JsonUtil.asString(body.get("title"), "").trim();
        String cleanRawDesc = JsonUtil.asString(body.get("description"), "").trim();
        if (cleanRawTitle.length() < 4 || cleanRawTitle.length() > 160) {
            throw new InvalidReportException("Report title must be between 4 and 160 characters long.");
        }
        if (cleanRawDesc.length() < 15 || cleanRawDesc.length() > 4000) {
            throw new InvalidReportException("Description must be between 15 and 4000 characters long.");
        }

        String category = JsonUtil.asString(body.get("category"), "");
        List<String> allowedCategories = type == ReportType.INCIDENT
            ? AirrsConstants.INCIDENT_CATEGORIES
            : AirrsConstants.HAZARD_CATEGORIES;
        if (!allowedCategories.contains(category)) {
            throw new InvalidReportException("Please select a valid category for this report type.");
        }

        String location = JsonUtil.asString(body.get("location"), "");
        if (!AirrsConstants.PREDEFINED_LOCATIONS.contains(location)) {
            throw new InvalidReportException("Please select a predefined campus or community location.");
        }

        String incidentDate = JsonUtil.asString(body.get("incidentDate"), "");
        if (!DATE_PATTERN.matcher(incidentDate).matches()) {
            throw new InvalidReportException("Please provide a valid incident date (YYYY-MM-DD).");
        }
        LocalDate parsedDate;
        try {
            parsedDate = LocalDate.parse(incidentDate);
        } catch (DateTimeParseException e) {
            throw new InvalidReportException("Please provide a valid calendar date.");
        }
        LocalDate maxAllowed = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        if (parsedDate.isAfter(maxAllowed)) {
            throw new InvalidReportException("Date of incident cannot be in the future.");
        }

        String incidentTime = JsonUtil.asString(body.get("incidentTime"), "").trim();
        if (!TIME_PATTERN.matcher(incidentTime).matches()) {
            throw new InvalidReportException("Please provide a valid incident time.");
        }

        String landmarkNote = JsonUtil.asString(body.get("landmarkNote"));
        if (landmarkNote != null && landmarkNote.trim().length() > 200) {
            throw new InvalidReportException("Landmark note must be 200 characters or fewer.");
        }

        String offenderNotes = JsonUtil.asString(body.get("offenderNotes"));
        if (offenderNotes != null && offenderNotes.trim().length() > 1000) {
            throw new InvalidReportException("Private authority notes must be 1000 characters or fewer.");
        }

        AirrsModels.EvidenceAttachment safeEvidence = null;
        Map<String, Object> rawEv = JsonUtil.asMap(body.get("evidence"));
        if (rawEv != null) {
            long sizeBytes = JsonUtil.asLong(rawEv.get("sizeBytes"), 0L);
            if (sizeBytes < 0 || sizeBytes > 3145728L) {
                throw new InvalidReportException("Supporting evidence attachment must be 3 MB or smaller.");
            }
            String rawPreview = JsonUtil.asString(rawEv.get("previewDataUrl"));
            String safePreview = (rawPreview != null && DATA_IMAGE_PATTERN.matcher(rawPreview).matches())
                ? rawPreview
                : null;
            String fileName = JsonUtil.asString(rawEv.get("fileName"), "attachment").trim();
            if (fileName.length() > 255) fileName = fileName.substring(0, 255);
            if (fileName.isEmpty()) fileName = "attachment";
            String mimeType = JsonUtil.asString(rawEv.get("mimeType"), "application/octet-stream").trim();
            if (mimeType.length() > 100) mimeType = mimeType.substring(0, 100);
            safeEvidence = new AirrsModels.EvidenceAttachment(
                fileName,
                mimeType,
                sizeBytes,
                true,
                safePreview
            );
        }

        PrivacyFilter.SanitizeResult titleSan = privacyFilter.sanitize(cleanRawTitle);
        PrivacyFilter.SanitizeResult descSan = privacyFilter.sanitize(cleanRawDesc);

        String trackingCode = generateUniqueTrackingCode();
        String codeHash = SecurityUtil.hashTrackingCode(trackingCode);
        String reportId = "rep-" + UUID.randomUUID().toString().substring(0, 8);
        String assignedOffice = routeOfficeByLocation(location, type);

        Report.InitProps props = new Report.InitProps();
        props.reportId = reportId;
        props.codeHash = codeHash;
        props.trackingPrefix = trackingCode.substring(0, 9) + "••••";
        props.title = titleSan.sanitized;
        props.description = descSan.sanitized;
        props.location = location;
        props.landmarkNote = landmarkNote;
        props.incidentDate = incidentDate;
        props.incidentTime = incidentTime;
        props.assignedOffice = assignedOffice;
        props.maskedEntitiesCount = titleSan.maskedCount + descSan.maskedCount;
        props.evidence = safeEvidence;

        Report report = type == ReportType.INCIDENT
            ? new IncidentReport(props, category, offenderNotes)
            : new HazardReport(props, category);

        int clusterCount = patternAnalyzer.countMatchingInWindow(
            reports,
            report.getLocation(),
            report.getCategory()
        ) + 1;
        AirrsModels.ThreatAssessment assessment = classifier.classify(report, clusterCount);
        report.applyThreatAssessment(assessment);

        reports.add(0, report);
        codeIndex.put(codeHash, report);
        saveToDisk();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("trackingCode", trackingCode);
        out.put("report", report.getPublicView(false));
        return out;
    }

    public synchronized List<Map<String, Object>> filterPublicReports(
        String search,
        String threatLevelParam,
        String category,
        String location,
        String sort,
        String sessionId
    ) {
        List<Report> list = new ArrayList<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                list.add(r);
            }
        }

        if (search != null && !search.trim().isEmpty()) {
            String q = search.trim().toLowerCase(Locale.ROOT);
            list.removeIf(r -> !(r.getTitle().toLowerCase(Locale.ROOT).contains(q)
                || r.getDescription().toLowerCase(Locale.ROOT).contains(q)
                || r.getLocation().toLowerCase(Locale.ROOT).contains(q)
                || r.getCategory().toLowerCase(Locale.ROOT).contains(q)));
        }

        if (threatLevelParam != null && !threatLevelParam.isBlank() && !"ALL".equalsIgnoreCase(threatLevelParam)) {
            try {
                int targetLevel = Integer.parseInt(threatLevelParam.trim());
                list.removeIf(r -> r.getThreatLevel().getValue() != targetLevel);
            } catch (NumberFormatException ignored) {
                // Keep all when invalid filter token is passed
            }
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            list.removeIf(r -> !r.getCategory().equalsIgnoreCase(category));
        }

        if (location != null && !location.isBlank() && !"ALL".equalsIgnoreCase(location)) {
            list.removeIf(r -> !r.getLocation().equalsIgnoreCase(location));
        }

        if ("oldest".equalsIgnoreCase(sort)) {
            list.sort((a, b) -> Long.compare(parseEpoch(a.getCreatedAt()), parseEpoch(b.getCreatedAt())));
        } else if ("priority".equalsIgnoreCase(sort)) {
            list.sort((a, b) -> {
                if (b.getThreatLevel().getValue() != a.getThreatLevel().getValue()) {
                    return Integer.compare(b.getThreatLevel().getValue(), a.getThreatLevel().getValue());
                }
                return Integer.compare(b.getCorroborations(), a.getCorroborations());
            });
        } else {
            list.sort((a, b) -> Long.compare(parseEpoch(b.getCreatedAt()), parseEpoch(a.getCreatedAt())));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Report r : list) {
            Set<String> sess = corroborationSessions.get(r.getId());
            boolean hasCorroborated = sessionId != null && sess != null && sess.contains(sessionId);
            result.add(r.getPublicView(hasCorroborated));
        }
        return result;
    }

    public synchronized Map<String, Object> corroborateReport(String reportId, String sessionId) {
        Report target = findVisibleReportById(reportId);
        if (target == null) {
            throw new ReportNotFoundException("Report not found.");
        }

        Set<String> sessions = corroborationSessions.computeIfAbsent(reportId, k -> new LinkedHashSet<>());
        if (sessions.contains(sessionId)) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("corroborations", target.getCorroborations());
            out.put("alreadyCorroborated", true);
            return out;
        }

        sessions.add(sessionId);
        int updated = target.addCorroboration();
        saveToDisk();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("corroborations", updated);
        out.put("alreadyCorroborated", false);
        return out;
    }

    public synchronized Map<String, Object> uncorroborateReport(String reportId, String sessionId) {
        Report target = findVisibleReportById(reportId);
        if (target == null) {
            throw new ReportNotFoundException("Report not found.");
        }

        Set<String> sessions = corroborationSessions.get(reportId);
        if (sessions == null || !sessions.contains(sessionId)) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("corroborations", target.getCorroborations());
            out.put("hasCorroborated", false);
            return out;
        }

        sessions.remove(sessionId);
        if (sessions.isEmpty()) {
            corroborationSessions.remove(reportId);
        }
        int updated = target.removeCorroboration();
        saveToDisk();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("corroborations", updated);
        out.put("hasCorroborated", false);
        return out;
    }

    public synchronized Map<String, Object> flagReport(String reportId, String reason, String sessionId) {
        Report target = findVisibleReportById(reportId);
        if (target == null) {
            throw new ReportNotFoundException("Report not found.");
        }

        if (sessionId != null && !sessionId.isBlank()) {
            Set<String> sessions = flagSessions.computeIfAbsent(reportId, k -> new LinkedHashSet<>());
            if (sessions.contains(sessionId)) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("flagCount", target.getFlagCount());
                out.put("alreadyFlagged", true);
                return out;
            }
            int flagCount = target.flag(reason);
            sessions.add(sessionId);
            saveToDisk();
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("flagCount", flagCount);
            out.put("alreadyFlagged", false);
            return out;
        }

        int flagCount = target.flag(reason);
        saveToDisk();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flagCount", flagCount);
        return out;
    }

    public synchronized Map<String, Object> findByCode(String trackingCode) {
        if (trackingCode == null || trackingCode.trim().length() < 6) {
            throw new InvalidReportException("Please enter a valid tracking code (e.g., AIR-2026-00001).");
        }
        String normalized = trackingCode.trim().toUpperCase(Locale.ROOT);
        String hash = SecurityUtil.hashTrackingCode(normalized);
        Report report = codeIndex.get(hash);
        if (report == null) {
            throw new ReportNotFoundException("No report matched that tracking code. Please verify and try again.");
        }

        ReportStatus currentStatus = report.getStatus();
        List<ReportStatus> order = List.of(
            ReportStatus.RECEIVED,
            ReportStatus.UNDER_REVIEW,
            ReportStatus.ACTION_TAKEN,
            ReportStatus.RESOLVED
        );
        int currentIndex = order.indexOf(currentStatus);

        List<Map<String, Object>> timeline = new ArrayList<>();
        if (currentStatus == ReportStatus.DISMISSED) {
            timeline.add(stageMap(
                ReportStatus.RECEIVED,
                "Received",
                "Your report was successfully submitted and anonymized.",
                true,
                false
            ));
            timeline.add(stageMap(
                ReportStatus.DISMISSED,
                "Dismissed",
                "This case was closed after review. See authority note for details.",
                true,
                true
            ));
        } else {
            String[][] stages = {
                {"Received", "Your report was successfully submitted and anonymized."},
                {"Under Review", "The appropriate authority is reviewing your report."},
                {"Action Taken", "Preventive or protective response steps have been initiated."},
                {"Resolved", "Your report has been marked as resolved."}
            };
            for (int i = 0; i < order.size(); i++) {
                timeline.add(stageMap(
                    order.get(i),
                    stages[i][0],
                    stages[i][1],
                    i <= currentIndex,
                    i == currentIndex
                ));
            }
        }

        Map<String, Object> pub = report.getPublicView(false);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("trackingCode", normalized);
        out.put("reportId", pub.get("reportId"));
        out.put("type", pub.get("type"));
        out.put("category", pub.get("category"));
        out.put("title", pub.get("title"));
        out.put("location", pub.get("location"));
        out.put("incidentDate", pub.get("incidentDate"));
        out.put("incidentTime", pub.get("incidentTime"));
        out.put("status", pub.get("status"));
        out.put("publicNote", pub.get("publicNote"));
        out.put("assignedOffice", pub.get("assignedOffice"));
        out.put("threatLevel", pub.get("threatLevel"));
        out.put("threatLabel", pub.get("threatLabel"));
        out.put("threatExplanation", pub.get("threatExplanation"));
        out.put("overridden", pub.get("overridden"));
        if (report.getOverrideReason() != null) {
            out.put("overrideReason", report.getOverrideReason());
        }
        out.put("createdAt", pub.get("createdAt"));
        out.put("updatedAt", pub.get("updatedAt"));
        out.put("timeline", timeline);
        return out;
    }

    private static Map<String, Object> stageMap(
        ReportStatus status,
        String label,
        String description,
        boolean completed,
        boolean current
    ) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", status.getLabel());
        m.put("label", label);
        m.put("description", description);
        m.put("completed", completed);
        m.put("current", current);
        return m;
    }

    public synchronized Map<String, Object> getInsights() {
        List<Report> visible = new ArrayList<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                visible.add(r);
            }
        }

        List<AirrsModels.IncidentClusterDTO> clusters = patternAnalyzer.detectClusters(visible);
        List<Map<String, Object>> clusterMaps = new ArrayList<>();
        for (AirrsModels.IncidentClusterDTO c : clusters) {
            clusterMaps.add(c.toMap());
        }

        AirrsModels.HotspotMatrixDTO hotspotMatrix = patternAnalyzer.buildHotspotMatrix(visible);

        int received = 0;
        int underReview = 0;
        int actionTaken = 0;
        int resolved = 0;
        int dismissed = 0;
        for (Report r : visible) {
            switch (r.getStatus()) {
                case RECEIVED -> received++;
                case UNDER_REVIEW -> underReview++;
                case ACTION_TAKEN -> actionTaken++;
                case RESOLVED -> resolved++;
                case DISMISSED -> dismissed++;
            }
        }
        Map<String, Object> statusSummary = new LinkedHashMap<>();
        statusSummary.put("received", received);
        statusSummary.put("underReview", underReview);
        statusSummary.put("actionTaken", actionTaken);
        statusSummary.put("resolved", resolved);
        statusSummary.put("dismissed", dismissed);
        statusSummary.put("total", visible.size());

        List<Report> sortedUpdates = new ArrayList<>(visible);
        sortedUpdates.sort((a, b) -> Long.compare(parseEpoch(b.getUpdatedAt()), parseEpoch(a.getUpdatedAt())));
        List<Map<String, Object>> recentUpdates = new ArrayList<>();
        for (int i = 0; i < Math.min(5, sortedUpdates.size()); i++) {
            Report r = sortedUpdates.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("reportId", r.getId());
            item.put("title", r.getTitle());
            item.put("location", r.getLocation());
            item.put("category", r.getCategory());
            item.put("status", r.getStatus().getLabel());
            item.put("publicNote", r.getPublicNote());
            item.put("updatedAt", r.getUpdatedAt());
            recentUpdates.add(item);
        }

        List<Map<String, Object>> reportItems = new ArrayList<>();
        for (Report r : visible) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("reportId", r.getId());
            item.put("type", r.getType().getValue());
            item.put("category", r.getCategory());
            item.put("location", r.getLocation());
            item.put("threatLevel", r.getThreatLevel().getValue());
            item.put("createdAt", r.getCreatedAt());
            reportItems.add(item);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("clusters", clusterMaps);
        out.put("hotspotMatrix", hotspotMatrix.toMap());
        out.put("statusSummary", statusSummary);
        out.put("recentUpdates", recentUpdates);
        out.put("reportItems", reportItems);
        return out;
    }

    public synchronized User authenticateUser(String username, String password) {
        String cleanUsername = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        User user = users.get(cleanUsername);
        if (user == null || !user.isActive() || !SecurityUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new UnauthorizedAccessException("Invalid username or password.");
        }
        return user;
    }

    public synchronized User getUserByUsername(String username) {
        if (username == null) return null;
        return users.get(username.trim().toLowerCase(Locale.ROOT));
    }

    public synchronized List<Map<String, Object>> getAuthorityReports(
        User user,
        String search,
        String statusParam
    ) {
        if (!user.hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority role required.");
        }

        List<Report> list = new ArrayList<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                list.add(r);
            }
        }

        if (search != null && !search.trim().isEmpty()) {
            String q = search.trim().toLowerCase(Locale.ROOT);
            list.removeIf(r -> !(r.getTitle().toLowerCase(Locale.ROOT).contains(q)
                || r.getLocation().toLowerCase(Locale.ROOT).contains(q)
                || r.getCategory().toLowerCase(Locale.ROOT).contains(q)
                || r.getId().toLowerCase(Locale.ROOT).contains(q)));
        }

        if (statusParam != null && !statusParam.isBlank() && !"ALL".equalsIgnoreCase(statusParam)) {
            ReportStatus targetStatus = ReportStatus.fromString(statusParam);
            list.removeIf(r -> r.getStatus() != targetStatus);
        }

        List<Map<String, Object>> enriched = new ArrayList<>();
        for (Report r : list) {
            int recurrenceCount = patternAnalyzer.countMatchingInWindow(
                reports,
                r.getLocation(),
                r.getCategory()
            );
            enriched.add(r.getAuthorityView(recurrenceCount));
        }

        enriched.sort((a, b) -> {
            int tlCompare = Integer.compare(
                JsonUtil.asInt(b.get("threatLevel"), 1),
                JsonUtil.asInt(a.get("threatLevel"), 1)
            );
            if (tlCompare != 0) return tlCompare;

            int recCompare = Integer.compare(
                JsonUtil.asInt(b.get("recurrenceCount"), 0),
                JsonUtil.asInt(a.get("recurrenceCount"), 0)
            );
            if (recCompare != 0) return recCompare;

            int corCompare = Integer.compare(
                JsonUtil.asInt(b.get("corroborations"), 0),
                JsonUtil.asInt(a.get("corroborations"), 0)
            );
            if (corCompare != 0) return corCompare;

            return Long.compare(
                parseEpoch(JsonUtil.asString(b.get("createdAt"))),
                parseEpoch(JsonUtil.asString(a.get("createdAt")))
            );
        });

        return enriched;
    }

    public synchronized Map<String, Object> authorityUpdateReport(
        User user,
        String reportId,
        Map<String, Object> body
    ) {
        if (!(user instanceof Authority authority) || !user.hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority role required.");
        }

        Report report = findAnyReportById(reportId);
        if (report == null) {
            throw new ReportNotFoundException("Report not found.");
        }

        String publicNote = body.containsKey("publicNote") && body.get("publicNote") != null
            ? JsonUtil.asString(body.get("publicNote"))
            : null;
        if (publicNote != null && publicNote.trim().length() > 2000) {
            throw new InvalidReportException("Public note must be 2000 characters or fewer.");
        }

        String statusStr = JsonUtil.asString(body.get("status"));
        if (statusStr != null && !statusStr.isBlank()) {
            ReportStatus newStatus = ReportStatus.fromString(statusStr);
            if (newStatus == null) {
                throw new InvalidReportException("Invalid report status.");
            }
            authority.updateStatus(report, newStatus, publicNote);
        } else if (publicNote != null) {
            authority.updateStatus(report, report.getStatus(), publicNote);
        }

        if (body.containsKey("overrideThreatLevel") && body.get("overrideThreatLevel") != null) {
            int levelNum = JsonUtil.asInt(body.get("overrideThreatLevel"), -1);
            ThreatLevel newLevel = ThreatLevel.fromInt(levelNum);
            String overrideReason = JsonUtil.asString(body.get("overrideReason"), "");
            authority.overrideThreatLevel(report, newLevel, overrideReason);
        }

        saveToDisk();
        int recurrenceCount = patternAnalyzer.countMatchingInWindow(
            reports,
            report.getLocation(),
            report.getCategory()
        );
        return report.getAuthorityView(recurrenceCount);
    }

    public AirrsModels.SummaryResult generatePatternAiSummary(User user, String clusterId) {
        return generatePatternAiSummary(user, clusterId, this.advisorySummarizer);
    }

    public AirrsModels.SummaryResult generatePatternAiSummary(
        User user,
        String clusterId,
        Summarizer summarizer
    ) {
        AirrsModels.ClusterSummaryInput input = preparePatternSummaryInput(user, clusterId);
        Summarizer activeSummarizer = summarizer != null ? summarizer : this.advisorySummarizer;
        return activeSummarizer.summarize(input);
    }

    public AirrsModels.SummaryResult generateOverviewSummary(User user) {
        AirrsModels.OverviewSummaryInput input = prepareOverviewSummaryInput(user);
        return advisorySummarizer.summarizeOverview(input);
    }

    private synchronized AirrsModels.ClusterSummaryInput preparePatternSummaryInput(
        User user,
        String clusterId
    ) {
        if (user == null || !user.hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority role required.");
        }
        if (clusterId == null || clusterId.trim().isEmpty()) {
            throw new InvalidReportException("clusterId is required.");
        }
        String cleanId = clusterId.trim();

        List<Report> visible = new ArrayList<>();
        Map<String, Report> visibleById = new HashMap<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                visible.add(r);
                visibleById.put(r.getId(), r);
            }
        }
        AirrsModels.IncidentClusterDTO target = null;
        for (AirrsModels.IncidentClusterDTO c : patternAnalyzer.detectClusters(visible)) {
            if (c.clusterId.equals(cleanId)) {
                target = c;
                break;
            }
        }
        if (target == null) {
            throw new ReportNotFoundException("Cluster not found.");
        }

        enforceAndRecordAiCooldown(user);

        List<String> titles = new ArrayList<>();
        for (String reportId : target.reportIds) {
            Report matched = visibleById.get(reportId);
            if (matched != null) {
                titles.add(matched.getTitle());
                if (titles.size() >= 5) {
                    break;
                }
            }
        }

        return new AirrsModels.ClusterSummaryInput(
            target.location,
            target.category,
            target.reportCount,
            target.windowDays,
            target.highestThreatLevel,
            titles
        );
    }

    private synchronized AirrsModels.OverviewSummaryInput prepareOverviewSummaryInput(User user) {
        if (user == null || !user.hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority role required.");
        }

        enforceAndRecordAiCooldown(user);

        List<Report> windowReports = new ArrayList<>();
        for (Report r : reports) {
            if (!r.isHiddenFromFeed() && patternAnalyzer.isWithinWindow(r.getCreatedAt())) {
                windowReports.add(r);
            }
        }

        Map<String, Integer> threatLevelCounts = new LinkedHashMap<>();
        threatLevelCounts.put(ThreatLevel.HIGH.getLabel(), 0);
        threatLevelCounts.put(ThreatLevel.MEDIUM.getLabel(), 0);
        threatLevelCounts.put(ThreatLevel.LOW.getLabel(), 0);

        Map<String, Integer> statusCounts = new LinkedHashMap<>();
        for (ReportStatus st : ReportStatus.values()) {
            statusCounts.put(st.getLabel(), 0);
        }

        Map<String, Integer> locationCounts = new HashMap<>();
        Map<String, Integer> categoryCounts = new HashMap<>();

        for (Report r : windowReports) {
            String threatKey = r.getThreatLevel().getLabel();
            threatLevelCounts.put(threatKey, threatLevelCounts.getOrDefault(threatKey, 0) + 1);

            String statusKey = r.getStatus().getLabel();
            statusCounts.put(statusKey, statusCounts.getOrDefault(statusKey, 0) + 1);

            locationCounts.put(r.getLocation(), locationCounts.getOrDefault(r.getLocation(), 0) + 1);
            categoryCounts.put(r.getCategory(), categoryCounts.getOrDefault(r.getCategory(), 0) + 1);
        }

        int recurringClusterCount = patternAnalyzer.detectClusters(windowReports).size();
        List<AirrsModels.NamedCount> topLocations = topNamedCounts(locationCounts, 3);
        List<AirrsModels.NamedCount> topCategories = topNamedCounts(categoryCounts, 3);

        List<Report> sortedNewest = new ArrayList<>(windowReports);
        sortedNewest.sort((a, b) -> Long.compare(parseEpoch(b.getCreatedAt()), parseEpoch(a.getCreatedAt())));
        List<String> recentTitles = new ArrayList<>();
        for (Report r : sortedNewest) {
            recentTitles.add(r.getTitle());
            if (recentTitles.size() >= 5) {
                break;
            }
        }

        return new AirrsModels.OverviewSummaryInput(
            patternAnalyzer.getWindowDays(),
            windowReports.size(),
            threatLevelCounts,
            statusCounts,
            recurringClusterCount,
            topLocations,
            topCategories,
            recentTitles
        );
    }

    private void enforceAndRecordAiCooldown(User user) {
        String key = user.getUsername() != null && !user.getUsername().isBlank()
            ? user.getUsername().trim().toLowerCase(Locale.ROOT)
            : user.getId();
        long now = System.currentTimeMillis();
        Long lastMs = lastAiRequestMsByUser.get(key);
        if (lastMs != null) {
            long elapsed = now - lastMs;
            if (elapsed < AI_COOLDOWN_MS) {
                long waitSeconds = Math.max(1L, (AI_COOLDOWN_MS - elapsed + 999L) / 1000L);
                throw new RateLimitException(
                    "Please wait " + waitSeconds + " second" + (waitSeconds == 1 ? "" : "s")
                        + " before requesting another AI summary."
                );
            }
        }
        lastAiRequestMsByUser.put(key, now);
    }

    private static List<AirrsModels.NamedCount> topNamedCounts(Map<String, Integer> counts, int limit) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> {
            int cmp = Integer.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareToIgnoreCase(b.getKey());
        });
        List<AirrsModels.NamedCount> top = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, entries.size()); i++) {
            Map.Entry<String, Integer> e = entries.get(i);
            top.add(new AirrsModels.NamedCount(e.getKey(), e.getValue()));
        }
        return top;
    }

    public synchronized Map<String, Object> getAdminFlaggedQueue(User user) {
        if (!user.hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin role required.");
        }

        List<Map<String, Object>> flagged = new ArrayList<>();
        int totalReports = 0;
        for (Report r : reports) {
            if (!r.isHiddenFromFeed()) {
                totalReports++;
                if (r.getFlagCount() > 0) {
                    int rec = patternAnalyzer.countMatchingInWindow(reports, r.getLocation(), r.getCategory());
                    flagged.add(r.getAuthorityView(rec));
                }
            }
        }
        flagged.sort((a, b) -> Integer.compare(
            JsonUtil.asInt(b.get("flagCount"), 0),
            JsonUtil.asInt(a.get("flagCount"), 0)
        ));

        List<AirrsModels.ModerationLogDTO> sortedHistory = new ArrayList<>(moderationLogs);
        sortedHistory.sort((a, b) -> Long.compare(parseEpoch(b.reviewedAt), parseEpoch(a.reviewedAt)));
        List<Map<String, Object>> historyMaps = new ArrayList<>();
        for (AirrsModels.ModerationLogDTO log : sortedHistory) {
            historyMaps.add(log.toMap());
        }

        int activeAuthoritiesCount = 0;
        for (User u : users.values()) {
            if (u.getRole() == UserRole.AUTHORITY && u.isActive()) {
                activeAuthoritiesCount++;
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flaggedReports", flagged);
        out.put("history", historyMaps);
        out.put("totalReports", totalReports);
        out.put("activeAuthoritiesCount", activeAuthoritiesCount);
        return out;
    }

    public synchronized Map<String, Object> adminReviewFlagged(
        User user,
        String reportId,
        ModerationAction action,
        String reason
    ) {
        if (!(user instanceof Admin admin) || !user.hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin role required.");
        }
        Report report = findAnyReportById(reportId);
        if (report == null) {
            throw new ReportNotFoundException("Report not found.");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.length() < 4) {
            throw new InvalidReportException("Please provide a brief moderation reason.");
        }
        if (action == null) {
            throw new InvalidReportException("Moderation action must be KEEP or REMOVE.");
        }

        int flagCountAtReview = report.getFlagCount();
        admin.reviewFlaggedPost(report, action);

        AirrsModels.ModerationLogDTO log = new AirrsModels.ModerationLogDTO(
            "mod-" + UUID.randomUUID().toString().substring(0, 8),
            report.getId(),
            report.getTitle(),
            report.getCategory(),
            report.getLocation(),
            action,
            admin.getDisplayName(),
            cleanReason,
            flagCountAtReview,
            Instant.now().toString()
        );

        moderationLogs.add(0, log);
        saveToDisk();
        return log.toMap();
    }

    public synchronized List<Map<String, Object>> listAuthorityAccounts(User user) {
        if (!user.hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin role required.");
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : users.values()) {
            if (u.getRole() == UserRole.AUTHORITY) {
                list.add(u.toProfileDTO());
            }
        }
        return list;
    }

    public synchronized Map<String, Object> createAuthorityAccount(User user, Map<String, Object> body) {
        if (!user.hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin role required.");
        }
        String cleanUsername = JsonUtil.asString(body.get("username"), "").trim().toLowerCase(Locale.ROOT);
        if (!USERNAME_PATTERN.matcher(cleanUsername).matches()) {
            throw new InvalidReportException(
                "Username must be 3–32 characters using letters, numbers, dots, underscores, or hyphens."
            );
        }
        if (users.containsKey(cleanUsername)) {
            throw new InvalidReportException("That username already exists.");
        }
        String displayName = JsonUtil.asString(body.get("displayName"), "").trim();
        if (displayName.length() < 2) {
            throw new InvalidReportException("Officer display name is required.");
        }
        String agency = JsonUtil.asString(body.get("agency"), "").trim();
        if (agency.length() < 2) {
            throw new InvalidReportException("Office / agency name is required.");
        }
        String jurisdiction = JsonUtil.asString(body.get("jurisdiction"), "").trim();
        if (jurisdiction.length() < 2) {
            throw new InvalidReportException("Jurisdiction is required.");
        }
        String password = JsonUtil.asString(body.get("password"), "");
        if (password.length() < 8) {
            throw new InvalidReportException("Password must be at least 8 characters.");
        }

        Authority authority = new Authority(
            "auth-" + UUID.randomUUID().toString().substring(0, 6),
            cleanUsername,
            displayName,
            SecurityUtil.hashPassword(password),
            agency,
            jurisdiction,
            true
        );
        users.put(authority.getUsername(), authority);
        saveToDisk();
        return authority.toProfileDTO();
    }

    public synchronized Map<String, Object> toggleAuthorityStatus(User user, String targetUserId, boolean active) {
        if (!user.hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin role required.");
        }
        User target = null;
        for (User u : users.values()) {
            if (u.getId().equals(targetUserId) && u.getRole() == UserRole.AUTHORITY) {
                target = u;
                break;
            }
        }
        if (target == null) {
            throw new ReportNotFoundException("Authority account not found.");
        }
        target.setActive(active);
        saveToDisk();
        return target.toProfileDTO();
    }

    private Report findVisibleReportById(String reportId) {
        for (Report r : reports) {
            if (r.getId().equals(reportId) && !r.isHiddenFromFeed()) {
                return r;
            }
        }
        return null;
    }

    private Report findAnyReportById(String reportId) {
        for (Report r : reports) {
            if (r.getId().equals(reportId)) {
                return r;
            }
        }
        return null;
    }

    private static long parseEpoch(String isoDate) {
        if (isoDate == null || isoDate.isBlank()) return 0L;
        try {
            return Instant.parse(isoDate).toEpochMilli();
        } catch (Exception e) {
            return 0L;
        }
    }
}
