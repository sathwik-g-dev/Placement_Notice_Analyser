# Noticewise — Campus Placement Notice & ATS Resume Matcher

A full-stack Java & Spring Boot web application built to streamline campus placement screening. It extracts eligibility cutoffs from messy job listings (PDFs and portal text), verifies portal criteria, and audits student resumes against job descriptions to predict shortlist probability.

**Author:** Sathwik G (MCA Student, BMS College of Engineering, Bengaluru)  
**Tech Stack:** Java 17, Spring Boot 3.4.3, Spring Data JPA, H2 Database, Apache PDFBox, Vanilla JS, CSS3, HTML5

---

## 📌 Why I Built This (The Real Problem)

During campus recruitment drives at my college (managed via **Superset** and company email notices), my batchmates and I faced two major problems:

1. **Messy & Unstructured Notices:** Company job descriptions are often long, unstructured text walls or non-standard PDFs. Finding the exact batch year, degree restrictions, CGPA cutoffs, and active backlog rules takes unnecessary time.
2. **Blind Resume Submissions:** Portals evaluate candidates in two separate stages:
   * **Stage 1 (Hard Portal Filter):** A strict database filter (Degree, CGPA, Backlogs, Passing Year). If you don't match, you are auto-filtered out before any human sees your resume.
   * **Stage 2 (Resume Screening / ATS):** Matching your resume projects and keywords to what the job actually asks for.

I built **Noticewise** as a local, private companion to give students immediate clarity: *"Can I apply on the portal without getting auto-rejected?"* and *"Does my resume actually cover the keywords this company wants?"*

---

## ⚙️ How It Works

```text
               ┌────────────────────────┐
               │ Placement Notice / JD  │
               │ (PDF or Pasted Text)   │
               └───────────┬────────────┘
                           │ Apache PDFBox + Custom Regex
                           ▼
               ┌────────────────────────┐
               │ Parsed Notice Criteria │
               │ (Role, Degrees, Cutoff)│
               └───────────┬────────────┘
                           │
      ┌────────────────────┴────────────────────┐
      ▼                                         ▼
[ Stage 1: Hard Filter Engine ]       [ Stage 2: ATS Keyword Matcher ]
- Degree match (MCA, B.Tech, BE, etc.) - Resume PDF text extraction
- Passing Year (e.g. 2026 / 2027)      - JD technical keywords match %
- Minimum CGPA or Percentage           - Missing skill gaps checklist
- Active Backlog limit                 - Domain shift alerts (e.g. AI vs Web)
      │                                         │
      └────────────────────┬────────────────────┘
                           │
                           ▼
               ┌────────────────────────┐
               │ Relational Persistence │
               │ (Spring Data JPA + H2) │
               │  Records Drive History │
               └────────────────────────┘
```

---

## 🛠️ Real Engineering Challenges I Solved

Rather than wrapping an external AI API, I chose to implement the parsing and evaluation using core Java, regular expressions, and Apache PDFBox. Here are the specific edge cases I had to solve:

### 1. Handling Messy Text Formats & False Positives
* **The "BE" Verb Bug:** When parsing degree acronyms like `BE`, a standard case-insensitive regex `(?i)\bBE\b` erroneously matched the common English verb *"there will **be** a conversion"*. I refactored the pattern to enforce uppercase boundary matching for `BE` while keeping others flexible (`B.Tech`, `BTech`, `MCA`).
* **Direct CGPA vs Percentage:** In India, colleges use both 10-point CGPA scales (e.g., `7.5 CGPA`) and percentage scales (e.g., `65%`). The parser detects the metric type directly so an 8.0 CGPA requirement is evaluated as 8.0 on a 10.0 scale, without arbitrary conversion errors.

### 2. Separating Manual Eligibility from Resume Upload
* In our 1st year of MCA, students have not yet received their final MCA CGPA on their resumes (they only list past BCA marks), and nobody lists active backlogs on a resume.
* If a system auto-fills CGPA or backlogs from an uploaded resume PDF, it creates false rejections. I decoupled the architecture:
  * **Manual Form:** Confirms official portal eligibility (Degree, Batch, current CGPA, Backlogs).
  * **Resume PDF:** Used strictly for ATS skill extraction, tech stack alignment, and shortlist likelihood.

### 3. Handling Open / Missing Criteria
* In many tech company listings on Superset, employers only list skills and responsibilities without specifying a CGPA cutoff or backlog rule.
* In my rule engine, omitted criteria default to **PASS (Open Criteria)** instead of failing or throwing an error, allowing students to proceed smoothly to the ATS resume screening stage.

### 4. Technical Stack Shift Detection
* If a company is hiring for an AI/ML specialized opening (PyTorch, TensorFlow, Python), but the student's resume only lists React, HTML, and CSS, the system warns the student with a **Domain Shift Alert** to adjust their resume projects before submitting.

---

## 🗄️ Database Design

I used **Spring Data JPA** with an embedded **H2 file-based database** (`./.tools/data/noticewisedb`) so drive evaluations persist across sessions without requiring a heavy external database setup.

* **`StudentProfileEntity`:** Persists degree, graduation year, percentage, skills, and cached resume raw text.
* **`JobNoticeEntity`:** Stores parsed company requirements (company name, role title, cutoffs, skills). Uses `TEXT` column definitions to prevent truncation on lengthy JDs.
* **`EvaluationRecordEntity`:** Relational entity with a `@ManyToOne` relationship linking the student and notice, recording the status (`MATCHED`, `NEEDS_REVIEW`, `NOT_MATCHED`), summary, timestamp, and skill gaps.

---

## 🚀 Running the Project Locally

### Prerequisites
* Java 17 (JDK 17)

### Steps (PowerShell)
```powershell
# 1. Clone this repository
git clone https://github.com/sathwik-g-dev/Placement_Notice_Analyser.git
cd Placement_Notice_Analyser

# 2. Run the local launcher
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1
```

Once started, open your browser at:
```text
http://localhost:8080
```

H2 Database Console is accessible at `http://localhost:8080/h2-console` with JDBC URL `jdbc:h2:file:./.tools/data/noticewisedb`.

---

## 🎯 What I Learned Building This

* How enterprise Java applications structure clean boundaries between Controllers, Service layers, and Relational Repositories.
* Extracting structured data from raw textual streams using Apache PDFBox and resilient regular expressions.
* Building reactive, debounced frontend interfaces without heavy JavaScript frameworks.
* Structuring business rules to handle real-world campus recruitment edge cases.
