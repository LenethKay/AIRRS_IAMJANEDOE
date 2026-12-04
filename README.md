# I Am Jane Doe: Anonymous Incident Reporting and Response System (AIRRS)

An anonymous platform for reporting women's safety concerns, using AI to identify patterns while protecting identities, and partnering with authorities to provide case updates through resolution.

> OOP 101 – Object-Oriented Programming · Batangas State University, Alangilan Campus · Team U.T.I (United Through Innovation), Section CS 2104

---

## Project Description

**I Am Jane Doe: AIRRS** is an anonymous community and campus safety reporting web application built by **Team U.T.I**. It enables students, commuters, residents, and witnesses to report person-related safety incidents and environmental hazards without logging in or revealing personal identity. Every submission undergoes automated personal identifier masking, receives an explainable threat level (`Level 1`–`Level 3`), generates a one-time SHA-256-hashed tracking code (`AIR-2026-XXXXX`), feeds into 30-day recurrence pattern detection and a 2D Place × Category hotspot matrix, and routes cases to responsible authorities for transparent status updates.

---

## Problem Being Addressed

Safety incidents, especially gender-based street, campus, and online harassment, stalking, catcalling, and unlit or unmonitored environmental hazards, frequently go unreported. People who experience or witness unsafe situations often stay silent out of fear of victim-blaming, retaliation, or dismissal, while isolated or undocumented reports hide recurring dangers in high-risk areas. Although Republic Act No. 11313 (the Safe Spaces Act) protects individuals across streets, schools, workplaces, and online spaces, communities lack a low-barrier, privacy-first bridge from experiencing a threat to coordinated, trackable action.

---

## Project Objectives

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

## Target Users

| Target User | Role in AIRRS |
|---|---|
| **Women & Survivors** | Submit anonymous incident reports with no login, optionally include private offender notes for authorities only, and follow updates using a one-time tracking code. |
| **Students & Community Members** | Report environmental hazards (poor lighting, unmonitored corridors, damaged walkways) and inspect hotspot insights before commuting. |
| **Witnesses & Bystanders** | Report incidents they observed and strengthen community signal once per persistent anonymous session using **Heard** (or click again to undo an accidental tap). |
| **Authorities** *(BSU Campus Security, GAD Office, Barangay VAW Desk)* | Sign in to review routed reports sorted by threat priority and corroborations, view private offender notes and metadata-stripped evidence, update case statuses, override threat levels, and generate pattern summaries. |
| **Admin / Moderator** | Review **only** posts flagged by community readers, keep valid reports or remove false/harmful posts with an audit trail, and activate/suspend or create authority office accounts. |

---

## Main Features

- **Anonymous Reporting & Privacy Filter**: No account required; `PrivacyFilter` masks phone numbers, email addresses, `@handles`, and honorific/named person references before public feed display.
- **One-Time Tracking Code (`AIR-2026-XXXXX`)**: Displayed once upon submission; persisted strictly as a SHA-256 hash (`Map<string, Report>` `codeIndex`) so reporters can monitor statuses (`Received`, `Under Review`, `Action Taken`, `Resolved`, `Dismissed`) and read public authority notes.
- **Explainable Threat Classification (Levels 1–3)**: Polymorphic `getBaseScore()`, keyword risk weights, transit/location bonuses, and 30-day recurrence boosts produce transparent threat factor breakdowns.
- **Community Feed, Persistent "Heard" Corroboration & Undo, and Flagging**: Filter by search query, threat level, category, and place; add 1 **Heard** corroboration per persistent anonymous browser session (retained via `localStorage`), click an active button again to **Undo** (`DELETE /api/reports/:id/heard`), or flag suspicious posts into the Admin moderation queue.
- **Insights & 2D Hotspot Matrix**: Highlights active 30-day recurrence clusters, top hotspot locations, category distribution, and an interactive Place × Category matrix (`number[][]`).
- **Role-Based Authority & Admin Consoles**: HMAC-signed bearer token authentication, jurisdiction-based routing, priority queue (`threatLevel` → `corroborations` → `createdAt`).
- **Optional AI-Assisted Summary**: Gemini writes plain-language pattern summaries from aggregate counts and sanitized titles only; a deterministic template is the fallback. AI never decides case outcomes.
- **Safety Hub & Persistent Emergency Banner**: Always-visible `911` / `177` / `0919 777 7377` banner plus offline-ready guides (`Safety Tips`, `After an Incident`, `Know Your Rights — RA 11313`, `Myths & Facts`, `Support & Hotlines`).

---

## Technologies Used

- **Language**: Java, pure JDK 17+ (`com.sun.net.httpserver.HttpServer`, `java.net.http.HttpClient`, PBKDF2-HMAC-SHA256, HMAC-SHA256, SHA-256, dependency-free JSON parser/serializer, persistent `data/airrs-java-store.json`) serving the built React UI from `java-app/web/`
- **Frontend UI**: React 19, Vite 8, Tailwind CSS v4, Lucide Icons, Motion
- **Backend API & Persistence (TypeScript edition)**: Node.js, Express 4, `tsx`, JSON store (`data/airrs-store.json`), Web/Node SHA-256 & HMAC-SHA256 authentication
- **Optional AI**: Google Gemini API (advisory summaries only)

---

## Team Members and Roles

**Team U.T.I (United Through Innovation)** · Team No. 03 · Section CS 2104

| Member | SR-Code | GitHub | Role |
|---|---|---|---|
| Gahiran, Vince Loren C. | 25-06427 | [@vincegajiran800](https://github.com/vincegajiran800) | _TODO: fill in_ |
| Mondragon, Leneth M. | 25-07803 | [@LenethKay](https://github.com/LenethKay) | _TODO: fill in_ |
| Ulitin, Justin B. | 25-01076 | [@justinulitin](https://github.com/justinulitin) | _TODO: fill in_ |

Responsibility areas (from the project proposal):
- **API Development and Integration; Back-End Development**
- **Risk Classification; AI/ML and Content Analysis Development; Responsive Design**
- **Website Layout and Prototyping; UI/UX Design and Wireframing; Front-End Development**

---

## OOP Concepts Demonstrated

| OOP Principle | How It Is Applied in `src/` & `java-app/src/airrs/` |
|---|---|
| **Classes & Objects** | Core domain models (`Report`, `IncidentReport`, `HazardReport`, `User`, `Authority`, `Admin`, `PrivacyFilter`, `PatternAnalyzer`, `ReportRepository`, `SafetyTip`) encapsulate data and domain behavior across both TypeScript (`src/`) and Java (`java-app/src/airrs/`). |
| **Methods** | Domain actions live directly on objects: `Report.addCorroboration()`, `Report.removeCorroboration()`, `Report.flag()`, `Authority.updateStatus()`, `Authority.overrideThreatLevel()`, `Admin.reviewFlaggedPost()`, `PatternAnalyzer.detectClusters()`, `PrivacyFilter.sanitize()`. |
| **Encapsulation** | Private fields (`#codeHash`/`codeHash`, `threatFactors`, `passwordHash`) prevent bypassing hashing, PII projection, or validation rules; mutations occur strictly via validated methods. |
| **Inheritance** | `IncidentReport` and `HazardReport` extend abstract `Report`; `Authority` and `Admin` extend abstract `User`; custom exceptions extend `AppException`. |
| **Polymorphism** | Subclasses override `getBaseScore()`, `getCategory()`, `getAuthorityView()`, `getRole()`, and `toProfileDTO()`; `RuleBasedClassifier` implements `ThreatClassifier`, while `TemplateSummarizer` and `GeminiSummarizer` implement `Summarizer` interchangeably. |
| **Abstraction** | Abstract base classes `Report` and `User` and interfaces `ThreatClassifier` and `Summarizer` hide classification and summary implementation details behind clean contracts. |
| **Exception Handling** | Custom `AppException` hierarchy (`InvalidReportException` `400`, `ReportNotFoundException` `404`, `UnauthorizedAccessException` `403`) mapped to HTTP responses, plus try/catch fallback for AI/storage failures. |
| **Arrays & Collections** | `List<Report>`, `HashMap<String, Report>` (`codeIndex`) for O(1) hash lookup, `Map<String, Set<String>>` for per-session corroboration/flag deduplication and undo, and a **2D `int[][]` matrix** in `PatternAnalyzer.buildHotspotMatrix()` for Place × Category hotspots. |

---

## Instructions for Running the Program

### Prerequisites
- JDK 17 or newer (`javac` and `java` on your PATH)
- Git

### 1. Clone the repository
```bash
git clone https://github.com/justinulitin/airrs.git
cd airrs
```

### 2. Configure environment variables
Copy the template and fill in your own values. **Never commit `.env`.**
```bash
cp .env.example .env
```

| Variable | Required | Description |
|---|---|---|
| `GEMINI_API_KEY` | No | Gemini API key for AI-assisted summaries. If unset, template summaries are used. |
| `GEMINI_MODEL` | No | Gemini model name to use for summaries. |
| `AUTHORITY_PASSCODE` | Yes | Password for the demo Authority accounts. |
| `ADMIN_PASSCODE` | Yes | Password for the demo Admin account. |
| `PORT` | No | HTTP port (defaults to `8080`). |

### 3. Compile the Java sources
macOS/Linux:
```bash
mkdir -p java-app/out
javac -encoding UTF-8 -d java-app/out java-app/src/airrs/*.java
```
Windows PowerShell:
```powershell
New-Item -ItemType Directory -Force java-app/out | Out-Null
javac -encoding UTF-8 -d java-app/out java-app/src/airrs/*.java
```

### 4. Start the server
```bash
java -cp java-app/out airrs.Main
```

### 5. Open in the browser
Go to `http://localhost:8080`.

### Demo Accounts & Tracking Codes
- **Normal user (no login)**: Submit a report to receive a one-time `AIR-2026-XXXXX` code, or try the seeded codes `AIR-2026-00001` and `AIR-2026-00002` in **Track my Report**.
- **Authority login**: usernames `campus.security`, `gad.office`, or `barangay.vaw` · password is the value of `AUTHORITY_PASSCODE`.
- **Admin / Moderator login**: username `airrs.admin` · password is the value of `ADMIN_PASSCODE`.

---

## Sample Screenshots

> Add images to `docs/screenshots/` and update the file names below.

| Screen | Preview |
|---|---|
| Home / Safety Feed | ![Home](docs/screenshots/home.png) |
| Submit Report | ![Submit Report](docs/screenshots/submit-report.png) |
| Track my Report | ![Tracking](docs/screenshots/tracking.png) |
| Insights & Hotspot Matrix | ![Insights](docs/screenshots/insights.png) |
| Authority Dashboard | ![Authority](docs/screenshots/authority.png) |
| Admin Moderation Queue | ![Admin](docs/screenshots/admin.png) |
| Safety Hub | ![Safety Hub](docs/screenshots/safety-hub.png) |

---

## Known Limitations

1. **Simulated Authority Routing**: No live integration with PNP, Barangay, or official university systems yet; routing and case review are simulated via role-based demo accounts.
2. **One-Way Anonymous Updates**: Officials cannot identify or directly contact reporters; communication happens strictly via public status notes fetched with the one-time tracking code.
3. **Not an Emergency Dispatch Service**: AIRRS provides a visible emergency banner directing immediate life-safety threats to `911`, PNP `177`, and Aleng Pulis `0919 777 7377`.
4. **No Reporter Identity Verification**: Post credibility relies on community `Heard` corroborations, reader flagging, and Authority/Admin moderation rather than identity checks.
5. **Advisory AI Only**: Gemini summarization is optional (`GEMINI_API_KEY`); no custom ML model is trained, AI never determines case outcomes, and deterministic templates handle all fallback summaries.
6. **Predefined Location Selection**: No GPS geolocation; locations are selected from curated BatStateU Alangilan & Batangas City areas.
7. **Prototype Evidence Handling**: Metadata stripping is demonstrated on a single image (up to 3 MB) without external cloud blob storage.
8. **No Public Comment Threads**: Reports cannot be replied to publicly; readers interact only via `Heard` or flagging for Admin review.
9. **JSON File Persistence**: Data lives in a JSON file, not a database, and resets when free hosting restarts; the deployed prototype is for demonstration only.

---

## Future Improvements

- **Direct Institutional Webhooks**: Integrate live BatStateU Security, GAD Office, and Barangay VAW Desk notification queues alongside immutable audit logs.
- **Encrypted Relational / Cloud Storage**: Upgrade JSON file persistence to encrypted PostgreSQL or Cloud Firestore with end-to-end encrypted binary evidence uploads.
- **Bilingual Localization (Filipino / English)**: Full Tagalog and English UI and Safety Hub translations.
- **Accessibility & Mobile PWA Support**: Installable Progressive Web App with offline draft queueing for low-connectivity areas.

---

## Project Contributors

- **Gahiran, Vince Loren C.** (`25-06427` · [@vincegajiran800](https://github.com/vincegajiran800))
- **Mondragon, Leneth M.** (`25-07803` · [@LenethKay](https://github.com/LenethKay))
- **Ulitin, Justin B.** (`25-01076` · [@justinulitin](https://github.com/justinulitin))

**Instructor:** Mr. Glenn Guinoban · College of Informatics and Computing Sciences, Batangas State University – Alangilan