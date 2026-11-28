# I Am Jane Doe: Anonymous Incident Reporting and Response System (AIRRS)

## Overview
AIRRS (**I Am Jane Doe**) is an anonymous safety incident and environmental hazard reporting web application developed by **Team U.T.I (United Through Innovation)** — Section CS 2104, Batangas State University Alangilan Campus.

It allows students, commuters, residents, and witnesses to report safety incidents or hazards without creating an account, protects reporter privacy with automatic identifier masking and SHA-256 tracking-code hashing, assigns explainable threat levels, detects recurring patterns across campus and barangay locations, and routes cases to responsible authorities.

## Main Features
- **Anonymous Reporting**: Submit `Incident` or `Hazard` reports with no login, IP, or email stored.
- **Privacy Filter**: Automatically masks phone numbers, email addresses, social handles, and named references before publishing to the public feed.
- **One-Time Tracking Code & Report Tracker**: Generates a unique code (`AIR-2026-XXXXX`) shown once at submission (only its SHA-256 hash is persisted) to monitor status (`Received`, `Under Review`, `Action Taken`, `Resolved`, `Dismissed`) and read public authority notes.
- **Explainable Threat Classification (Levels 1–3)**: Computed from polymorphic `getBaseScore()`, keyword risk signals, location transit factors, and 30-day recurrence counts, with full factor breakdown and authority override support.
- **Community Feed & “Heard” Corroboration**: Search and filter by threat level, category, and place; support reports once per anonymous session with `Heard`; flag suspicious posts for moderation.
- **Recurrence Detection & 2D Hotspot Matrix**: Groups 3+ reports sharing location and category within 30 days and renders a Place × Category matrix, with optional Gemini AI advisory summaries and deterministic template fallback.
- **Safety Hub & Hotlines**: Static situational tips (Commuting, Campus, Online, Being Followed), after-incident options, plain-language RA 11313 (Safe Spaces Act) guide, myths & facts, and emergency hotlines (`911`, PNP `177`, Aleng Pulis `0919 777 7377`).
- **Role-Based Authority & Admin Portals**:
  - **Authorities**: Review routed reports, inspect stripped-metadata evidence, update status/public notes, override threat levels, and view recurrence analytics.
  - **Admin / Moderator**: Review only community-flagged posts (keep or remove false posts), view moderation history, and manage authority accounts.

## OOP Architecture (`src/`)
- **Encapsulation**: Private fields in `Report` (`codeHash`, `threatFactors`) and `User` (`passwordHash`), mutated only through validated methods.
- **Inheritance**: `IncidentReport` and `HazardReport` extend `Report`; `Authority` and `Admin` extend `User`.
- **Polymorphism**: Subclasses override `getBaseScore()`, `getCategory()`, and `toProfileDTO()`; `RuleBasedClassifier` and `TemplateSummarizer`/`GeminiSummarizer` implement `ThreatClassifier` and `Summarizer` interfaces.
- **Abstraction**: Abstract classes `Report` and `User`; interfaces `ThreatClassifier` and `Summarizer`.
- **Exception Handling**: Custom exceptions `InvalidReportException`, `ReportNotFoundException`, and `UnauthorizedAccessException`.
- **Data Structures**: `ArrayList`/arrays, `Map` code hash index, and 2D `number[][]` array for the Place × Category hotspot matrix.

## Step-by-Step Instructions to Run & Test

### Option A: Run Directly in VS Code Using "Go Live" (No Terminal/Backend Required)
A pre-built standalone 4-file static folder (**`airrs-frontend/`**: `index.html`, `app.js`, `styles.css`, `README.md`) using the exact same design, structure, and in-browser OOP engine (`localStorage` persistence) is included.
1. **Open `airrs-frontend/` (or the whole project) in VS Code** (make sure the **Live Server** extension by Ritwick Dey is installed).
2. In the VS Code Explorer, open **`airrs-frontend/index.html`**.
3. Click **"Go Live"** in the bottom-right status bar of VS Code (or right-click `airrs-frontend/index.html` and select **Open with Live Server**).
4. Your browser will open the app automatically (e.g. `http://127.0.0.1:5500/index.html` or `http://127.0.0.1:5500/airrs-frontend/index.html`).
5. *(Optional)* If you ever edit source files in `src/` and want to regenerate `airrs-frontend/`, run `npm run build:golive`.

### Option B: Run Full-Stack Version (Frontend + Express Backend on Port 3000)
1. **Install dependencies**:
   ```bash
   npm install
   ```
2. **Run OOP unit tests**:
   ```bash
   npx tsx --test src/oop.test.ts
   ```
3. **Start the application (Frontend + Express Backend on port 3000)**:
   ```bash
   npm run dev
   ```
4. **Open in your browser**:
   Navigate to `http://localhost:3000`.

### Testing Each User Role (Works in Both Versions)
- **Normal User (No Login)**:
  - Click **Report an incident** (or click the **I Am Jane Doe** emblem on the hero) to submit an anonymous report and copy your generated `AIR-2026-XXXXX` code.
  - Click **Heard** on any feed card or open **Track my Report** in the left sidebar (hover 1 second or click the expand arrow) and test tracking codes `AIR-2026-00001`, `AIR-2026-00002`, or your newly generated code.
  - Explore **Insights** and **Safety Hub**.
- **Authority User**:
  - Click **Staff Login** at the bottom of the left sidebar.
  - Sign in with username `campus.security`, `gad.office`, or `barangay.vaw` and default demo password `AirrsAuthority!2026`.
  - Review reports, override threat levels, update status/public notes, and generate pattern summaries in **Recurrence & Analytics**.
- **Admin / Moderator**:
  - Click **Staff Login** and sign in with username `airrs.admin` and default demo password `AirrsAdmin!2026`.
  - Flag a post on the public feed first, then sign in as Admin to keep or remove it under **Flagged Posts**, check **Moderation History**, or manage offices under **Authority Accounts**.

## Team Members (Team U.T.I — CS 2104)
- Gahiran, Vince Loren C. (`vincegajiran800`)
- Mondragon, Leneth M. (`LenethKay`)
- Ulitin, Justin B. (`justinulitin`)
