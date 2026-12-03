# AIRRS — Java Web Application Edition (JDK 17+ Standard Library)

This folder contains a **complete, zero-dependency Java 17+ Web Application** implementation of **I Am Jane Doe: Anonymous Incident Reporting and Response System (AIRRS)** built with `com.sun.net.httpserver.HttpServer`, `java.net.http.HttpClient`, and pure JDK cryptography/JSON utilities.

It pairs the Java OOP domain engine (`src/airrs/*.java`) with the pre-built React + Tailwind frontend (`web/`) making live REST API calls to `/api/*`.

---

## Folder Structure

```text
java-app/
├── README.md
├── src/
│   └── airrs/
│       ├── Admin.java
│       ├── AirrsConstants.java
│       ├── AirrsModels.java
│       ├── AppException.java
│       ├── Authority.java
│       ├── GeminiSummarizer.java
│       ├── HazardReport.java
│       ├── IncidentReport.java
│       ├── InvalidReportException.java
│       ├── JsonUtil.java
│       ├── Main.java
│       ├── ModerationAction.java
│       ├── PatternAnalyzer.java
│       ├── PrivacyFilter.java
│       ├── Report.java
│       ├── ReportNotFoundException.java
│       ├── ReportRepository.java
│       ├── ReportStatus.java
│       ├── ReportType.java
│       ├── RuleBasedClassifier.java
│       ├── SafetyTip.java
│       ├── SecurityUtil.java
│       ├── Summarizer.java
│       ├── TemplateSummarizer.java
│       ├── ThreatClassifier.java
│       ├── ThreatLevel.java
│       ├── UnauthorizedAccessException.java
│       ├── User.java
│       └── UserRole.java
└── web/                  # Production React SPA (calls Java /api/* routes)
    ├── index.html
    └── assets/
```

---

## Requirements

- **Java Development Kit (JDK) 17 or newer** (`javac` and `java` available on your `PATH`).
- Zero Maven, Gradle, or external JAR downloads needed.

---

## How to Compile & Run

### From the repository root directory:

```bash
# 1. Compile all Java classes
mkdir -p java-app/out
javac -encoding UTF-8 -d java-app/out java-app/src/airrs/*.java

# 2. Start the Java HTTP web server (defaults to port 8080)
java -cp java-app/out airrs.Main
```

### Or from inside `java-app/`:

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/airrs/*.java
java -cp out airrs.Main
```

Then open **`http://localhost:8080`** in your browser.

---

## Optional Environment Variables

| Variable | Default | Description |
|---|---|---|
| `PORT` | `8080` | Port bound by `com.sun.net.httpserver.HttpServer` |
| `SESSION_SECRET` | Random 32-byte hex | HMAC-SHA256 signing secret for Authority/Admin bearer tokens |
| `GEMINI_API_KEY` | *(unset)* | Enables optional Gemini REST API pattern summaries in `GeminiSummarizer.java` |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Gemini model ID used when `GEMINI_API_KEY` is configured |
| `AUTHORITY_PASSCODE` | `AirrsAuthority!2026` | Initial password override for seeded Authority accounts |
| `ADMIN_PASSCODE` | `AirrsAdmin!2026` | Initial password override for seeded Admin account |

---

## Implemented REST Endpoints

- `GET /api/health`
- `GET /api/reports`, `POST /api/reports`
- `POST /api/reports/{id}/heard`, `DELETE /api/reports/{id}/heard`, `POST /api/reports/{id}/flag`
- `GET /api/track/{code}`
- `GET /api/insights`, `GET /api/safety-hub`
- `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`
- `GET /api/authority/reports`, `PATCH /api/authority/reports/{id}`
- `POST /api/authority/patterns/ai-summary`
- `GET /api/admin/flagged`, `POST /api/admin/flagged/{id}/review`
- `GET /api/admin/authorities`, `POST /api/admin/authorities`, `PATCH /api/admin/authorities/{id}`

Data persists automatically to `data/airrs-java-store.json`.
