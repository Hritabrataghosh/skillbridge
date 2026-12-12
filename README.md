# SkillBridge — Academia–Industry Skill Mapping, Internship & Placement Portal

A complete, runnable **Java 17** console project built on a real **Smart India Hackathon 2026** problem statement:

> **SIH26044 — "Portal for Academia–Industry collaboration for Skill Mapping, Internships and Placement Support System"**
> Organisation: Ministry of Ayush / All India Institute of Ayurveda (AIIA)
> Category: **Software** · Theme: **Smart Automation**

Three role-based portals in one application: **student**, **recruiter (industry)** and **placement officer (institution)** — exactly the three actors named in the problem statement.

* **Zero external dependencies** — no Maven, no Gradle, no internet needed. Only `javac` + `java`.
* **Web UI included** — React 18 + Vite front-end served by a zero-dependency Java REST API
  (`com.sun.net.httpserver`). Same Java core, same data files. See `docs/web-ui-guide.md`.
* **Login + 3 roles** — email login, roll number as password (PBKDF2-hashed), self-registration, bearer-token
  sessions and server-side authorisation for student / recruiter / officer. Users live in **MongoDB**
  (`skillbridge.users`), with an automatic file fallback. See `docs/auth-guide.md`.
* **Demo mode for static hosting** — `web/src/demo/` holds a read-only snapshot of real API responses, so a
  Vercel-only deployment (UI without the Java backend) still lets a visitor walk through all three roles.
  "Open demo" on the login screen (typing a demo account also works), `Demo data` chip in the app; writes explain
  that the live API is needed.
* **Whole app mirrored into MongoDB** — students, postings and applications are stored as real documents
  (`skillbridge.students` / `.opportunities` / `.applications`), so Compass shows the full dataset, while
  `data/*.txt` stays as the offline copy.
* **Audit trail** — every register, sign-in, failed attempt and sign-out is recorded in `skillbridge.authlog`
  and shown in the officer's *Accounts & sign-in activity* panel.
* **Registration policy** — malformed emails and (for students/officers) personal inboxes like `@gmail.com`
  are refused with a clear reason; unknown emails and wrong roll numbers are rejected at login.
* **23 self-tests** that pass, and demo data that seeds itself on first run.
* Generates `reports/placement_readiness.csv` and a self-contained `reports/dashboard.html`.

---

## 1. What you need first

| Requirement | Check with | Notes |
|---|---|---|
| JDK 17 or newer (JDK 21 also fine) | `java -version` | If it fails, install Temurin/OpenJDK 17 |
| `javac` on PATH | `javac -version` | Comes with the **JDK**, not with a JRE |
| VS Code | — | Install the **Extension Pack for Java** (Microsoft) |
| Nothing else | — | No Maven, no MySQL, no internet at demo time |

> If `javac` is "not recognised", you installed a JRE. Install a JDK and reopen the terminal.

---

## 2. Step-by-step: create the project folder in VS Code

### Step 1 — Create the project folder (name: `skillbridge`)

**Windows PowerShell**
```powershell
cd $HOME\Desktop
mkdir skillbridge
cd skillbridge
```

**macOS / Linux**
```bash
cd ~/Desktop
mkdir skillbridge
cd skillbridge
```

### Step 2 — Create the folder structure inside it

**Windows PowerShell** (one line per folder)
```powershell
mkdir data, reports, docs, .vscode
mkdir src\main\java\com\skillbridge\model
mkdir src\main\java\com\skillbridge\repository
mkdir src\main\java\com\skillbridge\service
mkdir src\main\java\com\skillbridge\cli
mkdir src\main\java\com\skillbridge\test
```

**macOS / Linux**
```bash
mkdir -p data reports docs .vscode \
         src/main/java/com/skillbridge/{model,repository,service,cli,test}
```

### Step 3 — Open it in VS Code

```bash
code .
```
If `code` is not recognised: open VS Code → **File → Open Folder → skillbridge**.

### Step 4 — Create the files

Create these files (empty) and paste the code from the matching file in this project. In VS Code, `Ctrl+N` → `Ctrl+S` → save with the given path is the quickest.

**Windows PowerShell** — create all 21 Java files as empty stubs at once, then paste code into each:
```powershell
$files = @(
  'src\main\java\com\skillbridge\Main.java',
  'src\main\java\com\skillbridge\model\SkillCategory.java',
  'src\main\java\com\skillbridge\model\Skill.java',
  'src\main\java\com\skillbridge\model\SkillRequirement.java',
  'src\main\java\com\skillbridge\model\OpportunityType.java',
  'src\main\java\com\skillbridge\model\Opportunity.java',
  'src\main\java\com\skillbridge\model\Student.java',
  'src\main\java\com\skillbridge\model\ApplicationStatus.java',
  'src\main\java\com\skillbridge\model\Application.java',
  'src\main\java\com\skillbridge\repository\SkillCatalog.java',
  'src\main\java\com\skillbridge\repository\Csv.java',
  'src\main\java\com\skillbridge\repository\DataStore.java',
  'src\main\java\com\skillbridge\service\GapStatus.java',
  'src\main\java\com\skillbridge\service\SkillGap.java',
  'src\main\java\com\skillbridge\service\MatchResult.java',
  'src\main\java\com\skillbridge\service\ScoredCandidate.java',
  'src\main\java\com\skillbridge\service\SkillMatchEngine.java',
  'src\main\java\com\skillbridge\service\AssessmentService.java',
  'src\main\java\com\skillbridge\service\RecommendationService.java',
  'src\main\java\com\skillbridge\service\AnalyticsService.java',
  'src\main\java\com\skillbridge\service\ReportService.java',
  'src\main\java\com\skillbridge\service\SeedData.java',
  'src\main\java\com\skillbridge\cli\ConsoleUtils.java',
  'src\main\java\com\skillbridge\cli\ConsoleApp.java',
  'src\main\java\com\skillbridge\test\SelfTest.java'
)
$files | ForEach-Object { New-Item -ItemType File -Force -Path $_ | Out-Null }
```

**macOS / Linux**
```bash
# easier: copy the src/ tree from this project, or
find src -type d | while read d; do :; done   # folders already exist from Step 2
```

Or just **unzip `skillbridge.zip`** over the folder — every file appears ready to run.

### Step 5 — Add VS Code settings (so the editor understands the layout)

Create `.vscode/settings.json` and `.vscode/launch.json` with the contents shown in this project. This tells the Java extension that sources live in `src/main/java` and compiled classes go to `out/`.

### Step 6 — Compile

**Windows PowerShell**
```powershell
Get-ChildItem -Recurse -Filter *.java src | Select-Object -ExpandProperty FullName | Set-Content sources.txt
javac -d out "@sources.txt"
```

**macOS / Linux**
```bash
find src -name "*.java" > sources.txt
javac -d out @sources.txt
```

**VS Code one-click alternative:** open `Main.java` → press **F5** (or the ▷ Run button) → choose **Run SkillBridge (Main)**.

Shortcut scripts are included: `run.bat` / `run.sh` (build + run) and `test.bat` / `test.sh` (build + self-tests).

### Step 7 — Run it

```bash
java -cp out com.skillbridge.Main
```

First run prints `(demo dataset seeded: 12 students, 5 postings, 7 applications)` and writes `data/*.txt`.

Run it from the **project root** (`skillbridge/`) so `data/` and `reports/` resolve correctly.

### Step 8 — Run the tests, generate the reports, reset the data

```bash
java -cp out com.skillbridge.test.SelfTest     # 23 checks, all PASS
java -cp out com.skillbridge.Main --reset      # wipe data/*.txt and re-seed demo data
```
Then, inside the officer menu: **5) Export CSV report**, **6) Export HTML dashboard**, and open `reports/dashboard.html` in a browser (works offline, no CDN).

---

## 2b. Run the web app (React UI + login, on the same Java core)

**First time only** (Node 18+, JDK 17+, MongoDB running — see `docs/auth-guide.md`):

```bash
# 1. compile everything, including the MongoDB driver in lib/
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
#    Windows PowerShell:
#    Get-ChildItem -Recurse -Filter *.java src | Select-Object -ExpandProperty FullName | Set-Content sources.txt
#    javac -cp "lib/*" -d out "@sources.txt"

# 2. build the front-end
cd web && npm install && npm run build && cd ..

# 3. start the API + UI on http://localhost:8080
java -cp "out:lib/*" com.skillbridge.web.ApiServer 8080     # Windows: "out;lib/*"
# or simply: ./run-web.sh      /      run-web.bat
```

**Demo logins** (auto-created when the user store is empty; the login screen lists them as click-to-fill chips):

| Role | Email | Password |
|---|---|---|
| Student | `aarav.mehta@student.skillbridge.edu` | `21CSE001` |
| Recruiter | `hr@ayurtech.example` | `AYUR-301` |
| Placement Officer | `tpo@skillbridge.edu` | `TPO-9001` |

New users click **Register**: name, role, email, roll number / staff ID (+ branch & CGPA for students,
company name for recruiters). The roll number becomes the password — stored only as a PBKDF2 hash.

Screens are **role-scoped**: students see *Student portal* + *Skill assessment* (and only their own data),
recruiters see *Industry* locked to their company, the placement cell sees *Overview*, *Institution* and
*Students*. The API rejects anything else with `401`/`403` — see `docs/auth-guide.md` §7.

Dev mode with hot reload: keep the server running and in a second terminal `cd web && npm run dev` → :5173.

---

## 2c. Deploy it (GitHub → Render / Vercel + MongoDB Atlas)

The UI is React but the API is **Java**, which Vercel cannot run (no Java runtime, read-only filesystem, no
database). Two supported setups — both step-by-step in **`docs/deploy-guide.md`**:

* **Recommended** — one Docker web service on **Render** (or Railway/Fly.io): `Dockerfile` + `render.yaml` are in
  the repo, the Java server serves the built UI, data lives in **MongoDB Atlas**. One URL, no CORS to think about.
* **Split** — React on **Vercel** (root directory `web`, env `VITE_API_BASE=https://your-api.onrender.com`)
  while the same Render service hosts the API. `web/vercel.json` and `VITE_API_BASE` support are already wired,
  and the API's CORS preflight allows the `Authorization` header.

```bash
git init && git branch -M main
git remote add origin https://github.com/Hritabrataghosh/skillbridge.git
git add . && git commit -m "SkillBridge" && git push -u origin main
```

`.gitignore` keeps `node_modules/`, `out/`, `data/users.txt` and `data/auth.log` out of the repo. Set
`MONGODB_URI` (Atlas) and `SKILLBRIDGE_USER_STORE` / `SKILLBRIDGE_DATA_STORE` / `SKILLBRIDGE_AUDIT_STORE` = `mongo`
in the host's environment panel.

## 3. Folder structure and what each file does

```
skillbridge/
├── .vscode/
│   ├── settings.json          Java source path (src/main/java) + output path (out)
│   └── launch.json            F5 run configs: Main and SelfTest
├── data/                      Flat-file "database" (mirrored into MongoDB when it is up)
│   ├── students.txt           roll|name|branch|cgpa|year|Skill=Score;...|certs
│   ├── opportunities.txt      id|type|org|title|location|stipend|Skill:Level:Weight;...|open
│   └── applications.txt       id|roll|oppId|matchScore|status|appliedOn
├── reports/                   Generated output (CSV + HTML dashboard)
├── docs/
│   ├── all-code.md                      Console project code, in build order (copy sheet)
│   ├── web-code.md                      Web UI + REST API code, in build order (copy sheet)
│   ├── web-ui-guide.md                  How to run and verify the React front-end
│   ├── auth-guide.md                    Login, roles, MongoDB setup and verification
│   ├── deploy-guide.md                  GitHub → Vercel / Render + MongoDB Atlas
│   ├── trial-run-guide.md               Step-by-step run + verification checklist
│   ├── trial-input.txt                  The whole tour as keystrokes (smoke test)
│   ├── sih26044-problem-statement.md    The PS this project answers
│   └── java-in-this-project.md          300-word essay on how Java is used here
├── lib/                       MongoDB driver jars (bson, core, sync 5.2.1)
├── web/                       React 18 + Vite front-end
│   ├── package.json           react, react-dom, vite, @vitejs/plugin-react
│   ├── vite.config.js         dev proxy /api → :8080, build → dist/
│   ├── src/App.jsx            shell: sidebar, topbar, student picker, toasts
│   ├── src/api.js             fetch wrapper + formatters
│   ├── src/styles.css         design system (dark glass, animations, responsive)
│   ├── src/components/        Icons.jsx, Charts.jsx (SVG), Ui.jsx
│   ├── src/pages/             Auth, Dashboard, Student, Assessment, Recruiter, Officer
│   ├── src/demo/              fixtures.js (captured API snapshot) + mock.js (read-only stand-in)
│   └── dist/                  build output served by ApiServer
├── Dockerfile                 Cloud build: javac + vite build → one container (API + UI)
├── render.yaml                Render blueprint (Docker, free tier, health check /api/health)
├── .gitignore / .dockerignore Keeps builds, node_modules, password hashes and logs out of git/images
├── run.bat / run.sh           Build + run in one step
├── test.bat / test.sh         Build + run the self-test suite
└── src/main/java/com/skillbridge/
    ├── Main.java              Entry point: load data → seed if empty → start CLI
    ├── model/                 Pure data classes (no I/O, no printing)
    │   ├── SkillCategory.java       TECHNICAL / TOOLING / SOFT_SKILL
    │   ├── Skill.java               Canonical skill (immutable, equals by name)
    │   ├── SkillRequirement.java    skill + benchmark 0-100 + weight (validated)
    │   ├── OpportunityType.java     INTERNSHIP / PLACEMENT / FACULTY_FDP
    │   ├── Opportunity.java         A posting with its requirement list
    │   ├── Student.java             Profile + skill map + certifications (defensive copy ctor)
    │   ├── ApplicationStatus.java   APPLIED → UNDER_REVIEW → SHORTLISTED → INTERVIEW → SELECTED / REJECTED
    │   └── Application.java         One student → one posting, with score frozen at apply time
    ├── repository/            Storage layer
    │   ├── SkillCatalog.java        Controlled vocabulary so "Java" ≠ "JAVA programming"
    │   ├── Csv.java                 Pipe-delimited record helper
    │   ├── DataStore.java           In-memory lists + save()/load() to data/*.txt
    │   ├── DataSync.java            Mirror contract: pull() / push()
    │   ├── MongoDataSync.java       MongoDB  skillbridge.students / .opportunities / .applications
    │   └── DataSyncs.java           Picks the mirror, never throws
    ├── service/               Business logic (the part interviewers ask about)
    │   ├── GapStatus.java           Strong / Moderate / Priority
    │   ├── SkillGap.java            One explainable student-vs-industry line
    │   ├── MatchResult.java         Score + gaps + plain-English reason
    │   ├── ScoredCandidate.java     Student + MatchResult pair
    │   ├── SkillMatchEngine.java    The weighted formula, ranking, employability index
    │   ├── AssessmentService.java   Questionnaire → 0-100 skill scores
    │   ├── RecommendationService.java  Gap → courses, and the what-if simulator
    │   ├── AnalyticsService.java    Branch stats, shortage heatmap, funnel, readiness tiers
    │   ├── ReportService.java       CSV export + self-contained HTML dashboard
    │   └── SeedData.java            Demo cohort, postings and applications
    ├── cli/
    │   ├── ConsoleUtils.java        Safe input, tables, ASCII bars, EOF handling
    │   └── ConsoleApp.java          Main menu + 3 role menus (student / recruiter / officer)
    ├── auth/                  Login, roles, sessions, user stores
    │   ├── Role.java               STUDENT / RECRUITER / OFFICER
    │   ├── UserAccount.java        login record (no plain-text password anywhere)
    │   ├── PasswordHasher.java     PBKDF2-HMAC-SHA256, 120k iterations, per-user salt
    │   ├── UserStore.java          storage contract
    │   ├── MongoUserStore.java     MongoDB  skillbridge.users  (unique index on email)
    │   ├── FileUserStore.java      data/users.txt fallback
    │   ├── UserStoreFactory.java   picks Mongo, falls back to file
    │   ├── AuditLog.java            register / login / login-failed / logout events
    │   ├── MongoAuditLog.java       MongoDB  skillbridge.authlog
    │   ├── FileAuditLog.java        data/auth.log fallback
    │   ├── AuditLogs.java           picks the audit store
    │   └── AuthService.java        register / login / bearer sessions / email policy / demo accounts
    ├── web/                   REST API + static server (new)
    │   ├── Json.java               JSON writer + minimal parser, no Gson/Jackson
    │   ├── AssessmentBank.java     three question sets → 0-100 skill scores
    │   └── ApiServer.java          routing, CORS, /api/*, static web/dist, SPA fallback
    └── test/
        └── SelfTest.java            23 plain-Java assertions (no JUnit jar)
```

---

## 4. How the matching works (learn this for the interview)

```
              Σ ( min(studentLevel, requiredLevel) × weight )
matchScore% = --------------------------------------------------- × 100
                       Σ ( requiredLevel × weight )
```

* `min()` stops one strong skill from hiding a weak one.
* `weight` lets a recruiter say "DSA matters twice as much as Git for this role".
* Every score ships with **per-skill evidence**, so a rejection is explainable, not a black box.

| Gap | Rule | Meaning |
|---|---|---|
| Strong | `student ≥ required` | meets the benchmark |
| Moderate gap | up to 20 points short | bridgeable with a workshop |
| Priority deficit | more than 20 points short | the student's top action item |

Readiness tiers: **Ready ≥ 80%**, **Almost Ready ≥ 60%**, otherwise **Needs Work**.

---

## 5. Feature → SIH26044 requirement mapping

| Requirement in the problem statement | Where it is implemented |
|---|---|
| Skill assessment questionnaire → skill profile | `AssessmentService`, student menu → option 2 |
| Identify strengths and skill gaps vs industry | `SkillMatchEngine`, `SkillGap`, option 4 |
| Recommend roles, industries, learning programmes | options 3 and 8, `RecommendationService` |
| Industry posts internships / jobs with required skills | recruiter menu → option 1 |
| Match students to postings, shortlist by compatibility | recruiter menu → option 3 (`Engine.rank`) |
| Apply and track applications through stages | options 6 and 7, `ApplicationStatus.next()` |
| Faculty internships / FDPs / consultancy | `OpportunityType.FACULTY_FDP` (posting OPP-005) |
| Student digital portfolio (verified skills, certifications) | `Student.getCertifications()`, skill profile |
| Institutional dashboards: skill development, placement progress | officer menu options 1-4, `AnalyticsService` |
| Analytics and reporting for institutions / industry | `ReportService` → CSV + HTML |

---

## 6. A 3-minute demo script (for your placement / review panel)

1. `java -cp out com.skillbridge.Main` → show the seeded cohort on the main menu.
2. **1 → 21CSE001** → **1)** skill profile (bars), **4)** gap analysis vs OPP-001 → point at "5 points short in Java".
3. **5)** what-if: improve Java to 85 → score jumps, bar chart shows before/after → "this is the recommendation engine's proof".
4. **6)** apply to OPP-002 → application created with the score frozen.
5. **9 → 2 → AyurTech AI Labs → 3)** ranked shortlist → "every candidate comes with a reason".
6. **4)** advance an application from Shortlisted to Interview.
7. **9 → 3 →** readiness summary, shortage heatmap, funnel → **5** and **6** to export → open `reports/dashboard.html`.
8. **5)** exit → note the "Data saved" line; run again and show the state persisted.

---

## 7. Troubleshooting

| Symptom | Fix |
|---|---|
| `javac: command not found` / `not recognised` | Install a JDK (not a JRE); reopen the terminal; check `javac -version` |
| `Could not find or load main class com.skillbridge.Main` | You are in the wrong folder or `out/` was not built; run from `skillbridge/` and recompile |
| `data/` or `reports/` empty | Start the app from the project root, then use officer menu options 5 and 6 |
| `error: unmappable character` on Windows | Save files as UTF-8; the project itself is pure ASCII |
| Weird `data/*.txt` after experiments | `java -cp out com.skillbridge.Main --reset` |
| VS Code shows red squiggles only | Command Palette → **Java: Clean Java Language Server Workspace** |

---

## 8. Where to take it next (good interview answers)

* Swap `DataStore` for **JDBC + MySQL/PostgreSQL** — only that class changes, because everything else depends on its interface.
* Wrap the services in **Spring Boot REST controllers** (`/api/students/{roll}/matches`) and keep the same engine.
* Replace flat files with **JSONB/Mongo** and add JWT role-based access for the three actors.
* Add **NSQF/competency-framework** benchmarks instead of the demo numbers, and sign the portfolio as a verifiable credential.
* Persist analytics snapshots so the officer dashboard can show term-on-term trends.
