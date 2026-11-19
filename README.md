# Noticewise — Campus Placement Notice & ATS Resume Analyzer

> A full-stack Spring Boot platform engineered for campus recruitment drives (e.g., Superset). It parses unstructured job descriptions, verifies college portal eligibility cutoffs, and runs an ATS keyword audit on student resumes to predict shortlist probability.

---

## 🌟 Key Features

1. **Multi-Source Job Opportunity Ingestion**
   * **PDF Notices:** Extracts text streams page-by-page using Apache PDFBox.
   * **Superset Paste & Auto-Extraction:** Paste raw text directly from college recruitment portals. Automatically extracts company name, role title, eligible degrees, graduation year, CGPA/percentage cutoffs, backlog limits, and 35+ technical skills using targeted regular expressions.
   * **Instant Form Reactive Sync:** Real-time debounced parsing and input auto-population with zero latency.

2. **Two-Stage Placement Screening Engine**
   * **Stage 1 (Hard Portal Filters):** Evaluates binary pass/fail criteria (Degree match, Batch Year, Minimum % or CGPA cutoff, Active Backlogs limit). Missing criteria are intelligently handled as *Open Eligibility*.
   * **Stage 2 (ATS Resume Keyword Matcher):** Analyzes uploaded student resume PDFs against the job description to calculate ATS keyword match percentage, identify technical skill gaps, and predict shortlist probability (High, Moderate, Low).
   * **Tech Stack Shift Alerts:** Warns students when their resume profile doesn't align with the employer's core stack (e.g. AI/ML role with only Web Dev projects, or Java backend opening with Python projects).

3. **Persistent Profile & Drive History**
   * **Relational Database (Spring Data JPA + Embedded H2):** Automatically saves student profile details and records every analyzed company drive with status, timestamp, and preparation skill gaps.
   * **Resume Memory:** Active resume remains safely cached locally and in the database, avoiding redundant re-uploads.

4. **Modern Responsive UI**
   * Glassmorphic "Placement Copilot" HUD dashboard with an animated SVG readiness ring.
   * Instant Dark/Light mode toggle with localized preference persistence.

---

## 🏗️ Architecture

```text
[ Browser Client (HTML5 / CSS3 / Vanilla JS) ]
                      │
                      ▼ (HTTP REST / JSON / Multipart)
[ ApiController (@RestController) ]
  ├── POST /api/notices/analyze          (PDFBox text extraction)
  ├── POST /api/notices/analyze-text     (Regex pattern parsing)
  ├── POST /api/resume/upload            (PDF resume extraction)
  ├── POST /api/evaluate                 (Eligibility rule evaluation)
  └── GET/DELETE /api/history            (Relational drive history)
                      │
                      ▼
[ Service Layer ]
  ├── NoticeAnalysisService   ──> Extracts metadata (Degree, CGPA, Backlogs, Skills)
  ├── ResumeAnalysisService   ──> Extracts student profile & project keywords
  ├── EligibilityService      ──> Two-tier eligibility verification engine
  ├── ResumeMatchService      ──> ATS scoring & stack shift alerts
  └── PlacementHistoryService ──> Database transaction management
                      │
                      ▼
[ Persistence Layer (Spring Data JPA + H2 Database) ]
  ├── StudentProfileEntity
  ├── JobNoticeEntity
  └── EvaluationRecordEntity  (@ManyToOne relation)
```

---

## 🛠️ Technology Stack

* **Backend:** Java 17, Spring Boot 3.4.3
* **Persistence & ORM:** Spring Data JPA, Hibernate, H2 Embedded Database
* **Document Processing:** Apache PDFBox 3.0.4
* **Frontend:** Vanilla JavaScript (ES6+), Modern CSS3 (CSS Variables, Flexbox/Grid), Semantic HTML5
* **Build & Dependency Management:** Apache Maven 3.9

---

## 🚀 Getting Started

### Prerequisites
* **Java 17 (JDK 17)** installed on your machine.

### Run Locally (Windows PowerShell)

From the project root directory, run:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1
```

The script automatically uses the project-local Maven distribution in `.tools` and starts the Spring Boot application on port `8080`.

Open your browser and navigate to:
```text
http://localhost:8080
```

### Database Console (H2 Web UI)
You can inspect the relational tables and records directly by visiting:
* **URL:** `http://localhost:8080/h2-console`
* **JDBC URL:** `jdbc:h2:file:./.tools/data/noticewisedb`
* **User Name:** `sa`
* **Password:** *(leave blank)*

---

## 💡 Engineering Highlights (Interview Discussion Points)

* **Why rule-based Regex over LLMs/Cloud APIs?**
  * Instant performance with zero latency and zero API cost.
  * 100% deterministic and private — student resumes and internal placement notices never leave the local environment.
* **Why separate manual eligibility from resume parsing?**
  * In college placements (e.g. 1st year MCA), resumes often do not contain current semester CGPA (only previous degree scores), and students do not write active backlogs on a resume. Separating portal hard gates from resume ATS screening avoids false rejections.
* **Handling Open Criteria:**
  * Many tech companies on Superset specify skills without hard CGPA cutoffs. The engine treats missing constraints as `PASS (Open Criteria)`, allowing students to proceed directly to ATS resume screening.

---

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
