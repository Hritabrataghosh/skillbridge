# Trial Run — how to run SkillBridge and verify every part

Follow this once end-to-end before you show the project anywhere. Every checkpoint lists **what to press** and **what must appear**. Expected numbers are from the seeded dataset, so nothing is "approximately". Total time: about 12 minutes.

---

## Step 0 — Prerequisites (30 seconds)

```bash
java -version      # must print 17 or newer
javac -version     # must print 17 or newer (a JRE has no javac)
```

Then **go to the project root**. This matters: `data/` and `reports/` are resolved relative to where you start Java.

```bash
cd Desktop/skillbridge          # macOS / Linux
cd $HOME\Desktop\skillbridge    # Windows PowerShell
```

Expected: `ls` (or `dir`) shows `src  data  reports  docs  .vscode  run.sh  run.bat  README.md`.

---

## Step 1 — Build check

```bash
# macOS / Linux
find src -name "*.java" > sources.txt
javac -d out @sources.txt
```

```powershell
# Windows PowerShell
Get-ChildItem -Recurse -Filter *.java src | Select-Object -ExpandProperty FullName | Set-Content sources.txt
javac -d out "@sources.txt"
```

**✅ Pass:** the command returns silently (no output) and `out/com/skillbridge/Main.class` exists.
**❌ Fail:** `javac: command not found` → you installed a JRE; install a JDK and reopen the terminal.

> Shortcut: `run.bat` / `./run.sh` does build + run in one go, `test.bat` / `./test.sh` does build + tests. In VS Code press **F5** → *Run SkillBridge (Main)*.

---

## Step 2 — Self-test check (no typing needed)

```bash
java -cp out com.skillbridge.test.SelfTest
```

**✅ Pass:** 23 lines starting with `PASS` and the last two lines:

```
Checks passed: 23 | failed: 0
```

**❌ If any FAIL:** you edited a model/service class and broke the formula or the persistence format — the failing line names the rule (e.g. *"weights change the outcome"*).

---

## Step 3 — Cold start

```bash
java -cp out com.skillbridge.Main --reset
```

**✅ Pass:** you see, in order:

```
(demo dataset seeded: 12 students, 5 postings, 7 applications)
  ####  #  #  #  #     #     ####  ####  #  ####  ####     <- ASCII logo
  Academia-Industry Skill Mapping, Internship & Placement Portal
  Smart India Hackathon 2026 | Problem Statement SIH26044
  Students: 12 | Postings: 5 | Applications: 7
  MAIN MENU  (1 Student / 2 Recruiter / 3 Placement officer / 4 About / 5 Exit)
```

`--reset` deletes `data/*.txt` and re-seeds. Use it whenever a demo went sideways. Without the flag the app loads whatever is saved.

---

## Step 4 — The guided tour (press these keys in order)

Everything below assumes you started with `--reset` and are at the **MAIN MENU**. Keys are the numbers you type, one per line.

### Part A — About / problem-statement screen

| Check | Press | Expect to see |
|---|---|---|
| A1 | `4` | "ABOUT SKILLBRIDGE": PS `SIH26044`, Ministry of Ayush / AIIA, the match formula, gap bands, tiers 80/60 |
| A2 | and you land back on the main menu | `MAIN MENU` reprinted |

*Proves:* your project is documented inside the app, not just in the README (juries ask this).

### Part B — Student portal (roll `21CSE001` = Aarav Mehta, CSE, CGPA 8.4)

Press `1`, then type the roll number `21CSE001`.

| Check | Press | Expect to see |
|---|---|---|
| B1 | `1` (My skill profile) | Table of 8 skills — `Java 70/100`, `SQL 65/100`, `DSA 60/100`, `Spring Boot 55/100`… with `#` bars. Then `Average skill level: 60.6 \| Employability index: 63.5%` and 2 certifications |
| B2 | `4` (Gap analysis) then `1` (OPP-001) | `Match score: 96.0% (Ready)`, a 5-row table, and `Java 70 vs 75 → Moderate gap (-5)`, `SQL 65 vs 65 → Strong`, plus `Recommendation: biggest gap in Java (5 points short)` |
| B3 | `3` (Opportunities ranked) | All 5 postings with a match % each, sorted highest first (OPP-001 at the top for this student) |
| B4 | `5` (What-if) then `1`, type `Java`, then `85` | `OPP-001: 96.0%  ->  98.1%  (+2.1 points)` and two bar lines (`now` / `simulated`) |
| B5 | `7` (My applications) | Application `#4` for OPP-001 with match `71.3%`, status `Under Review` (frozen at apply time — that is the point) |
| B6 | `6` (Apply) then `2` (OPP-002) then `y` | `Your match: 92.9% (Ready)` → `Done - application #8 created with status Applied.` |
| B7 | `7` again | Now **two** rows: `#4` and `#8` (status `Applied`, today's date) |
| B8 | `6` then `2` again | `! You have already applied to OPP-002.` — duplicate-protection works |
| B9 | `9` (Back) | back at `MAIN MENU` |

*Proves:* assessment → profile → gap → what-if → apply → track, i.e. the whole student lifecycle from the SIH statement.

### Part C — Recruiter portal

Press `2` → choose company `1` (AyurTech AI Labs).

| Check | Press | Expect to see |
|---|---|---|
| C1 | `2` (My postings) | 1 row: `OPP-001 \| Internship \| Backend Developer Intern (Java) \| 5 skills \| 2 applications \| OPEN` |
| C2 | `3` (Ranked shortlist) then `1` | `12 candidates ranked`; top three are `100.0%` (Ishita Roy, Diya Sharma, Sneha Iyer); Aarav Mehta `96.0%` with reason *"biggest gap in Java (5 points short)"*; bottom row Vivek Menon `52.2% Needs Work`; footer `Fully qualified candidates: 3 of 12` |
| C3 | `4` (Update stage) then `1`, then app id `2`, then `1` (advance) | `Application #2 is now Interview.` |
| C4 | `5` (Back) | main menu |

*Proves:* explainable shortlisting (every row carries a reason) and a real pipeline transition.

### Part D — Placement officer dashboard

Press `3`.

| Check | Press | Expect to see |
|---|---|---|
| D1 | `1` (Readiness summary) | Branch table: `CSE 4 students, avg CGPA 8.2, 89.6%, 3 ready` / `AIML 84.3%` / `IT 82.7%` / `ECE 67.6%`, then tier bars: `Ready: 8`, `Almost Ready: 3`, `Needs Work: 1 student` |
| D2 | `2` (Shortage heatmap) | `Spring Boot +17.5 pts / 9 students short` at the top, then Java `+15.0`, SQL `+7.5`, Communication `+6.7`, Git `+1.3` |
| D3 | `3` (Funnel) | `Applied 2`, `Under Review 2`, `Shortlisted 0`, `Interview 2`, `Selected 1`, `Rejected 1` (8 total) and `Conversion to interview/selected: 37.5%` |
| D4 | `4` (Top students) | top-5 table for OPP-001 with the "Why" column |
| D5 | `5` (Export CSV) | `CSV written to …/reports/placement_readiness.csv` |
| D6 | `6` (Export HTML) | `HTML dashboard written to …/reports/dashboard.html` |
| D7 | `8` (Back) | main menu |

*Proves:* institutional analytics + reporting, the two things the problem statement insists on.

### Part E — Exit and persistence

Press `5` (Save data and exit).

**✅ Pass:** `Data saved to 12 students, 8 applications. Goodbye!`

Now run **without** `--reset`:

```bash
java -cp out com.skillbridge.Main
```

**✅ Pass:** the banner says `Applications: 8` and student `21CSE001` still shows application `#8`. Nothing was re-seeded. That is the flat-file persistence working.

---

## Step 5 — Optional check: the assessment engine

Changes the profile, so do it last and run `--reset` afterwards.

`1` → `21CSE001` → `2` (Take/retake assessment) → answer `3` eight times.

**✅ Pass:** after Q8 the profile reloads with **all eight skills at 75/100**, `Average skill level: 75.0`, `Employability index: 70.0%`.
Recall the mapping: band `0 → 0`, `1 → 25`, `2 → 50`, `3 → 75`, `4 → 100`.

---

## Step 6 — Verify the files on disk (do not skip this)

```bash
# macOS / Linux                        # Windows PowerShell
head -3 data/students.txt              Get-Content data\students.txt -TotalCount 3
wc -l data/*.txt                       (Get-Content data\students.txt).Count
head -12 reports/placement_readiness.csv   Get-Content reports\placement_readiness.csv -TotalCount 12
```

Expected:

* `data/students.txt` → header line `# rollNo | name | …` then pipe-delimited records, e.g. `21CSE001|Aarav Mehta|CSE|8.4|2027|Java=70;SQL=65;…|Oracle Java Foundations;AWS Cloud Practitioner`
* `data/opportunities.txt` → 1 header + 5 postings, skills encoded as `Java:75:1.5;SQL:65:1.2;…`
* `data/applications.txt` → 1 header + 8 applications after the tour
* `reports/placement_readiness.csv` → `rollNo,name,branch,cgpa,readiness,scoredTier,focusDrive` block, then a **skill shortage** block, then a **recruitment funnel** block
* `reports/dashboard.html` → open it in a browser (double-click works; no server, no internet). Expect a dark dashboard: 4 KPI cards, skill-shortage bars, branch table, funnel bars, top-8 students.

**What to look for in the CSV:** the readiness numbers must equal what the officer screen showed (96.0 for Aarav Mehta, 100.0 for Diya Sharma). If they differ, you exported a different focus drive — officer menu option `7` changes it.

---

## Step 7 — One-command smoke test (great for a quick re-check)

`docs/trial-input.txt` contains the whole tour above as keystrokes. Replay it non-interactively:

```bash
# macOS / Linux
java -cp out com.skillbridge.Main --reset < docs/trial-input.txt | tee trial-transcript.txt
```

```powershell
# Windows PowerShell
java -cp out com.skillbridge.Main --reset < docs\trial-input.txt > trial-transcript.txt
Get-Content trial-transcript.txt | Select-String "Match score|Done - application|is now Interview|CSV written|HTML dashboard written|Data saved"
```

**✅ Pass:** those six lines all appear in the transcript. Run this after **any** code change — it exercises all three portals in one shot. Then `--reset` again to leave the data clean.

---

## Step 8 — Troubleshooting while running

| Symptom | Cause / fix |
|---|---|
| Nothing happens, menu loops forever | You piped a file with too few lines. Ctrl+C, then re-run interactively |
| `Could not find or load main class com.skillbridge.Main` | Wrong folder (you must be in `skillbridge/`) or `out/` was not built |
| `data/` missing or empty after exit | You started Java from `src/` or another folder; `cd` to the project root |
| Numbers differ from this guide | You did not start with `--reset`, or you already applied/staged something earlier |
| `! No postings available yet` | `data/opportunities.txt` was deleted; run with `--reset` |
| CSVs in `reports/` are stale | They are **generated**, not live. Press `5` / `6` in the officer menu after any data change |
| Weird characters or garbled bars on Windows | Use Windows Terminal / PowerShell (not the legacy `cmd` console) and keep files UTF-8 |

---

## Quick reference card

```
Build        javac -d out @sources.txt
Run          java -cp out com.skillbridge.Main
Fresh demo   java -cp out com.skillbridge.Main --reset
Tests        java -cp out com.skillbridge.test.SelfTest
Smoke test   java -cp out com.skillbridge.Main --reset < docs/trial-input.txt
Reports      reports/placement_readiness.csv  |  reports/dashboard.html
Data         data/students.txt  data/opportunities.txt  data/applications.txt
```
