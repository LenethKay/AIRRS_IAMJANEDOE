# I Am Jane Doe: Anonymous Incident Reporting and Response System (AIRRS)
An anonymous platform for reporting women’s safety concerns, using AI to identify patterns while protecting identities, and partnering with authorities to provide case updates through resolution.

---

# Project Description
**I Am Jane Doe: AIRRS** is an anonymous community and campus safety reporting web application built by **Team U.T.I (United Through Innovation)**. It enables students, commuters, residents, and witnesses to report person-related safety incidents and environmental hazards without logging in or revealing personal identity. Every submission undergoes automated personal identifier masking, receives an explainable threat level (`Level 1`–`Level 3`), generates a one-time SHA-256-hashed tracking code (`AIR-2026-XXXXX`), feeds into 30-day recurrence pattern detection and a 2D Place × Category hotspot matrix, and routes cases to responsible authorities for transparent status updates.

---

# Problem Being Addressed
Safety incidents especially gender-based street, campus, and online harassment, stalking, catcalling, and unlit or unmonitored environmental hazards frequently go unreported. People who experience or witness unsafe situations often stay silent out of fear of victim-blaming, retaliation, or dismissal, while isolated or undocumented reports hide recurring dangers in high-risk areas. Although Republic Act No. 11313 (the Safe Spaces Act) protects individuals across streets, schools, workplaces, and online spaces, communities lack a low-barrier, privacy-first bridge from experiencing a threat to coordinated, trackable action.

---

# Project Objectives
### General Objective
To design and build an object-oriented incident reporting and response web application that lets community members anonymously report incidents and hazards, detects recurring location-and-category patterns, and routes cases to responsible authorities so every report can be heard and acted upon.

### Specific Objectives
1. Allow anyone to submit an `Incident` or `Hazard` report with **zero account creation** and **no stored IP address, email, or reporter identity**.
2. Protect privacy by masking phone numbers, emails, `@handles`, and personal names (`PrivacyFilter`) and persisting only a **SHA-256 hash** of the one-time tracking code.
3. Assign each report an explainable `Level 1` (Low), `Level 2` (Medium), or `Level 3` (High) threat classification (`RuleBasedClassifier`) that authorities can audit or override with a logged reason.
4. Detect recurring incidents (3 or more reports sharing place and category within 30 days) and build a **2D Place × Category hotspot matrix** (`PatternAnalyzer`).
5. Provide role-based **Authority** and **Admin / Moderator** portals with validated state transitions, flagged-post moderation queues, and authority office management.
6. Offer a static **Safety Hub** and persistent emergency banner (`911`, PNP `177`, Aleng Pulis `0919 777 7377`) with situational options, after-incident guidance, plain-language RA 11313 rights, and myths vs. facts.

---

# Target Users
| Target User | Role in AIRRS |
|---|---|
| **Women & Survivors** | Submit anonymous incident reports with no login, optionally include private offender notes for authorities only, and follow updates using a one-time tracking code. |
| **Students & Community Members** | Report environmental hazards (poor lighting, unmonitored corridors, damaged walkways) and inspect hotspot insights before commuting. |
| **Witnesses & Bystanders** | Report incidents they observed and strengthen community signal once per persistent anonymous session using **Heard** (or click again to undo an accidental tap). |
| **Authorities** *(BSU Campus Security, GAD Office, Barangay VAW Desk)* | Sign in to review routed reports sorted by threat priority and corroborations, view private offender notes & metadata-stripped evidence, update case statuses, override threat levels, and generate pattern summaries. |
| **Admin / Moderator** | Review **only** posts flagged by community readers, keep valid reports or remove false/harmful posts with an audit trail, and activate/suspend or create authority office accounts. |

---

# Main Features
- **Anonymous Reporting & Privacy Filter**: No account required; `PrivacyFilter` masks phone numbers, email addresses, `@handles`, and honorific/named person references before public feed display.
- **One-Time Tracking Code (`AIR-2026-XXXXX`)**: Displayed once upon submission; persisted strictly as a SHA-256 hash (`Map<string, Report>` `codeIndex`) so reporters can monitor statuses (`Received`, `Under Review`, `Action Taken`, `Resolved`, `Dismissed`) and read public authority notes.
- **Explainable Threat Classification (Levels 1–3)**: Polymorphic `getBaseScore()`, keyword risk weights, transit/location bonuses, and 30-day recurrence boosts produce transparent threat factor breakdowns.
- **Community Feed, Persistent “Heard” Corroboration & Undo, and Flagging**: Filter by search query, threat level, category, and place; add 1 **Heard** corroboration per persistent anonymous browser session (retained across reloads and reopens via `localStorage`), click an active button again to **Undo** (`Heard · Undo` / `DELETE /api/reports/:id/heard`), or flag suspicious posts into the Admin moderation queue.
- **Insights & 2D Hotspot Matrix**: Highlights active 30-day recurrence clusters, top hotspot locations, category distribution, and an interactive Place × Category matrix (`number[][]`).
- **Role-Based Authority & Admin Consoles**: HMAC-signed bearer token authentication, jurisdiction-based routing, priority queue (`threatLevel` → `corroborations` → `createdAt`).
- **Safety Hub & Persistent Emergency Banner**: Always-visible `911` / `177` / `0919 777 7377` banner plus offline-ready guides (`Safety Tips`, `After an Incident`, `Know Your Rights — RA 11313`, `Myths & Facts`, `Support & Hotlines`).

---

# Technologies Used
- **Language**: Java - Pure JDK 17+ (`com.sun.net.httpserver.HttpServer`, `java.net.http.HttpClient`, PBKDF2-HMAC-SHA256, HMAC-SHA256, SHA-256, dependency-free JSON parser/serializer, persistent `data/airrs-java-store.json`) serving the built React UI from `java-app/web/`
- **Frontend UI**: React 19, Vite 8, Tailwind CSS v4, Lucide Icons, Motion
- **Backend API & Persistence**: Node.js, Express 4, `tsx`, JSON store (`data/airrs-store.json`), Web/Node SHA-256 & HMAC-SHA256 authentication

---

# OOP Concepts Demonstrated

| OOP Principle | How It Is Applied in `src/` & `java-app/src/airrs/` |
|---|---|
| **Classes & Objects** | Core domain models (`Report`, `IncidentReport`, `HazardReport`, `User`, `Authority`, `Admin`, `PrivacyFilter`, `PatternAnalyzer`, `ReportRepository`, `SafetyTip`) encapsulate data and domain behavior across both TypeScript (`src/`) and Java (`java-app/src/airrs/`). |
| **Methods** | Domain actions live directly on objects: `Report.addCorroboration()`, `Report.removeCorroboration()`, `Report.flag()`, `Authority.updateStatus()`, `Authority.overrideThreatLevel()`, `Admin.reviewFlaggedPost()`, `PatternAnalyzer.detectClusters()`, `PrivacyFilter.sanitize()`. |
| **Encapsulation** | Private fields (`#codeHash`/`codeHash`, `threatFactors`, `passwordHash`) prevent bypassing hashing, PII projection, or validation rules; mutations occur strictly via validated methods (`addCorroboration`, `removeCorroboration`, `updateStatus`, `overrideThreatLevel`). |
| **Inheritance** | `IncidentReport` and `HazardReport` extend abstract `Report`; `Authority` and `Admin` extend abstract `User`. |
| **Polymorphism** | Subclasses override `getBaseScore()`, `getCategory()`, `getAuthorityView()`, `getRole()`, and `toProfileDTO()`; `RuleBasedClassifier` implements `ThreatClassifier`, while `TemplateSummarizer` and `GeminiSummarizer` implement `Summarizer` interchangeably. |
| **Abstraction** | Abstract base classes `Report` and `User` and interfaces `ThreatClassifier` and `Summarizer` hide classification and summary implementation details behind clean contracts. |
| **Exception Handling** | Custom `AppException` hierarchy (`InvalidReportException` `400`, `ReportNotFoundException` `404`, `UnauthorizedAccessException` `403`) mapped cleanly to Express HTTP responses, Java `HttpServer` responses, and browser engine errors, plus try/catch fallback for AI/storage failures. |
| **Arrays & Collections** | Typed `Report[]` / `List<Report>` collections, `Map<string, Report>` / `HashMap<String, Report>` (`codeIndex`) for O(1) hash lookup, `Map<string, Set<string>>` for per-session corroboration/flag deduplication and undo support, and a **2D `number[][]` / `int[][]` matrix** in `PatternAnalyzer.buildHotspotMatrix()` for Place × Category hotspots. |

---

# Instructions for Running the Program

### Java Web Application Edition (JDK 17+, Zero Dependencies)
Runs the entire pure-JDK OOP backend (`java-app/src/airrs/*.java`) and serves the REST-connected React UI (`java-app/web/`) using only standard JDK 17+ (`javac` and `java`).
1. **Compile all Java sources** (macOS/Linux):
   ```bash
   mkdir -p java-app/out
   javac -encoding UTF-8 -d java-app/out src/airrs/*.java
   ```
   *(On Windows PowerShell, use `New-Item -ItemType Directory -Force java-app/out | Out-Null` instead of `mkdir -p`.)*
2. **Start the Java HTTP server** (defaults to port `8080`, configurable via `PORT`):
   ```bash
   java -cp java-app/out airrs.Main
   ```
3. **Open in browser**: Navigate to `http://localhost:8080`.

### Demo Accounts & Tracking Codes
- **Normal User (No Login)**: Submit a report from the hero/sidebar to receive a one-time `AIR-2026-XXXXX` code, or test seeded codes `AIR-2026-00001` and `AIR-2026-00002` in **Track my Report**.
- **Authority Login**: `campus.security`, `gad.office`, or `barangay.vaw` · Password: `AirrsAuthority!2026`
- **Admin / Moderator Login**: `airrs.admin` · Password: `AirrsAdmin!2026`

---

# Known Limitations
Per Section IX of the Project Proposal:
1. **Simulated Authority Routing**: No live integration with PNP, Barangay, or official university systems yet; routing and case review are simulated via role-based demo accounts.
2. **One-Way Anonymous Updates**: Officials cannot identify or directly contact reporters; communication happens strictly via public status notes fetched with the one-time tracking code.
3. **Not an Emergency Dispatch Service**: AIRRS provides a visible emergency banner directing immediate life-safety threats to `911`, PNP `177`, and Aleng Pulis `0919 777 7377`.
4. **No Reporter Identity Verification**: Post credibility relies on community `Heard` corroborations, reader flagging, and Authority/Admin moderation rather than identity checks.
5. **Advisory AI Only**: Gemini pattern summarization is optional (`GEMINI_API_KEY`); no custom ML model is trained, AI never determines case outcomes automatically, and deterministic templates handle all fallback summaries.
6. **Predefined Location Selection**: No GPS geolocation tracking; locations are selected from curated BatStateU Alangilan & Batangas City areas (`PREDEFINED_LOCATIONS`).
7. **Prototype Evidence Handling**: Evidence attachment metadata stripping is demonstrated on uploaded filenames/metadata summaries without external cloud blob storage.
8. **No Public Comment Threads**: Reports cannot be replied to publicly to avoid harassment or dogpiling; readers interact only via `Heard` corroborations or flagging for Admin review.

---

# Future Improvements
- **Direct Institutional Webhooks**: Integrate live BatStateU Security, GAD Office, and Barangay VAW Desk notification queues alongside immutable audit logs.
- **Encrypted Relational / Cloud Storage**: Upgrade JSON file persistence to encrypted PostgreSQL or Cloud Firestore with end-to-end encrypted binary evidence uploads.
- **Bilingual Localization (Filipino / English)**: Provide full Tagalog & English UI and Safety Hub translations for wider Batangas community accessibility.
- **Accessibility & Mobile PWA Support**: Installable Progressive Web App offline draft queueing for low-connectivity areas.

---

# Project Contributors
- **Gahiran, Vince Loren C.** (`25-06427` · `@vincegajiran800`)
- **Mondragon, Leneth M.** (`25-07803` · `@LenethKay`)
- **Ulitin, Justin B.** (`25-01076` · `@justinulitin`)
